package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.PackagePriceItem
import com.example.data.model.Product
import com.example.data.model.TransactionItem
import com.example.data.model.hasAnyPermission
import com.example.data.model.hasPermission
import com.example.ui.components.RentTapDismissibleDialog
import com.example.ui.components.ProductThumbnail
import com.example.util.ImageCompressionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.components.RentTapDropdownSelector
import com.example.ui.components.RentTapEmptyState
import com.example.ui.components.RentTapFieldLabel
import com.example.ui.components.RentTapOutlinedButton
import com.example.ui.components.RentTapPrimaryButton
import com.example.ui.components.RentTapTextField
import com.example.ui.components.RentTapTopBar
import com.example.ui.components.formatFullDateTime
import com.example.ui.components.formatRupiah
import com.example.ui.state.RentTapViewModel
import com.example.ui.state.RentTapWorkspaceState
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
fun ProdukScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel? = null,
  onBack: () -> Unit,
  onOpenDetail: (String) -> Unit,
  onEditProduct: (String) -> Unit = {},
  onCopyProduct: (String) -> Unit = {},
  onAddProduct: () -> Unit
) {
  BackHandler { onBack() }
  var selectedTab by remember { mutableIntStateOf(0) }
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategoryId by remember { mutableStateOf("") }
  var selectedCategoryName by remember { mutableStateOf("") }
  var showCategoryMenu by remember { mutableStateOf(false) }
  var onlyForSale by remember { mutableStateOf(false) }
  var sortOrder by remember { mutableStateOf("Nama A-Z") }
  var showSortMenu by remember { mutableStateOf(false) }

  val activeCategoryLabel = remember(selectedCategoryId, selectedCategoryName, workspace.categories) {
    if (selectedCategoryId.isNotBlank()) {
      workspace.categories.find { it.id == selectedCategoryId }?.name ?: selectedCategoryName
    } else {
      selectedCategoryName
    }
  }

  // Action sheet & delete state
  var selectedProductForAction by remember { mutableStateOf<Product?>(null) }
  var selectedProductForDetail by remember { mutableStateOf<Product?>(null) }
  var productToDelete by remember { mutableStateOf<Product?>(null) }
  var showDeleteDialog by remember { mutableStateOf(false) }

  val filtered = remember(
    workspace.products,
    selectedTab,
    searchQuery,
    selectedCategoryId,
    activeCategoryLabel,
    onlyForSale,
    sortOrder
  ) {
    val base = workspace.products.filter { prod ->
      val tabMatch = if (selectedTab == 0) prod.available else !prod.available
      val searchMatch = searchQuery.isBlank() ||
        prod.name.contains(searchQuery, ignoreCase = true) ||
        prod.description.contains(searchQuery, ignoreCase = true)
      val catMatch = (selectedCategoryId.isBlank() && activeCategoryLabel.isBlank()) ||
        (selectedCategoryId.isNotBlank() && prod.categoryId == selectedCategoryId) ||
        (activeCategoryLabel.isNotBlank() && prod.categoryName.equals(activeCategoryLabel, ignoreCase = true))
      val saleMatch = !onlyForSale || prod.forSale
      tabMatch && searchMatch && catMatch && saleMatch
    }
    when (sortOrder) {
      "Harga Terendah" -> base.sortedBy { it.rentPrice }
      "Harga Tertinggi" -> base.sortedByDescending { it.rentPrice }
      "Stok Terbanyak" -> base.sortedByDescending { it.stock }
      else -> base.sortedBy { it.name.lowercase() }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = "Produk", onBack = onBack)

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
        text = {
          Text(
            "Tersedia",
            color = if (selectedTab == 0) BurgundyPrimary else TextSecondary,
            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
          )
        }
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = {
          Text(
            "Tidak Tersedia",
            color = if (selectedTab == 1) BurgundyPrimary else TextSecondary,
            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
          )
        }
      )
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      // Row 1: Search + Sort
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        RentTapTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = "Cari nama atau deskripsi produk",
          modifier = Modifier.weight(1f)
        )
        Box {
          Surface(
            onClick = { showSortMenu = true },
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, CardBorderLight),
            color = SurfaceWhite,
            modifier = Modifier.size(50.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Urutkan", tint = TextPrimary)
            }
          }
          DropdownMenu(
            expanded = showSortMenu,
            onDismissRequest = { showSortMenu = false },
            containerColor = SurfaceWhite
          ) {
            listOf("Nama A-Z", "Harga Terendah", "Harga Tertinggi", "Stok Terbanyak").forEach { mode ->
              DropdownMenuItem(
                text = { Text(mode) },
                onClick = {
                  sortOrder = mode
                  showSortMenu = false
                }
              )
            }
          }
        }
      }

      // Row 2: Category Selector with Clear Icon + Produk Dijual Switch
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(modifier = Modifier.weight(1f)) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, CardBorderLight),
            color = SurfaceWhite,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxSize(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                modifier = Modifier
                  .weight(1f)
                  .clickable { showCategoryMenu = true }
                  .padding(start = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = activeCategoryLabel.ifBlank { "Pilih Kategori Produk" },
                  style = MaterialTheme.typography.bodyMedium,
                  color = if (activeCategoryLabel.isBlank()) TextSecondary else TextPrimary,
                  maxLines = 1
                )
                Icon(
                  Icons.Default.KeyboardArrowDown,
                  contentDescription = null,
                  tint = TextSecondary,
                  modifier = Modifier.size(20.dp)
                )
              }
              if (activeCategoryLabel.isNotBlank() || selectedCategoryId.isNotBlank()) {
                Box(
                  modifier = Modifier
                    .width(1.dp)
                    .height(24.dp)
                    .background(CardBorderLight)
                )
                IconButton(
                  onClick = {
                    selectedCategoryId = ""
                    selectedCategoryName = ""
                  },
                  modifier = Modifier.size(36.dp)
                ) {
                  Icon(
                    Icons.Default.Close,
                    contentDescription = "Hapus filter",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            "Produk Dijual",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = TextPrimary
          )
          Switch(
            checked = onlyForSale,
            onCheckedChange = { onlyForSale = it },
            colors = SwitchDefaults.colors(
              checkedThumbColor = Color.White,
              checkedTrackColor = BurgundyPrimary
            )
          )
        }
      }
    }

    HorizontalDivider(color = DividerLight)

    if (filtered.isEmpty()) {
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        RentTapEmptyState(icon = Icons.Outlined.Inventory2, message = "Produk Kosong")
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(bottom = 16.dp)
      ) {
        itemsIndexed(filtered, key = { idx, prod -> "${prod.id}_$idx" }) { _, prod ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { selectedProductForAction = prod }
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            ProductThumbnail(
              imageKey = prod.imageKey,
              contentDescription = prod.name,
              modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(8.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
              Text(
                prod.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
              )
              val priceLabel = when {
                prod.forRent && prod.forSale ->
                  "${formatRupiah(prod.rentPrice)} / ${prod.rentUnit.lowercase()} | ${formatRupiah(prod.salePrice)}/pcs"
                prod.forRent ->
                  "${formatRupiah(prod.rentPrice)} / ${prod.rentUnit.lowercase()}"
                prod.forSale ->
                  "${formatRupiah(prod.salePrice)}/pcs"
                else -> "-"
              }
              Text(priceLabel, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            if (prod.useStock) {
              Text(
                "Stok: ${prod.stock}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Normal,
                color = TextPrimary
              )
            }
          }
          HorizontalDivider(color = DividerLight)
        }
      }
    }

    // Bottom action bar
    if (workspace.activeOperator.hasPermission("prod_add")) {
      Surface(color = SurfaceWhite, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          RentTapPrimaryButton(
            text = "Tambah",
            onClick = onAddProduct,
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_add_product"
          )
        }
      }
    }
  }

  // Modal Bottom Sheet when product is clicked (Screenshot 1: 193746)
  selectedProductForAction?.let { prod ->
    ModalBottomSheet(
      onDismissRequest = { selectedProductForAction = null },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = SurfaceWhite,
      shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .imePadding()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        // Detail option
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              val target = prod
              selectedProductForAction = null
              selectedProductForDetail = target
            }
            .padding(vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = "Detail",
            tint = TextPrimary,
            modifier = Modifier.size(24.dp)
          )
          Spacer(Modifier.width(16.dp))
          Text("Detail", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        }

        // Edit option
        if (workspace.activeOperator.hasPermission("prod_edit")) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                val id = prod.id
                selectedProductForAction = null
                onEditProduct(id)
              }
              .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Outlined.Edit,
              contentDescription = "Edit",
              tint = TextPrimary,
              modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(16.dp))
            Text("Edit", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
          }
        }

        // Copy option (Salin)
        if (workspace.activeOperator.hasPermission("prod_copy")) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                val id = prod.id
                selectedProductForAction = null
                onCopyProduct(id)
              }
              .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Outlined.Inventory2,
              contentDescription = "Salin",
              tint = TextPrimary,
              modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(16.dp))
            Text("Salin", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
          }
        }

        // Tandai Tidak Tersedia / Tandai Tersedia
        if (workspace.activeOperator.hasPermission("prod_toggle")) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                val newStatus = !prod.available
                viewModel?.saveProduct(
                  product = prod.copy(available = newStatus),
                  successMessage = if (newStatus) "Produk ditandai tersedia" else "Produk ditandai tidak tersedia"
                )
                selectedProductForAction = null
              }
              .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = if (prod.available) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
              contentDescription = "Ubah Ketersediaan",
              tint = TextPrimary,
              modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(16.dp))
            Text(
              if (prod.available) "Tandai Tidak Tersedia" else "Tandai Tersedia",
              style = MaterialTheme.typography.bodyLarge,
              color = TextPrimary
            )
          }
        }

        // Hapus (with orange/destructive color matching screenshot)
        if (workspace.activeOperator.hasPermission("prod_delete")) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                productToDelete = prod
                selectedProductForAction = null
                showDeleteDialog = true
              }
              .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = "Hapus",
              tint = Color(0xFFF05A28),
              modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(16.dp))
            Text("Hapus", style = MaterialTheme.typography.bodyLarge, color = Color(0xFFF05A28))
          }
        }

        Spacer(Modifier.height(8.dp))
      }
    }
  }

  // Confirm delete dialog
  if (showDeleteDialog) {
    productToDelete?.let { prod ->
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Hapus Produk", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
      text = { Text("Apakah Anda yakin ingin menghapus '${prod.name}'? Tindakan ini tidak dapat dibatalkan.") },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel?.deleteProduct(prod.id)
            showDeleteDialog = false
            productToDelete = null
          }
        ) {
          Text("Hapus", color = DestructiveRed, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text("Batal", color = TextSecondary)
        }
      }
    )
    }
  }

  if (showCategoryMenu) {
    var categoryQuery by remember { mutableStateOf("") }
    val filteredCategories = remember(categoryQuery, workspace.categories) {
      if (categoryQuery.isBlank()) workspace.categories
      else workspace.categories.filter { it.name.contains(categoryQuery, ignoreCase = true) }
    }
    AlertDialog(
      onDismissRequest = { showCategoryMenu = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = {
        Text(
          text = "Pilih Kategori Produk",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          RentTapTextField(
            value = categoryQuery,
            onValueChange = { categoryQuery = it },
            placeholder = "Cari kategori...",
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) }
          )
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 300.dp)
          ) {
            if (categoryQuery.isBlank()) {
              item {
                Column {
                  Text(
                    text = "Semua Kategori",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selectedCategoryId.isBlank() && activeCategoryLabel.isBlank()) BurgundyPrimary else TextPrimary,
                    fontWeight = if (selectedCategoryId.isBlank() && activeCategoryLabel.isBlank()) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable {
                        selectedCategoryId = ""
                        selectedCategoryName = ""
                        showCategoryMenu = false
                      }
                      .padding(vertical = 12.dp, horizontal = 4.dp)
                  )
                  HorizontalDivider(color = DividerLight)
                }
              }
            }
            items(filteredCategories) { cat ->
              Column {
                val isSelected = cat.id == selectedCategoryId ||
                  (selectedCategoryId.isBlank() && cat.name.equals(activeCategoryLabel, ignoreCase = true))
                Text(
                  text = cat.name,
                  style = MaterialTheme.typography.bodyMedium,
                  color = if (isSelected) BurgundyPrimary else TextPrimary,
                  fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      selectedCategoryId = cat.id
                      selectedCategoryName = cat.name
                      showCategoryMenu = false
                    }
                    .padding(vertical = 12.dp, horizontal = 4.dp)
                )
                HorizontalDivider(color = DividerLight)
              }
            }
            if (filteredCategories.isEmpty()) {
              item {
                Text(
                  text = "Tidak ada kategori ditemukan",
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                  textAlign = TextAlign.Center
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showCategoryMenu = false }) {
          Text("Tutup", color = TextSecondary)
        }
      }
    )
  }

  selectedProductForDetail?.let { prod ->
    DetailProdukDialog(
      product = prod,
      categories = workspace.categories,
      operator = workspace.activeOperator,
      onDismiss = { selectedProductForDetail = null },
      onEdit = onEditProduct,
      viewModel = viewModel
    )
  }
}

@Composable
fun DetailProdukDialog(
  product: Product,
  categories: List<com.example.data.model.Category> = emptyList(),
  operator: com.example.data.model.ActiveOperatorSession = com.example.data.model.ActiveOperatorSession(),
  onDismiss: () -> Unit,
  onEdit: (String) -> Unit,
  onCopy: (String) -> Unit = {},
  viewModel: RentTapViewModel? = null
) {
  var showMenu by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showImagePreview by remember { mutableStateOf(false) }

  RentTapDismissibleDialog(
    onDismissRequest = onDismiss,
    maxWidth = 520.dp
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = SurfaceWhite,
      shadowElevation = 8.dp,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        // Header Row: "Detail Produk" + MoreVert on Left, Circular Close Button on Right
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
          ) {
            Text(
              text = "Detail Produk",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )
            if (operator.hasAnyPermission("prod_edit", "prod_copy", "prod_toggle", "prod_delete")) {
              Box {
                IconButton(
                  onClick = { showMenu = true },
                  modifier = Modifier.size(32.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Menu produk",
                    tint = TextPrimary
                  )
                }
                DropdownMenu(
                  expanded = showMenu,
                  onDismissRequest = { showMenu = false },
                  containerColor = SurfaceWhite
                ) {
                  if (operator.hasPermission("prod_edit")) {
                    DropdownMenuItem(
                      text = { Text("Ubah Produk") },
                      onClick = {
                        showMenu = false
                        onDismiss()
                        onEdit(product.id)
                      }
                    )
                  }
                  if (operator.hasPermission("prod_copy")) {
                    DropdownMenuItem(
                      text = { Text("Salin Produk") },
                      onClick = {
                        showMenu = false
                        onDismiss()
                        onCopy(product.id)
                      }
                    )
                  }
                  if (operator.hasPermission("prod_toggle")) {
                    DropdownMenuItem(
                      text = { Text(if (product.available) "Nonaktifkan Produk" else "Aktifkan Produk") },
                      onClick = {
                        showMenu = false
                        val newAvailable = !product.available
                        viewModel?.saveProduct(
                          product = product.copy(available = newAvailable),
                          successMessage = if (newAvailable) "Produk diaktifkan" else "Produk dinonaktifkan"
                        )
                      }
                    )
                  }
                  if (operator.hasPermission("prod_delete")) {
                    DropdownMenuItem(
                      text = { Text("Hapus Produk", color = DestructiveRed) },
                      onClick = {
                        showMenu = false
                        showDeleteConfirm = true
                      }
                    )
                  }
                }
              }
            }
          }

          // Circular Close Button (matching screenshot)
          Surface(
            onClick = onDismiss,
            shape = CircleShape,
            color = Color(0xFFF3F4F6),
            modifier = Modifier.size(32.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Tutup",
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
              )
            }
          }
        }

        // Centered Product Image with Eye Button Badge
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.Center
        ) {
          Box(contentAlignment = Alignment.BottomEnd) {
            ProductThumbnail(
              imageKey = product.imageKey,
              contentDescription = product.name,
              modifier = Modifier.size(120.dp)
            )
            Surface(
              onClick = { showImagePreview = true },
              shape = CircleShape,
              color = SurfaceWhite,
              shadowElevation = 2.dp,
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier
                .size(30.dp)
                .offset(x = 6.dp, y = 6.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Default.Visibility,
                  contentDescription = "Lihat gambar penuh",
                  tint = TextPrimary,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }

        Spacer(Modifier.height(4.dp))

        // Product Spec Rows (matching screenshot exactly)
        val resolvedCategoryName = remember(product.categoryId, product.categoryName, categories) {
          if (product.categoryId.isNotBlank()) {
            categories.find { it.id == product.categoryId }?.name ?: product.categoryName
          } else {
            product.categoryName
          }
        }
        ProductDetailRow("Nama Produk", product.name)
        ProductDetailRow("Kategori Produk", resolvedCategoryName.ifBlank { "-" })
        val jenis = when {
          product.forRent && product.forSale -> "Disewakan & Dijual"
          product.forRent -> "Disewakan"
          product.forSale -> "Dijual"
          else -> "-"
        }
        ProductDetailRow("Jenis", jenis)
        ProductDetailRow(
          "Harga Sewa",
          if (product.forRent) "${formatRupiah(product.rentPrice)}/${product.rentUnit}" else "-"
        )
        ProductDetailRow(
          "Harga Jual",
          if (product.forSale) formatRupiah(product.salePrice) else "-"
        )
        ProductDetailRow(
          "Harga Modal",
          if (product.costPrice > 0L) formatRupiah(product.costPrice) else "-"
        )
        ProductDetailRow(
          "Stok",
          if (product.useStock) product.stock.toString() else "Tanpa Stok"
        )
        ProductDetailRow(
          "Keterangan",
          product.description.ifBlank { "-" }
        )

        // Harga Paket section (matching screenshot)
        if (product.packagePrices.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Harga Paket",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary
            )
            product.packagePrices.forEach { pkg ->
              Text(
                text = "${pkg.duration} ${pkg.unit} : ${formatRupiah(pkg.price)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
              )
            }
          }
        }


      }
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Hapus Produk?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
      text = { Text("Produk \"${product.name}\" akan dihapus permanen.") },
      confirmButton = {
        TextButton(onClick = {
          showDeleteConfirm = false
          onDismiss()
          viewModel?.deleteProduct(product.id)
        }) {
          Text("Hapus", color = DestructiveRed, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("Batal", color = TextSecondary)
        }
      }
    )
  }

  if (showImagePreview) {
    AlertDialog(
      onDismissRequest = { showImagePreview = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text(product.name, style = MaterialTheme.typography.titleMedium) },
      text = {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          ProductThumbnail(
            imageKey = product.imageKey,
            contentDescription = product.name,
            modifier = Modifier.size(240.dp)
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { showImagePreview = false }) {
          Text("Tutup", color = BurgundyPrimary)
        }
      }
    )
  }
}

@Composable
private fun ProductDetailRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = TextSecondary,
      modifier = Modifier.weight(1f)
    )
    Spacer(Modifier.width(12.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      color = TextPrimary,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(1.5f)
    )
  }
}

@Composable
fun DetailProdukScreen(
  productId: String,
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit,
  onEdit: (String) -> Unit,
  onCopy: (String) -> Unit = {},
  onRentProduct: () -> Unit = {}
) {
  BackHandler { onBack() }
  val product = workspace.products.find { it.id == productId }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFFE5E7EB))
  ) {
    if (product != null) {
      DetailProdukDialog(
        product = product,
        categories = workspace.categories,
        operator = workspace.activeOperator,
        onDismiss = onBack,
        onEdit = onEdit,
        onCopy = onCopy,
        viewModel = viewModel
      )
    } else {
      AlertDialog(
        onDismissRequest = onBack,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
        title = { Text("Produk Tidak Ditemukan") },
        text = { Text("Produk yang Anda cari tidak tersedia.") },
        confirmButton = {
          TextButton(onClick = onBack) { Text("Kembali", color = BurgundyPrimary) }
        }
      )
    }
  }
}

@Composable
fun TambahProdukScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  editingProductId: String? = null,
  copyingProductId: String? = null,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val targetId = editingProductId ?: copyingProductId
  val existing = remember(targetId, workspace.products) {
    workspace.products.find { it.id == targetId }
  }
  val isCopy = copyingProductId != null

  var name by remember(existing, isCopy) { 
    mutableStateOf(if (isCopy && existing != null) "${existing.name} (Salinan)" else (existing?.name ?: "")) 
  }
  var selectedCategoryId by remember(existing) { mutableStateOf(existing?.categoryId ?: "") }
  var selectedCategoryName by remember(existing, workspace.categories) {
    val liveName = if (!existing?.categoryId.isNullOrBlank()) {
      workspace.categories.find { it.id == existing?.categoryId }?.name
    } else null
    mutableStateOf(liveName ?: existing?.categoryName ?: "")
  }
  var showCategoryMenu by remember { mutableStateOf(false) }

  var description by remember(existing) { mutableStateOf(existing?.description ?: "") }

  var forRent by remember(existing) { mutableStateOf(existing?.forRent ?: true) }
  var forSale by remember(existing) { mutableStateOf(existing?.forSale ?: false) }

  var rentPriceText by remember(existing) {
    mutableStateOf(if (existing != null && existing.rentPrice > 0L) existing.rentPrice.toString() else "0")
  }
  val rentUnit = "Hari"

  fun cleanNum(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return if (digits.length > 1) digits.trimStart('0') else digits
  }

  var salePriceText by remember(existing) {
    mutableStateOf(if (existing != null && existing.salePrice > 0L) existing.salePrice.toString() else "0")
  }
  var costPriceText by remember(existing) {
    mutableStateOf(if (existing != null && existing.costPrice > 0L) existing.costPrice.toString() else "0")
  }

  var useStock by remember(existing) { mutableStateOf(existing?.useStock ?: true) }
  var stockText by remember(existing) { mutableStateOf(existing?.stock?.toString() ?: "1") }
  val available = existing?.available ?: true
  var imageKey by remember(existing) { mutableStateOf(existing?.imageKey ?: "") }

  val packagePrices = remember(existing) {
    mutableStateListOf<PackagePriceItem>().apply {
      if (existing != null && existing.packagePrices.isNotEmpty()) {
        addAll(existing.packagePrices)
      }
    }
  }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var isCompressingPhoto by remember { mutableStateOf(false) }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        isCompressingPhoto = true
        val persisted = withContext(Dispatchers.IO) {
          ImageCompressionUtils.compressToDataUri(context, uri)
        }
        imageKey = persisted
        isCompressingPhoto = false
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(
      title = when {
        isCopy -> "Salin Produk"
        existing == null -> "Tambah Produk"
        else -> "Ubah Produk"
      },
      onBack = onBack
    )

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // 1. Foto Produk (Screenshot 2: 193535)
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          text = "Foto Produk",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = TextPrimary
        )

        Surface(
          onClick = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, CardBorderLight),
          color = SurfaceWhite,
          modifier = Modifier.size(100.dp)
        ) {
          if (imageKey.isNotBlank()) {
            ProductThumbnail(
              imageKey = imageKey,
              contentDescription = "Foto produk",
              modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
            )
          } else {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = "Pilih foto produk",
                tint = TextMuted,
                modifier = Modifier.size(44.dp)
              )
            }
          }
        }
      }

      // 2. Nama Produk
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        RentTapFieldLabel("Nama Produk")
        RentTapTextField(
          value = name,
          onValueChange = { name = it },
          placeholder = "Masukkan Nama Produk"
        )
      }

      // 3. Kategori Produk (Selector with arrow and 'x' button inside, opening searchable AlertDialog popup)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        RentTapFieldLabel("Kategori Produk")
        Surface(
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, CardBorderLight),
          color = SurfaceWhite,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              modifier = Modifier
                .weight(1f)
                .clickable { showCategoryMenu = true }
                .padding(horizontal = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = selectedCategoryName.ifBlank { "Pilih Kategori" },
                style = MaterialTheme.typography.bodyMedium,
                color = if (selectedCategoryName.isBlank()) TextSecondary else TextPrimary
              )
              Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(20.dp)
              )
            }
            Box(
              modifier = Modifier
                .width(1.dp)
                .height(30.dp)
                .background(CardBorderLight)
            )
            IconButton(
              onClick = {
                selectedCategoryId = ""
                selectedCategoryName = ""
              },
              modifier = Modifier.size(48.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Hapus Kategori",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }

      if (showCategoryMenu) {
        var categoryQuery by remember { mutableStateOf("") }
        val filteredCategories = remember(categoryQuery, workspace.categories) {
          if (categoryQuery.isBlank()) workspace.categories
          else workspace.categories.filter { it.name.contains(categoryQuery, ignoreCase = true) }
        }
        AlertDialog(
          onDismissRequest = { showCategoryMenu = false },
          properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
          title = {
            Text(
              text = "Pilih Kategori Produk",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
          },
          text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              RentTapTextField(
                value = categoryQuery,
                onValueChange = { categoryQuery = it },
                placeholder = "Cari kategori...",
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) }
              )
              LazyColumn(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(max = 300.dp)
              ) {
                items(filteredCategories) { cat ->
                  Column {
                    Text(
                      text = cat.name,
                      style = MaterialTheme.typography.bodyMedium,
                      color = if (cat.id == selectedCategoryId) BurgundyPrimary else TextPrimary,
                      fontWeight = if (cat.id == selectedCategoryId) FontWeight.SemiBold else FontWeight.Normal,
                      modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                          selectedCategoryId = cat.id
                          selectedCategoryName = cat.name
                          showCategoryMenu = false
                        }
                        .padding(vertical = 12.dp, horizontal = 4.dp)
                    )
                    HorizontalDivider(color = DividerLight)
                  }
                }
                if (filteredCategories.isEmpty()) {
                  item {
                    Text(
                      text = "Tidak ada kategori ditemukan",
                      style = MaterialTheme.typography.bodyMedium,
                      color = TextSecondary,
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                      textAlign = TextAlign.Center
                    )
                  }
                }
              }
            }
          },
          confirmButton = {
            TextButton(onClick = { showCategoryMenu = false }) {
              Text("Tutup", color = TextSecondary)
            }
          }
        )
      }

      // 4. Deskripsi
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        RentTapFieldLabel("Deskripsi")
        RentTapTextField(
          value = description,
          onValueChange = { description = it },
          placeholder = "Masukkan Deskripsi"
        )
      }

      // 5. Checkbox row: Disewakan & Dijual
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.clickable { forRent = !forRent }
        ) {
          Checkbox(
            checked = forRent,
            onCheckedChange = { forRent = it },
            colors = CheckboxDefaults.colors(
              checkedColor = BurgundyPrimary,
              checkmarkColor = Color.White
            )
          )
          Spacer(Modifier.width(4.dp))
          Text(
            "Disewakan",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = TextPrimary
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.clickable { forSale = !forSale }
        ) {
          Checkbox(
            checked = forSale,
            onCheckedChange = { forSale = it },
            colors = CheckboxDefaults.colors(
              checkedColor = BurgundyPrimary,
              checkmarkColor = Color.White
            )
          )
          Spacer(Modifier.width(4.dp))
          Text(
            "Dijual",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = TextPrimary
          )
        }
      }

      // 6. Harga Sewa / Hari (if forRent)
      if (forRent) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          RentTapFieldLabel("Harga Sewa / Hari")
          RentTapTextField(
            value = cleanNum(rentPriceText),
            onValueChange = { s -> rentPriceText = cleanNum(s) },
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
          )
        }
      }

      // 7. Harga Jual (Rp) & Harga Modal (Rp) (if forSale is checked)
      if (forSale) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          RentTapFieldLabel("Harga Jual (Rp)")
          RentTapTextField(
            value = cleanNum(salePriceText),
            onValueChange = { s -> salePriceText = cleanNum(s) },
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          RentTapFieldLabel("Harga Modal (Rp)")
          RentTapTextField(
            value = cleanNum(costPriceText),
            onValueChange = { s -> costPriceText = cleanNum(s) },
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
          )
        }
      }

      // 8. Gunakan Stok & Stok Produk
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text("Gunakan Stok", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        Switch(
          checked = useStock,
          onCheckedChange = { useStock = it },
          colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = BurgundyPrimary
          )
        )
      }

      if (useStock) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          RentTapFieldLabel("Stok Produk")
          RentTapTextField(
            value = cleanNum(stockText),
            onValueChange = { s -> stockText = cleanNum(s) },
            placeholder = "1",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
          )
        }
      }

      // 10. Paket Harga (if forRent)
      if (forRent) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          RentTapFieldLabel("Paket Harga")

          packagePrices.forEachIndexed { idx, pkg ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, CardBorderLight),
              color = SurfaceWhite,
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Box(
                    modifier = Modifier
                      .background(
                        color = Color(0xFFFCE4EC),
                        shape = RoundedCornerShape(6.dp)
                      )
                      .padding(horizontal = 8.dp, vertical = 4.dp)
                  ) {
                    Text(
                      text = "Paket #${idx + 1}",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = BurgundyPrimary
                    )
                  }

                  Surface(
                    onClick = {
                      if (idx in packagePrices.indices) {
                        packagePrices.removeAt(idx)
                      }
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFFEBEE),
                    border = BorderStroke(1.dp, Color(0xFFFFCDD2)),
                    modifier = Modifier.size(28.dp)
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Hapus paket",
                        tint = DestructiveRed,
                        modifier = Modifier.size(16.dp)
                      )
                    }
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Durasi (Hari)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    RentTapTextField(
                      value = cleanNum(pkg.duration.toString()),
                      onValueChange = { s ->
                        val d = cleanNum(s).toLongOrNull() ?: 1L
                        packagePrices[idx] = pkg.copy(duration = d)
                      },
                      placeholder = "2",
                      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                  }

                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Harga Paket (Rp)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    RentTapTextField(
                      value = cleanNum(if (pkg.price == 0L) "0" else pkg.price.toString()),
                      onValueChange = { s ->
                        val pr = cleanNum(s).toLongOrNull() ?: 0L
                        packagePrices[idx] = pkg.copy(price = pr)
                      },
                      placeholder = "0",
                      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                  }
                }
              }
            }
          }

          RentTapOutlinedButton(
            text = "+ Tambah Paket Harga",
            onClick = {
              val nextDuration = ((packagePrices.maxOfOrNull { it.duration } ?: 1L) + 1L).coerceAtLeast(2L)
              packagePrices.add(PackagePriceItem(duration = nextDuration, unit = "Hari", price = 0L))
            },
            modifier = Modifier.fillMaxWidth()
          )
        }
      }
    }

    // Bottom Sticky Button: "Simpan Produk"
    Surface(
      color = SurfaceWhite,
      shadowElevation = 6.dp,
      modifier = Modifier.fillMaxWidth()
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(16.dp)
      ) {
        RentTapPrimaryButton(
          text = if (isCompressingPhoto) "Memproses foto..." else "Simpan Produk",
          enabled = !isCompressingPhoto,
          onClick = {
            if (name.isBlank()) {
              viewModel.emitMessage("Nama produk wajib diisi")
              return@RentTapPrimaryButton
            }
            if (!forRent && !forSale) {
              viewModel.emitMessage("Pilih jenis produk Disewakan atau Dijual")
              return@RentTapPrimaryButton
            }
            val prod = Product(
              id = if (isCopy) "" else (existing?.id ?: ""),
              name = name.trim(),
              categoryId = selectedCategoryId,
              categoryName = selectedCategoryName,
              forRent = forRent,
              forSale = forSale,
              rentPrice = rentPriceText.toLongOrNull() ?: 0L,
              rentUnit = rentUnit,
              salePrice = salePriceText.toLongOrNull() ?: 0L,
              costPrice = costPriceText.toLongOrNull() ?: 0L,
              description = description.trim(),
              useStock = useStock,
              stock = stockText.toLongOrNull() ?: 1L,
              available = available,
              imageKey = imageKey,
              packagePrices = packagePrices.filter { it.duration > 0L && it.price > 0L }
            )
            viewModel.saveProduct(
              product = prod,
              successMessage = if (isCopy) "Produk disalin" else null
            ) { onBack() }
          },
          modifier = Modifier.fillMaxWidth(),
          tag = "btn_save_product"
        )
      }
    }
  }
}
