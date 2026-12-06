package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.RentalTransaction
import com.example.data.model.effectiveRemainingAmount
import com.example.data.model.effectiveTotalWithPenalty
import com.example.data.model.hasPermission
import com.example.data.model.isTransactionAlmostDue
import com.example.data.model.isTransactionOverdue
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.ReminderNotificationBell
import com.example.ui.components.RentTapEmptyState
import com.example.ui.components.RentTapPrimaryButton
import com.example.ui.components.RentTapTopBar
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.effectiveTransactionDisplayLabel
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatShortDateTime
import com.example.ui.components.transactionStatusColor
import com.example.ui.components.wibCalendar
import com.example.ui.state.ChartPoint
import com.example.ui.state.RentTapViewModel
import com.example.ui.state.RentTapWorkspaceState
import com.example.ui.theme.BadgeActiveCyan
import com.example.ui.theme.BadgeOverdueOrange
import com.example.ui.theme.BadgeWarningAmber
import com.example.ui.theme.BackgroundOffWhite
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.ChartFillTint
import com.example.ui.theme.ChartIncomeGreen
import com.example.ui.theme.ChartRentalMaroon
import com.example.ui.theme.DividerLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Calendar
import java.util.Locale
import kotlin.math.max

@Composable
fun DashboardScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onNavigateRoute: (String) -> Unit,
  onOpenTransactionDetail: (String) -> Unit
) {
  var selectedActiveFilter by remember { mutableStateOf("Aktif") }
  var chartMode by remember { mutableStateOf("Harian") }
  var popularPeriod by remember { mutableStateOf("Bulan Ini") }
  var showAllBusinessDialog by remember { mutableStateOf(false) }

  val nowMillis = System.currentTimeMillis()
  val cal = remember { wibCalendar() }
  val todayStart = remember(nowMillis) {
    (cal.clone() as Calendar).apply {
      set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }
  val monthStart = remember(nowMillis) {
    (cal.clone() as Calendar).apply {
      set(Calendar.DAY_OF_MONTH, 1)
      set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  val validTrx = remember(workspace.transactions) {
    workspace.transactions.filter { it.transactionStatus != "Dibatalkan" }
  }
  val incomeToday = remember(validTrx, todayStart) {
    validTrx.filter { it.startMillis >= todayStart }.sumOf { it.paidAmount }
  }
  val incomeMonth = remember(validTrx, monthStart) {
    validTrx.filter { it.startMillis >= monthStart }.sumOf { it.paidAmount }
  }
  val rentedToday = remember(validTrx, todayStart) {
    validTrx.filter { !it.saleOnly && it.startMillis >= todayStart }
      .sumOf { trx -> trx.items.sumOf { it.quantity } }
  }
  val rentedMonth = remember(validTrx, monthStart) {
    validTrx.filter { !it.saleOnly && it.startMillis >= monthStart }
      .sumOf { trx -> trx.items.sumOf { it.quantity } }
  }

  val activeList = remember(workspace.transactions, nowMillis) {
    workspace.transactions.filter {
      it.transactionStatus == "Aktif" && !isTransactionAlmostDue(it, nowMillis) && !isTransactionOverdue(it, nowMillis)
    }
  }
  val almostDueList = remember(workspace.transactions, nowMillis) {
    workspace.transactions.filter { isTransactionAlmostDue(it, nowMillis) }
  }
  val overdueList = remember(workspace.transactions, nowMillis) {
    workspace.transactions.filter { isTransactionOverdue(it, nowMillis) }
  }

  val displayedActiveList = when (selectedActiveFilter) {
    "Hampir Selesai" -> almostDueList
    "Terlambat" -> overdueList
    else -> activeList
  }

  val chartPoints = remember(workspace.transactions, chartMode) {
    if (chartMode == "Harian") {
      viewModel.buildDailyChartPoints(workspace.transactions)
    } else {
      viewModel.buildMonthlyChartPoints(workspace.transactions)
    }
  }

  val popularProducts = remember(workspace.transactions, popularPeriod) {
    viewModel.buildPopularProducts(workspace.transactions, popularPeriod)
  }

  val operator = workspace.activeOperator
  val canViewDashboard = operator.hasPermission("dashboard_view")
  val canViewReminder = operator.hasPermission("reminder_view")
  val canViewTrx = operator.hasPermission("trx_view")

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(
      title = "Dashboard",
      actions = {
        if (canViewReminder) {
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
      verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {


      // Menu Grid (4 columns matching screenshot)
      val allMenuItems = listOf(
        MenuGridItem(
          label = "Kategori",
          icon = Icons.Rounded.Category,
          route = "kategori",
          permissionKey = "cat_view",
          iconTint = Color(0xFF6B1D3B),
          bgTop = Color(0xFFFDF2F6),
          bgBottom = Color(0xFFF7DDE7),
          borderColor = Color(0xFFEEC5D5)
        ),
        MenuGridItem(
          label = "Produk",
          icon = Icons.Rounded.Backpack,
          route = "produk",
          permissionKey = "prod_view",
          iconTint = Color(0xFFB4235A),
          bgTop = Color(0xFFFFF1F5),
          bgBottom = Color(0xFFFBDCE6),
          borderColor = Color(0xFFF5C1D2)
        ),
        MenuGridItem(
          label = "Paket Produk",
          icon = Icons.Rounded.Inventory2,
          route = "paket_produk",
          permissionKey = "pkg_view",
          iconTint = Color(0xFFC2410C),
          bgTop = Color(0xFFFFF7ED),
          bgBottom = Color(0xFFFFE4CC),
          borderColor = Color(0xFFFAD0AE)
        ),
        MenuGridItem(
          label = "Pelanggan",
          icon = Icons.Rounded.Groups,
          route = "pelanggan",
          permissionKey = "cust_view",
          iconTint = Color(0xFF0F766E),
          bgTop = Color(0xFFF0FDFA),
          bgBottom = Color(0xFFCCFBF1),
          borderColor = Color(0xFF99F6E4)
        ),
        MenuGridItem(
          label = "Karyawan",
          icon = Icons.Rounded.Badge,
          route = "karyawan",
          permissionKey = "emp_view",
          iconTint = Color(0xFF1D4ED8),
          bgTop = Color(0xFFEFF6FF),
          bgBottom = Color(0xFFDBEAFE),
          borderColor = Color(0xFFBFDBFE)
        ),
        MenuGridItem(
          label = "Promo",
          icon = Icons.Rounded.LocalOffer,
          route = "promo",
          permissionKey = "promo_view",
          iconTint = Color(0xFFD97706),
          bgTop = Color(0xFFFFFBEB),
          bgBottom = Color(0xFFFEF0C7),
          borderColor = Color(0xFFFDE68A)
        ),
        MenuGridItem(
          label = "Buku Kas",
          icon = Icons.Rounded.MenuBook,
          route = "buku_kas",
          permissionKey = "cb_view",
          iconTint = Color(0xFF4338CA),
          bgTop = Color(0xFFEEF2FF),
          bgBottom = Color(0xFFE0E7FF),
          borderColor = Color(0xFFC7D2FE)
        ),
        MenuGridItem(
          label = "Pemasukan",
          icon = Icons.Rounded.TrendingUp,
          route = "pemasukan",
          permissionKey = "inc_view",
          iconTint = Color(0xFF15803D),
          bgTop = Color(0xFFECFDF5),
          bgBottom = Color(0xFFD1FAE5),
          borderColor = Color(0xFFA7F3D0)
        ),
        MenuGridItem(
          label = "Pengeluaran",
          icon = Icons.Rounded.Payments,
          route = "pengeluaran",
          permissionKey = "exp_view",
          iconTint = Color(0xFFDC2626),
          bgTop = Color(0xFFFEF2F2),
          bgBottom = Color(0xFFFEE2E2),
          borderColor = Color(0xFFFECACA)
        )
      ).filter { operator.hasPermission(it.permissionKey) }

      if (allMenuItems.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
              text = "Menu",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary
            )
            val rows = allMenuItems.chunked(4)
            rows.forEach { rowItems ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
              ) {
                rowItems.forEach { item ->
                  DashboardMenuTile(
                    item = item,
                    onClick = { onNavigateRoute(item.route) },
                    modifier = Modifier.weight(1f)
                  )
                }
                repeat(4 - rowItems.size) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }

      if (canViewDashboard) {
        // Transaksi Aktif
        item {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "Transaksi Aktif",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary
            )

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              ActiveFilterChip(
                label = "Aktif",
                count = activeList.size,
                badgeColor = BadgeActiveCyan,
                selected = selectedActiveFilter == "Aktif",
                onClick = { selectedActiveFilter = "Aktif" }
              )
              ActiveFilterChip(
                label = "Hampir Selesai",
                count = almostDueList.size,
                badgeColor = BadgeWarningAmber,
                selected = selectedActiveFilter == "Hampir Selesai",
                onClick = { selectedActiveFilter = "Hampir Selesai" }
              )
              ActiveFilterChip(
                label = "Terlambat",
                count = overdueList.size,
                badgeColor = BadgeOverdueOrange,
                selected = selectedActiveFilter == "Terlambat",
                onClick = { selectedActiveFilter = "Terlambat" }
              )
              if (canViewTrx) {
                Text(
                  text = "Lihat Semua",
                  style = MaterialTheme.typography.titleSmall,
                  color = TextPrimary,
                  modifier = Modifier
                    .clickable { onNavigateRoute("transaksi") }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                )
              }
            }

            if (displayedActiveList.isEmpty()) {
              RentTapEmptyState(
                icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                message = "Transaksi Kosong"
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                displayedActiveList.take(5).forEach { trx ->
                  ActiveTransactionCard(
                    trx = trx,
                    nowMillis = nowMillis,
                    onClick = { onOpenTransactionDetail(trx.id) }
                  )
                }
              }
            }
          }
        }

        // Grafik Section
        item {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Grafik",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SegmentToggleButton(
                  label = "Harian",
                  selected = chartMode == "Harian",
                  onClick = { chartMode = "Harian" }
                )
                SegmentToggleButton(
                  label = "Bulanan",
                  selected = chartMode == "Bulanan",
                  onClick = { chartMode = "Bulanan" }
                )
              }
            }

            RentTapDualLineChart(points = chartPoints)
          }
        }

        // Produk Populer Section
        item {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "Produk Populer",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("Bulan Ini", "Tahun Ini", "Saat Ini").forEach { period ->
                SegmentToggleButton(
                  label = period,
                  selected = popularPeriod == period,
                  onClick = { popularPeriod = period }
                )
              }
            }

            if (popularProducts.isEmpty()) {
              RentTapEmptyState(
                icon = Icons.Outlined.ListAlt,
                message = "Belum Ada Produk Tersewa"
              )
            } else {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, CardBorderLight),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column {
                  popularProducts.forEachIndexed { index, stat ->
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Text(
                        text = "#${index + 1}",
                        style = MaterialTheme.typography.titleSmall,
                        color = BurgundyPrimary,
                        modifier = Modifier.width(28.dp)
                      )
                      ProductThumbnail(
                        imageKey = stat.imageKey,
                        contentDescription = stat.productName,
                        modifier = Modifier.size(44.dp)
                      )
                      Spacer(Modifier.width(12.dp))
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = stat.productName,
                          style = MaterialTheme.typography.titleSmall,
                          color = TextPrimary
                        )
                        Text(
                          text = "${stat.totalQuantity}x disewa",
                          style = MaterialTheme.typography.bodySmall,
                          color = TextSecondary
                        )
                      }
                      Text(
                        text = formatRupiah(stat.totalRevenue),
                        style = MaterialTheme.typography.titleSmall,
                        color = BurgundyPrimary
                      )
                    }
                    if (index < popularProducts.lastIndex) {
                      HorizontalDivider(color = DividerLight)
                    }
                  }
                }
              }
            }
          }
        }
      } else if (allMenuItems.isEmpty()) {
        item {
          RentTapEmptyState(
            icon = Icons.Outlined.ReceiptLong,
            message = "Akses Dashboard dibatasi untuk akun ini"
          )
        }
      }

      item { Spacer(Modifier.height(16.dp)) }
    }
  }

  if (showAllBusinessDialog) {
    val totalAllIncome = validTrx.sumOf { it.paidAmount } +
      workspace.cashEntries.filter { it.entryType == "Pemasukan" }.sumOf { it.amount }
    val totalAllExpense = workspace.cashEntries.filter { it.entryType == "Pengeluaran" }.sumOf { it.amount }
    val totalReceivable = validTrx.sumOf { effectiveRemainingAmount(it, nowMillis) }
    AlertDialog(
      onDismissRequest = { showAllBusinessDialog = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = {
        Text(
          text = "Ringkasan Semua Usaha",
          style = MaterialTheme.typography.titleLarge
        )
      },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          SummaryLine("Nama Usaha", workspace.profile.businessName)
          SummaryLine("Total Produk", "${workspace.products.size} item")
          SummaryLine("Total Pelanggan", "${workspace.customers.size} orang")
          SummaryLine("Total Transaksi Aktif", "${activeList.size + almostDueList.size + overdueList.size} transaksi")
          HorizontalDivider(color = DividerLight)
          SummaryLine("Total Pemasukan", formatRupiah(totalAllIncome))
          SummaryLine("Total Pengeluaran", formatRupiah(totalAllExpense))
          SummaryLine("Piutang Berjalan", formatRupiah(totalReceivable))
        }
      },
      confirmButton = {
        TextButton(onClick = { showAllBusinessDialog = false }) {
          Text("Tutup", color = BurgundyPrimary)
        }
      }
    )
  }
}

@Composable
private fun SummaryLine(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
  }
}

@Composable
private fun MetricCell(label: String, value: String, modifier: Modifier = Modifier) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      color = TextPrimary,
      fontWeight = FontWeight.Bold
    )
  }
}

private data class MenuGridItem(
  val label: String,
  val icon: ImageVector,
  val route: String,
  val permissionKey: String,
  val iconTint: Color,
  val bgTop: Color,
  val bgBottom: Color,
  val borderColor: Color
)

@Composable
private fun DashboardMenuTile(
  item: MenuGridItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp)
      .testTag("menu_${item.route}"),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = Color.Transparent,
      border = BorderStroke(1.dp, item.borderColor),
      shadowElevation = 2.dp,
      modifier = Modifier
        .padding(top = 4.dp)
        .size(56.dp)
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Brush.verticalGradient(listOf(item.bgTop, item.bgBottom))),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = item.icon,
          contentDescription = item.label,
          tint = item.iconTint,
          modifier = Modifier.size(27.dp)
        )
      }
    }
    Spacer(Modifier.height(6.dp))
    Text(
      text = item.label,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Medium,
      color = TextPrimary,
      textAlign = TextAlign.Center,
      maxLines = 2
    )
  }
}

@Composable
private fun ActiveFilterChip(
  label: String,
  count: Int,
  badgeColor: Color,
  selected: Boolean,
  onClick: () -> Unit
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(8.dp),
    color = if (selected) BurgundyPrimary else SurfaceWhite,
    border = BorderStroke(1.dp, if (selected) BurgundyPrimary else TextPrimary.copy(alpha = 0.7f)),
    modifier = Modifier.height(40.dp)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(5.dp))
          .background(badgeColor)
          .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = count.toString(),
          color = Color.White,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) Color.White else TextPrimary,
        fontWeight = FontWeight.Medium
      )
    }
  }
}

@Composable
internal fun SegmentToggleButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(6.dp),
    color = if (selected) BurgundyPrimary else SurfaceWhite,
    border = BorderStroke(1.dp, BurgundyPrimary),
    modifier = Modifier.height(38.dp)
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 14.dp),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) Color.White else TextPrimary
      )
    }
  }
}

@Composable
private fun ActiveTransactionCard(
  trx: RentalTransaction,
  nowMillis: Long,
  onClick: () -> Unit
) {
  val statusLabel = effectiveTransactionDisplayLabel(trx, nowMillis)
  val statusColor = transactionStatusColor(trx, nowMillis)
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
        Text(
          text = trx.customerName.ifBlank { "Pelanggan Umum" },
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary
        )
        StatusPillBadge(text = statusLabel, color = statusColor)
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "${trx.receiptNumber} • ${trx.items.sumOf { it.quantity }} item",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )
        Text(
          text = formatRupiah(effectiveTotalWithPenalty(trx, nowMillis)),
          style = MaterialTheme.typography.titleSmall,
          color = BurgundyPrimary
        )
      }
      if (!trx.saleOnly) {
        Text(
          text = "Kembali: ${formatShortDateTime(trx.endMillis)}",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )
      }
    }
  }
}

@Composable
internal fun RentTapDualLineChart(points: List<ChartPoint>) {
  val maxRentals = max(1, points.maxOfOrNull { it.rentalCount } ?: 1)
  val maxIncome = max(1L, points.maxOfOrNull { it.income } ?: 1L)
  val hasAnyData = points.any { it.income > 0L || it.rentalCount > 0 }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Row(modifier = Modifier.fillMaxWidth()) {
      // Y-axis labels
      Column(
        modifier = Modifier
          .width(34.dp)
          .height(210.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End
      ) {
        val topLabel = if (hasAnyData) maxRentals.toString() else "1.2"
        val midHigh = if (hasAnyData) String.format(Locale.US, "%.1f", maxRentals * 0.66) else "0.8"
        val midLow = if (hasAnyData) String.format(Locale.US, "%.1f", maxRentals * 0.33) else "0.4"
        Text(topLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(midHigh, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(midLow, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text("0.0", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        if (!hasAnyData) {
          Text("-0.4", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          Text("-0.8", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
          Text("-1.2", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
      }

      Spacer(Modifier.width(6.dp))

      Column(modifier = Modifier.weight(1f)) {
        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
        ) {
          val w = size.width
          val h = size.height
          val gridCount = if (hasAnyData) 4 else 6
          val stepY = h / gridCount
          for (i in 0..gridCount) {
            val y = i * stepY
            drawLine(
              color = CardBorderLight,
              start = Offset(0f, y),
              end = Offset(w, y),
              strokeWidth = 1.dp.toPx()
            )
          }
          drawLine(
            color = CardBorderLight,
            start = Offset(0f, 0f),
            end = Offset(0f, h),
            strokeWidth = 1.dp.toPx()
          )

          if (!hasAnyData) {
            // Flat zero line across center + muted green shaded region below
            val midY = h / 2f
            drawRect(
              color = ChartFillTint,
              topLeft = Offset(0f, midY),
              size = androidx.compose.ui.geometry.Size(w, h - midY)
            )
            drawLine(
              color = ChartRentalMaroon,
              start = Offset(0f, midY),
              end = Offset(w, midY),
              strokeWidth = 2.dp.toPx()
            )
          } else {
            val count = max(2, points.size)
            val stepX = w / (count - 1)

            val incomePath = Path()
            val fillPath = Path()
            val rentalPath = Path()

            points.forEachIndexed { idx, pt ->
              val x = idx * stepX
              val incY = h - (pt.income.toFloat() / maxIncome.toFloat()) * (h * 0.88f)
              val rentY = h - (pt.rentalCount.toFloat() / maxRentals.toFloat()) * (h * 0.88f)
              if (idx == 0) {
                incomePath.moveTo(x, incY)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, incY)
                rentalPath.moveTo(x, rentY)
              } else {
                incomePath.lineTo(x, incY)
                fillPath.lineTo(x, incY)
                rentalPath.lineTo(x, rentY)
              }
              if (idx == points.lastIndex) {
                fillPath.lineTo(x, h)
                fillPath.close()
              }
            }

            drawPath(path = fillPath, color = ChartFillTint.copy(alpha = 0.65f))
            drawPath(path = incomePath, color = ChartIncomeGreen, style = Stroke(width = 2.5.dp.toPx()))
            drawPath(path = rentalPath, color = ChartRentalMaroon, style = Stroke(width = 2.dp.toPx()))

            points.forEachIndexed { idx, pt ->
              val x = idx * stepX
              val incY = h - (pt.income.toFloat() / maxIncome.toFloat()) * (h * 0.88f)
              val rentY = h - (pt.rentalCount.toFloat() / maxRentals.toFloat()) * (h * 0.88f)
              drawCircle(color = ChartIncomeGreen, radius = 4.dp.toPx(), center = Offset(x, incY))
              drawCircle(color = ChartRentalMaroon, radius = 3.5.dp.toPx(), center = Offset(x, rentY))
              drawCircle(color = Color.White, radius = 1.8.dp.toPx(), center = Offset(x, rentY))
            }
          }
        }

        Spacer(Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          points.forEach { pt ->
            Text(
              text = pt.label,
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary
            )
          }
        }
      }
    }

    // Legend
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(12.dp)
          .background(ChartIncomeGreen)
      )
      Spacer(Modifier.width(6.dp))
      Text("Pendapatan", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
      Spacer(Modifier.width(16.dp))
      Box(
        modifier = Modifier
          .size(12.dp)
          .background(ChartRentalMaroon)
      )
      Spacer(Modifier.width(6.dp))
      Text("Penyewaan", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
    }
  }
}
