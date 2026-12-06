package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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
    val inputStream = context.contentResolver.openInputStream(sourceUri)
    val bytes = inputStream?.use { it.readBytes() } ?: byteArrayOf()
    val beforeSize = bytes.size.toLong()

    if (beforeSize <= 307_200L && beforeSize > 0L) {
      // Under 300 KB, keep as-is or copy to internal filesDir
      val savedFile = saveBytesToInternal(context, bytes)
      return CompressionResult(savedFile.toString(), beforeSize, beforeSize)
    }

    val bitmap = try {
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return CompressionResult(sourceUri.toString(), beforeSize, beforeSize)
    } catch (_: Exception) {
      return CompressionResult(sourceUri.toString(), beforeSize, beforeSize)
    }

    // Try compressing with max width 1000px, quality 80 -> 70 -> 60 -> 50 targeting 100-300 KB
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

    val finalFile = saveBytesToInternal(context, compressedBytes)
    return CompressionResult(finalFile.toString(), beforeSize, compressedBytes.size.toLong())
  }

  private fun compressBitmapToWebp(bitmap: Bitmap, maxWidth: Int, quality: Int): ByteArray {
    val scaled = if (bitmap.width > maxWidth) {
      val ratio = maxWidth.toFloat() / bitmap.width.toFloat()
      val targetH = (bitmap.height * ratio).toInt()
      Bitmap.createScaledBitmap(bitmap, maxWidth, targetH, true)
    } else {
      bitmap
    }

    val stream = java.io.ByteArrayOutputStream()
    val format = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
      Bitmap.CompressFormat.WEBP_LOSSLESS
    } else {
      Bitmap.CompressFormat.WEBP
    }
    scaled.compress(format, quality, stream)
    return stream.toByteArray()
  }

  private fun saveBytesToInternal(context: Context, bytes: ByteArray): Uri {
    val dir = File(context.filesDir, "compressed_images").apply { mkdirs() }
    val file = File(dir, "img_${UUID.randomUUID()}.webp")
    FileOutputStream(file).use { it.write(bytes) }
    return Uri.fromFile(file)
  }
}
