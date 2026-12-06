package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ImageCompressionUtils {
  data class CompressionResult(
    val uriString: String,
    val beforeSizeBytes: Long,
    val afterSizeBytes: Long
  )

  fun compressImageUri(context: Context, sourceUri: Uri): CompressionResult {
    val uriStr = sourceUri.toString()
    if (uriStr.startsWith("file://")) {
      return CompressionResult(uriStr, 0L, 0L)
    }
    val bytes = try {
      context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() } ?: byteArrayOf()
    } catch (_: Exception) {
      byteArrayOf()
    }
    val beforeSize = bytes.size.toLong()
    if (bytes.isEmpty()) {
      return CompressionResult(uriStr, beforeSize, beforeSize)
    }

    if (beforeSize <= 307_200L) {
      val savedFile = saveBytesToInternal(context, bytes)
      return CompressionResult(savedFile.toString(), beforeSize, beforeSize)
    }

    val bitmap = decodeDownsampledBitmap(bytes, maxDimension = 1000)
      ?: return CompressionResult(saveBytesToInternal(context, bytes).toString(), beforeSize, beforeSize)

    var compressedBytes = compressBitmapToWebp(bitmap, 1000, 80)
    if (compressedBytes.size > 307_200L) {
      compressedBytes = compressBitmapToWebp(bitmap, 1000, 60)
    }
    if (compressedBytes.size > 307_200L) {
      compressedBytes = compressBitmapToWebp(bitmap, 800, 60)
    }
    if (compressedBytes.size > 307_200L) {
      compressedBytes = compressBitmapToWebp(bitmap, 800, 50)
    }
    bitmap.recycle()

    val finalFile = saveBytesToInternal(context, compressedBytes)
    return CompressionResult(finalFile.toString(), beforeSize, compressedBytes.size.toLong())
  }

  /**
   * Mengompres gambar yang dipilih menjadi Base64 Data URI agar dapat disimpan langsung
   * ke Cloud Firestore dan tetap muncul setelah logout, login ulang, maupun di perangkat lain.
   */
  fun compressToDataUri(
    context: Context,
    sourceUri: Uri,
    maxDimension: Int = 440,
    maxBytes: Int = 55_000
  ): String {
    val rawBytes = try {
      context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() } ?: byteArrayOf()
    } catch (_: Exception) {
      byteArrayOf()
    }
    if (rawBytes.isEmpty()) return sourceUri.toString()

    val decoded = decodeDownsampledBitmap(rawBytes, maxDimension = maxDimension * 2)
      ?: return compressImageUri(context, sourceUri).uriString

    val scaled = scaleDownToMax(decoded, maxDimension)
    if (scaled !== decoded) decoded.recycle()

    // Coba PNG terlebih dahulu jika ukurannya ringkas (menjaga transparansi logo)
    val pngOut = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.PNG, 100, pngOut)
    val pngBytes = pngOut.toByteArray()
    if (pngBytes.size <= maxBytes) {
      scaled.recycle()
      val b64 = Base64.encodeToString(pngBytes, Base64.NO_WRAP)
      return "data:image/png;base64,$b64"
    }

    // Kompres ke JPEG dengan latar belakang putih agar area transparan tidak menjadi hitam
    var workingBitmap = flattenWhiteBackground(scaled)
    if (workingBitmap !== scaled) scaled.recycle()

    var bestJpeg = ByteArray(0)
    val qualities = intArrayOf(82, 70, 58, 45)
    for (q in qualities) {
      val out = ByteArrayOutputStream()
      workingBitmap.compress(Bitmap.CompressFormat.JPEG, q, out)
      bestJpeg = out.toByteArray()
      if (bestJpeg.size <= maxBytes) break
    }

    if (bestJpeg.size > maxBytes) {
      val smaller = scaleDownToMax(workingBitmap, (maxDimension * 2) / 3)
      if (smaller !== workingBitmap) workingBitmap.recycle()
      workingBitmap = smaller
      for (q in intArrayOf(65, 50, 38)) {
        val out = ByteArrayOutputStream()
        workingBitmap.compress(Bitmap.CompressFormat.JPEG, q, out)
        bestJpeg = out.toByteArray()
        if (bestJpeg.size <= maxBytes) break
      }
    }
    workingBitmap.recycle()

    val b64 = Base64.encodeToString(bestJpeg, Base64.NO_WRAP)
    return "data:image/jpeg;base64,$b64"
  }

  /**
   * Mengubah string URI / data URI Base64 menjadi model yang dipahami Coil `AsyncImage`.
   */
  fun resolveImageModel(uriOrDataUrl: String?): Any? {
    val raw = uriOrDataUrl?.trim().orEmpty()
    if (raw.isBlank()) return null
    if (raw.startsWith("data:image", ignoreCase = true)) {
      val markerIndex = raw.indexOf(";base64,", ignoreCase = true)
      if (markerIndex >= 0) {
        val encoded = raw.substring(markerIndex + 8)
        return try {
          Base64.decode(encoded, Base64.DEFAULT)
        } catch (_: Exception) {
          null
        }
      }
    }
    return raw
  }

  fun decodeBitmapFromUriOrData(context: Context, uriOrDataUrl: String?): Bitmap? {
    val raw = uriOrDataUrl?.trim().orEmpty()
    if (raw.isBlank()) return null
    val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
    if (raw.startsWith("data:image", ignoreCase = true)) {
      val markerIndex = raw.indexOf(";base64,", ignoreCase = true)
      if (markerIndex >= 0) {
        return try {
          val bytes = Base64.decode(raw.substring(markerIndex + 8), Base64.DEFAULT)
          BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (_: Exception) {
          null
        }
      }
    }
    return try {
      val uri = Uri.parse(raw)
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, opts)
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun decodeDownsampledBitmap(bytes: ByteArray, maxDimension: Int): Bitmap? {
    return try {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
      var sampleSize = 1
      val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
      if (maxSide > maxDimension && maxDimension > 0) {
        while ((maxSide / sampleSize) > maxDimension * 2) {
          sampleSize *= 2
        }
      }
      val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    } catch (_: Exception) {
      null
    }
  }

  private fun scaleDownToMax(bitmap: Bitmap, maxDimension: Int): Bitmap {
    val maxSide = maxOf(bitmap.width, bitmap.height)
    if (maxSide <= maxDimension || maxSide <= 0) return bitmap
    val ratio = maxDimension.toFloat() / maxSide.toFloat()
    val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
    val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
  }

  private fun flattenWhiteBackground(source: Bitmap): Bitmap {
    if (!source.hasAlpha()) return source
    val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    canvas.drawColor(Color.WHITE)
    canvas.drawBitmap(source, 0f, 0f, null)
    return result
  }

  private fun compressBitmapToWebp(bitmap: Bitmap, maxWidth: Int, quality: Int): ByteArray {
    val scaled = if (bitmap.width > maxWidth) {
      val ratio = maxWidth.toFloat() / bitmap.width.toFloat()
      val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
      Bitmap.createScaledBitmap(bitmap, maxWidth, targetH, true)
    } else {
      bitmap
    }

    val stream = ByteArrayOutputStream()
    val format = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
      Bitmap.CompressFormat.WEBP_LOSSY
    } else {
      @Suppress("DEPRECATION")
      Bitmap.CompressFormat.WEBP
    }
    scaled.compress(format, quality, stream)
    if (scaled !== bitmap) scaled.recycle()
    return stream.toByteArray()
  }

  private fun saveBytesToInternal(context: Context, bytes: ByteArray): Uri {
    val dir = File(context.filesDir, "compressed_images").apply { mkdirs() }
    val file = File(dir, "img_${UUID.randomUUID()}.webp")
    FileOutputStream(file).use { it.write(bytes) }
    return Uri.fromFile(file)
  }
}
