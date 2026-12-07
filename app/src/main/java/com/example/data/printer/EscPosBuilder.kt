package com.example.data.printer

import com.example.data.model.BusinessProfile
import com.example.data.model.RentalTransaction
import com.example.data.model.computeLateDays
import com.example.data.model.computeRecordedLatePenalty
import com.example.data.model.computeTotalLatePenalty
import com.example.data.model.effectivePaymentStatus
import com.example.data.model.effectiveRemainingAmount
import com.example.data.model.effectiveTotalWithPenalty
import com.example.ui.components.formatFullDateTime
import com.example.ui.components.formatRupiah
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

enum class EscPosAlign {
  LEFT, CENTER, RIGHT
}

enum class EscPosTextSize {
  NORMAL,
  DOUBLE_HEIGHT,
  DOUBLE_WIDTH,
  TITLE
}

class EscPosBuilder(private val charset: Charset = Charset.forName("CP437")) {
  private val output = ByteArrayOutputStream()

  init {
    initPrinter()
  }

  fun initPrinter(): EscPosBuilder {
    output.write(byteArrayOf(0x1B, 0x40)) // ESC @ (Initialize)
    return this
  }

  fun align(align: EscPosAlign): EscPosBuilder {
    val b = when (align) {
      EscPosAlign.LEFT -> 0x00.toByte()
      EscPosAlign.CENTER -> 0x01.toByte()
      EscPosAlign.RIGHT -> 0x02.toByte()
    }
    output.write(byteArrayOf(0x1B, 0x61, b)) // ESC a n
    return this
  }

  fun bold(enabled: Boolean): EscPosBuilder {
    val b = if (enabled) 0x01.toByte() else 0x00.toByte()
    output.write(byteArrayOf(0x1B, 0x45, b)) // ESC E n
    return this
  }

  fun textSize(size: EscPosTextSize): EscPosBuilder {
    val b = when (size) {
      EscPosTextSize.NORMAL -> 0x00.toByte()
      EscPosTextSize.DOUBLE_HEIGHT -> 0x01.toByte()
      EscPosTextSize.DOUBLE_WIDTH -> 0x10.toByte()
      EscPosTextSize.TITLE -> 0x11.toByte() // Double height + double width
    }
    output.write(byteArrayOf(0x1D, 0x21, b)) // GS ! n
    return this
  }

  fun text(str: String): EscPosBuilder {
    try {
      output.write(str.toByteArray(charset))
    } catch (_: Exception) {
      output.write(str.toByteArray(Charsets.UTF_8))
    }
    return this
  }

  fun line(
    str: String = "",
    align: EscPosAlign = EscPosAlign.LEFT,
    bold: Boolean = false,
    size: EscPosTextSize = EscPosTextSize.NORMAL
  ): EscPosBuilder {
    align(align)
    bold(bold)
    textSize(size)
    if (str.isNotEmpty()) {
      text(str)
    }
    output.write(0x0A) // LF
    // Reset to defaults
    if (bold) bold(false)
    if (size != EscPosTextSize.NORMAL) textSize(EscPosTextSize.NORMAL)
    return this
  }

  fun divider(cols: Int, char: Char = '-'): EscPosBuilder {
    align(EscPosAlign.LEFT)
    bold(false)
    textSize(EscPosTextSize.NORMAL)
    text(char.toString().repeat(cols))
    output.write(0x0A)
    return this
  }

  fun doubleDivider(cols: Int): EscPosBuilder = divider(cols, '=')

  fun twoColumn(
    left: String,
    right: String,
    cols: Int,
    bold: Boolean = false
  ): EscPosBuilder {
    align(EscPosAlign.LEFT)
    bold(bold)
    textSize(EscPosTextSize.NORMAL)

    val cleanLeft = left.trim()
    val cleanRight = right.trim()
    val spaceNeeded = cols - cleanLeft.length - cleanRight.length

    val row = if (spaceNeeded >= 1) {
      cleanLeft + " ".repeat(spaceNeeded) + cleanRight
    } else {
      val maxLeft = (cols - cleanRight.length - 1).coerceAtLeast(4)
      cleanLeft.take(maxLeft) + " " + cleanRight
    }

    text(row)
    output.write(0x0A)
    if (bold) bold(false)
    return this
  }

  fun feed(lines: Int = 2): EscPosBuilder {
    repeat(lines) {
      output.write(0x0A)
    }
    return this
  }

  fun cut(): EscPosBuilder {
    // Feed 3 lines then partial cut (GS V B 0)
    output.write(byteArrayOf(0x1B, 0x64, 0x03))
    output.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
    return this
  }

  fun build(): ByteArray = output.toByteArray()

  companion object {
    fun getColumns(paperWidth: String): Int = if (paperWidth.contains("80", ignoreCase = true)) 48 else 32

    fun buildTestReceipt(profile: BusinessProfile, paperWidth: String): ByteArray {
      val cols = getColumns(paperWidth)
      val builder = EscPosBuilder()
      val bizName = profile.businessName.ifBlank { "RentCamp Outdoor" }

      builder.line(bizName, align = EscPosAlign.CENTER, bold = true, size = EscPosTextSize.DOUBLE_HEIGHT)

      if (profile.address.isNotBlank() || profile.city.isNotBlank()) {
        val addr = listOf(profile.address, profile.city).filter { it.isNotBlank() }.joinToString(", ")
        builder.line(addr, align = EscPosAlign.CENTER)
      }
      if (profile.phone.isNotBlank()) {
        builder.line("Telp: ${profile.phone}", align = EscPosAlign.CENTER)
      }

      builder.divider(cols)
      builder.line("TEST CETAK PRINTER BLUETOOTH", align = EscPosAlign.CENTER, bold = true)
      builder.twoColumn("Waktu Tes:", formatFullDateTime(System.currentTimeMillis()), cols)
      builder.twoColumn("Ukuran Kertas:", paperWidth, cols)
      builder.twoColumn("Koneksi:", "Bluetooth SPP OK", cols)
      builder.divider(cols)

      builder.line("Item Uji Coba:", align = EscPosAlign.LEFT, bold = true)
      builder.twoColumn("1x Tenda Dome 4P", "Rp 45.000", cols)
      builder.twoColumn("2x Sleeping Bag Polar", "Rp 24.000", cols)
      builder.twoColumn("1x Kompor Portable", "Rp 10.000", cols)
      builder.divider(cols)

      builder.twoColumn("TOTAL UJI:", "Rp 79.000", cols, bold = true)
      builder.divider(cols)
      builder.line("Printer Siap Digunakan!", align = EscPosAlign.CENTER, bold = true)
      builder.line(profile.receiptFooterMessage.ifBlank { "Terima kasih telah menyewa :)" }, align = EscPosAlign.CENTER)
      builder.feed(3)
      builder.cut()

      return builder.build()
    }

    fun buildTransactionReceipt(
      trx: RentalTransaction,
      profile: BusinessProfile,
      isInvoice: Boolean = false,
      paperWidth: String = "58mm"
    ): ByteArray {
      val cols = getColumns(paperWidth)
      val builder = EscPosBuilder()
      val isEn = profile.receiptLanguage == "Bahasa Inggris"

      val hideBizName = if (isInvoice) profile.invoiceHideBusinessName else profile.receiptHideBusinessName
      val hideAddress = if (isInvoice) profile.invoiceHideAddress else profile.receiptHideAddress
      val hideCustomer = if (isInvoice) profile.invoiceHideCustomerName else profile.receiptHideCustomerName
      val showPhone = if (isInvoice) profile.invoiceShowCustomerPhone else profile.receiptShowCustomerPhone

      if (!hideBizName) {
        val bizName = profile.businessName.ifBlank { "RentCamp Outdoor" }
        builder.line(bizName, align = EscPosAlign.CENTER, bold = true, size = EscPosTextSize.DOUBLE_HEIGHT)
      }

      if (!hideAddress && (profile.address.isNotBlank() || profile.city.isNotBlank())) {
        val addr = listOf(profile.address, profile.city).filter { it.isNotBlank() }.joinToString(", ")
        builder.line(addr, align = EscPosAlign.CENTER)
      }
      if (profile.phone.isNotBlank()) {
        builder.line("Telp: ${profile.phone}", align = EscPosAlign.CENTER)
      }

      val note = if (isInvoice) profile.invoiceNote else profile.receiptNote
      if (note.isNotBlank()) {
        builder.line(note, align = EscPosAlign.CENTER)
      }

      builder.divider(cols)
      val titleLabel = if (isInvoice) "INVOICE TRANSAKSI" else if (isEn) "STRUK TRANSAKSI" else "STRUK SEWA & TRANSAKSI"
      builder.line(titleLabel, align = EscPosAlign.CENTER, bold = true)
      builder.divider(cols)

      builder.twoColumn(if (isInvoice) "No Invoice:" else "No Struk:", trx.receiptNumber, cols, bold = true)
      builder.twoColumn("Tanggal:", formatFullDateTime(trx.startMillis), cols)
      if (!trx.saleOnly) {
        builder.twoColumn("Kembali:", formatFullDateTime(trx.endMillis), cols)
      }
      if (!profile.receiptHideCashier) {
        builder.twoColumn("Kasir:", trx.cashierName.ifBlank { profile.ownerName.ifBlank { "Petugas Kasir" } }, cols)
      }
      if (!hideCustomer && trx.customerName.isNotBlank()) {
        builder.twoColumn("Pelanggan:", trx.customerName, cols)
      }
      if (showPhone && trx.customerPhone.isNotBlank()) {
        builder.twoColumn("No. HP:", trx.customerPhone, cols)
      }

      builder.divider(cols)

      // Item listing
      trx.items.forEach { item ->
        builder.line(item.productName, align = EscPosAlign.LEFT, bold = true)
        val perQty = if (item.quantity > 0L) (item.lineTotal + item.discountAmount) / item.quantity else item.unitPrice
        val itemIsSale = trx.saleOnly || item.isSale
        val desc = when {
          item.productId.startsWith("pkg_") -> {
            "${formatRupiah(item.unitPrice)} (${item.durationValue} ${item.rentUnit}) x ${item.quantity}"
          }
          itemIsSale -> {
            "${formatRupiah(perQty)} x ${item.quantity} (Jual)"
          }
          else -> {
            "${formatRupiah(item.unitPrice)} x ${item.durationValue} ${item.rentUnit} x ${item.quantity}"
          }
        }
        builder.twoColumn("  $desc", formatRupiah(item.lineTotal), cols)
      }

      val nowMillis = System.currentTimeMillis()
      val recordedDenda = computeRecordedLatePenalty(trx)
      val totalDenda = computeTotalLatePenalty(trx, nowMillis)
      val effectiveTotal = effectiveTotalWithPenalty(trx, nowMillis)
      val remaining = effectiveRemainingAmount(trx, nowMillis)
      val payStatus = effectivePaymentStatus(trx, nowMillis)
      val baseSubtotal = (trx.subtotal - recordedDenda).coerceAtLeast(0L)

      trx.extraFees.filterNot { it.name.contains("denda", ignoreCase = true) }.forEach { fee ->
        builder.twoColumn("+ ${fee.name}:", formatRupiah(fee.amount), cols)
      }

      builder.divider(cols)
      builder.twoColumn("Subtotal:", formatRupiah(baseSubtotal), cols)

      if (trx.discountAmount > 0L) {
        val discLabel = if (trx.promoCode.isNotBlank()) "Diskon (${trx.promoCode}):" else "Diskon:"
        builder.twoColumn(discLabel, "-${formatRupiah(trx.discountAmount)}", cols)
      }
      if (trx.rewardDiscountAmount > 0L) {
        builder.twoColumn("Diskon Reward Poin:", "-${formatRupiah(trx.rewardDiscountAmount)}", cols)
      }
      if (totalDenda > 0L) {
        val lateDays = computeLateDays(trx, nowMillis)
        val dendaLabel = if (lateDays > 0L) "Denda Telat ($lateDays hari):" else "Denda:"
        builder.twoColumn(dendaLabel, "+${formatRupiah(totalDenda)}", cols)
      }

      builder.divider(cols)
      builder.twoColumn("TOTAL:", formatRupiah(effectiveTotal), cols, bold = true)

      if (trx.collateralName.isNotBlank()) {
        builder.twoColumn("Jaminan (Agunan):", trx.collateralName, cols)
      }
      if (trx.paidAmount > 0L) {
        builder.twoColumn("Dibayar (${trx.paymentMethod}):", formatRupiah(trx.paidAmount), cols)
      }
      if (remaining > 0L) {
        builder.twoColumn("Sisa Tagihan:", formatRupiah(remaining), cols, bold = true)
      } else {
        builder.twoColumn("Status Bayar:", payStatus.uppercase(), cols, bold = true)
      }

      builder.divider(cols)

      val footer = if (isInvoice) {
        profile.receiptFooterMessage.ifBlank { "Terima kasih atas kepercayaan Anda." }
      } else {
        profile.receiptFooterMessage.ifBlank { "Terima kasih telah menyewa. Jaga alat dengan baik :)" }
      }
      builder.line(footer, align = EscPosAlign.CENTER)

      builder.feed(3)
      builder.cut()

      return builder.build()
    }
  }
}
