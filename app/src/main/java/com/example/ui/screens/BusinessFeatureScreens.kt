package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CashEntry
import com.example.data.model.Cashbook
import com.example.data.model.PackageComponentItem
import com.example.data.model.ProductPackage
import com.example.data.model.Promo
import com.example.data.model.hasAnyPermission
import com.example.data.model.hasPermission
import com.example.ui.components.RentTapDropdownSelector
import com.example.ui.components.RentTapEmptyState
import com.example.ui.components.RentTapFieldLabel
import com.example.ui.components.RentTapPrimaryButton
import com.example.ui.components.RentTapTextField
import com.example.ui.components.RentTapTopBar
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatShortDateTime
import com.example.ui.state.RentTapViewModel
import com.example.ui.state.RentTapWorkspaceState
import com.example.ui.theme.BadgeProGreen
import com.example.ui.theme.BurgundyLight
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DestructiveRed
import com.example.ui.theme.DividerLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaketProdukScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val operator = workspace.activeOperator
  val canAdd = operator.hasPermission("pkg_add")
  val canEdit = operator.hasPermission("pkg_edit")
  val canDelete = operator.hasPermission("pkg_delete")
  var editingPkg by remember { mutableStateOf<ProductPackage?>(null) }
  var showAddSheet by remember { mutableStateOf(false) }
  var deletingPkg by remember { mutableStateOf<ProductPackage?>(null) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = "Paket Produk", onBack = onBack)

    if (workspace.packages.isEmpty()) {
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        RentTapEmptyState(icon = Icons.Outlined.Layers, message = "Paket Produk Kosong")
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        itemsIndexed(workspace.packages, key = { idx, pkg -> "${pkg.id}_$idx" }) { _, pkg ->
          Surface(
            onClick = { if (canEdit) editingPkg = pkg },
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
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Text(pkg.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    StatusPillBadge(
                      text = if (pkg.available) "Tersedia" else "Nonaktif",
                      color = if (pkg.available) BadgeProGreen else TextMuted
                    )
                  }
                  Text(
                    text = "${formatRupiah(pkg.price)} / ${pkg.duration.coerceAtLeast(1L)} ${pkg.rentUnit}",
                    style = MaterialTheme.typography.titleSmall,
                    color = BurgundyPrimary
                  )
                }
                if (canEdit || canDelete) {
                  Row {
                    if (canEdit) {
                      IconButton(onClick = { editingPkg = pkg }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Ubah paket", tint = TextSecondary)
                      }
                    }
                    if (canDelete) {
                      IconButton(onClick = { deletingPkg = pkg }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus paket", tint = DestructiveRed)
                      }
                    }
                  }
                }
              }
              val isiSummary = when {
                pkg.items.isNotEmpty() -> pkg.items.joinToString(", ") { "${it.quantity}x ${it.productName}" }
                pkg.itemNames.isNotEmpty() -> pkg.itemNames.joinToString(", ")
                else -> ""
              }
              if (isiSummary.isNotBlank()) {
                Text(
                  text = "Isi Paket: $isiSummary",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary
                )
              }
              if (pkg.description.isNotBlank()) {
                Text(pkg.description, style = MaterialTheme.typography.bodySmall, color = TextMuted)
              }
            }
          }
        }
      }
    }

    if (canAdd) {
      Surface(color = SurfaceWhite, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(16.dp)
        ) {
          RentTapPrimaryButton(
            text = "Tambah Paket Produk",
            onClick = { showAddSheet = true },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_add_package"
          )
        }
      }
    }
  }

  if ((showAddSheet && canAdd) || (editingPkg != null && canEdit)) {
    val current = editingPkg
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(current) { mutableStateOf(current?.name ?: "") }
    var priceText by remember(current) { mutableStateOf(current?.price?.takeIf { it > 0L }?.toString() ?: "") }
    var durationText by remember(current) { mutableStateOf((current?.duration ?: 1L).coerceAtLeast(1L).toString()) }
    var rentUnit by remember(current) { mutableStateOf(current?.rentUnit ?: "Hari") }
    var description by remember(current) { mutableStateOf(current?.description ?: "") }
    var available by remember(current) { mutableStateOf(current?.available ?: true) }
    var prodSearch by remember(current) { mutableStateOf("") }
    val selectedComponentQty = remember(current) {
      mutableStateMapOf<String, Long>().apply {
        if (current != null) {
          if (current.items.isNotEmpty()) {
            current.items.forEach { comp ->
              val pid = comp.productId.ifBlank {
                workspace.products.find { it.name.equals(comp.productName, ignoreCase = true) }?.id.orEmpty()
              }
              if (pid.isNotBlank()) {
                this[pid] = comp.quantity.coerceAtLeast(1L)
              }
            }
          } else {
            current.itemNames.forEach { rawName ->
              val prod = workspace.products.find {
                rawName.contains(it.name, ignoreCase = true) || it.name.equals(rawName, ignoreCase = true)
              }
              if (prod != null) {
                this[prod.id] = 1L
              }
            }
          }
        }
      }
    }
    val customItemNames = remember(current) {
      mutableStateListOf<String>().apply {
        if (current != null && current.items.isEmpty()) {
          current.itemNames.forEach { rawName ->
            val matched = workspace.products.any {
              rawName.contains(it.name, ignoreCase = true) || it.name.equals(rawName, ignoreCase = true)
            }
            if (!matched) add(rawName)
          }
        }
      }
    }
    var customItemName by remember { mutableStateOf("") }

    ModalBottomSheet(
      onDismissRequest = {
        showAddSheet = false
        editingPkg = null
      },
      sheetState = sheetState,
      containerColor = SurfaceWhite
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
      ) {
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        Text(
          text = if (current == null) "Tambah Paket Produk" else "Ubah Paket Produk",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
          modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Column {
          RentTapFieldLabel("Nama Paket")
          RentTapTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = "Contoh: Paket Camp 2 Orang (3H2M)"
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Column(modifier = Modifier.weight(1.4f)) {
            RentTapFieldLabel("Harga Paket (Rp)")
            RentTapTextField(
              value = priceText,
              onValueChange = { s -> priceText = s.filter { it.isDigit() } },
              placeholder = "0",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
          }
          Column(modifier = Modifier.weight(0.8f)) {
            RentTapFieldLabel("Durasi")
            RentTapTextField(
              value = durationText,
              onValueChange = { s -> durationText = s.filter { it.isDigit() } },
              placeholder = "1",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
          }
        }

        Column {
          RentTapFieldLabel("Satuan Penyewaan")
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
          ) {
            listOf("Menit", "Jam", "Hari", "Pekan", "Bulan").forEach { unit ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .clickable { rentUnit = unit }
                  .padding(end = 8.dp)
              ) {
                RadioButton(
                  selected = rentUnit == unit,
                  onClick = { rentUnit = unit },
                  colors = RadioButtonDefaults.colors(selectedColor = BurgundyPrimary)
                )
                Text(unit, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
              }
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          RentTapFieldLabel("Pilih Produk dalam Paket (${selectedComponentQty.size} dipilih)")
          RentTapTextField(
            value = prodSearch,
            onValueChange = { prodSearch = it },
            placeholder = "Cari produk untuk paket...",
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) }
          )
          val filteredProds = workspace.products.filter {
            it.forRent && (prodSearch.isBlank() || it.name.contains(prodSearch, ignoreCase = true))
          }
          filteredProds.forEach { prod ->
            val currentQty = selectedComponentQty[prod.id] ?: 0L
            val checked = currentQty > 0L
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (checked) BurgundyLight.copy(alpha = 0.35f) else SurfaceWhite,
              border = BorderStroke(1.dp, if (checked) BurgundyPrimary else CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    if (checked) {
                      selectedComponentQty.remove(prod.id)
                    } else {
                      selectedComponentQty[prod.id] = 1L
                    }
                  }
                  .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Checkbox(
                  checked = checked,
                  onCheckedChange = { isChecked ->
                    if (isChecked) {
                      selectedComponentQty[prod.id] = (selectedComponentQty[prod.id] ?: 0L).coerceAtLeast(1L)
                    } else {
                      selectedComponentQty.remove(prod.id)
                    }
                  },
                  colors = CheckboxDefaults.colors(checkedColor = BurgundyPrimary)
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(prod.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                  Text(
                    text = if (prod.useStock) "Stok: ${prod.stock}" else "Tanpa batas stok",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                  )
                }
                if (checked) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                      onClick = {
                        if (currentQty > 1L) {
                          selectedComponentQty[prod.id] = currentQty - 1L
                        } else {
                          selectedComponentQty.remove(prod.id)
                        }
                      },
                      modifier = Modifier.size(36.dp)
                    ) {
                      Icon(Icons.Default.Remove, contentDescription = "Kurangi qty", tint = TextPrimary)
                    }
                    Text(
                      text = "${currentQty}x",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = BurgundyPrimary,
                      modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(
                      onClick = { selectedComponentQty[prod.id] = currentQty + 1L },
                      modifier = Modifier.size(36.dp)
                    ) {
                      Icon(Icons.Default.Add, contentDescription = "Tambah qty", tint = BurgundyPrimary)
                    }
                  }
                }
              }
            }
          }

          if (customItemNames.isNotEmpty()) {
            customItemNames.forEachIndexed { idx, label ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("• $label", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                TextButton(onClick = { if (idx in customItemNames.indices) customItemNames.removeAt(idx) }) {
                  Text("Hapus", color = DestructiveRed)
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            RentTapTextField(
              value = customItemName,
              onValueChange = { customItemName = it },
              placeholder = "Tambah catatan item lainnya...",
              modifier = Modifier.weight(1f)
            )
            TextButton(onClick = {
              val trimmed = customItemName.trim()
              if (trimmed.isNotBlank() && trimmed !in customItemNames) {
                customItemNames.add(trimmed)
                customItemName = ""
              }
            }) {
              Text("Tambah", color = BurgundyPrimary)
            }
          }
        }

        Column {
          RentTapFieldLabel("Deskripsi (Opsional)")
          RentTapTextField(
            value = description,
            onValueChange = { description = it },
            placeholder = "Keterangan paket"
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Paket Tersedia", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
          Switch(
            checked = available,
            onCheckedChange = { available = it },
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BurgundyPrimary)
          )
        }

        }
        HorizontalDivider(color = DividerLight)
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
          RentTapPrimaryButton(
            text = "Simpan",
            onClick = {
              if (name.isBlank()) {
                viewModel.emitMessage("Nama paket wajib diisi")
                return@RentTapPrimaryButton
              }
              val componentList = selectedComponentQty.entries.mapNotNull { (pid, qty) ->
                val prod = workspace.products.find { it.id == pid } ?: return@mapNotNull null
                PackageComponentItem(
                  productId = prod.id,
                  productName = prod.name,
                  quantity = qty.coerceAtLeast(1L)
                )
              }
              val displayNames = componentList.map { "${it.quantity}x ${it.productName}" } + customItemNames.toList()
              val parsedDuration = (durationText.toLongOrNull() ?: 1L).coerceAtLeast(1L)
              viewModel.savePackage(
                ProductPackage(
                  id = current?.id ?: "",
                  name = name.trim(),
                  description = description.trim(),
                  price = priceText.toLongOrNull() ?: 0L,
                  duration = parsedDuration,
                  rentUnit = rentUnit,
                  itemNames = displayNames,
                  items = componentList,
                  available = available
                )
              ) {
                showAddSheet = false
                editingPkg = null
              }
            },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_save_package"
          )
        }
      }
    }
  }

  deletingPkg?.let { target ->
    AlertDialog(
      onDismissRequest = { deletingPkg = null },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Hapus Paket Produk?") },
      text = { Text("Paket \"${target.name}\" akan dihapus.") },
      confirmButton = {
        TextButton(onClick = {
          viewModel.deletePackage(target.id)
          deletingPkg = null
        }) { Text("Hapus", color = DestructiveRed) }
      },
      dismissButton = {
        TextButton(onClick = { deletingPkg = null }) { Text("Batal", color = TextSecondary) }
      }
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromoScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val operator = workspace.activeOperator
  val canAdd = operator.hasPermission("promo_add")
  val canEdit = operator.hasPermission("promo_edit")
  val canToggle = operator.hasAnyPermission("promo_toggle", "promo_edit")
  val canDelete = operator.hasPermission("promo_delete")
  var editingPromo by remember { mutableStateOf<Promo?>(null) }
  var showAddSheet by remember { mutableStateOf(false) }
  var deletingPromo by remember { mutableStateOf<Promo?>(null) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = "Promo & Diskon", onBack = onBack)

    if (workspace.promos.isEmpty()) {
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        RentTapEmptyState(icon = Icons.Outlined.Percent, message = "Promo Kosong")
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        itemsIndexed(workspace.promos, key = { idx, promo -> "${promo.id}_$idx" }) { _, promo ->
          Surface(
            onClick = { if (canEdit) editingPromo = promo },
            shape = RoundedCornerShape(10.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Surface(
                    color = BurgundyLight,
                    shape = RoundedCornerShape(6.dp)
                  ) {
                    Text(
                      text = promo.code,
                      style = MaterialTheme.typography.labelMedium,
                      color = BurgundyPrimary,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                  }
                  StatusPillBadge(
                    text = if (promo.active) "Aktif" else "Nonaktif",
                    color = if (promo.active) BadgeProGreen else TextMuted
                  )
                }
                Text(promo.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                val discountLabel = if (promo.discountType == "Persentase") {
                  "Diskon ${promo.discountValue}%"
                } else {
                  "Potongan ${formatRupiah(promo.discountValue)}"
                }
                Text(discountLabel, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                val metaParts = listOfNotNull(
                  promo.minTransaction.takeIf { it > 0L }?.let { "Min. ${formatRupiah(it)}" },
                  "Transaksi: ${promo.transactionScopeLabel()}",
                  "Berlaku: ${promo.customerScopeLabel()}"
                )
                if (metaParts.isNotEmpty()) {
                  Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = BurgundyPrimary
                  )
                }
                if (promo.description.isNotBlank()) {
                  Text(promo.description, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
              }
              Switch(
                checked = promo.active,
                enabled = canToggle,
                onCheckedChange = { checked ->
                  if (canToggle) {
                    viewModel.savePromo(promo.copy(active = checked))
                  }
                },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BurgundyPrimary)
              )
              if (canDelete) {
                IconButton(onClick = { deletingPromo = promo }, modifier = Modifier.size(48.dp)) {
                  Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus promo", tint = DestructiveRed)
                }
              }
            }
          }
        }
      }
    }

    if (canAdd) {
      Surface(color = SurfaceWhite, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(16.dp)
        ) {
          RentTapPrimaryButton(
            text = "Tambah Promo",
            onClick = { showAddSheet = true },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_add_promo"
          )
        }
      }
    }
  }

  if ((showAddSheet && canAdd) || (editingPromo != null && canEdit)) {
    val current = editingPromo
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var code by remember(current) { mutableStateOf(current?.code ?: "") }
    var name by remember(current) { mutableStateOf(current?.name ?: "") }
    var discountType by remember(current) { mutableStateOf(current?.discountType ?: "Nominal") }
    var valueText by remember(current) { mutableStateOf(current?.discountValue?.takeIf { it > 0L }?.toString() ?: "") }
    var minTrxText by remember(current) { mutableStateOf(current?.minTransaction?.takeIf { it > 0L }?.toString() ?: "") }
    var applyToRent by remember(current) { mutableStateOf(current?.effectiveApplyToRent() ?: true) }
    var applyToSale by remember(current) { mutableStateOf(current?.effectiveApplyToSale() ?: true) }
    var applyToMember by remember(current) { mutableStateOf(current?.effectiveApplyToMember() ?: true) }
    var applyToNewCustomer by remember(current) { mutableStateOf(current?.effectiveApplyToNewCustomer() ?: true) }
    var description by remember(current) { mutableStateOf(current?.description ?: "") }
    var active by remember(current) { mutableStateOf(current?.active ?: true) }

    ModalBottomSheet(
      onDismissRequest = {
        showAddSheet = false
        editingPromo = null
      },
      sheetState = sheetState,
      containerColor = SurfaceWhite
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
      ) {
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        Text(
          text = if (current == null) "Tambah Promo" else "Ubah Promo",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
          modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Column {
          RentTapFieldLabel("Kode Promo")
          RentTapTextField(
            value = code,
            onValueChange = { code = it.uppercase().take(40) },
            placeholder = "Cth: WEEKEND10"
          )
        }

        Column {
          RentTapFieldLabel("Nama Promo")
          RentTapTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = "Diskon Sewa Akhir Pekan"
          )
        }

        Column {
          RentTapFieldLabel("Jenis Potongan")
          Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("Nominal", "Persentase").forEach { type ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { discountType = type }
              ) {
                RadioButton(
                  selected = discountType == type,
                  onClick = { discountType = type },
                  colors = RadioButtonDefaults.colors(selectedColor = BurgundyPrimary)
                )
                Text(type, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
              }
            }
          }
        }

        Column {
          RentTapFieldLabel(if (discountType == "Persentase") "Nilai Diskon (%)" else "Nominal Diskon (Rp)")
          RentTapTextField(
            value = valueText,
            onValueChange = { s -> valueText = s.filter { it.isDigit() } },
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
          )
        }

        Column {
          RentTapFieldLabel("Minimal Transaksi (Rp)")
          RentTapTextField(
            value = minTrxText,
            onValueChange = { s -> minTrxText = s.filter { it.isDigit() } },
            placeholder = "0 (tanpa minimal)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          RentTapFieldLabel("Transaksi")
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { applyToRent = !applyToRent }
                .padding(end = 8.dp)
            ) {
              Checkbox(
                checked = applyToRent,
                onCheckedChange = { applyToRent = it },
                colors = CheckboxDefaults.colors(checkedColor = BurgundyPrimary)
              )
              Text("Sewa", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { applyToSale = !applyToSale }
                .padding(end = 8.dp)
            ) {
              Checkbox(
                checked = applyToSale,
                onCheckedChange = { applyToSale = it },
                colors = CheckboxDefaults.colors(checkedColor = BurgundyPrimary)
              )
              Text("Jual", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          RentTapFieldLabel("Berlaku Untuk")
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { applyToMember = !applyToMember }
                .padding(end = 8.dp)
            ) {
              Checkbox(
                checked = applyToMember,
                onCheckedChange = { applyToMember = it },
                colors = CheckboxDefaults.colors(checkedColor = BurgundyPrimary)
              )
              Text("Member", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { applyToNewCustomer = !applyToNewCustomer }
                .padding(end = 8.dp)
            ) {
              Checkbox(
                checked = applyToNewCustomer,
                onCheckedChange = { applyToNewCustomer = it },
                colors = CheckboxDefaults.colors(checkedColor = BurgundyPrimary)
              )
              Text("Pelanggan Baru", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
          }
        }

        Column {
          RentTapFieldLabel("Deskripsi / Syarat Promo (Opsional)")
          RentTapTextField(
            value = description,
            onValueChange = { description = it },
            placeholder = "Cth: Upload story tag IG toko",
            singleLine = false,
            minLines = 2
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Aktifkan Promo", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
          Switch(
            checked = active,
            onCheckedChange = { active = it },
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BurgundyPrimary)
          )
        }

        }
        HorizontalDivider(color = DividerLight)
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
          RentTapPrimaryButton(
            text = "Simpan",
            onClick = {
              if (code.isBlank() || name.isBlank()) {
                viewModel.emitMessage("Kode dan nama promo wajib diisi")
                return@RentTapPrimaryButton
              }
              if (!applyToRent && !applyToSale) {
                viewModel.emitMessage("Pilih minimal satu transaksi (Sewa atau Jual)")
                return@RentTapPrimaryButton
              }
              if (!applyToMember && !applyToNewCustomer) {
                viewModel.emitMessage("Pilih minimal satu target pelanggan (Member atau Pelanggan Baru)")
                return@RentTapPrimaryButton
              }
              val parsedVal = (valueText.toLongOrNull() ?: 0L).let {
                if (discountType == "Persentase") it.coerceIn(0L, 100L) else it
              }
              val txScope = when {
                applyToRent && applyToSale -> "Sewa & Jual"
                applyToRent -> "Sewa"
                else -> "Jual"
              }
              val targetScope = when {
                applyToMember && applyToNewCustomer -> "Semua"
                applyToMember -> "Member"
                else -> "Pelanggan Baru"
              }
              viewModel.savePromo(
                Promo(
                  id = current?.id ?: "",
                  code = code.trim().uppercase(),
                  name = name.trim(),
                  discountType = discountType,
                  discountValue = parsedVal,
                  minTransaction = minTrxText.toLongOrNull() ?: 0L,
                  transactionScope = txScope,
                  applyToRent = applyToRent,
                  applyToSale = applyToSale,
                  applyToMember = applyToMember,
                  applyToNewCustomer = applyToNewCustomer,
                  followerRequirement = "",
                  appliesTo = targetScope,
                  description = description.trim(),
                  active = active
                )
              ) {
                showAddSheet = false
                editingPromo = null
              }
            },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_save_promo"
          )
        }
      }
    }
  }

  deletingPromo?.let { target ->
    AlertDialog(
      onDismissRequest = { deletingPromo = null },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Hapus Promo?") },
      text = { Text("Promo \"${target.code}\" akan dihapus.") },
      confirmButton = {
        TextButton(onClick = {
          viewModel.deletePromo(target.id)
          deletingPromo = null
        }) { Text("Hapus", color = DestructiveRed) }
      },
      dismissButton = {
        TextButton(onClick = { deletingPromo = null }) { Text("Batal", color = TextSecondary) }
      }
    )
  }
}

@Composable
fun BukuKasScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val operator = workspace.activeOperator
  val canAdd = operator.hasPermission("cb_add")
  val canEdit = operator.hasPermission("cb_edit")
  val canDelete = operator.hasPermission("cb_delete")
  var editingBook by remember { mutableStateOf<Cashbook?>(null) }
  var showAddDialog by remember { mutableStateOf(false) }
  var deletingBook by remember { mutableStateOf<Cashbook?>(null) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = "Buku Kas", onBack = onBack)

    if (workspace.cashbooks.isEmpty()) {
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        RentTapEmptyState(icon = Icons.Outlined.MenuBook, message = "Buku Kas Kosong")
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        itemsIndexed(workspace.cashbooks, key = { idx, book -> "${book.id}_$idx" }) { _, book ->
          val trxIncome = workspace.transactions
            .filter {
              it.transactionStatus != "Dibatalkan" &&
                (it.cashbookId == book.id || (it.cashbookId.isBlank() && book.name == "Kas Utama"))
            }
            .sumOf { it.paidAmount }
          val manualIncome = workspace.cashEntries
            .filter { it.entryType == "Pemasukan" && (it.cashbookId == book.id || (it.cashbookId.isBlank() && book.name == "Kas Utama")) }
            .sumOf { it.amount }
          val manualExpense = workspace.cashEntries
            .filter { it.entryType == "Pengeluaran" && (it.cashbookId == book.id || (it.cashbookId.isBlank() && book.name == "Kas Utama")) }
            .sumOf { it.amount }
          val currentBalance = book.balance + trxIncome + manualIncome - manualExpense

          Surface(
            onClick = { if (canEdit) editingBook = book },
            shape = RoundedCornerShape(12.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(book.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                  if (book.notes.isNotBlank()) {
                    Text(book.notes, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                  }
                }
                if (canEdit || canDelete) {
                  Row {
                    if (canEdit) {
                      IconButton(onClick = { editingBook = book }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Ubah buku kas", tint = TextSecondary)
                      }
                    }
                    if (canDelete) {
                      IconButton(onClick = { deletingBook = book }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus buku kas", tint = DestructiveRed)
                      }
                    }
                  }
                }
              }
              HorizontalDivider(color = DividerLight)
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Saldo Awal", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(formatRupiah(book.balance), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total Kas Masuk", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(formatRupiah(trxIncome + manualIncome), style = MaterialTheme.typography.bodyMedium, color = BadgeProGreen)
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total Pengeluaran", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(formatRupiah(manualExpense), style = MaterialTheme.typography.bodyMedium, color = DestructiveRed)
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Saldo Saat Ini", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(formatRupiah(currentBalance), style = MaterialTheme.typography.titleMedium, color = BurgundyPrimary)
              }
            }
          }
        }
      }
    }

    if (canAdd) {
      Surface(color = SurfaceWhite, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(16.dp)
        ) {
          RentTapPrimaryButton(
            text = "Tambah Buku Kas",
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_add_cashbook"
          )
        }
      }
    }
  }

  if ((showAddDialog && canAdd) || (editingBook != null && canEdit)) {
    val current = editingBook
    var name by remember(current) { mutableStateOf(current?.name ?: "") }
    var balanceText by remember(current) { mutableStateOf(current?.balance?.toString() ?: "0") }
    var notes by remember(current) { mutableStateOf(current?.notes ?: "") }

    AlertDialog(
      onDismissRequest = {
        showAddDialog = false
        editingBook = null
      },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = {
        Text(
          text = if (current == null) "Tambah Buku Kas" else "Ubah Buku Kas",
          style = MaterialTheme.typography.titleMedium
        )
      },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          RentTapFieldLabel("Nama Buku Kas")
          RentTapTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = "Cth: Kas Utama / Rekening BCA"
          )
          RentTapFieldLabel("Saldo Awal (Rp)")
          RentTapTextField(
            value = balanceText,
            onValueChange = { s -> balanceText = s.filter { it.isDigit() } },
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
          )
          RentTapFieldLabel("Catatan (Opsional)")
          RentTapTextField(
            value = notes,
            onValueChange = { notes = it },
            placeholder = "Catatan buku kas"
          )
        }
      },
      confirmButton = {
        TextButton(onClick = {
          if (name.isBlank()) {
            viewModel.emitMessage("Nama buku kas wajib diisi")
            return@TextButton
          }
          viewModel.saveCashbook(
            Cashbook(
              id = current?.id ?: "",
              name = name.trim(),
              balance = balanceText.toLongOrNull() ?: 0L,
              notes = notes.trim()
            )
          ) {
            showAddDialog = false
            editingBook = null
          }
        }) { Text("Simpan", color = BurgundyPrimary) }
      },
      dismissButton = {
        TextButton(onClick = {
          showAddDialog = false
          editingBook = null
        }) { Text("Batal", color = TextSecondary) }
      }
    )
  }

  deletingBook?.let { target ->
    AlertDialog(
      onDismissRequest = { deletingBook = null },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Hapus Buku Kas?") },
      text = { Text("Buku kas \"${target.name}\" akan dihapus.") },
      confirmButton = {
        TextButton(onClick = {
          viewModel.deleteCashbook(target.id)
          deletingBook = null
        }) { Text("Hapus", color = DestructiveRed) }
      },
      dismissButton = {
        TextButton(onClick = { deletingBook = null }) { Text("Batal", color = TextSecondary) }
      }
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasFlowScreen(
  entryType: String,
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val isIncome = entryType == "Pemasukan"
  val operator = workspace.activeOperator
  val permPrefix = if (isIncome) "inc" else "exp"
  val canAdd = operator.hasPermission("${permPrefix}_add")
  val canEdit = operator.hasPermission("${permPrefix}_edit")
  val canDelete = operator.hasPermission("${permPrefix}_delete")
  var editingEntry by remember { mutableStateOf<CashEntry?>(null) }
  var showAddSheet by remember { mutableStateOf(false) }
  var deletingEntry by remember { mutableStateOf<CashEntry?>(null) }

  val filteredEntries = remember(workspace.cashEntries, entryType) {
    workspace.cashEntries.filter { it.entryType == entryType }
  }
  val manualTotal = remember(filteredEntries) { filteredEntries.sumOf { it.amount } }
  val transactionIncomeTotal = remember(workspace.transactions, isIncome) {
    if (isIncome) {
      workspace.transactions
        .filter { it.transactionStatus != "Dibatalkan" }
        .sumOf { it.paidAmount }
    } else {
      0L
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = entryType, onBack = onBack)

    // Summary header card
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = BurgundyLight,
      border = BorderStroke(1.dp, BurgundyPrimary.copy(alpha = 0.2f)),
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Text(
          text = if (isIncome) "Total Pemasukan Tercatat" else "Total Pengeluaran Tercatat",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )
        Text(
          text = formatRupiah(manualTotal + transactionIncomeTotal),
          style = MaterialTheme.typography.headlineSmall,
          color = if (isIncome) BurgundyPrimary else DestructiveRed,
          fontWeight = FontWeight.Bold
        )
        if (isIncome) {
          Text(
            text = "Transaksi: ${formatRupiah(transactionIncomeTotal)} • Catatan Kas: ${formatRupiah(manualTotal)}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }
      }
    }

    HorizontalDivider(color = DividerLight)

    if (filteredEntries.isEmpty()) {
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        RentTapEmptyState(
          icon = if (isIncome) Icons.Outlined.AccountBalanceWallet else Icons.Outlined.Payments,
          message = "Belum Ada Catatan $entryType"
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        itemsIndexed(filteredEntries, key = { idx, entry -> "${entry.id}_$idx" }) { _, entry ->
          Surface(
            onClick = { if (canEdit) editingEntry = entry },
            shape = RoundedCornerShape(10.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Text(entry.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(
                  text = buildString {
                    append(formatShortDateTime(entry.occurredAtMillis))
                    if (entry.cashbookName.isNotBlank()) append(" • ${entry.cashbookName}")
                    if (entry.category.isNotBlank()) append(" • ${entry.category}")
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary
                )
                if (entry.notes.isNotBlank()) {
                  Text(entry.notes, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
              }
              Text(
                text = formatRupiah(entry.amount),
                style = MaterialTheme.typography.titleSmall,
                color = if (isIncome) BadgeProGreen else DestructiveRed,
                fontWeight = FontWeight.Bold
              )
              if (canDelete) {
                IconButton(onClick = { deletingEntry = entry }, modifier = Modifier.size(48.dp)) {
                  Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus catatan", tint = DestructiveRed)
                }
              }
            }
          }
        }
      }
    }

    if (canAdd) {
      Surface(color = SurfaceWhite, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(16.dp)
        ) {
          RentTapPrimaryButton(
            text = "Tambah $entryType",
            onClick = { showAddSheet = true },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_add_cash_entry"
          )
        }
      }
    }
  }

  if ((showAddSheet && canAdd) || (editingEntry != null && canEdit)) {
    val current = editingEntry
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(current) { mutableStateOf(current?.title ?: "") }
    var amountText by remember(current) { mutableStateOf(current?.amount?.takeIf { it > 0L }?.toString() ?: "") }
    var category by remember(current) {
      mutableStateOf(current?.category ?: if (isIncome) "Modal / Lainnya" else "Operasional")
    }
    var notes by remember(current) { mutableStateOf(current?.notes ?: "") }
    val defaultBook = workspace.cashbooks.firstOrNull()
    var selectedBookId by remember(current, defaultBook) {
      mutableStateOf(current?.cashbookId?.ifBlank { defaultBook?.id ?: "" } ?: (defaultBook?.id ?: ""))
    }
    var selectedBookName by remember(current, defaultBook) {
      mutableStateOf(current?.cashbookName?.ifBlank { defaultBook?.name ?: "" } ?: (defaultBook?.name ?: ""))
    }
    var showBookMenu by remember { mutableStateOf(false) }

    ModalBottomSheet(
      onDismissRequest = {
        showAddSheet = false
        editingEntry = null
      },
      sheetState = sheetState,
      containerColor = SurfaceWhite
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
      ) {
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        Text(
          text = if (current == null) "Tambah $entryType" else "Ubah $entryType",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
          modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Column {
          RentTapFieldLabel("Judul")
          RentTapTextField(
            value = title,
            onValueChange = { title = it },
            placeholder = if (isIncome) "Cth: Tambah Modal" else "Cth: Beli Sabun Cuci Tenda"
          )
        }

        Column {
          RentTapFieldLabel("Nominal (Rp)")
          RentTapTextField(
            value = amountText,
            onValueChange = { s -> amountText = s.filter { it.isDigit() } },
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
          )
        }

        Column {
          RentTapFieldLabel("Buku Kas")
          Box {
            RentTapDropdownSelector(
              text = selectedBookName,
              placeholder = "Pilih Buku Kas",
              onClick = { showBookMenu = true }
            )
            DropdownMenu(
              expanded = showBookMenu,
              onDismissRequest = { showBookMenu = false },
              containerColor = SurfaceWhite
            ) {
              workspace.cashbooks.forEach { book ->
                DropdownMenuItem(
                  text = { Text(book.name) },
                  onClick = {
                    selectedBookId = book.id
                    selectedBookName = book.name
                    showBookMenu = false
                  }
                )
              }
            }
          }
        }

        Column {
          RentTapFieldLabel("Kategori")
          RentTapTextField(
            value = category,
            onValueChange = { category = it },
            placeholder = if (isIncome) "Modal / Lainnya" else "Operasional / Perawatan"
          )
        }

        Column {
          RentTapFieldLabel("Catatan (Opsional)")
          RentTapTextField(
            value = notes,
            onValueChange = { notes = it },
            placeholder = "Catatan tambahan"
          )
        }

        }
        HorizontalDivider(color = DividerLight)
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
          RentTapPrimaryButton(
            text = "Simpan",
            onClick = {
              val amount = amountText.toLongOrNull() ?: 0L
              if (title.isBlank() || amount <= 0L) {
                viewModel.emitMessage("Judul dan nominal wajib diisi")
                return@RentTapPrimaryButton
              }
              viewModel.saveCashEntry(
                CashEntry(
                  id = current?.id ?: "",
                  cashbookId = selectedBookId,
                  cashbookName = selectedBookName,
                  entryType = entryType,
                  title = title.trim(),
                  amount = amount,
                  category = category.trim(),
                  notes = notes.trim(),
                  occurredAtMillis = current?.occurredAtMillis ?: System.currentTimeMillis()
                )
              ) {
                showAddSheet = false
                editingEntry = null
              }
            },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_save_cash_entry"
          )
        }
      }
    }
  }

  deletingEntry?.let { target ->
    AlertDialog(
      onDismissRequest = { deletingEntry = null },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Hapus Catatan?") },
      text = { Text("Catatan \"${target.title}\" akan dihapus.") },
      confirmButton = {
        TextButton(onClick = {
          viewModel.deleteCashEntry(target.id)
          deletingEntry = null
        }) { Text("Hapus", color = DestructiveRed) }
      },
      dismissButton = {
        TextButton(onClick = { deletingEntry = null }) { Text("Batal", color = TextSecondary) }
      }
    )
  }
}
