package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.hashPasswordSha256
import com.example.ui.components.RentTapOutlinedButton
import com.example.ui.components.RentTapPrimaryButton
import com.example.ui.components.RentTapTopBar
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.DividerLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary

data class PermissionOption(
  val key: String,
  val label: String
)

data class PermissionGroup(
  val title: String,
  val showSelectAll: Boolean,
  val singleColumn: Boolean = false,
  val options: List<PermissionOption>
)

val ALL_EMPLOYEE_PERMISSION_GROUPS: List<PermissionGroup> = listOf(
  PermissionGroup(
    title = "Dashboard",
    showSelectAll = true,
    singleColumn = true,
    options = listOf(
      PermissionOption("dashboard_view", "Lihat Ringkasan Dashboard"),
      PermissionOption("reminder_view", "Lihat Pengingat Masa Sewa")
    )
  ),
  PermissionGroup(
    title = "Kategori",
    showSelectAll = true,
    options = listOf(
      PermissionOption("cat_view", "Lihat Kategori"),
      PermissionOption("cat_add", "Tambah Kategori"),
      PermissionOption("cat_edit", "Ubah Kategori"),
      PermissionOption("cat_delete", "Hapus Kategori")
    )
  ),
  PermissionGroup(
    title = "Produk",
    showSelectAll = true,
    options = listOf(
      PermissionOption("prod_view", "Lihat Produk"),
      PermissionOption("prod_add", "Tambah Produk"),
      PermissionOption("prod_edit", "Ubah Produk"),
      PermissionOption("prod_delete", "Hapus Produk"),
      PermissionOption("prod_toggle", "Aktif/NonAktifkan Produk"),
      PermissionOption("prod_copy", "Salin Produk")
    )
  ),
  PermissionGroup(
    title = "Paket Produk",
    showSelectAll = true,
    options = listOf(
      PermissionOption("pkg_view", "Lihat Paket Produk"),
      PermissionOption("pkg_add", "Tambah Paket Produk"),
      PermissionOption("pkg_edit", "Ubah Paket Produk"),
      PermissionOption("pkg_delete", "Hapus Paket Produk")
    )
  ),
  PermissionGroup(
    title = "Pelanggan & Member",
    showSelectAll = true,
    options = listOf(
      PermissionOption("cust_view", "Lihat Pelanggan & Member"),
      PermissionOption("cust_add", "Tambah Pelanggan & Member"),
      PermissionOption("cust_edit", "Ubah Pelanggan & Member"),
      PermissionOption("cust_delete", "Hapus Pelanggan"),
      PermissionOption("cust_member", "Kelola Status Member"),
      PermissionOption("cust_reward", "Klaim & Pakai Reward")
    )
  ),
  PermissionGroup(
    title = "Karyawan",
    showSelectAll = true,
    options = listOf(
      PermissionOption("emp_view", "Lihat Karyawan"),
      PermissionOption("emp_add", "Tambah Karyawan"),
      PermissionOption("emp_edit", "Ubah Karyawan & Hak Akses"),
      PermissionOption("emp_delete", "Hapus Karyawan")
    )
  ),
  PermissionGroup(
    title = "Promo",
    showSelectAll = true,
    options = listOf(
      PermissionOption("promo_view", "Lihat Promo"),
      PermissionOption("promo_add", "Tambah Promo"),
      PermissionOption("promo_edit", "Ubah Promo"),
      PermissionOption("promo_delete", "Hapus Promo"),
      PermissionOption("promo_toggle", "Aktif/NonAktifkan Promo")
    )
  ),
  PermissionGroup(
    title = "Buku Kas",
    showSelectAll = true,
    options = listOf(
      PermissionOption("cb_view", "Lihat Buku Kas"),
      PermissionOption("cb_add", "Tambah Buku Kas"),
      PermissionOption("cb_edit", "Ubah Buku Kas"),
      PermissionOption("cb_delete", "Hapus Buku Kas")
    )
  ),
  PermissionGroup(
    title = "Pemasukan",
    showSelectAll = true,
    options = listOf(
      PermissionOption("inc_view", "Lihat Pemasukan"),
      PermissionOption("inc_add", "Tambah Pemasukan"),
      PermissionOption("inc_edit", "Ubah Pemasukan"),
      PermissionOption("inc_delete", "Hapus Pemasukan")
    )
  ),
  PermissionGroup(
    title = "Pengeluaran",
    showSelectAll = true,
    options = listOf(
      PermissionOption("exp_view", "Lihat Pengeluaran"),
      PermissionOption("exp_add", "Tambah Pengeluaran"),
      PermissionOption("exp_edit", "Ubah Pengeluaran"),
      PermissionOption("exp_delete", "Hapus Pengeluaran")
    )
  ),
  PermissionGroup(
    title = "Transaksi",
    showSelectAll = true,
    singleColumn = true,
    options = listOf(
      PermissionOption("trx_view", "Lihat Transaksi"),
      PermissionOption("trx_add", "Tambah Transaksi"),
      PermissionOption("trx_pick_time", "Pilih Waktu Transaksi (Booking)"),
      PermissionOption("trx_edit", "Ubah Transaksi"),
      PermissionOption("trx_pay", "Lunasi Pembayaran Transaksi"),
      PermissionOption("trx_complete", "Selesaikan Sewa / Transaksi"),
      PermissionOption("trx_extend", "Perpanjang Sewa"),
      PermissionOption("trx_cancel", "Batalkan Transaksi / Booking"),
      PermissionOption("trx_delete", "Hapus Transaksi"),
      PermissionOption("trx_share_wa", "Kirim Struk & Invoice via WA"),
      PermissionOption("trx_discount", "Gunakan Diskon & Promo Transaksi"),
      PermissionOption("trx_reward", "Pakai Voucher Reward Member di Transaksi"),
      PermissionOption("trx_prod_add", "Tambah Produk pada Transaksi"),
      PermissionOption("trx_prod_edit", "Ubah Produk pada Transaksi"),
      PermissionOption("trx_prod_delete", "Hapus Produk pada Detail Transaksi"),
      PermissionOption("trx_pkg_add", "Tambah Paket Produk pada Transaksi"),
      PermissionOption("trx_pkg_edit", "Ubah Paket Produk pada Transaksi"),
      PermissionOption("trx_pkg_delete", "Hapus Paket Produk pada Detail Transaksi"),
      PermissionOption("trx_fee_add", "Tambah Biaya Tambahan pada Transaksi"),
      PermissionOption("trx_fee_edit", "Ubah Biaya Tambahan pada Detail Transaksi"),
      PermissionOption("trx_fee_delete", "Hapus Biaya Tambahan pada Detail Transaksi")
    )
  ),
  PermissionGroup(
    title = "Laporan",
    showSelectAll = true,
    singleColumn = true,
    options = listOf(
      PermissionOption("rep_trx", "Lihat Laporan Transaksi"),
      PermissionOption("rep_payment", "Lihat Laporan Pembayaran Transaksi"),
      PermissionOption("rep_method", "Lihat Laporan Metode Pembayaran"),
      PermissionOption("rep_cancel", "Lihat Laporan Pembatalan Transaksi"),
      PermissionOption("rep_deleted", "Lihat Laporan Yang Dihapus"),
      PermissionOption("rep_pkg_rent", "Lihat Laporan Penyewaan Paket Produk"),
      PermissionOption("rep_prod_rent", "Lihat Laporan Penyewaan Produk"),
      PermissionOption("rep_prod_sale", "Lihat Laporan Penjualan Produk"),
      PermissionOption("rep_late", "Lihat Laporan Pengembalian Terlambat"),
      PermissionOption("rep_cust", "Lihat Laporan Pelanggan"),
      PermissionOption("rep_promo", "Lihat Laporan Promo"),
      PermissionOption("rep_cashbook", "Lihat Laporan Buku Kas"),
      PermissionOption("rep_income", "Lihat Laporan Pemasukan"),
      PermissionOption("rep_expense", "Lihat Laporan Pengeluaran"),
      PermissionOption("rep_pnl", "Lihat Laporan Laba Rugi"),
      PermissionOption("rep_export", "Export / Bagikan Laporan")
    )
  ),
  PermissionGroup(
    title = "Pengaturan Akun & Usaha",
    showSelectAll = true,
    singleColumn = true,
    options = listOf(
      PermissionOption("biz_edit", "Ubah Data Usaha"),
      PermissionOption("printer_edit", "Pengaturan Printer"),
      PermissionOption("receipt_edit", "Atur Struk & Invoice"),
      PermissionOption("payment_edit", "Metode Pembayaran Aktif"),
      PermissionOption("reward_edit", "Pengaturan Reward Member"),
      PermissionOption("hours_edit", "Jam Operasional"),
      PermissionOption("backup_manage", "Backup & Pemulihan")
    )
  )
)

fun sha256Hex(raw: String): String = hashPasswordSha256(raw)

@Composable
fun EmployeePermissionsStepScreen(
  isEditing: Boolean,
  selectedPermissions: Set<String>,
  onUpdatePermissions: (Set<String>) -> Unit,
  onPrevious: () -> Unit,
  onSave: () -> Unit
) {
  BackHandler { onPrevious() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(
      title = if (isEditing) "Ubah Karyawan" else "Tambah Karyawan",
      onBack = onPrevious
    )

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
      Text(
        text = "Hak Akses",
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 12.dp)
      )

      ALL_EMPLOYEE_PERMISSION_GROUPS.forEachIndexed { idx, group ->
        val groupKeys = group.options.map { it.key }.toSet()
        val allChecked = groupKeys.isNotEmpty() && groupKeys.all { it in selectedPermissions }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = group.title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
          )
          if (group.showSelectAll) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clickable {
                  val next = selectedPermissions.toMutableSet()
                  if (allChecked) next.removeAll(groupKeys) else next.addAll(groupKeys)
                  onUpdatePermissions(next)
                }
                .padding(4.dp)
            ) {
              Checkbox(
                checked = allChecked,
                onCheckedChange = { checked ->
                  val next = selectedPermissions.toMutableSet()
                  if (checked) next.addAll(groupKeys) else next.removeAll(groupKeys)
                  onUpdatePermissions(next)
                },
                colors = CheckboxDefaults.colors(
                  checkedColor = BurgundyPrimary,
                  checkmarkColor = Color.White
                ),
                modifier = Modifier.size(22.dp)
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = if (allChecked) "Hapus" else "Semua",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
              )
            }
          }
        }

        if (group.singleColumn) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            group.options.forEach { option ->
              PermissionCheckboxItem(
                label = option.label,
                checked = option.key in selectedPermissions,
                onToggle = { checked ->
                  val next = selectedPermissions.toMutableSet()
                  if (checked) next.add(option.key) else next.remove(option.key)
                  onUpdatePermissions(next)
                },
                modifier = Modifier.fillMaxWidth()
              )
            }
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            group.options.chunked(2).forEach { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                pair.forEach { option ->
                  PermissionCheckboxItem(
                    label = option.label,
                    checked = option.key in selectedPermissions,
                    onToggle = { checked ->
                      val next = selectedPermissions.toMutableSet()
                      if (checked) next.add(option.key) else next.remove(option.key)
                      onUpdatePermissions(next)
                    },
                    modifier = Modifier.weight(1f)
                  )
                }
                if (pair.size == 1) {
                  Spacer(Modifier.weight(1f))
                }
              }
            }
          }
        }

        if (idx < ALL_EMPLOYEE_PERMISSION_GROUPS.lastIndex) {
          Spacer(Modifier.height(8.dp))
          HorizontalDivider(color = DividerLight)
          Spacer(Modifier.height(10.dp))
        }
      }
      Spacer(Modifier.height(16.dp))
    }

    Surface(color = SurfaceWhite, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        RentTapOutlinedButton(
          text = "Sebelumnya",
          onClick = onPrevious,
          modifier = Modifier.weight(1f),
          tag = "btn_emp_prev"
        )
        RentTapPrimaryButton(
          text = "Simpan",
          onClick = onSave,
          modifier = Modifier.weight(1f),
          tag = "btn_emp_save_permissions"
        )
      }
    }
  }
}

@Composable
private fun PermissionCheckboxItem(
  label: String,
  checked: Boolean,
  onToggle: (Boolean) -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .clickable { onToggle(!checked) }
      .padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Checkbox(
      checked = checked,
      onCheckedChange = onToggle,
      colors = CheckboxDefaults.colors(
        checkedColor = BurgundyPrimary,
        checkmarkColor = Color.White
      ),
      modifier = Modifier.size(22.dp)
    )
    Spacer(Modifier.width(8.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = TextPrimary
    )
  }
}
