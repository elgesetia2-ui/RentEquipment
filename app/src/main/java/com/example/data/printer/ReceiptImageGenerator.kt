package com.example.data.printer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.BusinessProfile
import com.example.data.model.RentalTransaction
import com.example.data.model.computeLateDays
import com.example.data.model.computeRecordedLatePenalty
import com.example.data.model.computeTotalLatePenalty
import com.example.data.model.effectivePaymentStatus
import com.example.data.model.effectiveRemainingAmount
import com.example.data.model.effectiveTotalWithPenalty
import com.example.data.model.normalizePhoneTo62
import com.example.ui.components.effectiveTransactionDisplayLabel
import com.example.ui.components.formatFullDateTime
import com.example.ui.components.formatRupiah
import java.io.File
import java.io.FileOutputStream

object ReceiptImageGenerator {

  private const val COLOR_BURGUNDY = 0xFF6B1D2F.toInt()
  private const val COLOR_TEXT_PRIMARY = 0xFF1F1A1C.toInt()
  private const val COLOR_TEXT_SECONDARY = 0xFF5C575A.toInt()
  private const val COLOR_TEXT_MUTED = 0xFF7A7477.toInt()
  private const val COLOR_DIVIDER = 0xFFD9D4D6.toInt()
  private const val COLOR_GREEN = 0xFF2E7D32.toInt()
  private const val COLOR_GREEN_BG = 0x242E7D32
  private const val COLOR_RED = 0xFFD32F2F.toInt()

  data class GeneratedReceipt(
    val bitmap: Bitmap,
    val uri: Uri
  )

  fun generateReceiptBitmapAndUri(
    context: Context,
    trx: RentalTransaction,
    profile: BusinessProfile
  ): GeneratedReceipt {
    val logoBitmap = if (!profile.receiptHideLogo) loadLogoBitmap(context, profile) else null
    val bitmap = renderReceiptBitmap(trx, profile, logoBitmap)
    logoBitmap?.recycle()

    val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
    dir.listFiles()?.forEach { oldFile ->
      if (System.currentTimeMillis() - oldFile.lastModified() > 3_600_000L) {
        oldFile.delete()
      }
    }
    val safeName = trx.receiptNumber.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "struk" }
    val outFile = File(dir, "struk_${safeName}_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { fos ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
      fos.flush()
    }

    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      outFile
    )
    return GeneratedReceipt(bitmap = bitmap, uri = uri)
  }

  private fun loadLogoBitmap(context: Context, profile: BusinessProfile): Bitmap? {
    val uriStr = profile.receiptBannerUri.ifBlank { profile.businessLogoUri }
    if (uriStr.isNotBlank()) {
      try {
        val uri = Uri.parse(uriStr)
        context.contentResolver.openInputStream(uri)?.use { stream ->
          val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
          val decoded = BitmapFactory.decodeStream(stream, null, opts)
          if (decoded != null) return decoded
        }
      } catch (_: Exception) {
      }
    }
    return try {
      BitmapFactory.decodeResource(context.resources, R.drawable.img_store_logo_1795803774595)
    } catch (_: Exception) {
      null
    }
  }

  private fun renderReceiptBitmap(
    trx: RentalTransaction,
    profile: BusinessProfile,
    logoBitmap: Bitmap?
  ): Bitmap {
    val is80mm = profile.printerPaperWidth.trim().startsWith("80")
    val imageWidth = if (is80mm) 820 else 620
    val horizontalPad = if (is80mm) 44f else 36f
    val verticalPad = if (is80mm) 44f else 36f

    val totalHeight = drawOrMeasure(
      canvas = null,
      trx = trx,
      profile = profile,
      logoBitmap = logoBitmap,
      imageWidth = imageWidth,
      horizontalPad = horizontalPad,
      verticalPad = verticalPad,
      is80mm = is80mm
    ).toInt().coerceAtLeast(320)

    val bitmap = Bitmap.createBitmap(imageWidth, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.WHITE)

    drawOrMeasure(
      canvas = canvas,
      trx = trx,
      profile = profile,
      logoBitmap = logoBitmap,
      imageWidth = imageWidth,
      horizontalPad = horizontalPad,
      verticalPad = verticalPad,
      is80mm = is80mm
    )
    return bitmap
  }

  private fun drawOrMeasure(
    canvas: Canvas?,
    trx: RentalTransaction,
    profile: BusinessProfile,
    logoBitmap: Bitmap?,
    imageWidth: Int,
    horizontalPad: Float,
    verticalPad: Float,
    is80mm: Boolean
  ): Float {
    val isEn = profile.receiptLanguage == "Bahasa Inggris"
    val contentWidth = imageWidth - (horizontalPad * 2f)
    val startX = horizontalPad
    val endX = imageWidth - horizontalPad
    var y = verticalPad

    val scale = if (is80mm) 1.08f else 1.0f

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY
      textSize = 24f * scale
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY
      textSize = 22f * scale
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY
      textSize = 20f * scale
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY
      textSize = 19f * scale
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }
    val bodyBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY
      textSize = 19f * scale
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val secondaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY
      textSize = 18f * scale
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }
    val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_MUTED
      textSize = 16.5f * scale
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }
    val totalLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY
      textSize = 22f * scale
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val totalValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY
      textSize = 22f * scale
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val redPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_RED
      textSize = 19f * scale
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_DIVIDER
      strokeWidth = 2f
      style = Paint.Style.STROKE
      pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
    }
    val solidDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_DIVIDER
      strokeWidth = 2f
    }

    fun drawCenteredText(text: String, paint: TextPaint, gapAfter: Float = 6f) {
      if (text.isBlank()) return
      val layout = StaticLayout.Builder
        .obtain(text, 0, text.length, paint, contentWidth.toInt())
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(4f, 1f)
        .build()
      if (canvas != null) {
        canvas.save()
        canvas.translate(startX, y)
        layout.draw(canvas)
        canvas.restore()
      }
      y += layout.height + gapAfter
    }

    fun drawDivider(dashed: Boolean = false) {
      y += 10f
      if (canvas != null) {
        canvas.drawLine(startX, y, endX, y, if (dashed) dividerPaint else solidDividerPaint)
      }
      y += 16f
    }

    fun drawMetaRow(
      label: String,
      value: String,
      labelPaint: TextPaint = secondaryPaint,
      valuePaint: TextPaint = bodyPaint,
      gapAfter: Float = 8f
    ) {
      val valueWidth = valuePaint.measureText(value).coerceAtMost(contentWidth * 0.62f)
      val labelMaxW = (contentWidth - valueWidth - 14f).coerceAtLeast(90f).toInt()
      val valueMaxW = (contentWidth - labelMaxW - 10f).coerceAtLeast(110f).toInt()

      val labelLayout = StaticLayout.Builder
        .obtain(label, 0, label.length, labelPaint, labelMaxW)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .build()
      val valueLayout = StaticLayout.Builder
        .obtain(value, 0, value.length, valuePaint, valueMaxW)
        .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
        .build()

      if (canvas != null) {
        canvas.save()
        canvas.translate(startX, y)
        labelLayout.draw(canvas)
        canvas.restore()

        canvas.save()
        canvas.translate(endX - valueMaxW, y)
        valueLayout.draw(canvas)
        canvas.restore()
      }
      y += maxOf(labelLayout.height, valueLayout.height) + gapAfter
    }

    // 1. Store Logo
    if (!profile.receiptHideLogo && logoBitmap != null) {
      val logoSize = if (is80mm) 136f else 116f
      val centerX = imageWidth / 2f
      val centerY = y + logoSize / 2f
      if (canvas != null) {
        val scaled = Bitmap.createScaledBitmap(logoBitmap, logoSize.toInt(), logoSize.toInt(), true)
        val shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        canvas.save()
        canvas.translate(centerX - logoSize / 2f, y)
        canvas.drawCircle(logoSize / 2f, logoSize / 2f, logoSize / 2f, imgPaint)
        canvas.restore()
        scaled.recycle()

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = COLOR_BURGUNDY
          style = Paint.Style.STROKE
          strokeWidth = 2.5f
        }
        canvas.drawCircle(centerX, centerY, logoSize / 2f, ringPaint)
      }
      y += logoSize + 18f
    }

    // 2. Business Header (Sesuai Atur Struk)
    if (!profile.receiptHideBusinessName) {
      drawCenteredText(profile.businessName.ifBlank { "RentCamp Outdoor" }, titlePaint, 6f)
    }
    if (!profile.receiptHideAddress && profile.address.isNotBlank()) {
      drawCenteredText(profile.address, secondaryPaint, 4f)
    }
    if (!profile.receiptHideAddress && profile.city.isNotBlank()) {
      drawCenteredText(profile.city, secondaryPaint, 4f)
    }
    if (profile.phone.isNotBlank()) {
      drawCenteredText(profile.phone, secondaryPaint, 8f)
    }
    if (profile.receiptNote.isNotBlank()) {
      y += 4f
      drawCenteredText(profile.receiptNote, secondaryPaint, 8f)
    }

    drawDivider(dashed = false)

    // 3. Meta Details
    drawMetaRow(if (isEn) "Receipt No." else "No. Transaksi", trx.receiptNumber, bodyPaint, bodyBoldPaint)
    drawMetaRow(if (isEn) "Start" else "Mulai", formatFullDateTime(trx.startMillis), bodyPaint, bodyPaint)
    if (!trx.saleOnly) {
      drawMetaRow(if (isEn) "End" else "Selesai", formatFullDateTime(trx.endMillis), bodyPaint, bodyPaint)
      drawMetaRow(if (isEn) "Duration" else "Durasi", "${trx.durationValue} ${trx.rentUnit}", bodyPaint, bodyPaint)
    }
    if (!profile.receiptHideCustomerName && trx.customerName.isNotBlank()) {
      drawMetaRow(if (isEn) "Customer" else "Pelanggan", trx.customerName, bodyPaint, bodyPaint)
    }
    val normalizedCustomerPhone = normalizePhoneTo62(trx.customerPhone)
    if (profile.receiptShowCustomerPhone && normalizedCustomerPhone.isNotBlank()) {
      drawMetaRow(if (isEn) "Phone" else "No. Handphone", normalizedCustomerPhone, bodyPaint, bodyPaint)
    }
    if (!profile.receiptHideCashier) {
      drawMetaRow(if (isEn) "Cashier" else "Kasir", profile.ownerName.ifBlank { "Pemilik" }, bodyPaint, bodyPaint)
    }
    if (!trx.saleOnly && trx.collateralName.isNotBlank()) {
      drawMetaRow(if (isEn) "Collateral" else "Jaminan", trx.collateralName, bodyPaint, bodyPaint)
    }

    drawDivider(dashed = false)

    // 4. Products
    val prodLabel = if (isEn) "Items" else "Produk"
    val prodHeaderLayout = StaticLayout.Builder
      .obtain(prodLabel, 0, prodLabel.length, subHeaderPaint, contentWidth.toInt())
      .build()
    if (canvas != null) {
      canvas.save()
      canvas.translate(startX, y)
      prodHeaderLayout.draw(canvas)
      canvas.restore()
    }
    y += prodHeaderLayout.height + 12f

    trx.items.forEach { item ->
      val priceStr = formatRupiah(item.lineTotal)
      val priceW = bodyPaint.measureText(priceStr)
      val leftMaxW = (contentWidth - priceW - 18f).coerceAtLeast(140f).toInt()

      val perQty = if (item.quantity > 0L) (item.lineTotal + item.discountAmount) / item.quantity else item.unitPrice
      val itemIsSale = trx.saleOnly || item.isSale
      val isPackageRate = !itemIsSale && !item.productId.startsWith("pkg_") && item.durationValue > 1L && perQty != item.unitPrice * item.durationValue
      val detailLine = when {
        itemIsSale -> "(${formatRupiah(perQty)} x ${item.quantity} Item)"
        item.productId.startsWith("pkg_") -> "(${formatRupiah(item.unitPrice)} / ${item.durationValue} ${item.rentUnit}) x ${item.quantity} Paket"
        isPackageRate -> "(Paket ${formatRupiah(perQty)} / ${item.durationValue} ${item.rentUnit}) x ${item.quantity} Item"
        else -> "(${formatRupiah(item.unitPrice)} x ${item.durationValue} ${item.rentUnit}) x ${item.quantity} Item"
      }

      val nameLayout = StaticLayout.Builder
        .obtain(item.productName, 0, item.productName.length, bodyPaint, leftMaxW)
        .build()
      val detailLayout = StaticLayout.Builder
        .obtain(detailLine, 0, detailLine.length, secondaryPaint, contentWidth.toInt())
        .build()
      val notesLayout = if (item.notes.isNotBlank()) {
        val noteTxt = "Catatan: ${item.notes}"
        StaticLayout.Builder.obtain(noteTxt, 0, noteTxt.length, mutedPaint, contentWidth.toInt()).build()
      } else null

      if (canvas != null) {
        canvas.save()
        canvas.translate(startX, y)
        nameLayout.draw(canvas)
        canvas.restore()

        canvas.drawText(priceStr, endX - priceW, y + bodyPaint.textSize, bodyPaint)

        canvas.save()
        canvas.translate(startX, y + nameLayout.height + 4f)
        detailLayout.draw(canvas)
        canvas.restore()

        if (notesLayout != null) {
          canvas.save()
          canvas.translate(startX, y + nameLayout.height + 4f + detailLayout.height + 2f)
          notesLayout.draw(canvas)
          canvas.restore()
        }
      }

      val itemHeight = nameLayout.height + 4f + detailLayout.height + (notesLayout?.let { it.height + 4f } ?: 0f)
      y += itemHeight + 12f
    }

    val nowMillis = System.currentTimeMillis()
    val lateDays = computeLateDays(trx, nowMillis)
    val recordedDenda = computeRecordedLatePenalty(trx)
    val totalDenda = computeTotalLatePenalty(trx, nowMillis)
    val effectiveTotal = effectiveTotalWithPenalty(trx, nowMillis)
    val remaining = effectiveRemainingAmount(trx, nowMillis)
    val payStatus = effectivePaymentStatus(trx, nowMillis)
    val trxDisplayStatus = effectiveTransactionDisplayLabel(trx, nowMillis)
    val baseSubtotal = (trx.subtotal - recordedDenda).coerceAtLeast(0L)

    trx.extraFees
      .filterNot { it.name.contains("denda", ignoreCase = true) }
      .forEach { fee ->
        drawMetaRow("+ ${fee.name}", formatRupiah(fee.amount), bodyPaint, bodyPaint)
      }

    drawDivider(dashed = false)

    // 5. Summary
    if (trx.discountAmount > 0L || trx.rewardDiscountAmount > 0L || totalDenda > 0L || trx.extraFees.isNotEmpty()) {
      drawMetaRow("Subtotal", formatRupiah(baseSubtotal), bodyPaint, bodyPaint)
    }
    if (trx.discountAmount > 0L) {
      val discLabel = if (trx.promoCode.isNotBlank()) "Diskon (${trx.promoCode})" else "Diskon"
      drawMetaRow(discLabel, "-${formatRupiah(trx.discountAmount)}", bodyPaint, bodyPaint)
    }
    if (trx.rewardDiscountAmount > 0L) {
      val rLabel = trx.rewardLabel.ifBlank { "Free Reward" }
      val greenPaint = TextPaint(bodyBoldPaint).apply { color = COLOR_GREEN }
      drawMetaRow("Reward $rLabel", "-${formatRupiah(trx.rewardDiscountAmount)}", greenPaint, greenPaint)
    }
    if (totalDenda > 0L) {
      val dendaLabel = if (lateDays > 0L) "Denda Keterlambatan ($lateDays Hari)" else "Denda Keterlambatan"
      drawMetaRow(dendaLabel, formatRupiah(totalDenda), redPaint, redPaint)
      drawMetaRow("Total Akhir + Denda", formatRupiah(effectiveTotal), totalLabelPaint, totalValuePaint, 12f)
    } else {
      drawMetaRow("Total", formatRupiah(trx.totalAmount), totalLabelPaint, totalValuePaint, 12f)
    }

    drawDivider(dashed = false)

    if (trx.paidAmount > 0L) {
      drawMetaRow(
        "${if (isEn) "Paid" else "Dibayar"} (${trx.paymentMethod.ifBlank { "-" }})",
        formatRupiah(trx.paidAmount),
        bodyPaint,
        bodyPaint
      )
    }
    if (remaining > 0L) {
      drawMetaRow(
        if (isEn) "Remaining" else "Sisa Pelunasan",
        "-${formatRupiah(remaining)}",
        bodyBoldPaint,
        bodyBoldPaint
      )
    }
    drawMetaRow("Status", "$payStatus • $trxDisplayStatus", secondaryPaint, bodyBoldPaint)

    if (payStatus == "Lunas") {
      y += 6f
      val badgeText = "LUNAS"
      val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_GREEN
        textSize = 18f * scale
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      }
      val textW = badgePaint.measureText(badgeText)
      val badgeW = textW + 28f
      val badgeH = 34f
      if (canvas != null) {
        val rect = RectF(endX - badgeW, y, endX, y + badgeH)
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = COLOR_GREEN_BG
          style = Paint.Style.FILL
        }
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = COLOR_GREEN
          style = Paint.Style.STROKE
          strokeWidth = 2f
        }
        canvas.drawRoundRect(rect, 8f, 8f, fillP)
        canvas.drawRoundRect(rect, 8f, 8f, strokeP)
        val textY = y + (badgeH / 2f) - ((badgePaint.descent() + badgePaint.ascent()) / 2f)
        canvas.drawText(badgeText, endX - badgeW + 14f, textY, badgePaint)
      }
      y += badgeH + 8f
    }

    // 6. Footer (Sesuai Atur Struk)
    val footerNote = profile.receiptFooterMessage.ifBlank { "Terima Kasih Telah Menjadi Bagian Kami :)" }
    if (footerNote.isNotBlank()) {
      drawDivider(dashed = false)
      drawCenteredText(footerNote, secondaryPaint, 6f)
    }

    y += verticalPad
    return y
  }
}
