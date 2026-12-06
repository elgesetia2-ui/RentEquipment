package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.hasPermission
import com.example.data.model.isSamePhone
import com.example.data.model.normalizePhoneTo62
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.ReminderNotificationBell
import com.example.ui.components.RentTapDatePickerDialog
import com.example.ui.components.RentTapDropdownSelector
import com.example.ui.components.RentTapEmptyState
import com.example.ui.components.RentTapFieldLabel
import com.example.ui.components.RentTapOutlinedButton
import com.example.ui.components.RentTapPrimaryButton
import com.example.ui.components.RentTapTopBar
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatDateOnly
import com.example.ui.components.formatFullDateTime
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatShortDateTime
import com.example.ui.components.sharePlainText
import com.example.ui.components.wibCalendar
import com.example.ui.state.RentTapViewModel
import com.example.ui.state.RentTapWorkspaceState
import com.example.ui.theme.BadgeProGreen
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DestructiveRed
import com.example.ui.theme.DividerLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Calendar
import java.util.concurrent.TimeUnit

private enum class ReportCategory(val title: String, val permissionKey: String) {
  TRANSAKSI("Laporan Transaksi", "rep_trx"),
  PEMBAYARAN("Laporan Pembayaran Transaksi", "rep_payment"),
  METODE_PEMBAYARAN("Laporan Metode Pembayaran", "rep_method"),
  PEMBATALAN("Laporan Pembatalan Transaksi", "rep_cancel"),
  DIHAPUS("Laporan Yang Dihapus", "rep_deleted"),
  PENYEWAAN_PAKET("Laporan Penyewaan Paket Produk", "rep_pkg_rent"),
  PENYEWAAN_PRODUK("Laporan Penyewaan Produk", "rep_prod_rent"),
  PENJUALAN_PRODUK("Laporan Penjualan Produk", "rep_prod_sale"),
  TERLAMBAT("Laporan Pengembalian Terlambat", "rep_late"),
  PELANGGAN("Laporan Pelanggan", "rep_cust"),
  PROMO("Laporan Promo", "rep_promo"),
  BUKU_KAS("Laporan Buku Kas", "rep_cashbook"),
  PEMASUKAN("Laporan Pemasukan", "rep_income"),
  PENGELUARAN("Laporan Pengeluaran", "rep_expense"),
  LABA_RUGI("Laporan Laba Rugi", "rep_pnl")
}

@Composable
fun LaporanScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onOpenTransactionDetail: (String) -> Unit
) {
  var activeReport by remember { mutableStateOf<ReportCategory?>(null) }
  val operator = workspace.activeOperator
  val allowedReports = remember(operator) {
    ReportCategory.entries.filter { operator.hasPermission(it.permissionKey) }
  }

  if (activeReport == null) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(SurfaceWhite)
    ) {
      RentTapTopBar(
        title = "Laporan",
        actions = {
          if (operator.hasPermission("reminder_view")) {
            ReminderNotificationBell(
              transactions = workspace.transactions,
              profile = workspace.profile,
              onOpenTransactionDetail = onOpenTransactionDetail
            )
          }
        }
      )
      if (allowedReports.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          RentTapEmptyState(
            icon = Icons.Outlined.Assessment,
            message = "Anda tidak memiliki izin mengakses laporan"
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 20.dp)
        ) {
          items(allowedReports, key = { it.name }) { category ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { activeReport = category }
                .testTag("report_item_${category.name}")
                .padding(horizontal = 16.dp, vertical = 16.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Outlined.Assessment,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(24.dp)
              )
              Spacer(Modifier.width(14.dp))
              Text(
                text = category.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.weight(1f)
              )
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(22.dp)
              )
            }
            HorizontalDivider(color = DividerLight)
          }
        }
      }
    }
    return
  }

  val selectedCategory = activeReport ?: return
  BackHandler { activeReport = null }

  ReportDetailScreen(
    category = selectedCategory,
    workspace = workspace,
    viewModel = viewModel,
    onBack = { activeReport = null },
    onOpenTransactionDetail = onOpenTransactionDetail
  )
}

@Composable
private fun ReportDetailScreen(
  category: ReportCategory,
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit,
  onOpenTransactionDetail: (String) -> Unit
) {
  val context = LocalContext.current
  var selectedTab by remember(category) { mutableIntStateOf(0) }
  var chartMode by remember { mutableStateOf("Harian") }
  val cal = remember { wibCalendar() }
  val initialStart = remember {
    (cal.clone() as Calendar).apply {
      set(Calendar.DAY_OF_MONTH, 1)
      set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }
  val initialEnd = remember {
    (cal.clone() as Calendar).apply {
      set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59)
      set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
    }.timeInMillis
  }

  var startMillis by remember { mutableLongStateOf(initialStart) }
  var endMillis by remember { mutableLongStateOf(initialEnd) }
  var paymentFilter by remember { mutableStateOf("Semua Status") }
  var showPaymentMenu by remember { mutableStateOf(false) }
  var includeItemsOnExport by remember { mutableStateOf(false) }
  var pickingStart by remember { mutableStateOf<Boolean?>(null) }
  var searchNonce by remember { mutableIntStateOf(0) }

  val nowMillis = System.currentTimeMillis()
  val trxInRange = remember(workspace.transactions, startMillis, endMillis, paymentFilter, searchNonce) {
    workspace.transactions.filter { trx ->
      trx.startMillis in startMillis..endMillis &&
        (paymentFilter == "Semua Status" || com.example.data.model.effectivePaymentStatus(trx, nowMillis) == paymentFilter)
    }
  }
  val validTrx = remember(trxInRange) { trxInRange.filter { it.transactionStatus != "Dibatalkan" } }
  val deletedInRange = remember(workspace.deletedTransactions, startMillis, endMillis, searchNonce) {
    workspace.deletedTransactions.filter { trx ->
      val refTime = if (trx.deletedAtMillis > 0L) trx.deletedAtMillis else trx.startMillis
      refTime in startMillis..endMillis
    }
  }
  val cashEntriesInRange = remember(workspace.cashEntries, startMillis, endMillis, searchNonce) {
    workspace.cashEntries.filter { it.occurredAtMillis in startMillis..endMillis }
  }

  val chartPoints = remember(workspace.transactions, chartMode) {
    if (chartMode == "Harian") viewModel.buildDailyChartPoints(workspace.transactions)
    else viewModel.buildMonthlyChartPoints(workspace.transactions)
  }

  val totalTransactionIncome = validTrx.sumOf { it.paidAmount }
  val totalCashIncome = cashEntriesInRange.filter { it.entryType == "Pemasukan" }.sumOf { it.amount }
  val totalIncome = totalTransactionIncome + totalCashIncome
  val totalExpense = cashEntriesInRange.filter { it.entryType == "Pengeluaran" }.sumOf { it.amount }
  val netProfit = totalIncome - totalExpense

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(
      title = category.title,
      onBack = onBack,
      actions = {
        if (workspace.activeOperator.hasPermission("reminder_view")) {
          ReminderNotificationBell(
            transactions = workspace.transactions,
            profile = workspace.profile,
            onOpenTransactionDetail = onOpenTransactionDetail
          )
        }
      }
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // KPI Summary tailored to the selected report
      item {
        when (category) {
          ReportCategory.LABA_RUGI -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReportKpiCard("Laba Bersih", formatRupiah(netProfit), highlighted = true, modifier = Modifier.weight(1f))
                ReportKpiCard("Transaksi Valid", validTrx.size.toString(), valueColor = TextPrimary, modifier = Modifier.weight(1f))
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReportKpiCard("Total Pemasukan", formatRupiah(totalIncome), valueColor = BadgeProGreen, modifier = Modifier.weight(1f))
                ReportKpiCard("Total Pengeluaran", formatRupiah(totalExpense), valueColor = DestructiveRed, modifier = Modifier.weight(1f))
              }
            }
          }
          ReportCategory.PEMASUKAN -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              ReportKpiCard("Total Pemasukan", formatRupiah(totalIncome), highlighted = true, modifier = Modifier.weight(1f))
              ReportKpiCard("Dari Kas Manual", formatRupiah(totalCashIncome), valueColor = BadgeProGreen, modifier = Modifier.weight(1f))
            }
          }
          ReportCategory.PENGELUARAN -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              ReportKpiCard("Total Pengeluaran", formatRupiah(totalExpense), highlighted = true, modifier = Modifier.weight(1f))
              ReportKpiCard(
                "Jumlah Catatan",
                cashEntriesInRange.count { it.entryType == "Pengeluaran" }.toString(),
                valueColor = TextPrimary,
                modifier = Modifier.weight(1f)
              )
            }
          }
          ReportCategory.BUKU_KAS -> {
            val totalSaldo = workspace.cashbooks.sumOf { it.balance }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              ReportKpiCard("Total Saldo Kas", formatRupiah(totalSaldo), highlighted = true, modifier = Modifier.weight(1f))
              ReportKpiCard("Jumlah Buku Kas", workspace.cashbooks.size.toString(), valueColor = TextPrimary, modifier = Modifier.weight(1f))
            }
          }
          ReportCategory.DIHAPUS -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              ReportKpiCard("Transaksi Dihapus", deletedInRange.size.toString(), highlighted = true, modifier = Modifier.weight(1f))
              ReportKpiCard(
                "Nilai Tagihan Dihapus",
                formatRupiah(deletedInRange.sumOf { it.totalAmount }),
                valueColor = DestructiveRed,
                modifier = Modifier.weight(1f)
              )
            }
          }
          else -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              ReportKpiCard("Omzet Terbayar", formatRupiah(totalTransactionIncome), highlighted = true, modifier = Modifier.weight(1f))
              ReportKpiCard("Total Transaksi", validTrx.size.toString(), valueColor = TextPrimary, modifier = Modifier.weight(1f))
            }
          }
        }
      }

      // Grafik Pendapatan for main Transaction or Laba Rugi report
      if (category == ReportCategory.TRANSAKSI || category == ReportCategory.LABA_RUGI) {
        item {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("Grafik Pendapatan", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  SegmentToggleButton("Harian", chartMode == "Harian") { chartMode = "Harian" }
                  SegmentToggleButton("Bulanan", chartMode == "Bulanan") { chartMode = "Bulanan" }
                }
              }
              RentTapDualLineChart(points = chartPoints)
            }
          }
        }
      }

      // Date & Filter controls
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Column(modifier = Modifier.weight(1f)) {
              RentTapFieldLabel("Tanggal Awal")
              DateOnlyField(text = formatDateOnly(startMillis), onClick = { pickingStart = true })
            }
            Column(modifier = Modifier.weight(1f)) {
              RentTapFieldLabel("Tanggal Akhir")
              DateOnlyField(text = formatDateOnly(endMillis), onClick = { pickingStart = false })
            }
          }

          if (category == ReportCategory.TRANSAKSI || category == ReportCategory.PEMBAYARAN) {
            Column {
              RentTapFieldLabel("Status Pembayaran")
              Box {
                RentTapDropdownSelector(
                  text = paymentFilter,
                  placeholder = "Semua Status",
                  onClick = { showPaymentMenu = true }
                )
                DropdownMenu(
                  expanded = showPaymentMenu,
                  onDismissRequest = { showPaymentMenu = false },
                  containerColor = SurfaceWhite
                ) {
                  listOf("Semua Status", "Terhutang", "Sebagian", "Lunas").forEach { st ->
                    DropdownMenuItem(
                      text = { Text(st) },
                      onClick = {
                        paymentFilter = st
                        showPaymentMenu = false
                      }
                    )
                  }
                }
              }
            }
          }

          if (category == ReportCategory.TRANSAKSI) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text("Tampilkan Item Produk Saat Export", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
              Switch(
                checked = includeItemsOnExport,
                onCheckedChange = { includeItemsOnExport = it },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BurgundyPrimary)
              )
            }

            TabRow(
              selectedTabIndex = selectedTab,
              containerColor = SurfaceWhite,
              contentColor = BurgundyPrimary,
              indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                  modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                  color = BurgundyPrimary
                )
              }
            ) {
              Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Per Transaksi", color = if (selectedTab == 0) TextPrimary else TextSecondary) }
              )
              Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Per Tanggal", color = if (selectedTab == 1) TextPrimary else TextSecondary) }
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            RentTapPrimaryButton(
              text = "Cari",
              onClick = { searchNonce++ },
              modifier = Modifier.weight(1f),
              tag = "btn_search_report"
            )
            if (workspace.activeOperator.hasPermission("rep_export")) {
              RentTapOutlinedButton(
                text = "Export",
                onClick = {
                  val reportText = buildReportExportText(
                    category = category,
                    businessName = workspace.profile.businessName,
                    startMillis = startMillis,
                    endMillis = endMillis,
                    transactions = if (category == ReportCategory.DIHAPUS) deletedInRange else trxInRange,
                    cashEntries = cashEntriesInRange,
                    workspace = workspace,
                    includeItems = includeItemsOnExport
                  )
                  sharePlainText(context, category.title, reportText)
                },
                modifier = Modifier.weight(1f),
                tag = "btn_export_report"
              )
            }
          }
        }
      }

      // Specific Report Body
      when (category) {
        ReportCategory.TRANSAKSI -> {
          if (trxInRange.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Laporan Transaksi Kosong") }
          } else if (selectedTab == 0) {
            itemsIndexed(trxInRange, key = { idx, trx -> "${trx.id}_$idx" }) { _, trx ->
              TransactionListCard(trx = trx, nowMillis = nowMillis, onClick = { onOpenTransactionDetail(trx.id) })
            }
          } else {
            val grouped = trxInRange.groupBy { formatDateOnly(it.startMillis) }.entries.toList()
            itemsIndexed(grouped, key = { idx, entry -> "${entry.key}_$idx" }) { _, (dateLabel, list) ->
              ReportDateSummaryCard(dateLabel = dateLabel, list = list)
            }
          }
        }

        ReportCategory.PEMBAYARAN -> {
          if (validTrx.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Data Pembayaran Kosong") }
          } else {
            itemsIndexed(validTrx, key = { idx, trx -> "pay_${trx.id}_$idx" }) { _, trx ->
              val remaining = com.example.data.model.effectiveRemainingAmount(trx, nowMillis)
              val payStatus = com.example.data.model.effectivePaymentStatus(trx, nowMillis)
              ReportSummaryRowCard(
                title = trx.receiptNumber,
                subtitle = "${trx.customerName.ifBlank { "Pelanggan Umum" }} • ${trx.paymentMethod.ifBlank { "-" }}",
                badge = payStatus,
                badgeColor = when (payStatus) {
                  "Lunas" -> BadgeProGreen
                  "Sebagian" -> BurgundyPrimary
                  else -> DestructiveRed
                },
                rightTop = formatRupiah(trx.paidAmount),
                rightBottom = if (remaining > 0L) "Sisa ${formatRupiah(remaining)}" else "Lunas",
                onClick = { onOpenTransactionDetail(trx.id) }
              )
            }
          }
        }

        ReportCategory.METODE_PEMBAYARAN -> {
          val byMethod = validTrx.groupBy { it.paymentMethod.ifBlank { "Tunai" } }.entries.toList()
          if (byMethod.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Belum Ada Pembayaran") }
          } else {
            itemsIndexed(byMethod, key = { idx, entry -> "${entry.key}_$idx" }) { _, (method, list) ->
              ReportSummaryRowCard(
                title = method,
                subtitle = "${list.size} transaksi tercatat",
                rightTop = formatRupiah(list.sumOf { it.paidAmount }),
                rightBottom = "Tagihan ${formatRupiah(list.sumOf { it.totalAmount })}"
              )
            }
          }
        }

        ReportCategory.PEMBATALAN -> {
          val cancelled = trxInRange.filter { it.transactionStatus == "Dibatalkan" }
          if (cancelled.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Tidak Ada Pembatalan Transaksi") }
          } else {
            itemsIndexed(cancelled, key = { idx, trx -> "cancel_${trx.id}_$idx" }) { _, trx ->
              TransactionListCard(trx = trx, nowMillis = nowMillis, onClick = { onOpenTransactionDetail(trx.id) })
            }
          }
        }

        ReportCategory.DIHAPUS -> {
          if (deletedInRange.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.DeleteOutline, "Tidak Ada Transaksi Yang Dihapus") }
          } else {
            itemsIndexed(deletedInRange, key = { idx, trx -> "del_${trx.id}_$idx" }) { _, trx ->
              DeletedTransactionReportCard(
                trx = trx,
                onClick = { onOpenTransactionDetail(trx.id) }
              )
            }
          }
        }

        ReportCategory.PENYEWAAN_PAKET -> {
          val pkgStats = validTrx
            .filter { !it.saleOnly }
            .flatMap { it.items }
            .filter { it.productId.startsWith("pkg_") }
            .groupBy { it.productName }
            .entries
            .sortedByDescending { entry -> entry.value.sumOf { it.lineTotal } }
          if (pkgStats.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Belum Ada Penyewaan Paket") }
          } else {
            itemsIndexed(pkgStats, key = { idx, entry -> "pkg_${entry.key}_$idx" }) { _, (pkgName, list) ->
              ReportSummaryRowCard(
                title = pkgName,
                subtitle = "${list.sumOf { it.quantity }}x disewa",
                rightTop = formatRupiah(list.sumOf { it.lineTotal }),
                rightBottom = "Paket Produk"
              )
            }
          }
        }

        ReportCategory.PENYEWAAN_PRODUK -> {
          val prodStats = validTrx
            .filter { !it.saleOnly }
            .flatMap { it.items }
            .filter { !it.productId.startsWith("pkg_") }
            .groupBy { it.productName }
            .entries
            .sortedByDescending { entry -> entry.value.sumOf { it.quantity } }
          if (prodStats.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Belum Ada Penyewaan Produk") }
          } else {
            itemsIndexed(prodStats, key = { idx, entry -> "prod_${entry.key}_$idx" }) { _, (name, list) ->
              ProductRankRowCard(
                productName = name,
                imageKey = list.firstOrNull()?.imageKey.orEmpty(),
                qty = list.sumOf { it.quantity },
                revenue = list.sumOf { it.lineTotal },
                suffix = "disewa"
              )
            }
          }
        }

        ReportCategory.PENJUALAN_PRODUK -> {
          val saleStats = validTrx
            .filter { it.saleOnly }
            .flatMap { it.items }
            .groupBy { it.productName }
            .entries
            .sortedByDescending { entry -> entry.value.sumOf { it.quantity } }
          if (saleStats.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Belum Ada Penjualan Produk") }
          } else {
            itemsIndexed(saleStats, key = { idx, entry -> "sale_${entry.key}_$idx" }) { _, (name, list) ->
              ProductRankRowCard(
                productName = name,
                imageKey = list.firstOrNull()?.imageKey.orEmpty(),
                qty = list.sumOf { it.quantity },
                revenue = list.sumOf { it.lineTotal },
                suffix = "terjual"
              )
            }
          }
        }

        ReportCategory.TERLAMBAT -> {
          val overdue = validTrx.filter { com.example.data.model.isTransactionOverdue(it, nowMillis) }
          if (overdue.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Tidak Ada Pengembalian Terlambat") }
          } else {
            itemsIndexed(overdue, key = { idx, trx -> "late_${trx.id}_$idx" }) { _, trx ->
              val lateDays = com.example.data.model.computeLateDays(trx, nowMillis)
              val denda = com.example.data.model.computeTotalLatePenalty(trx, nowMillis)
              val payStatus = com.example.data.model.effectivePaymentStatus(trx, nowMillis)
              ReportSummaryRowCard(
                title = "${trx.receiptNumber} • ${trx.customerName.ifBlank { "Pelanggan Umum" }}",
                subtitle = "Batas: ${formatDateOnly(trx.endMillis)} • Denda ${formatRupiah(denda)}",
                badge = "Terlambat $lateDays hari",
                badgeColor = DestructiveRed,
                rightTop = formatRupiah(com.example.data.model.effectiveTotalWithPenalty(trx, nowMillis)),
                rightBottom = payStatus,
                onClick = { onOpenTransactionDetail(trx.id) }
              )
            }
          }
        }

        ReportCategory.PELANGGAN -> {
          val custGrouped = validTrx
            .groupBy { trx ->
              trx.customerId.ifBlank {
                normalizePhoneTo62(trx.customerPhone).ifBlank {
                  trx.customerName.ifBlank { "Pelanggan Umum" }
                }
              }
            }
            .entries
            .sortedByDescending { entry -> entry.value.sumOf { it.totalAmount } }
          if (custGrouped.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Belum Ada Transaksi Pelanggan") }
          } else {
            itemsIndexed(custGrouped, key = { idx, entry -> "cust_${entry.key}_$idx" }) { _, (_, list) ->
              val sample = list.first()
              val matchedCust = workspace.customers.find { cust ->
                (sample.customerId.isNotBlank() && cust.id == sample.customerId) ||
                  (sample.customerId.isBlank() && isSamePhone(cust.phone, sample.customerPhone))
              }
              val custTitle = matchedCust?.name?.ifBlank { sample.customerName }
                ?: sample.customerName.ifBlank { "Pelanggan Umum" }
              val custPhone = matchedCust?.phone?.ifBlank { sample.customerPhone } ?: sample.customerPhone
              val phonePart = if (custPhone.isNotBlank()) " • $custPhone" else ""
              ReportSummaryRowCard(
                title = custTitle,
                subtitle = "${list.size} transaksi$phonePart • ${matchedCust?.points ?: 0L} poin",
                rightTop = formatRupiah(list.sumOf { it.totalAmount }),
                rightBottom = "Terbayar ${formatRupiah(list.sumOf { it.paidAmount })}"
              )
            }
          }
        }

        ReportCategory.PROMO -> {
          val promoUsed = validTrx
            .filter { it.promoCode.isNotBlank() || it.discountAmount > 0L }
            .groupBy { it.promoCode.ifBlank { "Diskon Manual" } }
            .entries
            .toList()
          if (promoUsed.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Belum Ada Penggunaan Promo") }
          } else {
            itemsIndexed(promoUsed, key = { idx, entry -> "promo_${entry.key}_$idx" }) { _, (code, list) ->
              ReportSummaryRowCard(
                title = code,
                subtitle = "Digunakan ${list.size} kali",
                rightTop = "-${formatRupiah(list.sumOf { it.discountAmount })}",
                rightBottom = "Total nilai diskon"
              )
            }
          }
        }

        ReportCategory.BUKU_KAS -> {
          if (workspace.cashbooks.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Buku Kas Kosong") }
          } else {
            itemsIndexed(workspace.cashbooks, key = { idx, book -> "cb_${book.id}_$idx" }) { _, book ->
              val count = cashEntriesInRange.count { it.cashbookId == book.id } +
                validTrx.count { it.cashbookId == book.id }
              ReportSummaryRowCard(
                title = book.name,
                subtitle = "$count mutasi pada periode ini",
                rightTop = formatRupiah(book.balance),
                rightBottom = "Saldo saat ini"
              )
            }
          }
        }

        ReportCategory.PEMASUKAN -> {
          val incomeEntries = cashEntriesInRange.filter { it.entryType == "Pemasukan" }
          if (validTrx.isEmpty() && incomeEntries.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Belum Ada Pemasukan") }
          } else {
            itemsIndexed(validTrx, key = { idx, trx -> "inc_trx_${trx.id}_$idx" }) { _, trx ->
              ReportSummaryRowCard(
                title = "Transaksi ${trx.receiptNumber}",
                subtitle = trx.customerName.ifBlank { "Pelanggan Umum" },
                rightTop = "+${formatRupiah(trx.paidAmount)}",
                rightBottom = formatDateOnly(trx.startMillis),
                onClick = { onOpenTransactionDetail(trx.id) }
              )
            }
            itemsIndexed(incomeEntries, key = { idx, entry -> "inc_ce_${entry.id}_$idx" }) { _, entry ->
              ReportSummaryRowCard(
                title = entry.title,
                subtitle = entry.cashbookName.ifBlank { "Kas Manual" },
                rightTop = "+${formatRupiah(entry.amount)}",
                rightBottom = formatDateOnly(entry.occurredAtMillis)
              )
            }
          }
        }

        ReportCategory.PENGELUARAN -> {
          val expenseEntries = cashEntriesInRange.filter { it.entryType == "Pengeluaran" }
          if (expenseEntries.isEmpty()) {
            item { RentTapEmptyState(Icons.Outlined.Assessment, "Belum Ada Pengeluaran") }
          } else {
            itemsIndexed(expenseEntries, key = { idx, entry -> "exp_${entry.id}_$idx" }) { _, entry ->
              ReportSummaryRowCard(
                title = entry.title,
                subtitle = "${entry.category.ifBlank { "Operasional" }} • ${entry.cashbookName.ifBlank { "Kas" }}",
                rightTop = "-${formatRupiah(entry.amount)}",
                rightBottom = formatDateOnly(entry.occurredAtMillis)
              )
            }
          }
        }

        ReportCategory.LABA_RUGI -> {
          item {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = SurfaceWhite,
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ringkasan Laba Rugi", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                HorizontalDivider(color = DividerLight)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Pendapatan Transaksi", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                  Text(formatRupiah(totalTransactionIncome), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Pemasukan Tambahan", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                  Text(formatRupiah(totalCashIncome), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Pengeluaran Operasional", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                  Text("-${formatRupiah(totalExpense)}", style = MaterialTheme.typography.bodyMedium, color = DestructiveRed)
                }
                HorizontalDivider(color = DividerLight)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("Laba Bersih", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                  Text(
                    text = formatRupiah(netProfit),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (netProfit >= 0L) BadgeProGreen else DestructiveRed
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  pickingStart?.let { isStart ->
    RentTapDatePickerDialog(
      initialMillis = if (isStart) startMillis else endMillis,
      onDismiss = { pickingStart = null },
      onConfirmDate = { dateMillis ->
        val c = wibCalendar(dateMillis)
        if (isStart) {
          c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0)
          startMillis = c.timeInMillis
        } else {
          c.set(Calendar.HOUR_OF_DAY, 23); c.set(Calendar.MINUTE, 59); c.set(Calendar.SECOND, 59)
          endMillis = c.timeInMillis
        }
        pickingStart = null
      }
    )
  }
}

private fun buildReportExportText(
  category: ReportCategory,
  businessName: String,
  startMillis: Long,
  endMillis: Long,
  transactions: List<com.example.data.model.RentalTransaction>,
  cashEntries: List<com.example.data.model.CashEntry>,
  workspace: RentTapWorkspaceState,
  includeItems: Boolean
): String {
  val validTrx = transactions.filter { it.transactionStatus != "Dibatalkan" }
  val sb = StringBuilder()
  sb.appendLine("${category.title.uppercase()} - $businessName")
  sb.appendLine("Periode: ${formatDateOnly(startMillis)} - ${formatDateOnly(endMillis)}")
  sb.appendLine("--------------------------------")
  when (category) {
    ReportCategory.LABA_RUGI -> {
      val inc = validTrx.sumOf { it.paidAmount } + cashEntries.filter { it.entryType == "Pemasukan" }.sumOf { it.amount }
      val exp = cashEntries.filter { it.entryType == "Pengeluaran" }.sumOf { it.amount }
      sb.appendLine("Total Pemasukan: ${formatRupiah(inc)}")
      sb.appendLine("Total Pengeluaran: ${formatRupiah(exp)}")
      sb.appendLine("Laba Bersih: ${formatRupiah(inc - exp)}")
    }
    ReportCategory.PENGELUARAN -> {
      cashEntries.filter { it.entryType == "Pengeluaran" }.forEach {
        sb.appendLine("${formatDateOnly(it.occurredAtMillis)} | ${it.title} | -${formatRupiah(it.amount)}")
      }
    }
    ReportCategory.BUKU_KAS -> {
      workspace.cashbooks.forEach {
        sb.appendLine("${it.name}: ${formatRupiah(it.balance)}")
      }
    }
    ReportCategory.DIHAPUS -> {
      sb.appendLine("Total Transaksi Dihapus: ${transactions.size}")
      sb.appendLine("Total Nilai Tagihan: ${formatRupiah(transactions.sumOf { it.totalAmount })}")
      transactions.forEach { trx ->
        val deletedInfo = if (trx.deletedAtMillis > 0L) formatFullDateTime(trx.deletedAtMillis) else "-"
        sb.appendLine("${trx.receiptNumber} | ${trx.customerName.ifBlank { "Pelanggan Umum" }} | ${formatRupiah(trx.totalAmount)} | Status Akhir: ${trx.transactionStatus} | Dihapus: $deletedInfo")
        trx.items.forEach { item ->
          sb.appendLine("  - ${item.productName} x${item.quantity}: ${formatRupiah(item.lineTotal)}")
        }
      }
    }
    else -> {
      val exportNow = System.currentTimeMillis()
      sb.appendLine("Total Transaksi: ${transactions.size}")
      sb.appendLine("Total Tagihan: ${formatRupiah(validTrx.sumOf { com.example.data.model.effectiveTotalWithPenalty(it, exportNow) })}")
      sb.appendLine("Total Terbayar: ${formatRupiah(validTrx.sumOf { it.paidAmount })}")
      transactions.forEach { trx ->
        val effTotal = com.example.data.model.effectiveTotalWithPenalty(trx, exportNow)
        val effPay = com.example.data.model.effectivePaymentStatus(trx, exportNow)
        sb.appendLine("${trx.receiptNumber} | ${trx.customerName.ifBlank { "Umum" }} | ${formatRupiah(effTotal)} ($effPay)")
        if (includeItems) {
          trx.items.forEach { item ->
            sb.appendLine("  - ${item.productName} x${item.quantity}: ${formatRupiah(item.lineTotal)}")
          }
        }
      }
    }
  }
  return sb.toString()
}

@Composable
private fun DeletedTransactionReportCard(
  trx: com.example.data.model.RentalTransaction,
  onClick: () -> Unit
) {
  val itemsSummary = if (trx.items.isEmpty()) {
    "Tidak ada item"
  } else {
    trx.items.joinToString(", ") { "${it.productName} x${it.quantity}" }
  }
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = SurfaceWhite,
    border = BorderStroke(1.dp, CardBorderLight),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("deleted_trx_card_${trx.id}")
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
        Text(
          text = trx.receiptNumber,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = TextPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          StatusPillBadge(text = "Dihapus", color = DestructiveRed)
          StatusPillBadge(text = trx.transactionStatus, color = TextSecondary)
        }
      }
      Text(
        text = trx.customerName.ifBlank { "Pelanggan Umum" } +
          if (trx.customerPhone.isNotBlank()) " • ${trx.customerPhone}" else "",
        style = MaterialTheme.typography.bodyMedium,
        color = TextPrimary
      )
      Text(
        text = itemsSummary,
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
      )
      HorizontalDivider(color = DividerLight)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Tgl Transaksi: ${formatShortDateTime(trx.startMillis)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
          )
          if (trx.deletedAtMillis > 0L) {
            Text(
              text = "Dihapus: ${formatFullDateTime(trx.deletedAtMillis)}",
              style = MaterialTheme.typography.labelSmall,
              color = DestructiveRed
            )
          }
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = formatRupiah(trx.totalAmount),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = BurgundyPrimary
          )
          Text(
            text = "Terbayar ${formatRupiah(trx.paidAmount)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
          )
        }
      }
    }
  }
}

@Composable
private fun ReportSummaryRowCard(
  title: String,
  subtitle: String,
  badge: String? = null,
  badgeColor: Color = BurgundyPrimary,
  rightTop: String,
  rightBottom: String,
  onClick: (() -> Unit)? = null
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = SurfaceWhite,
    border = BorderStroke(1.dp, CardBorderLight),
    modifier = Modifier
      .fillMaxWidth()
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
          if (!badge.isNullOrBlank()) {
            StatusPillBadge(text = badge, color = badgeColor)
          }
        }
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(rightTop, style = MaterialTheme.typography.titleSmall, color = BurgundyPrimary)
        Text(rightBottom, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      }
    }
  }
}

@Composable
private fun ProductRankRowCard(
  productName: String,
  imageKey: String,
  qty: Long,
  revenue: Long,
  suffix: String
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = SurfaceWhite,
    border = BorderStroke(1.dp, CardBorderLight),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      ProductThumbnail(imageKey = imageKey, contentDescription = productName, modifier = Modifier.size(44.dp))
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(productName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Text("${qty}x $suffix", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      }
      Text(formatRupiah(revenue), style = MaterialTheme.typography.titleSmall, color = BurgundyPrimary)
    }
  }
}

@Composable
private fun ReportDateSummaryCard(
  dateLabel: String,
  list: List<com.example.data.model.RentalTransaction>
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = SurfaceWhite,
    border = BorderStroke(1.dp, CardBorderLight),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(dateLabel, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text("${list.size} transaksi", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      }
      HorizontalDivider(color = DividerLight)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Total Tagihan", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(formatRupiah(list.sumOf { it.totalAmount }), style = MaterialTheme.typography.titleSmall, color = BurgundyPrimary)
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Total Dibayar", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(formatRupiah(list.sumOf { it.paidAmount }), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
      }
    }
  }
}

@Composable
private fun ReportKpiCard(
  label: String,
  value: String,
  highlighted: Boolean = false,
  valueColor: Color = Color.White,
  modifier: Modifier = Modifier
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (highlighted) BurgundyPrimary else SurfaceWhite,
    border = if (highlighted) null else BorderStroke(1.dp, CardBorderLight),
    shadowElevation = if (highlighted) 2.dp else 0.dp,
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = if (highlighted) Color.White.copy(alpha = 0.88f) else TextSecondary
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = if (highlighted) Color.White else valueColor
      )
    }
  }
}

@Composable
private fun DateOnlyField(text: String, onClick: () -> Unit) {
  Surface(
    onClick = onClick,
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
        .padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
      Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
    }
  }
}
