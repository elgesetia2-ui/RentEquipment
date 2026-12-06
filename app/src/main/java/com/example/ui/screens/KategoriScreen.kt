package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Category
import com.example.data.model.hasAnyPermission
import com.example.data.model.hasPermission
import com.example.ui.components.RentTapEmptyState
import com.example.ui.components.RentTapPrimaryButton
import com.example.ui.components.RentTapTextField
import com.example.ui.components.RentTapTopBar
import com.example.ui.state.RentTapViewModel
import com.example.ui.state.RentTapWorkspaceState
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.DestructiveRed
import com.example.ui.theme.DividerLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun KategoriScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val operator = workspace.activeOperator
  val canAddCat = operator.hasPermission("cat_add")
  val canEditCat = operator.hasPermission("cat_edit")
  val canDeleteCat = operator.hasPermission("cat_delete")
  var editingCategory by remember { mutableStateOf<Category?>(null) }
  var showAddDialog by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = "Kategori Produk", onBack = onBack)

    if (workspace.categories.isEmpty()) {
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        RentTapEmptyState(icon = Icons.Outlined.GridView, message = "Kategori Kosong")
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(bottom = 16.dp)
      ) {
        itemsIndexed(workspace.categories, key = { idx, cat -> "${cat.id}_$idx" }) { _, cat ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable(enabled = canEditCat || canDeleteCat) { editingCategory = cat }
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = cat.name,
              style = MaterialTheme.typography.bodyLarge,
              color = TextPrimary,
              modifier = Modifier.weight(1f)
            )
            if (canEditCat || canDeleteCat) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextSecondary
              )
            }
          }
          HorizontalDivider(color = DividerLight)
        }
      }
    }

    if (canAddCat) {
      Surface(color = SurfaceWhite, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(16.dp)
        ) {
          RentTapPrimaryButton(
            text = "Tambah Kategori Produk",
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_add_category"
          )
        }
      }
    }
  }

  if (showAddDialog || editingCategory != null) {
    var catName by remember(editingCategory) { mutableStateOf(editingCategory?.name ?: "") }
    AlertDialog(
      onDismissRequest = {
        showAddDialog = false
        editingCategory = null
      },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Kelola Kategori",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
        }
      },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text("Nama Kategori", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
          RentTapTextField(
            value = catName,
            onValueChange = { catName = it },
            placeholder = "Nama Kategori"
          )
          Spacer(Modifier.height(8.dp))
          if ((editingCategory == null && canAddCat) || (editingCategory != null && canEditCat)) {
            RentTapPrimaryButton(
              text = "Simpan Perubahan",
              onClick = {
                if (catName.isNotBlank()) {
                  viewModel.saveCategory(editingCategory?.id, catName) {
                    showAddDialog = false
                    editingCategory = null
                  }
                } else {
                  viewModel.emitMessage("Nama kategori wajib diisi")
                }
              },
              modifier = Modifier.fillMaxWidth()
            )
          }
          if (editingCategory != null && canDeleteCat) {
            Spacer(Modifier.height(4.dp))
            Surface(
              onClick = {
                editingCategory?.id?.takeIf { it.isNotBlank() }?.let { viewModel.deleteCategory(it) }
                showAddDialog = false
                editingCategory = null
              },
              shape = RoundedCornerShape(10.dp),
              color = SurfaceWhite,
              border = BorderStroke(1.5.dp, DestructiveRed),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = "Hapus Kategori",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = DestructiveRed
                )
              }
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {}
    )
  }
}
