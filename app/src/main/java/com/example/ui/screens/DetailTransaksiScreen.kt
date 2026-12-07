package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.data.printer.BluetoothPrinterManager
import com.example.data.printer.EscPosBuilder
import com.example.data.printer.ReceiptImageGenerator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.BusinessProfile
import com.example.data.model.ExtraFee
import com.example.data.model.RentalTransaction
import com.example.data.model.computeLateDays
import com.example.data.model.computePendingAutoLatePenalty
import com.example.data.model.computeRecordedLatePenalty
import com.example.data.model.computeTotalLatePenalty
import com.example.data.model.effectivePaymentStatus
import com.example.data.model.effectiveRemainingAmount
import com.example.data.model.effectiveTotalWithPenalty
import com.example.data.model.hasPermission
import com.example.data.model.isSamePhone
import com.example.data.model.normalizePhoneTo62
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.ReminderNotificationBell
import com.example.ui.components.RentTapFieldLabel
import com.example.ui.components.RentTapPrimaryButton
import com.example.ui.components.RentTapTextField
import com.example.ui.components.RentTapTopBar
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.VisualReceiptInvoiceDialog
import com.example.ui.components.computeEndMillis
import com.example.ui.components.effectiveTransactionDisplayLabel
import com.example.ui.components.formatDateOnly
import com.example.ui.components.formatFullDateTime
import com.example.ui.components.formatRupiah
import com.example.ui.components.sendReceiptImageViaWhatsAppOrShare
import com.example.ui.components.sharePlainText
import com.example.ui.components.transactionStatusColor
import com.example.ui.state.RentTapViewModel
import com.example.ui.state.RentTapWorkspaceState
import com.example.ui.theme.BadgeOverdueOrange
import com.example.ui.theme.BadgeProGreen
import com.example.ui.theme.BadgeWarningAmber
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DestructiveAmber
import com.example.ui.theme.DestructiveRed
import com.example.ui.theme.DividerLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailTransaksiScreen(
  transactionId: String,
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit,
  onEditTransaction: (String) -> Unit
) {
  BackHandler { onBack() }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val trx = workspace.transactions.find { it.id == transactionId }
    ?: workspace.deletedTransactions.find { it.id == transactionId }

  var showActionSheet by remember { mutableStateOf(false) }
  var showExtendDialog by remember { mutableStateOf(false) }
  var showAddFeeDialog by remember { mutableStateOf(false) }
  var editingFeeIndex by remember { mutableStateOf<Int?>(null) }
  var showCancelConfirm by remember { mutableStateOf(false) }
  var showCancelBookingDialog by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showPaymentDialog by remember { mutableStateOf(false) }
  var visualPreviewIsInvoice by remember { mutableStateOf<Boolean?>(null) }
  var showPhoneInputDialogForAction by remember { mutableStateOf<Boolean?>(null) }
  var strukWaPhoneTarget by remember { mutableStateOf<String?>(null) }

  val operator = workspace.activeOperator
  val canViewReminder = operator.hasPermission("reminder_view")
  val canEditTrx = operator.hasPermission("trx_edit")
  val canPayTrx = operator.hasPermission("trx_pay")
  val canCompleteTrx = operator.hasPermission("trx_complete")
  val canExtendTrx = operator.hasPermission("trx_extend")
  val canCancelTrx = operator.hasPermission("trx_cancel")
  val canDeleteTrx = operator.hasPermission("trx_delete")
  val canShareWa = operator.hasPermission("trx_share_wa")
  val canAddProd = operator.hasPermission("trx_prod_add")
  val canEditProd = operator.hasPermission("trx_prod_edit")
  val canDeleteProd = operator.hasPermission("trx_prod_delete")
  val canAddPkg = operator.hasPermission("trx_pkg_add")
  val canEditPkg = operator.hasPermission("trx_pkg_edit")
  val canDeletePkg = operator.hasPermission("trx_pkg_delete")
  val canAddFee = operator.hasPermission("trx_fee_add")
  val canEditFee = operator.hasPermission("trx_fee_edit")
  val canDeleteFee = operator.hasPermission("trx_fee_delete")

  val matchedCustomer = remember(trx?.customerId, trx?.customerPhone, workspace.customers) {
    if (trx == null) null else {
      if (trx.customerId.isNotBlank()) {
        workspace.customers.find { it.id == trx.customerId }
      } else {
        workspace.customers.find { isSamePhone(it.phone, trx.customerPhone) }
      }
    }
  }
  val effectivePhone = normalizePhoneTo62(
    trx?.customerPhone?.trim()?.ifBlank { matchedCustomer?.phone?.trim().orEmpty() }.orEmpty()
  )
  val isLockedTrx = trx != null && (trx.transactionStatus == "Dibatalkan" || trx.transactionStatus == "Selesai" || trx.deleted)
  val hasAnySheetAction = trx != null && (
    (!isLockedTrx && (canEditTrx || (!trx.saleOnly && canExtendTrx) || canCancelTrx)) ||
      canShareWa ||
      (!trx.deleted && canDeleteTrx)
    )

  val activeWaTarget = strukWaPhoneTarget
  if (activeWaTarget != null && trx != null) {
    StrukTransaksiWaScreen(
      trx = trx.copy(customerPhone = activeWaTarget),
      profile = workspace.profile,
      targetPhone = activeWaTarget,
      onError = { msg -> viewModel.emitMessage(msg) },
      onBack = { strukWaPhoneTarget = null }
    )
    return
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(
      title = "Detail Transaksi",
      onBack = onBack,
      actions = {
        if (canViewReminder) {
          ReminderNotificationBell(
            transactions = workspace.transactions,
            profile = workspace.profile,
            onOpenTransactionDetail = { /* Already in detail */ }
          )
        }
        if (hasAnySheetAction) {
          IconButton(onClick = { showActionSheet = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "Opsi Transaksi", tint = TextPrimary)
          }
        }
      }
    )

    if (trx == null) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Transaksi tidak ditemukan", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
      }
      return@Column
    }

    val nowMillis = System.currentTimeMillis()
    val statusLabel = effectiveTransactionDisplayLabel(trx, nowMillis)
    val statusColor = transactionStatusColor(trx, nowMillis)
    val payStatus = effectivePaymentStatus(trx, nowMillis)
    val lateDays = computeLateDays(trx, nowMillis)
    val recordedDenda = computeRecordedLatePenalty(trx)
    val totalDenda = computeTotalLatePenalty(trx, nowMillis)
    val effectiveTotal = effectiveTotalWithPenalty(trx, nowMillis)
    val effectiveRemaining = effectiveRemainingAmount(trx, nowMillis)
    val isCancelled = trx.transactionStatus == "Dibatalkan"
    val isCompleted = trx.transactionStatus == "Selesai"
    val isDeleted = trx.deleted
    val isLocked = isCancelled || isCompleted || isDeleted

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Header Info Card
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(trx.receiptNumber, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              StatusPillBadge(
                text = payStatus,
                color = when (payStatus) {
                  "Lunas" -> BadgeProGreen
                  "Sebagian" -> BadgeWarningAmber
                  else -> DestructiveRed
                }
              )
              StatusPillBadge(text = statusLabel, color = statusColor)
            }
          }
          Text(
            text = "Pelanggan: ${trx.customerName.ifBlank { "Pelanggan Umum" }}",
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
          )
          if (effectivePhone.isNotBlank()) {
            Text("HP: $effectivePhone", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
          }
          if (trx.cashierName.isNotBlank()) {
            Text("Kasir: ${trx.cashierName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
          }
          Text(
            text = "Mulai: ${formatFullDateTime(trx.startMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
          if (!trx.saleOnly) {
            Text(
              text = "Selesai: ${formatFullDateTime(trx.endMillis)} (${trx.durationValue} ${trx.rentUnit})",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary
            )
          }
          if (isDeleted) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = DestructiveRed.copy(alpha = 0.08f),
              border = BorderStroke(1.dp, DestructiveRed.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = DestructiveRed, modifier = Modifier.size(16.dp))
                Text(
                  text = buildString {
                    append("Transaksi ini telah dihapus")
                    if (trx.deletedAtMillis > 0L) {
                      append(" pada ${formatFullDateTime(trx.deletedAtMillis)}")
                    }
                    append(" (Status terakhir: ${trx.transactionStatus}).")
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = TextPrimary
                )
              }
            }
          } else if (isCompleted) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = BadgeProGreen.copy(alpha = 0.08f),
              border = BorderStroke(1.dp, BadgeProGreen.copy(alpha = 0.35f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = BadgeProGreen, modifier = Modifier.size(16.dp))
                Text(
                  text = "Transaksi sudah selesai dan tidak dapat diubah, ditambah, atau dikurangi.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextPrimary
                )
              }
            }
          }
        }
      }

      // Detail Produk Section
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Detail Produk", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        if (!isLocked && (canAddProd || canAddPkg || canEditTrx)) {
          SmallActionButton(
            text = "+ Tambah",
            onClick = { onEditTransaction(trx.id) }
          )
        }
      }

      trx.items.forEachIndexed { idx, item ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          ProductThumbnail(
            imageKey = item.imageKey,
            contentDescription = item.productName,
            modifier = Modifier.size(56.dp)
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(item.productName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            val perQty = if (item.quantity > 0L) (item.lineTotal + item.discountAmount) / item.quantity else item.unitPrice
            val itemIsSale = trx.saleOnly || item.isSale
            val isPackageRate = !itemIsSale && !item.productId.startsWith("pkg_") && item.durationValue > 1L && perQty != item.unitPrice * item.durationValue
            Text(
              text = when {
                itemIsSale -> "${formatRupiah(perQty)} x ${item.quantity} Item (Jual)"
                item.productId.startsWith("pkg_") -> "(${formatRupiah(item.unitPrice)} / ${item.durationValue} ${item.rentUnit}) x ${item.quantity} Paket"
                isPackageRate -> "(Paket ${formatRupiah(perQty)} / ${item.durationValue} ${item.rentUnit}) x ${item.quantity} Item"
                else -> "(${formatRupiah(item.unitPrice)} x ${item.durationValue} ${item.rentUnit}) x ${item.quantity} Item"
              },
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text("Total", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(formatRupiah(item.lineTotal), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            val isPkgItem = item.productId.startsWith("pkg_")
            val canEditThisItem = if (isPkgItem) canEditPkg else canEditProd
            val canDeleteThisItem = if (isPkgItem) canDeletePkg else canDeleteProd
            if (!isLocked && (canEditThisItem || canDeleteThisItem)) {
              Row {
                if (canEditThisItem) {
                  IconButton(onClick = { onEditTransaction(trx.id) }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit item", tint = BadgeProGreen, modifier = Modifier.size(18.dp))
                  }
                }
                if (canDeleteThisItem) {
                  IconButton(
                    onClick = {
                      if (idx in trx.items.indices) {
                        val remainingItems = trx.items.toMutableList().also { it.removeAt(idx) }
                        val newSub = remainingItems.sumOf { it.lineTotal } + trx.extraFees.sumOf { it.amount }
                        val newTotal = (newSub - trx.discountAmount - trx.rewardDiscountAmount).coerceAtLeast(0L)
                        viewModel.updateTransactionFields(
                          trx.id,
                          mapOf(
                            "items" to remainingItems.map { it.toMap() },
                            "subtotal" to newSub,
                            "totalAmount" to newTotal
                          )
                        )
                      }
                    },
                    modifier = Modifier.size(30.dp)
                  ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus item", tint = DestructiveRed, modifier = Modifier.size(18.dp))
                  }
                }
              }
            }
          }
        }
        HorizontalDivider(color = DividerLight)
      }

      // Biaya Tambahan
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Biaya Tambahan", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        if (!isLocked && canAddFee) {
          SmallActionButton(text = "+ Tambah", onClick = { showAddFeeDialog = true })
        }
      }
      trx.extraFees.forEachIndexed { feeIdx, fee ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(fee.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
          Text(formatRupiah(fee.amount), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
          if (!isLocked) {
            if (canEditFee) {
              IconButton(
                onClick = { editingFeeIndex = feeIdx },
                modifier = Modifier.size(30.dp)
              ) {
                Icon(Icons.Default.Edit, contentDescription = "Ubah biaya", tint = BadgeProGreen, modifier = Modifier.size(16.dp))
              }
            }
            if (canDeleteFee) {
              IconButton(
                onClick = {
                  if (feeIdx in trx.extraFees.indices) {
                    val updatedFees = trx.extraFees.toMutableList().also { it.removeAt(feeIdx) }
                    val newSub = trx.items.sumOf { it.lineTotal } + updatedFees.sumOf { it.amount }
                    val newTotal = (newSub - trx.discountAmount - trx.rewardDiscountAmount).coerceAtLeast(0L)
                    viewModel.updateTransactionFields(
                      trx.id,
                      mapOf(
                        "extraFees" to updatedFees.map { it.toMap() },
                        "subtotal" to newSub,
                        "totalAmount" to newTotal
                      ),
                      "Biaya tambahan dihapus"
                    )
                  }
                },
                modifier = Modifier.size(30.dp)
              ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus biaya", tint = DestructiveRed, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }

      // Jaminan Section (Hanya tampilkan jaminan yang dipilih di tambah transaksi, disembunyikan jika penjualan)
      if (!trx.saleOnly) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          RentTapFieldLabel("Jaminan")
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
          ) {
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = trx.collateralName.ifBlank { "KTP" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
              )
            }
          }
        }
      }

      // Ringkasan Pembayaran
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          val baseSubtotal = (trx.subtotal - recordedDenda).coerceAtLeast(0L)
          val baseTotalBeforeDenda = (effectiveTotal - totalDenda).coerceAtLeast(0L)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(formatRupiah(baseSubtotal), style = MaterialTheme.typography.bodyMedium)
          }
          if (trx.discountAmount > 0L) {
            val discountLabel = if (trx.promoCode.isNotBlank()) "Diskon (${trx.promoCode})" else "Diskon"
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(discountLabel, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
              Text("-${formatRupiah(trx.discountAmount)}", style = MaterialTheme.typography.bodyMedium)
            }
          }
          if (trx.rewardDiscountAmount > 0L) {
            val rewardLabel = "Reward ${trx.rewardLabel.ifBlank { "Free Reward" }}"
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(rewardLabel, style = MaterialTheme.typography.bodyMedium, color = BadgeProGreen)
              Text(
                text = "-${formatRupiah(trx.rewardDiscountAmount)}",
                style = MaterialTheme.typography.bodyMedium,
                color = BadgeProGreen,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
          if (totalDenda > 0L) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Total Sewa / Tagihan", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
              Text(formatRupiah(baseTotalBeforeDenda), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              val dendaTitle = if (lateDays > 0L) "Denda Keterlambatan ($lateDays Hari)" else "Denda Keterlambatan"
              Text(dendaTitle, style = MaterialTheme.typography.bodyMedium, color = DestructiveRed, fontWeight = FontWeight.SemiBold)
              Text(formatRupiah(totalDenda), style = MaterialTheme.typography.bodyMedium, color = DestructiveRed, fontWeight = FontWeight.SemiBold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Total Akhir + Denda", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              Text(formatRupiah(effectiveTotal), style = MaterialTheme.typography.titleMedium, color = BurgundyPrimary)
            }
          } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Total Tagihan", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              Text(formatRupiah(trx.totalAmount), style = MaterialTheme.typography.titleMedium, color = BurgundyPrimary)
            }
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Terbayar (${trx.paymentMethod.ifBlank { "-" }})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(formatRupiah(trx.paidAmount), style = MaterialTheme.typography.bodySmall, color = BadgeProGreen)
          }
          if (effectiveRemaining > 0L) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Sisa Tagihan", style = MaterialTheme.typography.titleSmall, color = DestructiveRed, fontWeight = FontWeight.Bold)
              Text(formatRupiah(effectiveRemaining), style = MaterialTheme.typography.titleSmall, color = DestructiveRed, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    // Bottom Quick Bar (Bertahap: Selesaikan Pembayaran -> Jadikan Aktif -> Selesaikan Transaksi)
    val showPayBtn = !isCancelled && !isDeleted && payStatus != "Lunas" && canPayTrx
    val isBookingStatus = trx.transactionStatus == "Booking"
    val showActivateBtn = !isCancelled && !isDeleted && payStatus == "Lunas" && isBookingStatus && (canEditTrx || canCompleteTrx)
    val showCompleteBtn = !isCancelled && !isDeleted && payStatus == "Lunas" && !isBookingStatus && !isCompleted && canCompleteTrx
    if (!isCancelled && !isDeleted && (showPayBtn || showActivateBtn || showCompleteBtn || hasAnySheetAction)) {
      Surface(color = SurfaceWhite, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          if (showPayBtn) {
            RentTapPrimaryButton(
              text = "Selesaikan Pembayaran",
              onClick = { showPaymentDialog = true },
              modifier = Modifier.weight(1f)
            )
          } else if (showActivateBtn) {
            RentTapPrimaryButton(
              text = "Jadikan Aktif",
              onClick = {
                viewModel.updateTransactionFields(
                  trx.id,
                  mapOf("transactionStatus" to "Aktif"),
                  "Transaksi dijadikan Aktif"
                )
              },
              modifier = Modifier.weight(1f)
            )
          } else if (showCompleteBtn) {
            RentTapPrimaryButton(
              text = "Selesaikan Transaksi",
              onClick = {
                val currentPayStatus = effectivePaymentStatus(trx, System.currentTimeMillis())
                if (currentPayStatus != "Lunas") {
                  viewModel.emitMessage("Transaksi belum lunas tidak dapat diselesaikan")
                  return@RentTapPrimaryButton
                }
                viewModel.updateTransactionFields(
                  trx.id,
                  mapOf("transactionStatus" to "Selesai"),
                  "Transaksi ditandai Selesai"
                )
              },
              modifier = Modifier.weight(1f)
            )
          }
          if (hasAnySheetAction) {
            RentTapPrimaryButton(
              text = "Opsi Lain",
              onClick = { showActionSheet = true },
              modifier = Modifier.weight(1f)
            )
          }
        }
      }
    }
  }

  // Action Bottom Sheet
  if (showActionSheet && trx != null) {
    val isCancelledSheet = trx.transactionStatus == "Dibatalkan"
    val isCompletedSheet = trx.transactionStatus == "Selesai"
    val isDeletedSheet = trx.deleted
    val isLockedSheet = isCancelledSheet || isCompletedSheet || isDeletedSheet
    val isBooking = trx.transactionStatus == "Booking"
    ModalBottomSheet(
      onDismissRequest = { showActionSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = SurfaceWhite
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .imePadding()
          .navigationBarsPadding()
          .padding(bottom = 24.dp)
      ) {
        if (!isLockedSheet) {
          if (canEditTrx) {
            SheetActionRow(Icons.Default.Edit, "Ubah Transaksi", TextPrimary) {
              showActionSheet = false
              onEditTransaction(trx.id)
            }
          }
          if (!trx.saleOnly && canExtendTrx) {
            SheetActionRow(Icons.Outlined.EventRepeat, "Perpanjang Sewa", TextPrimary) {
              showActionSheet = false
              showExtendDialog = true
            }
          }
        }
        if (canShareWa) {
          SheetActionRow(Icons.Default.Print, "Cetak Struk (Bluetooth)", BurgundyPrimary) {
            showActionSheet = false
            scope.launch {
              val bytes = EscPosBuilder.buildTransactionReceipt(
                trx = trx.copy(customerPhone = effectivePhone),
                profile = workspace.profile,
                isInvoice = false,
                paperWidth = workspace.profile.printerPaperWidth.ifBlank { "58mm" }
              )
              val res = BluetoothPrinterManager.sendBytes(bytes)
              if (res.isSuccess) {
                viewModel.emitMessage("Struk berhasil dicetak ke printer Bluetooth!")
              } else {
                viewModel.emitMessage(res.exceptionOrNull()?.localizedMessage ?: "Printer belum tersambung. Silakan buka Setting Printer.")
              }
            }
          }
          SheetActionRow(Icons.AutoMirrored.Filled.Send, "Kirim Struk via WA", TextPrimary) {
            showActionSheet = false
            if (effectivePhone.isNotBlank()) {
              strukWaPhoneTarget = effectivePhone
            } else {
              showPhoneInputDialogForAction = false
            }
          }
        }
        if (!isLockedSheet && canCancelTrx) {
          if (isBooking) {
            SheetActionRow(Icons.Default.Close, "Batalkan Booking", DestructiveAmber) {
              showActionSheet = false
              showCancelBookingDialog = true
            }
          } else {
            SheetActionRow(Icons.Default.Close, "Batalkan Transaksi", DestructiveAmber) {
              showActionSheet = false
              showCancelConfirm = true
            }
          }
        }
        if (!isDeletedSheet && canDeleteTrx) {
          SheetActionRow(Icons.Default.DeleteOutline, "Hapus Transaksi", DestructiveRed) {
            showActionSheet = false
            showDeleteConfirm = true
          }
        }
      }
    }
  }

  if (showExtendDialog && trx != null) {
    if (trx.transactionStatus == "Selesai") {
      showExtendDialog = false
    } else {
      var extraDurationText by remember { mutableStateOf("1") }
      val extendNow = System.currentTimeMillis()
      val lateDaysExtend = computeLateDays(trx, extendNow)
      val totalDendaExtend = computeTotalLatePenalty(trx, extendNow)

      AlertDialog(
        onDismissRequest = { showExtendDialog = false },
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
        title = { Text("Perpanjang Sewa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            if (lateDaysExtend > 0L) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = BadgeOverdueOrange.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, BadgeOverdueOrange),
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.Top
                ) {
                  Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = BadgeOverdueOrange,
                    modifier = Modifier.size(20.dp)
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "Peringatan Denda Keterlambatan",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = BadgeOverdueOrange
                    )
                    Text(
                      text = "Transaksi terlambat $lateDaysExtend hari (batas ${formatDateOnly(trx.endMillis)}). Denda keterlambatan saat ini sebesar ${formatRupiah(totalDendaExtend)} tetap ditagihkan sebelum perpanjangan dijalankan.",
                      style = MaterialTheme.typography.bodySmall,
                      color = TextPrimary
                    )
                  }
                }
              }
            }
            Text("Tambah durasi (${trx.rentUnit}):", style = MaterialTheme.typography.bodyMedium)
            RentTapTextField(
              value = extraDurationText,
              onValueChange = { s -> extraDurationText = s.filter { it.isDigit() } },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
          }
        },
        confirmButton = {
          TextButton(onClick = {
            val extra = (extraDurationText.toLongOrNull() ?: 1L).coerceAtLeast(1L)
            val newDuration = trx.durationValue + extra
            val newEnd = computeEndMillis(trx.startMillis, newDuration, trx.rentUnit)
            val updatedItems = trx.items.map { item ->
              if (item.productId.startsWith("pkg_")) {
                val pkg = workspace.packages.find { "pkg_${it.id}" == item.productId }
                val baseDur = (pkg?.duration ?: item.durationValue).coerceAtLeast(1L)
                val newLine = ((item.unitPrice.toDouble() / baseDur) * newDuration).toLong() * item.quantity
                item.copy(durationValue = newDuration, lineTotal = newLine)
              } else {
                val newLine = item.unitPrice * newDuration * item.quantity
                item.copy(durationValue = newDuration, lineTotal = newLine)
              }
            }
            val newSub = updatedItems.sumOf { it.lineTotal } + trx.extraFees.sumOf { it.amount }
            val newTotal = (newSub - trx.discountAmount - trx.rewardDiscountAmount).coerceAtLeast(0L)
            val updatedPayStatus = when {
              newTotal <= trx.paidAmount -> "Lunas"
              trx.paidAmount > 0L -> "Sebagian"
              else -> "Terhutang"
            }
            viewModel.updateTransactionFields(
              trx.id,
              mapOf(
                "durationValue" to newDuration,
                "endMillis" to newEnd,
                "items" to updatedItems.map { it.toMap() },
                "subtotal" to newSub,
                "totalAmount" to newTotal,
                "paymentStatus" to updatedPayStatus
              ),
              "Durasi sewa diperpanjang menjadi $newDuration ${trx.rentUnit}"
            )
            showExtendDialog = false
          }) { Text("Konfirmasi Perpanjang", color = BurgundyPrimary, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
          TextButton(onClick = { showExtendDialog = false }) { Text("Batal", color = TextSecondary) }
        }
      )
    }
  }

  if ((showAddFeeDialog || editingFeeIndex != null) && trx != null) {
    if (trx.transactionStatus == "Selesai") {
      showAddFeeDialog = false
      editingFeeIndex = null
    } else {
      val feeIdx = editingFeeIndex
      val existingFee = feeIdx?.let { trx.extraFees.getOrNull(it) }
      var feeName by remember(existingFee) { mutableStateOf(existingFee?.name ?: "") }
      var feeAmount by remember(existingFee) { mutableStateOf(existingFee?.amount?.toString() ?: "") }
      AlertDialog(
        onDismissRequest = {
          showAddFeeDialog = false
          editingFeeIndex = null
        },
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
        title = {
          Text(
            text = if (existingFee == null) "Tambah Biaya Tambahan" else "Ubah Biaya Tambahan",
            style = MaterialTheme.typography.titleMedium
          )
        },
        text = {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            RentTapTextField(value = feeName, onValueChange = { feeName = it }, placeholder = "Nama biaya")
            RentTapTextField(
              value = feeAmount,
              onValueChange = { s -> feeAmount = s.filter { it.isDigit() } },
              placeholder = "Nominal (Rp)",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
          }
        },
        confirmButton = {
          TextButton(onClick = {
            val amt = feeAmount.toLongOrNull() ?: 0L
            if (feeName.isNotBlank() && amt > 0L) {
              if ((trx.saleOnly || trx.items.all { it.isSale }) && trx.transactionStatus == "Booking" && feeName.contains("denda", ignoreCase = true)) {
                viewModel.emitMessage("Untuk penjualan dengan status booking tidak ada denda")
                return@TextButton
              }
              val newFees = if (feeIdx != null && existingFee != null) {
                trx.extraFees.mapIndexed { i, f -> if (i == feeIdx) ExtraFee(feeName.trim(), amt) else f }
              } else {
                trx.extraFees + ExtraFee(feeName.trim(), amt)
              }
              val newSub = trx.items.sumOf { it.lineTotal } + newFees.sumOf { it.amount }
              val newTotal = (newSub - trx.discountAmount - trx.rewardDiscountAmount).coerceAtLeast(0L)

              val updates = mutableMapOf<String, Any>(
                "extraFees" to newFees.map { it.toMap() },
                "subtotal" to newSub,
                "totalAmount" to newTotal
              )
              if (newTotal > trx.paidAmount && trx.paymentStatus == "Lunas") {
                updates["paymentStatus"] = if (trx.paidAmount > 0L) "Sebagian" else "Terhutang"
              }

              viewModel.updateTransactionFields(
                trx.id,
                updates,
                if (existingFee == null) "Biaya tambahan ditambahkan" else "Biaya tambahan diperbarui"
              )
              showAddFeeDialog = false
              editingFeeIndex = null
            }
          }) { Text("Simpan", color = BurgundyPrimary) }
        },
        dismissButton = {
          TextButton(onClick = {
            showAddFeeDialog = false
            editingFeeIndex = null
          }) { Text("Batal", color = TextSecondary) }
        }
      )
    }
  }

  if (showCancelBookingDialog && trx != null) {
    AlertDialog(
      onDismissRequest = { showCancelBookingDialog = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Batalkan Booking?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
      text = {
        Text("Apakah Anda yakin ingin membatalkan booking nomor ${trx.receiptNumber}?\n\nStok produk yang telah dibooking akan otomatis dikembalikan ke stok tersedia.")
      },
      confirmButton = {
        TextButton(onClick = {
          viewModel.updateTransactionFields(
            trx.id,
            mapOf("transactionStatus" to "Dibatalkan"),
            "Booking dibatalkan dan stok produk telah dikembalikan"
          )
          showCancelBookingDialog = false
        }) {
          Text("Batalkan Booking", color = DestructiveAmber, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showCancelBookingDialog = false }) {
          Text("Kembali", color = TextSecondary)
        }
      }
    )
  }

  if (showCancelConfirm && trx != null) {
    AlertDialog(
      onDismissRequest = { showCancelConfirm = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Batalkan Transaksi?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
      text = { Text("Transaksi yang dibatalkan tidak dapat diubah kembali dan stok produk akan dikembalikan.") },
      confirmButton = {
        TextButton(onClick = {
          viewModel.updateTransactionFields(trx.id, mapOf("transactionStatus" to "Dibatalkan"), "Transaksi dibatalkan dan stok dikembalikan")
          showCancelConfirm = false
        }) { Text("Batalkan", color = DestructiveAmber, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { showCancelConfirm = false }) { Text("Kembali", color = TextSecondary) }
      }
    )
  }

  if (showPaymentDialog && trx != null) {
    val payNow = System.currentTimeMillis()
    val lateDaysPay = computeLateDays(trx, payNow)
    val pendingDendaPay = computePendingAutoLatePenalty(trx, payNow)
    val totalDendaPay = computeTotalLatePenalty(trx, payNow)
    val effectiveTotalPay = effectiveTotalWithPenalty(trx, payNow)
    val remaining = effectiveRemainingAmount(trx, payNow)
    var payAmountText by remember(trx, remaining) {
      mutableStateOf(if (remaining > 0L) remaining.toString() else effectiveTotalPay.toString())
    }
    val activePaymentMethods = remember(workspace.profile.activePaymentMethods, workspace.profile.walletAccounts) {
      val configured = workspace.profile.activePaymentMethods.ifEmpty { listOf("Tunai", "QRIS", "Transfer") }.toMutableList()
      if ((workspace.profile.walletAccounts.isNotEmpty() || "Wallet" in workspace.profile.activePaymentMethods || "E-Wallet" in workspace.profile.activePaymentMethods) &&
          !configured.contains("Wallet") && !configured.contains("E-Wallet")) {
        configured.add("Wallet")
      }
      configured.toList()
    }
    var selectedMethod by remember(trx, activePaymentMethods) {
      mutableStateOf(
        if (trx.paymentMethod.isNotBlank() && trx.paymentMethod in activePaymentMethods) {
          trx.paymentMethod
        } else {
          activePaymentMethods.firstOrNull() ?: "Tunai"
        }
      )
    }

    AlertDialog(
      onDismissRequest = { showPaymentDialog = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = if (trx.transactionStatus == "Booking") "Info Pelunasan Booking" else "Info Pelunasan Pembayaran",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
          Text(
            text = "${trx.receiptNumber} • ${trx.customerName.ifBlank { "Pelanggan Umum" }}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }
      },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFFF9FAFB),
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              if (totalDendaPay > 0L) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text("Total Sewa / Tagihan", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                  Text(
                    formatRupiah((effectiveTotalPay - totalDendaPay).coerceAtLeast(0L)),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  val dendaLbl = if (lateDaysPay > 0L) "Denda Keterlambatan ($lateDaysPay Hari)" else "Denda Keterlambatan"
                  Text(dendaLbl, style = MaterialTheme.typography.bodySmall, color = DestructiveRed, fontWeight = FontWeight.SemiBold)
                  Text(formatRupiah(totalDendaPay), style = MaterialTheme.typography.bodySmall, color = DestructiveRed, fontWeight = FontWeight.SemiBold)
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text("Total Akhir + Denda", style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                  Text(formatRupiah(effectiveTotalPay), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
              } else {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text("Total Tagihan", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                  Text(formatRupiah(trx.totalAmount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text("Sudah Dibayar", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(formatRupiah(trx.paidAmount), style = MaterialTheme.typography.bodySmall, color = BadgeProGreen)
              }
              HorizontalDivider(color = DividerLight)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("Jumlah Harus Dibayar", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(
                  text = formatRupiah(remaining),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = BurgundyPrimary
                )
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Metode Pembayaran", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = TextPrimary)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              activePaymentMethods.forEach { method ->
                val isSelected = selectedMethod == method
                Surface(
                  onClick = { selectedMethod = method },
                  shape = RoundedCornerShape(8.dp),
                  color = if (isSelected) BurgundyPrimary else SurfaceWhite,
                  border = BorderStroke(1.dp, if (isSelected) BurgundyPrimary else CardBorderLight)
                ) {
                  Text(
                    text = method,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) Color.White else TextPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                  )
                }
              }
            }
          }

          if (selectedMethod.equals("Transfer", ignoreCase = true) || selectedMethod.equals("Transfer Bank", ignoreCase = true)) {
            val banks = workspace.profile.bankAccounts
            if (banks.isNotEmpty()) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = BurgundyPrimary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, BurgundyPrimary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text("Rekening Tujuan:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = BurgundyPrimary)
                  banks.forEach { b ->
                    Text("${b.bankName}: ${b.accountNumber} a/n ${b.accountHolder}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                  }
                }
              }
            }
          } else if (selectedMethod.equals("QRIS", ignoreCase = true) && workspace.profile.qrisName.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = BurgundyPrimary.copy(alpha = 0.08f),
              border = BorderStroke(1.dp, BurgundyPrimary.copy(alpha = 0.3f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("QRIS Usaha:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = BurgundyPrimary)
                Text(workspace.profile.qrisName, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
              }
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Nominal Pembayaran (Rp)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = TextPrimary)
            RentTapTextField(
              value = payAmountText,
              onValueChange = { s ->
                val digits = s.filter { it.isDigit() }
                payAmountText = if (digits.length > 1) digits.trimStart('0') else digits
              },
              placeholder = "0",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            val enteredAmt = payAmountText.toLongOrNull() ?: remaining
            if (enteredAmt <= 0L) {
              viewModel.emitMessage("Nominal pembayaran harus lebih dari 0")
              return@TextButton
            }
            val newPaid = trx.paidAmount + enteredAmt
            val isNowLunas = newPaid >= effectiveTotalPay
            val newStatus = if (isNowLunas) "Lunas" else "Sebagian"
            val finalPaid = if (isNowLunas) effectiveTotalPay else newPaid

            val updates = mutableMapOf<String, Any>(
              "paidAmount" to finalPaid,
              "paymentStatus" to newStatus,
              "paymentMethod" to selectedMethod
            )
            if (pendingDendaPay > 0L) {
              val updatedFees = trx.extraFees + ExtraFee(
                name = if (lateDaysPay > 0L) "Denda Keterlambatan ($lateDaysPay Hari)" else "Denda Keterlambatan",
                amount = pendingDendaPay
              )
              updates["extraFees"] = updatedFees.map { it.toMap() }
              updates["subtotal"] = trx.subtotal + pendingDendaPay
              updates["totalAmount"] = effectiveTotalPay
            }
            viewModel.updateTransactionFields(
              trx.id,
              updates,
              if (isNowLunas) {
                if (trx.transactionStatus == "Booking") {
                  "Pembayaran selesai! Transaksi Lunas (status masih Booking)"
                } else {
                  "Pembayaran selesai! Transaksi Lunas"
                }
              } else {
                "Pembayaran sebesar ${formatRupiah(enteredAmt)} berhasil dicatat"
              }
            )
            if (isNowLunas && BluetoothPrinterManager.isConnected()) {
              scope.launch {
                try {
                  val paperW = workspace.profile.printerPaperWidth.ifBlank { "58mm" }
                  val updatedTrx = trx.copy(
                    paidAmount = finalPaid,
                    paymentStatus = "Lunas",
                    paymentMethod = selectedMethod,
                    totalAmount = effectiveTotalPay
                  )
                  val bytes = EscPosBuilder.buildTransactionReceipt(
                    updatedTrx,
                    workspace.profile,
                    isInvoice = false,
                    paperWidth = paperW
                  )
                  // Print Copy 1 (Pelanggan)
                  BluetoothPrinterManager.sendBytes(bytes)
                  kotlinx.coroutines.delay(1000L)
                  // Print Copy 2 (Toko / Kasir)
                  BluetoothPrinterManager.sendBytes(bytes)
                  viewModel.emitMessage("Transaksi lunas: Struk otomatis dicetak 2x ke printer Bluetooth.")
                } catch (_: Exception) {}
              }
            }
            showPaymentDialog = false
          }
        ) {
          Text("Selesaikan Pembayaran", color = BurgundyPrimary, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showPaymentDialog = false }) {
          Text("Batal", color = TextSecondary)
        }
      }
    )
  }

  if (showDeleteConfirm && trx != null) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Hapus Transaksi?") },
      text = { Text("Data transaksi ini akan dihapus secara permanen.") },
      confirmButton = {
        TextButton(onClick = {
          showDeleteConfirm = false
          viewModel.deleteTransaction(trx.id) { onBack() }
        }) { Text("Hapus", color = DestructiveRed) }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal", color = TextSecondary) }
      }
    )
  }

  visualPreviewIsInvoice?.let { isInvoice ->
    if (trx != null) {
      VisualReceiptInvoiceDialog(
        trx = trx,
        profile = workspace.profile,
        isInvoice = isInvoice,
        onDismiss = { visualPreviewIsInvoice = null }
      )
    }
  }

  showPhoneInputDialogForAction?.let { isInvoice ->
    if (trx != null) {
      var inputPhone by remember { mutableStateOf("") }
      AlertDialog(
        onDismissRequest = { showPhoneInputDialogForAction = null },
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
        title = {
          Text(
            text = "Kirim Struk via WA",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
        },
        text = {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = "Nomor WhatsApp ${trx.customerName.ifBlank { "Pelanggan" }} belum tersimpan. Masukkan nomor WhatsApp tujuan:",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary
            )
            RentTapTextField(
              value = inputPhone,
              onValueChange = { s -> inputPhone = s.filter { it.isDigit() || it == '+' } },
              placeholder = "Cth: 081234567890",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
          }
        },
        confirmButton = {
          TextButton(
            onClick = {
              val normalizedPhone = normalizePhoneTo62(inputPhone)
              if (normalizedPhone.isNotBlank()) {
                viewModel.updateTransactionFields(
                  trx.id,
                  mapOf("customerPhone" to normalizedPhone),
                  "Nomor WhatsApp pelanggan disimpan"
                )
                if (matchedCustomer != null && matchedCustomer.phone.isBlank()) {
                  viewModel.saveCustomer(matchedCustomer.copy(phone = normalizedPhone))
                }
                strukWaPhoneTarget = normalizedPhone
                showPhoneInputDialogForAction = null
              } else {
                viewModel.emitMessage("Nomor WhatsApp wajib diisi")
              }
            }
          ) {
            Text("Kirim WA", color = BurgundyPrimary, fontWeight = FontWeight.Bold)
          }
        },
        dismissButton = {
          TextButton(onClick = { showPhoneInputDialogForAction = null }) {
            Text("Batal", color = TextSecondary)
          }
        }
      )
    }
  }
}

@Composable
private fun StrukTransaksiWaScreen(
  trx: RentalTransaction,
  profile: BusinessProfile,
  targetPhone: String,
  onError: (String) -> Unit,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val context = LocalContext.current
  var receiptBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var receiptUri by remember { mutableStateOf<Uri?>(null) }
  var isGenerating by remember { mutableStateOf(true) }
  var hasAutoLaunched by remember(trx.id, targetPhone) { mutableStateOf(false) }

  LaunchedEffect(trx.id, targetPhone, profile) {
    isGenerating = true
    try {
      val generated = withContext(Dispatchers.IO) {
        ReceiptImageGenerator.generateReceiptBitmapAndUri(context, trx, profile)
      }
      receiptBitmap = generated.bitmap
      receiptUri = generated.uri
      isGenerating = false
      if (!hasAutoLaunched) {
        hasAutoLaunched = true
        sendReceiptImageViaWhatsAppOrShare(context, targetPhone, generated.uri)
      }
    } catch (e: Exception) {
      isGenerating = false
      onError("Gagal membuat gambar struk: ${e.localizedMessage ?: "Terjadi kesalahan"}")
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.White)
  ) {
    RentTapTopBar(title = "Struk Transaksi", onBack = onBack)

    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
      contentAlignment = Alignment.TopCenter
    ) {
      val bmp = receiptBitmap
      if (isGenerating && bmp == null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp),
          contentAlignment = Alignment.Center
        ) {
          CircularProgressIndicator(color = BurgundyPrimary)
        }
      } else if (bmp != null) {
        val maxPreviewWidth = if (profile.printerPaperWidth.trim().startsWith("80")) 420.dp else 340.dp
        Image(
          bitmap = bmp.asImageBitmap(),
          contentDescription = "Preview Struk Transaksi",
          contentScale = ContentScale.FillWidth,
          modifier = Modifier
            .widthIn(max = maxPreviewWidth)
            .fillMaxWidth()
        )
      }
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(Color.White)
        .navigationBarsPadding()
        .padding(horizontal = 36.dp, vertical = 16.dp),
      contentAlignment = Alignment.Center
    ) {
      val waGreen = Color(0xFF4CAF50)
      OutlinedButton(
        onClick = {
          val uri = receiptUri
          if (uri != null) {
            sendReceiptImageViaWhatsAppOrShare(context, targetPhone, uri)
          }
        },
        enabled = receiptUri != null && !isGenerating,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, waGreen),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
      ) {
        Icon(
          imageVector = Icons.Outlined.Chat,
          contentDescription = null,
          tint = waGreen,
          modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "Kirim WhatsApp",
          color = waGreen,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Medium
        )
      }
    }
  }
}

@Composable
private fun SmallActionButton(text: String, onClick: () -> Unit) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(6.dp),
    color = BurgundyPrimary
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color = Color.White,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
    )
  }
}

@Composable
private fun SheetActionRow(
  icon: ImageVector,
  label: String,
  tint: Color,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 20.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    Spacer(Modifier.width(16.dp))
    Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
  }
}
