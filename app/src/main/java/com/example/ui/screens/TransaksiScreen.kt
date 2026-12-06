package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.RentalTransaction
import com.example.data.model.effectivePaymentStatus
import com.example.data.model.effectiveTotalWithPenalty
import com.example.data.model.hasPermission
import com.example.ui.components.ReminderNotificationBell
import com.example.ui.components.RentTapEmptyState
import com.example.ui.components.RentTapPrimaryButton
import com.example.ui.components.RentTapTextField
import com.example.ui.components.RentTapTopBar
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.effectiveTransactionDisplayLabel
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatShortDateTime
import com.example.ui.components.transactionStatusColor
import com.example.ui.state.RentTapWorkspaceState
import com.example.ui.theme.BadgeProGreen
import com.example.ui.theme.BadgeWarningAmber
import com.example.ui.theme.BurgundyLight
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DestructiveRed
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TransaksiScreen(
  workspace: RentTapWorkspaceState,
  onOpenDetail: (String) -> Unit,
  onAddTransaction: () -> Unit = {}
) {
  val operator = workspace.activeOperator
  val canViewTrx = operator.hasPermission("trx_view")
  val canAddTrx = operator.hasPermission("trx_add")
  val canViewReminder = operator.hasPermission("reminder_view")
  var searchQuery by remember { mutableStateOf("") }
  var searchMode by remember { mutableStateOf("Semua") }
  var showSearchModeMenu by remember { mutableStateOf(false) }
  var sortMode by remember { mutableStateOf("Terbaru") }
  var showSortMenu by remember { mutableStateOf(false) }
  var selectedPaymentFilter by remember { mutableStateOf("Semua") }
  var selectedTab by remember { mutableStateOf("Semua") }
  val nowMillis = System.currentTimeMillis()

  val tabs = listOf("Semua", "Booking", "Aktif", "Hampir Selesai", "Terlambat", "Selesai", "Dibatalkan")
  val paymentFilters = listOf("Semua", "Terhutang", "Sebagian", "Lunas")
  val searchModes = listOf("Semua", "Pelanggan", "No. Struk", "Produk")
  val sortModes = listOf("Terbaru", "Terlama", "Total Tertinggi", "Total Terendah")

  val filtered = remember(
    workspace.transactions,
    searchQuery,
    searchMode,
    sortMode,
    selectedPaymentFilter,
    selectedTab,
    nowMillis
  ) {
    val base = workspace.transactions.filter { trx ->
      val displayStatus = effectiveTransactionDisplayLabel(trx, nowMillis)
      val matchesTab = when (selectedTab) {
        "Semua" -> true
        "Aktif" -> trx.transactionStatus == "Aktif"
        else -> displayStatus == selectedTab || trx.transactionStatus == selectedTab
      }
      val matchesPay = selectedPaymentFilter == "Semua" || effectivePaymentStatus(trx, nowMillis) == selectedPaymentFilter
      val matchesSearch = searchQuery.isBlank() || when (searchMode) {
        "Pelanggan" -> trx.customerName.contains(searchQuery, ignoreCase = true)
        "No. Struk" -> trx.receiptNumber.contains(searchQuery, ignoreCase = true)
        "Produk" -> trx.items.any { it.productName.contains(searchQuery, ignoreCase = true) }
        else -> trx.customerName.contains(searchQuery, ignoreCase = true) ||
          trx.receiptNumber.contains(searchQuery, ignoreCase = true) ||
          trx.items.any { it.productName.contains(searchQuery, ignoreCase = true) }
      }
      matchesTab && matchesPay && matchesSearch
    }
    when (sortMode) {
      "Terlama" -> base.sortedBy { it.startMillis }
      "Total Tertinggi" -> base.sortedByDescending { effectiveTotalWithPenalty(it, nowMillis) }
      "Total Terendah" -> base.sortedBy { effectiveTotalWithPenalty(it, nowMillis) }
      else -> base.sortedByDescending { it.startMillis }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(
      title = "Transaksi",
      actions = {
        if (canViewReminder) {
          ReminderNotificationBell(
            transactions = workspace.transactions,
            profile = workspace.profile,
            onOpenTransactionDetail = onOpenDetail
          )
        }
      }
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        RentTapTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = when (searchMode) {
            "Pelanggan" -> "Cari nama pelanggan"
            "No. Struk" -> "Cari nomor struk"
            "Produk" -> "Cari nama produk"
            else -> "Cari pelanggan, struk, produk"
          },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
          modifier = Modifier.weight(1f)
        )

        Box {
          Surface(
            onClick = { showSearchModeMenu = true },
            shape = RoundedCornerShape(8.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier.height(50.dp)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Text(searchMode, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
              Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Mode cari", tint = TextSecondary, modifier = Modifier.size(18.dp))
            }
          }
          DropdownMenu(
            expanded = showSearchModeMenu,
            onDismissRequest = { showSearchModeMenu = false },
            containerColor = SurfaceWhite
          ) {
            searchModes.forEach { mode ->
              DropdownMenuItem(
                text = { Text(mode) },
                onClick = {
                  searchMode = mode
                  showSearchModeMenu = false
                }
              )
            }
          }
        }

        Box {
          Surface(
            onClick = { showSortMenu = true },
            shape = RoundedCornerShape(8.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier.size(50.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Urutkan transaksi", tint = TextPrimary)
            }
          }
          DropdownMenu(
            expanded = showSortMenu,
            onDismissRequest = { showSortMenu = false },
            containerColor = SurfaceWhite
          ) {
            sortModes.forEach { mode ->
              DropdownMenuItem(
                text = { Text(mode) },
                onClick = {
                  sortMode = mode
                  showSortMenu = false
                }
              )
            }
          }
        }
      }

      // Status Transaksi Tabs
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        tabs.forEach { tab ->
          val selected = selectedTab == tab
          Surface(
            onClick = { selectedTab = tab },
            shape = RoundedCornerShape(8.dp),
            color = if (selected) BurgundyPrimary else SurfaceWhite,
            border = BorderStroke(1.dp, if (selected) BurgundyPrimary else CardBorderLight),
            modifier = Modifier.height(36.dp)
          ) {
            Text(
              text = tab,
              style = MaterialTheme.typography.labelMedium,
              color = if (selected) Color.White else TextPrimary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
          }
        }
      }

      // Payment Status filter row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        paymentFilters.forEach { pay ->
          val selected = selectedPaymentFilter == pay
          Surface(
            onClick = { selectedPaymentFilter = pay },
            shape = RoundedCornerShape(8.dp),
            color = if (selected) BurgundyLight else SurfaceWhite,
            border = BorderStroke(1.dp, if (selected) BurgundyPrimary else CardBorderLight),
            modifier = Modifier.height(34.dp)
          ) {
            Text(
              text = pay,
              style = MaterialTheme.typography.labelSmall,
              color = if (selected) BurgundyPrimary else TextPrimary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
          }
        }
      }
    }

    if (!canViewTrx) {
      RentTapEmptyState(
        icon = Icons.AutoMirrored.Filled.FormatListBulleted,
        message = "Anda tidak memiliki izin melihat daftar transaksi"
      )
    } else if (filtered.isEmpty()) {
      RentTapEmptyState(
        icon = Icons.AutoMirrored.Filled.FormatListBulleted,
        message = "Transaksi Kosong"
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        itemsIndexed(filtered, key = { idx, trx -> "${trx.id}_$idx" }) { _, trx ->
          TransactionListCard(trx = trx, nowMillis = nowMillis, onClick = { onOpenDetail(trx.id) })
        }
      }
    }
  }
}

@Composable
fun TransactionListCard(
  trx: RentalTransaction,
  nowMillis: Long,
  onClick: () -> Unit
) {
  val statusLabel = effectiveTransactionDisplayLabel(trx, nowMillis)
  val statusColor = transactionStatusColor(trx, nowMillis)
  val payStatus = effectivePaymentStatus(trx, nowMillis)
  val displayTotal = effectiveTotalWithPenalty(trx, nowMillis)
  val payColor = when (payStatus) {
    "Lunas" -> BadgeProGreen
    "Sebagian" -> BadgeWarningAmber
    else -> DestructiveRed
  }

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = SurfaceWhite,
    border = BorderStroke(1.dp, CardBorderLight),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = trx.customerName.ifBlank { "Pelanggan Umum" },
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
          )
          Text(
            text = trx.receiptNumber,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          StatusPillBadge(text = payStatus, color = payColor)
          StatusPillBadge(text = statusLabel, color = statusColor)
        }
      }

      if (trx.items.isNotEmpty()) {
        Text(
          text = trx.items.joinToString(", ") { item ->
            val tag = if (!trx.saleOnly && item.isSale) " Jual" else ""
            "${item.productName} (${item.quantity}x$tag)"
          },
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 2
        )
      }

      Spacer(Modifier.height(2.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (trx.saleOnly) {
            "Penjualan • ${formatShortDateTime(trx.startMillis)}"
          } else {
            "${formatShortDateTime(trx.startMillis)} - ${formatShortDateTime(trx.endMillis)}"
          },
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )
        Text(
          text = formatRupiah(displayTotal),
          style = MaterialTheme.typography.titleMedium,
          color = BurgundyPrimary
        )
      }
    }
  }
}
