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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowLeft
import androidx.compose.material.icons.filled.ArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Customer
import com.example.data.model.ExtraFee
import com.example.data.model.Product
import com.example.data.model.Promo
import com.example.data.model.RentalTransaction
import com.example.data.model.RewardTierItem
import com.example.data.model.RewardVoucher
import com.example.data.model.TransactionItem
import com.example.data.model.computeCustomerCycleAccumulation
import com.example.data.model.computeCustomerLifetimeAccumulation
import com.example.data.model.isSamePhone
import com.example.data.model.normalizePhoneTo62
import com.example.data.model.hasPermission
import com.example.data.model.isTierClaimedInCurrentCycle
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.RentTapDatePickerDialog
import com.example.ui.components.RentTapDropdownSelector
import com.example.ui.components.RentTapEmptyState
import com.example.ui.components.RentTapFieldLabel
import com.example.ui.components.RentTapOutlinedButton
import com.example.ui.components.RentTapPrimaryButton
import com.example.ui.components.RentTapTextField
import com.example.ui.components.RentTapTimePickerDialog
import com.example.ui.components.RentTapTopBar
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.computeEndMillis
import com.example.ui.components.formatRupiah
import com.example.ui.components.formatShortDateTime
import com.example.ui.components.isSameWibDay
import com.example.ui.components.mergeDateAndTime
import com.example.ui.components.wibCalendar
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.printer.BluetoothPrinterManager
import com.example.util.ImageCompressionUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.data.printer.EscPosBuilder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TambahTransaksiScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  editingTransactionId: String? = null,
  onBack: (() -> Unit)? = null,
  onSaved: (String) -> Unit
) {
  if (onBack != null) {
    BackHandler { onBack() }
  }
  val scope = rememberCoroutineScope()

  val existing = remember(editingTransactionId, workspace.transactions) {
    workspace.transactions.find { it.id == editingTransactionId }
  }
  val operator = workspace.activeOperator
  val canAddTrx = operator.hasPermission("trx_add")
  val canEditTrx = operator.hasPermission("trx_edit")
  val canPickTime = operator.hasPermission("trx_pick_time")
  val canAddProd = operator.hasPermission("trx_prod_add")
  val canEditProd = operator.hasPermission("trx_prod_edit")
  val canDeleteProd = operator.hasPermission("trx_prod_delete")
  val canAddPkg = operator.hasPermission("trx_pkg_add")
  val canEditPkg = operator.hasPermission("trx_pkg_edit")
  val canDeletePkg = operator.hasPermission("trx_pkg_delete")
  val canAddFee = operator.hasPermission("trx_fee_add")
  val canDeleteFee = operator.hasPermission("trx_fee_delete")
  val canUseDiscount = operator.hasPermission("trx_discount")
  val canUseReward = operator.hasPermission("trx_reward")
  val canClaimReward = operator.hasPermission("cust_reward")
  val canAddCust = operator.hasPermission("cust_add")

  if (existing == null && !canAddTrx) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(SurfaceWhite)
    ) {
      RentTapTopBar(title = "Tambah Transaksi", onBack = onBack)
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        RentTapEmptyState(
          icon = Icons.Outlined.ListAlt,
          message = "Anda tidak memiliki izin menambah transaksi"
        )
      }
    }
    return
  }

  if (existing != null && !canEditTrx && !canAddProd && !canEditProd && !canDeleteProd &&
    !canAddPkg && !canEditPkg && !canDeletePkg && !canAddFee && !canDeleteFee
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(SurfaceWhite)
    ) {
      RentTapTopBar(title = "Ubah Transaksi", onBack = onBack)
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        RentTapEmptyState(
          icon = Icons.Outlined.ListAlt,
          message = "Anda tidak memiliki izin mengubah transaksi"
        )
      }
    }
    return
  }

  var syncedExistingId by remember(editingTransactionId) { mutableStateOf<String?>(null) }
  var appliedDraftItems by remember(editingTransactionId) { mutableStateOf(false) }

  var customTimeEnabled by remember(editingTransactionId) { mutableStateOf(existing?.customTimeEnabled ?: false) }
  var saleOnly by remember(editingTransactionId) { mutableStateOf(existing?.saleOnly ?: false) }
  var startMillis by remember(editingTransactionId) {
    mutableLongStateOf(existing?.startMillis ?: System.currentTimeMillis())
  }
  var durationValue by remember(editingTransactionId) { mutableLongStateOf(existing?.durationValue ?: 1L) }
  var rentUnit by remember(editingTransactionId) {
    mutableStateOf(existing?.rentUnit ?: workspace.profile.defaultRentalUnit.ifBlank { "Hari" })
  }
  var endMillis by remember(editingTransactionId) {
    mutableLongStateOf(
      existing?.endMillis ?: computeEndMillis(startMillis, durationValue, rentUnit)
    )
  }

  val selectedItems = remember(editingTransactionId) {
    mutableStateListOf<TransactionItem>().apply {
      if (existing != null) addAll(existing.items)
    }
  }
  val extraFees = remember(editingTransactionId) {
    mutableStateListOf<ExtraFee>().apply {
      if (existing != null) addAll(existing.extraFees)
    }
  }

  var selectedCustomerId by remember(editingTransactionId) { mutableStateOf(existing?.customerId ?: "") }
  var selectedCustomerName by remember(editingTransactionId) { mutableStateOf(existing?.customerName ?: "") }
  var selectedCustomerPhone by remember(editingTransactionId) { mutableStateOf(existing?.customerPhone ?: "") }
  var deliveryEnabled by remember(editingTransactionId) { mutableStateOf(existing?.deliveryEnabled ?: false) }
  var paymentStatus by remember(editingTransactionId) { mutableStateOf(existing?.paymentStatus?.ifBlank { "Lunas" } ?: "Lunas") }
  var paymentStatusError by remember { mutableStateOf(false) }
  var transactionStatus by remember(editingTransactionId) { mutableStateOf(existing?.transactionStatus ?: "Aktif") }

  var paymentMethod by remember(editingTransactionId) {
    mutableStateOf(
      existing?.paymentMethod?.ifBlank {
        workspace.profile.activePaymentMethods.firstOrNull() ?: "Tunai"
      } ?: (workspace.profile.activePaymentMethods.firstOrNull() ?: "Tunai")
    )
  }
  var paidAmountInput by remember(editingTransactionId) {
    mutableStateOf(if (existing != null && existing.paidAmount > 0L) existing.paidAmount.toString() else "0")
  }
  var selectedCashbookId by remember(editingTransactionId) {
    mutableStateOf(existing?.cashbookId ?: workspace.profile.defaultCashbookId)
  }
  var selectedCashbookName by remember(editingTransactionId) {
    mutableStateOf(
      existing?.cashbookName ?: workspace.cashbooks.find { it.id == workspace.profile.defaultCashbookId }?.name.orEmpty()
    )
  }

  var collateralUri by remember(editingTransactionId) { mutableStateOf(existing?.collateralUri ?: "") }
  var collateralName by remember(editingTransactionId) { mutableStateOf(existing?.collateralName?.ifBlank { "KTP" } ?: "KTP") }
  var notes by remember(editingTransactionId) { mutableStateOf(existing?.notes ?: "") }
  var promoCode by remember(editingTransactionId) { mutableStateOf(existing?.promoCode ?: "") }
  var discountEnabled by remember(editingTransactionId) { mutableStateOf(existing?.discountEnabled ?: false) }
  var discountType by remember(editingTransactionId) { mutableStateOf(existing?.discountType ?: "Nominal") }
  var discountValueText by remember(editingTransactionId) {
    mutableStateOf(if (existing != null && existing.discountValue > 0L) existing.discountValue.toString() else "")
  }
  var selectedRewardVoucherId by remember(editingTransactionId) { mutableStateOf(existing?.rewardVoucherId ?: "") }

  // Modal states
  var showProductPicker by remember { mutableStateOf(false) }
  var showPackagePicker by remember { mutableStateOf(false) }
  var showExtraFeeDialog by remember { mutableStateOf(false) }
  var showCustomerSheet by remember { mutableStateOf(false) }
  var showAddCustomerDialog by remember { mutableStateOf(false) }
  var addCustomerAsMember by remember { mutableStateOf(true) }
  var showPaymentInfoSheet by remember { mutableStateOf(false) }
  var showPromoSheet by remember { mutableStateOf(false) }
  var showStatusInfoDialog by remember { mutableStateOf(false) }
  var transactionDateMillis by remember(editingTransactionId) {
    mutableLongStateOf(startMillis)
  }
  var paymentDateMillis by remember(editingTransactionId) {
    mutableLongStateOf(System.currentTimeMillis())
  }
  var showPaymentDialog by remember { mutableStateOf(false) }
  var pickingDateType by remember { mutableStateOf<String?>(null) }
  var showCollateralMenu by remember { mutableStateOf(false) }

  LaunchedEffect(editingTransactionId, existing?.id) {
    if (editingTransactionId == null) {
      if (!appliedDraftItems) {
        appliedDraftItems = true
        val draft = viewModel.consumePendingDraftItems()
        if (draft.isNotEmpty()) {
          selectedItems.addAll(draft)
        }
      }
    } else if (existing != null && syncedExistingId != existing.id) {
      syncedExistingId = existing.id
      customTimeEnabled = existing.customTimeEnabled
      saleOnly = existing.saleOnly
      startMillis = existing.startMillis
      durationValue = existing.durationValue
      rentUnit = existing.rentUnit
      endMillis = existing.endMillis
      selectedItems.clear()
      selectedItems.addAll(existing.items)
      extraFees.clear()
      extraFees.addAll(existing.extraFees)
      selectedCustomerId = existing.customerId
      selectedCustomerName = existing.customerName
      selectedCustomerPhone = existing.customerPhone
      deliveryEnabled = existing.deliveryEnabled
      paymentStatus = existing.paymentStatus.ifBlank { "Sebagian" }
      transactionStatus = existing.transactionStatus
      paymentMethod = existing.paymentMethod.ifBlank {
        workspace.profile.activePaymentMethods.firstOrNull() ?: "Tunai"
      }
      paidAmountInput = if (existing.paidAmount > 0L) existing.paidAmount.toString() else "0"
      selectedCashbookId = existing.cashbookId
      selectedCashbookName = existing.cashbookName
      collateralUri = existing.collateralUri
      collateralName = existing.collateralName.ifBlank { "KTP" }
      notes = existing.notes
      promoCode = existing.promoCode
      discountEnabled = existing.discountEnabled
      discountType = existing.discountType
      discountValueText = if (existing.discountValue > 0L) existing.discountValue.toString() else ""
      selectedRewardVoucherId = existing.rewardVoucherId
      transactionDateMillis = existing.startMillis
    }
  }

  val context = LocalContext.current
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        val persisted = withContext(Dispatchers.IO) {
          ImageCompressionUtils.compressToDataUri(context, uri)
        }
        collateralUri = persisted
      }
    }
  }

  val selectedCustomer = remember(selectedCustomerId, workspace.customers) {
    workspace.customers.find { it.id == selectedCustomerId }
  }
  val availableVouchers = remember(selectedCustomer) {
    if (selectedCustomer?.isMember == true) {
      val now = System.currentTimeMillis()
      selectedCustomer.rewardVouchers.filter {
        it.status == "Tersedia" && (it.expiresAtMillis == 0L || it.expiresAtMillis > now)
      }
    } else {
      emptyList()
    }
  }
  val activeVoucher = availableVouchers.find { it.id == selectedRewardVoucherId }

  val selectedMemberAccum = remember(selectedCustomer, workspace.transactions) {
    if (selectedCustomer == null) {
      0L
    } else {
      val computed = computeCustomerCycleAccumulation(selectedCustomer, workspace.transactions)
      if (selectedCustomer.rewardCycle > 0 || selectedCustomer.rewardAccumulationBaseline > 0L) {
        computed
      } else {
        maxOf(selectedCustomer.rewardAccumulation, computed)
      }
    }
  }
  val memberRewardTiers = remember(workspace.profile.rewardTiers) {
    workspace.profile.rewardTiers
      .filter { it.threshold > 0L || it.bonusAmount > 0L }
      .sortedBy { it.threshold }
  }
  val memberCurrentTier = remember(selectedMemberAccum, memberRewardTiers) {
    memberRewardTiers.lastOrNull { selectedMemberAccum >= it.threshold }
  }
  val memberNextTier = remember(selectedMemberAccum, memberRewardTiers) {
    memberRewardTiers.firstOrNull { selectedMemberAccum < it.threshold }
  }
  val memberClaimableTiers = remember(selectedCustomer, selectedMemberAccum, memberRewardTiers) {
    if (selectedCustomer == null || !selectedCustomer.isMember) {
      emptyList()
    } else {
      memberRewardTiers
        .filter { tier ->
          selectedMemberAccum >= tier.threshold && !isTierClaimedInCurrentCycle(selectedCustomer, tier.tierLevel)
        }
        .sortedWith(compareByDescending<RewardTierItem> { it.threshold }.thenByDescending { it.tierLevel })
    }
  }
  val memberClaimableTier = memberClaimableTiers.firstOrNull()

  // Dynamic calculations: Promo/Diskon applies BEFORE Reward deduction
  // If a rental transaction (!saleOnly) includes Dijual (isSale) items, promo discount only applies to Disewa items.
  val itemsSubtotal = selectedItems.sumOf { it.lineTotal }
  val rentItemsSubtotal = if (saleOnly) {
    0L
  } else {
    selectedItems.filter { !it.isSale }.sumOf { it.lineTotal }
  }
  val hasSaleItems = saleOnly || selectedItems.any { it.isSale }
  val feesTotal = extraFees.sumOf { it.amount }
  val subtotal = itemsSubtotal + feesTotal
  val promoOnlyRentItemsActive = !saleOnly && hasSaleItems && promoCode.isNotBlank()
  val discountBase = if (promoOnlyRentItemsActive) rentItemsSubtotal else subtotal
  val rawDisc = discountValueText.toLongOrNull() ?: 0L
  val discountAmount = if (!discountEnabled) {
    0L
  } else if (discountType == "Persentase") {
    ((discountBase * rawDisc.coerceIn(0L, 100L)) / 100L)
  } else {
    rawDisc.coerceIn(0L, discountBase)
  }
  val totalAfterDiscount = (subtotal - discountAmount).coerceAtLeast(0L)
  val rewardDiscountAmount = when {
    activeVoucher != null -> activeVoucher.bonusAmount.coerceIn(0L, totalAfterDiscount)
    existing != null && selectedRewardVoucherId.isNotBlank() && selectedRewardVoucherId == existing.rewardVoucherId ->
      existing.rewardDiscountAmount.coerceIn(0L, totalAfterDiscount)
    else -> 0L
  }
  val rewardLabel = when {
    activeVoucher != null -> "Free Reward"
    rewardDiscountAmount > 0L -> existing?.rewardLabel?.ifBlank { "Free Reward" } ?: "Free Reward"
    else -> ""
  }
  val grandTotal = (totalAfterDiscount - rewardDiscountAmount).coerceAtLeast(0L)

  fun resolveProductBaseUnitPrice(prod: Product, isSale: Boolean): Long {
    return if (isSale) prod.salePrice else prod.rentPrice
  }

  fun resolveProductTotalPerQty(
    prod: Product?,
    fallbackUnitPrice: Long,
    fallbackLineTotal: Long,
    fallbackQty: Long,
    fallbackDiscount: Long,
    isSale: Boolean,
    targetDuration: Long,
    targetUnit: String
  ): Long {
    if (isSale) {
      return when {
        fallbackUnitPrice > 0L -> fallbackUnitPrice
        prod != null && prod.salePrice > 0L -> prod.salePrice
        fallbackQty > 0L && fallbackLineTotal > 0L ->
          ((fallbackLineTotal + fallbackDiscount) / fallbackQty).coerceAtLeast(0L)
        else -> 0L
      }
    }
    val dur = targetDuration.coerceAtLeast(1L)
    if (prod != null) {
      if (dur <= 1L) {
        return prod.rentPrice
      }
      val matchedPkg = prod.packagePrices.find {
        it.duration == dur && it.unit.equals(targetUnit, ignoreCase = true) && it.price > 0L
      }
      if (matchedPkg != null) {
        return matchedPkg.price
      }
      return prod.rentPrice * dur
    }
    return if (fallbackQty > 0L && fallbackLineTotal > 0L) {
      ((fallbackLineTotal + fallbackDiscount) / fallbackQty).coerceAtLeast(0L)
    } else {
      fallbackUnitPrice * dur
    }
  }

  fun recalculateItemsForDuration(newDuration: Long, newUnit: String, forceSaleState: Boolean? = null) {
    durationValue = newDuration.coerceAtLeast(1L)
    rentUnit = newUnit
    endMillis = computeEndMillis(startMillis, durationValue, rentUnit)
    for (i in selectedItems.indices) {
      val item = selectedItems[i]
      val itemIsSale = forceSaleState ?: (saleOnly || item.isSale)
      if (item.productId.startsWith("pkg_")) {
        val pkg = workspace.packages.find { "pkg_${it.id}" == item.productId }
        val baseDur = (pkg?.duration ?: item.durationValue).coerceAtLeast(1L)
        val baseUnit = pkg?.rentUnit ?: item.rentUnit
        val baseTotal = when {
          itemIsSale -> item.unitPrice * item.quantity
          durationValue == baseDur && rentUnit == baseUnit -> item.unitPrice * item.quantity
          else -> ((item.unitPrice.toDouble() / baseDur) * durationValue).toLong() * item.quantity
        }
        val newLineTotal = (baseTotal - item.discountAmount).coerceAtLeast(0L)
        selectedItems[i] = item.copy(
          durationValue = if (itemIsSale) 1L else durationValue,
          rentUnit = if (itemIsSale) "Item" else rentUnit,
          lineTotal = newLineTotal,
          isSale = itemIsSale
        )
      } else {
        val prod = workspace.products.find { it.id == item.productId }
        val unitBase = when {
          itemIsSale && item.isSale && item.unitPrice > 0L -> item.unitPrice
          prod != null -> resolveProductBaseUnitPrice(prod, itemIsSale)
          else -> item.unitPrice
        }
        val perQty = resolveProductTotalPerQty(
          prod = prod,
          fallbackUnitPrice = unitBase,
          fallbackLineTotal = item.lineTotal,
          fallbackQty = item.quantity,
          fallbackDiscount = item.discountAmount,
          isSale = itemIsSale,
          targetDuration = durationValue,
          targetUnit = rentUnit
        )
        val baseTotal = perQty * item.quantity
        val newLineTotal = (baseTotal - item.discountAmount).coerceAtLeast(0L)
        selectedItems[i] = item.copy(
          unitPrice = unitBase,
          durationValue = if (itemIsSale) 1L else durationValue,
          rentUnit = if (itemIsSale) "Item" else rentUnit,
          lineTotal = newLineTotal,
          isSale = itemIsSale
        )
      }
    }
  }

  val isCompletedLocked = existing?.transactionStatus == "Selesai"

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(
      title = if (existing == null) "Tambah Transaksi" else "Ubah Transaksi",
      onBack = onBack
    )

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      if (isCompletedLocked) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = BadgeProGreen.copy(alpha = 0.08f),
          border = BorderStroke(1.dp, BadgeProGreen.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = BadgeProGreen, modifier = Modifier.size(18.dp))
            Text(
              text = "Transaksi yang sudah Selesai terkunci dan tidak dapat diubah, ditambah, atau dikurangi.",
              style = MaterialTheme.typography.bodySmall,
              color = TextPrimary
            )
          }
        }
      }
      // Pilih Waktu Transaksi
      if (canPickTime) {
        SwitchSettingRow(
          title = "Pilih Waktu Transaksi",
          subtitle = "Aktifkan untuk memilih tanggal transaksi lain (otomatis berstatus Booking)",
          checked = customTimeEnabled,
          onCheckedChange = {
            customTimeEnabled = it
            if (it) {
              transactionStatus = "Booking"
              transactionDateMillis = startMillis
              endMillis = computeEndMillis(startMillis, durationValue, rentUnit)
            } else {
              val now = System.currentTimeMillis()
              transactionDateMillis = now
              startMillis = now
              endMillis = computeEndMillis(now, durationValue, rentUnit)
              transactionStatus = if (saleOnly) "Selesai" else "Aktif"
              paymentStatus = "Lunas"
            }
          }
        )
        if (customTimeEnabled) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            RentTapFieldLabel("Tanggal Transaksi")
            DateField(
              text = formatDateSlash(transactionDateMillis),
              onClick = { pickingDateType = "trx" }
            )
          }
        }
      }

      // Hanya Transaksi Penjualan
      SwitchSettingRow(
        title = "Hanya Transaksi Penjualan",
        subtitle = "Aktifkan jika transaksi hanya berupa penjualan barang tanpa penyewaan",
        checked = saleOnly,
        onCheckedChange = {
          saleOnly = it
          recalculateItemsForDuration(durationValue, rentUnit, forceSaleState = it)
          val curPromo = workspace.promos.find { p -> p.code.equals(promoCode.trim(), ignoreCase = true) }
          if (curPromo != null && ((it && !curPromo.effectiveApplyToSale()) || (!it && !curPromo.effectiveApplyToRent()))) {
            promoCode = ""
            discountValueText = ""
          }
        }
      )

      if (!saleOnly) {
        // Mulai Sewa & Selesai Sewa
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            RentTapFieldLabel("Mulai Sewa")
            DateField(
              text = formatDateSlash(startMillis),
              onClick = { pickingDateType = "start" }
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            RentTapFieldLabel("Selesai Sewa")
            DateField(
              text = formatDateSlash(endMillis),
              onClick = { pickingDateType = "end" }
            )
          }
        }

        // Quick 1 Hari .. 7 Hari chips
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          (1L..7L).forEach { day ->
            val selected = rentUnit == "Hari" && durationValue == day
            Surface(
              onClick = { recalculateItemsForDuration(day, "Hari") },
              shape = RoundedCornerShape(8.dp),
              color = if (selected) BurgundyPrimary else SurfaceWhite,
              border = BorderStroke(1.dp, if (selected) BurgundyPrimary else CardBorderLight),
              modifier = Modifier.height(38.dp)
            ) {
              Box(
                modifier = Modifier.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "$day Hari",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = if (selected) Color.White else TextPrimary
                )
              }
            }
          }
        }

        // Scroll track indicator: ◀ ━━━━━ ▶
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Icon(
            imageVector = Icons.Default.ArrowLeft,
            contentDescription = null,
            tint = Color(0xFF8E8E93),
            modifier = Modifier.size(16.dp)
          )
          Box(
            modifier = Modifier
              .weight(1f)
              .height(6.dp)
              .background(Color(0xFF8E8E93), RoundedCornerShape(3.dp))
          )
          Icon(
            imageVector = Icons.Default.ArrowRight,
            contentDescription = null,
            tint = Color(0xFF8E8E93),
            modifier = Modifier.size(16.dp)
          )
        }

        // Satuan Penyewaan
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          RentTapFieldLabel("Satuan Penyewaan")
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            listOf("Hari", "Pekan", "Bulan").forEach { unit ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .clickable { recalculateItemsForDuration(durationValue, unit) }
                  .padding(end = 16.dp)
              ) {
                RadioButton(
                  selected = rentUnit == unit,
                  onClick = { recalculateItemsForDuration(durationValue, unit) },
                  colors = RadioButtonDefaults.colors(selectedColor = BurgundyPrimary)
                )
                Text(unit, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
              }
            }
          }
        }

        Text(
          text = "Durasi Sewa: $durationValue $rentUnit",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = BurgundyPrimary
        )
      }

      // Pelanggan Section
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Pelanggan",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = TextPrimary
        )

        Surface(
          onClick = { showCustomerSheet = true },
          shape = RoundedCornerShape(8.dp),
          color = SurfaceWhite,
          border = BorderStroke(1.dp, CardBorderLight),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("selector_pelanggan")
        ) {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            val displayText = if (selectedCustomerName.isNotBlank()) {
              "$selectedCustomerName +(${formatDisplayPhone(selectedCustomerPhone)})"
            } else {
              "Pilih Pelanggan (Umum/Member)"
            }
            Text(
              text = displayText,
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            Icon(
              imageVector = Icons.Default.KeyboardArrowDown,
              contentDescription = null,
              tint = TextSecondary
            )
          }
        }

        Text(
          text = "Pilih pelanggan atau member jika ingin mencatat member/reward.",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )

        if (selectedCustomer != null && (selectedCustomer.isMember || selectedMemberAccum > 0L || memberCurrentTier != null)) {
          val isMemberCust = selectedCustomer.isMember
          val hasClaimable = isMemberCust && memberClaimableTier != null
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = when {
              hasClaimable -> BadgeProGreen.copy(alpha = 0.08f)
              !isMemberCust -> Color(0xFFF3F4F6)
              else -> BurgundyLight.copy(alpha = 0.28f)
            },
            border = BorderStroke(
              1.dp,
              when {
                hasClaimable -> BadgeProGreen.copy(alpha = 0.55f)
                !isMemberCust -> CardBorderLight
                else -> BurgundyPrimary.copy(alpha = 0.25f)
              }
            ),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.weight(1f)
                ) {
                  Icon(
                    imageVector = if (isMemberCust) Icons.Outlined.CardGiftcard else Icons.Default.Lock,
                    contentDescription = null,
                    tint = when {
                      hasClaimable -> BadgeProGreen
                      !isMemberCust -> Color(0xFF4B5563)
                      else -> BurgundyPrimary
                    },
                    modifier = Modifier.size(20.dp)
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                      Text(
                        text = when {
                          isMemberCust && memberCurrentTier != null -> "Member • Tier ${memberCurrentTier.tierLevel}"
                          isMemberCust -> "Member"
                          memberCurrentTier != null -> "Pelanggan Baru • Tier ${memberCurrentTier.tierLevel}"
                          else -> "Pelanggan Baru"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                      )
                      if (isMemberCust && availableVouchers.isNotEmpty()) {
                        StatusPillBadge(
                          text = "${availableVouchers.size} Voucher",
                          color = BadgeProGreen
                        )
                      }
                    }
                    Text(
                      text = "Akumulasi sewa selesai: ${formatRupiah(selectedMemberAccum)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = TextSecondary
                    )
                  }
                }

                if (!isMemberCust) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFE5E7EB)
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Terkunci",
                        tint = Color(0xFF4B5563),
                        modifier = Modifier.size(14.dp)
                      )
                      Text(
                        text = "Terkunci",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4B5563)
                      )
                    }
                  }
                } else if (memberClaimableTier != null && canClaimReward) {
                  Surface(
                    onClick = {
                      val codeNum = (1000..9999).random()
                      val now = System.currentTimeMillis()
                      val lifetimeSum = computeCustomerLifetimeAccumulation(selectedCustomer, workspace.transactions)
                      val effectiveTotal = maxOf(lifetimeSum, selectedCustomer.rewardAccumulationBaseline + selectedMemberAccum)
                      val carryOver = (selectedMemberAccum - memberClaimableTier.threshold).coerceAtLeast(0L)
                      val newBaseline = (effectiveTotal - carryOver).coerceAtLeast(0L)
                      val newVoucher = RewardVoucher(
                        id = "REW-TRX-$codeNum",
                        customerId = selectedCustomer.id,
                        tierName = "Tier ${memberClaimableTier.tierLevel} • Free Reward ${formatRupiah(memberClaimableTier.bonusAmount)}",
                        bonusAmount = memberClaimableTier.bonusAmount,
                        createdAtMillis = now,
                        status = "Tersedia",
                        cycle = selectedCustomer.rewardCycle
                      )
                      val claimMsg = if (carryOver > 0L) {
                        "Reward Tier ${memberClaimableTier.tierLevel} (${formatRupiah(memberClaimableTier.bonusAmount)}) diklaim! Sisa akumulasi: ${formatRupiah(carryOver)}"
                      } else {
                        "Reward Tier ${memberClaimableTier.tierLevel} (${formatRupiah(memberClaimableTier.bonusAmount)}) diklaim! Akumulasi reset ke Rp0"
                      }
                      viewModel.saveCustomer(
                        customer = selectedCustomer.copy(
                          rewardAccumulation = carryOver,
                          rewardAccumulationBaseline = newBaseline,
                          rewardCycle = selectedCustomer.rewardCycle + 1,
                          rewardResetAtMillis = now,
                          rewardVouchers = selectedCustomer.rewardVouchers + newVoucher
                        ),
                        successMessage = claimMsg
                      ) {
                        selectedRewardVoucherId = newVoucher.id
                      }
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = BadgeProGreen,
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("btn_claim_member_reward")
                  ) {
                    Text(
                      text = "Klaim ${formatRupiah(memberClaimableTier.bonusAmount)}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                  }
                }
              }

              if (!isMemberCust) {
                Text(
                  text = "Akumulasi & tier tercatat otomatis, namun klaim reward terkunci sampai pelanggan menjadi Member.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary
                )
              } else {
                when {
                  memberClaimableTier != null -> {
                    val carryPreview = (selectedMemberAccum - memberClaimableTier.threshold).coerceAtLeast(0L)
                    Text(
                      text = "Akumulasi mencapai Tier ${memberClaimableTier.tierLevel} (${formatRupiah(memberClaimableTier.threshold)}). Sisa akumulasi setelah klaim: ${formatRupiah(carryPreview)}.",
                      style = MaterialTheme.typography.bodySmall,
                      color = BadgeProGreen
                    )
                  }
                  memberCurrentTier != null -> {
                    val nextInfo = if (memberNextTier != null) {
                      " • Kurang ${formatRupiah((memberNextTier.threshold - selectedMemberAccum).coerceAtLeast(0L))} ke Tier ${memberNextTier.tierLevel}"
                    } else {
                      ""
                    }
                    Text(
                      text = "Reward Tier ${memberCurrentTier.tierLevel} sudah diklaim$nextInfo",
                      style = MaterialTheme.typography.bodySmall,
                      color = TextSecondary
                    )
                  }
                  memberNextTier != null -> {
                    val remaining = (memberNextTier.threshold - selectedMemberAccum).coerceAtLeast(0L)
                    Text(
                      text = "Kurang ${formatRupiah(remaining)} untuk mencapai Tier ${memberNextTier.tierLevel} (Bonus ${formatRupiah(memberNextTier.bonusAmount)})",
                      style = MaterialTheme.typography.bodySmall,
                      color = TextSecondary
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Jaminan Section (Hidden when saleOnly)
      if (!saleOnly) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          RentTapFieldLabel("Jaminan")
          Box {
            Surface(
              onClick = { showCollateralMenu = true },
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = collateralName.ifBlank { "KTP" },
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f)
                )
                Icon(
                  imageVector = Icons.Default.KeyboardArrowDown,
                  contentDescription = null,
                  tint = TextSecondary
                )
              }
            }
            DropdownMenu(
              expanded = showCollateralMenu,
              onDismissRequest = { showCollateralMenu = false },
              containerColor = SurfaceWhite
            ) {
              listOf("KTP", "SIM A", "SIM C", "Kartu Pelajar", "Paspor", "Lainnya").forEach { item ->
                DropdownMenuItem(
                  text = { Text(item) },
                  onClick = {
                    collateralName = item
                    showCollateralMenu = false
                  }
                )
              }
            }
          }
        }
      }

      // Produk Section (Screenshot 112)
      val productItems = selectedItems.filter { !it.productId.startsWith("pkg_") }
      val packageItems = selectedItems.filter { it.productId.startsWith("pkg_") }

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Produk", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        if (productItems.isEmpty()) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(vertical = 20.dp, horizontal = 16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Text(
                text = "Belum ada produk yang ditambahkan",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
              )
              if (canAddProd) {
                RentTapPrimaryButton(
                  text = "Tambah Produk",
                  onClick = { showProductPicker = true },
                  tag = "btn_add_trx_product"
                )
              }
            }
          }
        } else {
          productItems.forEach { item ->
            val actualIdx = selectedItems.indexOf(item)
            val prod = workspace.products.find { it.id == item.productId }
            val itemIsSale = saleOnly || item.isSale
            val perQty = resolveProductTotalPerQty(
              prod = prod,
              fallbackUnitPrice = item.unitPrice,
              fallbackLineTotal = item.lineTotal,
              fallbackQty = item.quantity,
              fallbackDiscount = item.discountAmount,
              isSale = itemIsSale,
              targetDuration = item.durationValue,
              targetUnit = item.rentUnit
            )
            val isPackageRate = !itemIsSale && item.durationValue > 1L && perQty != item.unitPrice * item.durationValue
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = SurfaceWhite,
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                ProductThumbnail(
                  imageKey = item.imageKey,
                  contentDescription = item.productName,
                  modifier = Modifier.size(46.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Text(
                      text = item.productName,
                      style = MaterialTheme.typography.titleSmall,
                      color = TextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                      shape = RoundedCornerShape(4.dp),
                      color = if (itemIsSale) Color(0xFFE8F5E9) else BurgundyLight
                    ) {
                      Text(
                        text = if (itemIsSale) "Jual" else "Sewa",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (itemIsSale) BadgeProGreen else BurgundyPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                      )
                    }
                  }
                  Text(
                    text = when {
                      itemIsSale -> "${formatRupiah(perQty)} x ${item.quantity} Item"
                      isPackageRate -> "Paket ${item.durationValue} ${item.rentUnit}: ${formatRupiah(perQty)} x ${item.quantity}"
                      else -> "${formatRupiah(item.unitPrice)} x ${item.durationValue} ${item.rentUnit}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                  )
                  if (item.discountAmount > 0L) {
                    Text(
                      text = "Diskon item: -${formatRupiah(item.discountAmount)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = DestructiveRed
                    )
                  }
                  if (item.notes.isNotBlank()) {
                    Text(
                      text = "Catatan: ${item.notes}",
                      style = MaterialTheme.typography.labelSmall,
                      color = TextMuted
                    )
                  }
                  Text(
                    text = formatRupiah(item.lineTotal),
                    style = MaterialTheme.typography.titleSmall,
                    color = BurgundyPrimary
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  if (if (item.quantity > 1L) canEditProd else canDeleteProd) {
                    IconButton(
                      onClick = {
                        if (actualIdx in selectedItems.indices) {
                          if (item.quantity > 1L) {
                            val newQty = item.quantity - 1L
                            val newLine = (perQty * newQty - item.discountAmount).coerceAtLeast(0L)
                            selectedItems[actualIdx] = item.copy(quantity = newQty, lineTotal = newLine)
                          } else {
                            selectedItems.removeAt(actualIdx)
                          }
                        }
                      },
                      modifier = Modifier.size(40.dp)
                    ) {
                      Icon(
                        imageVector = if (item.quantity > 1L) Icons.Default.Remove else Icons.Default.DeleteOutline,
                        contentDescription = "Kurangi",
                        tint = if (item.quantity > 1L) TextPrimary else DestructiveRed
                      )
                    }
                  }
                  Text(
                    text = item.quantity.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 4.dp)
                  )
                  if (canEditProd) {
                    IconButton(
                      onClick = {
                        if (actualIdx in selectedItems.indices) {
                          val newQty = item.quantity + 1L
                          val newLine = (perQty * newQty - item.discountAmount).coerceAtLeast(0L)
                          selectedItems[actualIdx] = item.copy(quantity = newQty, lineTotal = newLine)
                        }
                      },
                      modifier = Modifier.size(40.dp)
                    ) {
                      Icon(Icons.Default.Add, contentDescription = "Tambah", tint = BurgundyPrimary)
                    }
                  }
                }
              }
            }
          }
          if (canAddProd) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
              RentTapPrimaryButton(
                text = "Tambah Produk",
                onClick = { showProductPicker = true },
                tag = "btn_add_trx_product"
              )
            }
          }
        }
      }

      // Paket Produk Section (Screenshot 112)
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Paket Produk", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        if (packageItems.isEmpty()) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, CardBorderLight),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(vertical = 20.dp, horizontal = 16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(
                imageVector = Icons.Outlined.FormatListBulleted,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(36.dp)
              )
              Text(
                text = "Belum ada paket produk yang ditambahkan",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
              )
              if (canAddPkg) {
                RentTapPrimaryButton(
                  text = "Tambah Paket Produk",
                  onClick = { showPackagePicker = true },
                  tag = "btn_add_trx_package"
                )
              }
            }
          }
        } else {
          packageItems.forEach { pkgItem ->
            val actualIdx = selectedItems.indexOf(pkgItem)
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = SurfaceWhite,
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Outlined.Layers,
                  contentDescription = null,
                  tint = BurgundyPrimary,
                  modifier = Modifier.size(36.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(pkgItem.productName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                  Text(
                    text = if (saleOnly) {
                      "${formatRupiah(pkgItem.unitPrice)} x ${pkgItem.quantity}"
                    } else {
                      "${formatRupiah(pkgItem.unitPrice)} / ${pkgItem.durationValue} ${pkgItem.rentUnit} x ${pkgItem.quantity}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                  )
                  if (pkgItem.componentItems.isNotEmpty()) {
                    Text(
                      text = "Isi: ${pkgItem.componentItems.joinToString(", ") { "${it.quantity * pkgItem.quantity}x ${it.productName}" }}",
                      style = MaterialTheme.typography.labelSmall,
                      color = TextMuted
                    )
                  }
                  Text(
                    text = formatRupiah(pkgItem.lineTotal),
                    style = MaterialTheme.typography.titleSmall,
                    color = BurgundyPrimary
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  if (if (pkgItem.quantity > 1L) canEditPkg else canDeletePkg) {
                    IconButton(
                      onClick = {
                        if (actualIdx in selectedItems.indices) {
                          if (pkgItem.quantity > 1L) {
                            val newQty = pkgItem.quantity - 1L
                            val unitTotal = if (pkgItem.quantity > 0) pkgItem.lineTotal / pkgItem.quantity else pkgItem.unitPrice
                            selectedItems[actualIdx] = pkgItem.copy(quantity = newQty, lineTotal = unitTotal * newQty)
                          } else {
                            selectedItems.removeAt(actualIdx)
                          }
                        }
                      },
                      modifier = Modifier.size(36.dp)
                    ) {
                      Icon(
                        imageVector = if (pkgItem.quantity > 1L) Icons.Default.Remove else Icons.Default.DeleteOutline,
                        contentDescription = "Kurangi paket",
                        tint = if (pkgItem.quantity > 1L) TextPrimary else DestructiveRed
                      )
                    }
                  }
                  Text(
                    text = pkgItem.quantity.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 4.dp)
                  )
                  if (canEditPkg) {
                    IconButton(
                      onClick = {
                        if (actualIdx in selectedItems.indices) {
                          val newQty = pkgItem.quantity + 1L
                          val unitTotal = if (pkgItem.quantity > 0) pkgItem.lineTotal / pkgItem.quantity else pkgItem.unitPrice
                          selectedItems[actualIdx] = pkgItem.copy(quantity = newQty, lineTotal = unitTotal * newQty)
                        }
                      },
                      modifier = Modifier.size(36.dp)
                    ) {
                      Icon(Icons.Default.Add, contentDescription = "Tambah paket", tint = BurgundyPrimary)
                    }
                  }
                }
              }
            }
          }
          if (canAddPkg) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
              RentTapPrimaryButton(
                text = "Tambah Paket Produk",
                onClick = { showPackagePicker = true },
                tag = "btn_add_trx_package"
              )
            }
          }
        }
      }

      // Biaya Tambahan Section (Screenshot 112)
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Biaya Tambahan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        if (extraFees.isNotEmpty()) {
          extraFees.forEachIndexed { idx, fee ->
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = SurfaceWhite,
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column {
                  Text(fee.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                  Text(formatRupiah(fee.amount), style = MaterialTheme.typography.bodySmall, color = BurgundyPrimary)
                }
                if (canDeleteFee) {
                  IconButton(onClick = { if (idx in extraFees.indices) extraFees.removeAt(idx) }) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus biaya", tint = DestructiveRed)
                  }
                }
              }
            }
          }
        }
        if (canAddFee) {
          RentTapPrimaryButton(
            text = "+ Tambah Biaya Tambahan",
            onClick = { showExtraFeeDialog = true },
            tag = "btn_add_extra_fee"
          )
        }
      }

      // Status Transaksi (Screenshot 112)
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("Status Transaksi", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
          Spacer(Modifier.width(6.dp))
          IconButton(
            onClick = { showStatusInfoDialog = true },
            modifier = Modifier.size(24.dp)
          ) {
            Icon(Icons.Outlined.Info, contentDescription = "Info status", tint = TextPrimary, modifier = Modifier.size(18.dp))
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          val allowedStatuses = listOf("Booking", "Aktif", "Selesai")
          allowedStatuses.forEach { st ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clickable {
                  if (st == "Selesai" && paymentStatus != "Lunas") {
                    viewModel.emitMessage("Transaksi belum lunas tidak dapat diselesaikan")
                  } else {
                    transactionStatus = st
                  }
                }
                .padding(end = 16.dp)
            ) {
              RadioButton(
                selected = transactionStatus == st,
                onClick = {
                  if (st == "Selesai" && paymentStatus != "Lunas") {
                    viewModel.emitMessage("Transaksi belum lunas tidak dapat diselesaikan")
                  } else {
                    transactionStatus = st
                  }
                },
                colors = RadioButtonDefaults.colors(selectedColor = BurgundyPrimary)
              )
              Text(st, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
          }
        }
      }

      // Diskon
      if (canUseDiscount) {
        SwitchSettingRow(
          title = "Diskon",
          subtitle = "Aktifkan untuk menambahkan diskon manual atau promo",
          checked = discountEnabled,
          onCheckedChange = {
            discountEnabled = it
            if (!it) {
              promoCode = ""
              discountValueText = ""
            }
          }
        )
        if (discountEnabled) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                  selected = discountType == "Nominal",
                  onClick = { discountType = "Nominal" },
                  colors = RadioButtonDefaults.colors(selectedColor = BurgundyPrimary)
                )
                Text("Nominal", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.width(8.dp))
                RadioButton(
                  selected = discountType == "Persentase",
                  onClick = { discountType = "Persentase" },
                  colors = RadioButtonDefaults.colors(selectedColor = BurgundyPrimary)
                )
                Text("Persentase", style = MaterialTheme.typography.bodyMedium)
              }
              RentTapTextField(
                value = discountValueText,
                onValueChange = { txt ->
                  discountValueText = txt.filter { it.isDigit() }
                  promoCode = ""
                },
                placeholder = if (discountType == "Persentase") "%" else "Rp",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(130.dp)
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              RentTapDropdownSelector(
                text = promoCode,
                placeholder = "Pakai Promo (Opsional)",
                onClick = { showPromoSheet = true },
                modifier = Modifier
                  .weight(1f)
                  .testTag("selector_promo")
              )
              if (promoCode.isNotBlank()) {
                Surface(
                  onClick = {
                    promoCode = ""
                    discountValueText = ""
                  },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(1.dp, CardBorderLight),
                  color = SurfaceWhite,
                  modifier = Modifier.size(50.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = "Hapus promo", tint = TextSecondary)
                  }
                }
              }
            }
            if (promoOnlyRentItemsActive) {
              Text(
                text = "Potongan promo dihitung hanya dari total barang Disewa (${formatRupiah(rentItemsSubtotal)})",
                style = MaterialTheme.typography.bodySmall,
                color = BurgundyPrimary
              )
            }
          }
        }
      }

      // Pakai Reward (Muncul otomatis jika Member memiliki Voucher Reward tersedia)
      if (canUseReward && (availableVouchers.isNotEmpty() || (existing != null && existing.rewardDiscountAmount > 0L))) {
        val rewardChecked = selectedRewardVoucherId.isNotBlank() && rewardDiscountAmount > 0L
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = if (rewardChecked) BadgeProGreen.copy(alpha = 0.08f) else SurfaceWhite,
          border = BorderStroke(1.dp, if (rewardChecked) BadgeProGreen else CardBorderLight),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
              ) {
                Icon(
                  imageVector = Icons.Outlined.CardGiftcard,
                  contentDescription = null,
                  tint = BadgeProGreen,
                  modifier = Modifier.size(22.dp)
                )
                Column {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    Text(
                      text = "Pakai Reward",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = TextPrimary
                    )
                    if (availableVouchers.isNotEmpty()) {
                      StatusPillBadge(
                        text = "${availableVouchers.size} Tersedia",
                        color = BadgeProGreen
                      )
                    }
                  }
                  Text(
                    text = if (rewardChecked) {
                      "Reward $rewardLabel (-${formatRupiah(rewardDiscountAmount)}) diterapkan"
                    } else {
                      "Member memiliki voucher reward yang bisa digunakan"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (rewardChecked) BadgeProGreen else TextSecondary
                  )
                }
              }
              Switch(
                checked = rewardChecked,
                onCheckedChange = { checked ->
                  selectedRewardVoucherId = if (checked) {
                    availableVouchers.firstOrNull()?.id ?: existing?.rewardVoucherId.orEmpty()
                  } else {
                    ""
                  }
                },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BadgeProGreen),
                modifier = Modifier.testTag("switch_use_reward")
              )
            }

            if (availableVouchers.isNotEmpty()) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                availableVouchers.forEach { voucher ->
                  val isSelected = selectedRewardVoucherId == voucher.id
                  Surface(
                    onClick = {
                      selectedRewardVoucherId = if (isSelected) "" else voucher.id
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) BadgeProGreen else SurfaceWhite,
                    border = BorderStroke(1.dp, if (isSelected) BadgeProGreen else CardBorderLight)
                  ) {
                    Text(
                      text = "Free Reward ${formatRupiah(voucher.bonusAmount)}",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = if (isSelected) Color.White else TextPrimary,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Catatan (Opsional)
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        RentTapFieldLabel("Catatan (Opsional)")
        RentTapTextField(
          value = notes,
          onValueChange = { notes = it },
          placeholder = "Masukkan Catatan",
          singleLine = false,
          minLines = 3
        )
      }

      // Subtotal Produk & Biaya Card
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFFDEEF2),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Subtotal Produk & Biaya",
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary
            )
            Text(
              text = formatRupiah(subtotal),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )
          }
          if (discountAmount > 0L) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = if (promoCode.isNotBlank()) "Diskon ($promoCode)" else "Diskon",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
              )
              Text(
                text = "-${formatRupiah(discountAmount)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = DestructiveRed
              )
            }
          }
          if (rewardDiscountAmount > 0L) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Reward $rewardLabel",
                style = MaterialTheme.typography.bodySmall,
                color = BadgeProGreen
              )
              Text(
                text = "-${formatRupiah(rewardDiscountAmount)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = BadgeProGreen
              )
            }
          }
          if (discountAmount > 0L || rewardDiscountAmount > 0L) {
            HorizontalDivider(color = Color(0xFFF3C6D3))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Total Akhir",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = BurgundyPrimary
              )
              Text(
                text = formatRupiah(grandTotal),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = BurgundyPrimary
              )
            }
          }
        }
      }

      Spacer(Modifier.height(16.dp))
    }

    // Sticky Footer Total + Bayar (Screenshots 111 & 112)
    Surface(
      color = SurfaceWhite,
      shadowElevation = 8.dp,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier
          .imePadding()
          .then(if (onBack != null) Modifier.navigationBarsPadding() else Modifier)
      ) {
        HorizontalDivider(color = DividerLight)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column {
            Text("Total", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(
              text = formatRupiah(grandTotal),
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
              fontWeight = FontWeight.Bold
            )
          }
          RentTapPrimaryButton(
            text = if (isCompletedLocked) "Terkunci" else "Bayar",
            enabled = !isCompletedLocked && grandTotal > 0L,
            onClick = {
              if (isCompletedLocked) {
                viewModel.emitMessage("Transaksi yang sudah selesai tidak dapat diubah")
                return@RentTapPrimaryButton
              }
              val isTodayTransaction = existing == null && !customTimeEnabled && isSameWibDay(startMillis, System.currentTimeMillis())
              if (isTodayTransaction && transactionStatus != "Booking") {
                paymentStatus = "Lunas"
                paidAmountInput = grandTotal.toString()
                if (saleOnly) transactionStatus = "Selesai"
              } else {
                if (paymentStatus.isBlank()) {
                  paymentStatus = if (transactionStatus == "Booking") "Sebagian" else "Lunas"
                }
                if (paymentStatus == "Lunas") {
                  paidAmountInput = grandTotal.toString()
                } else if (paidAmountInput.isBlank() || paidAmountInput == "0") {
                  paidAmountInput = if (grandTotal > 0L && paymentStatus == "Sebagian") (grandTotal / 2L).toString() else "0"
                }
              }
              showPaymentDialog = true
            },
            modifier = Modifier.width(140.dp),
            tag = "btn_pay_transaction"
          )
        }
      }
    }
  }

  // Unified Date Picker
  pickingDateType?.let { dateType ->
    val initial = when (dateType) {
      "trx" -> transactionDateMillis
      "start" -> startMillis
      "end" -> endMillis
      "payment" -> paymentDateMillis
      else -> System.currentTimeMillis()
    }
    RentTapDatePickerDialog(
      initialMillis = initial,
      onDismiss = { pickingDateType = null },
      onConfirmDate = { selected ->
        when (dateType) {
          "trx" -> {
            transactionDateMillis = selected
            startMillis = selected
            endMillis = computeEndMillis(selected, durationValue, rentUnit)
          }
          "start" -> {
            startMillis = selected
            transactionDateMillis = selected
            endMillis = computeEndMillis(selected, durationValue, rentUnit)
          }
          "end" -> {
            endMillis = selected.coerceAtLeast(startMillis)
            val diffDays = ((endMillis - startMillis) / (24 * 3600 * 1000L)).coerceAtLeast(1L)
            if (rentUnit == "Hari") {
              durationValue = diffDays
              recalculateItemsForDuration(durationValue, rentUnit)
            }
          }
          "payment" -> paymentDateMillis = selected
        }
        pickingDateType = null
      }
    )
  }

  // Modal Dialog Pembayaran (Screenshot 113)
  if (showPaymentDialog) {
    Dialog(
      onDismissRequest = { showPaymentDialog = false },
      properties = DialogProperties(
        usePlatformDefaultWidth = false,
        dismissOnBackPress = true,
        dismissOnClickOutside = true,
        decorFitsSystemWindows = false
      )
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.5f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { showPaymentDialog = false }
          .statusBarsPadding()
          .imePadding()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = SurfaceWhite,
          modifier = Modifier
            .fillMaxWidth()
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null
            ) { /* Consume click inside surface so it does not dismiss */ }
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            // Fixed Header: Pembayaran + close button
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Pembayaran",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
              Surface(
                onClick = { showPaymentDialog = false },
                shape = CircleShape,
                color = Color(0xFFF1F3F4),
                modifier = Modifier.size(32.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Tutup",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            }
            HorizontalDivider(color = DividerLight)
            Column(
              modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

            // Pink summary card
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color(0xFFFDEEF2),
              border = BorderStroke(1.dp, Color(0xFFF8D7E0)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                  Text(formatRupiah(subtotal), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
                if (discountAmount > 0L) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text(
                      text = if (promoCode.isNotBlank()) "Diskon ($promoCode)" else "Diskon",
                      style = MaterialTheme.typography.bodyMedium,
                      color = TextPrimary
                    )
                    Text("-${formatRupiah(discountAmount)}", style = MaterialTheme.typography.bodyMedium, color = DestructiveRed)
                  }
                }
                if (rewardDiscountAmount > 0L) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text(
                      text = "Reward $rewardLabel",
                      style = MaterialTheme.typography.bodyMedium,
                      color = BadgeProGreen
                    )
                    Text(
                      text = "-${formatRupiah(rewardDiscountAmount)}",
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = BadgeProGreen
                    )
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    "Total Tagihan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = BurgundyPrimary
                  )
                  Text(
                    formatRupiah(grandTotal),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = BurgundyPrimary
                  )
                }
              }
            }

            // Status Pembayaran (Sebaris rapi: Lunas, Sebagian, Terhutang)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              RentTapFieldLabel("Status Pembayaran")
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                listOf("Lunas", "Sebagian", "Terhutang").forEach { status ->
                  val isSelected = paymentStatus == status
                  val selectStatus = {
                    paymentStatus = status
                    if (status != "Lunas" && transactionStatus == "Selesai") {
                      transactionStatus = if (saleOnly) "Booking" else "Aktif"
                    }
                    if (status == "Lunas") {
                      paidAmountInput = grandTotal.toString()
                    } else if (status == "Terhutang") {
                      paidAmountInput = "0"
                    } else if (status == "Sebagian") {
                      if (paidAmountInput == "0" || paidAmountInput == grandTotal.toString()) {
                        paidAmountInput = (grandTotal / 2L).toString()
                      }
                    }
                  }
                  Surface(
                    onClick = selectStatus,
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) BurgundyPrimary.copy(alpha = 0.09f) else SurfaceWhite,
                    border = BorderStroke(1.dp, if (isSelected) BurgundyPrimary else CardBorderLight),
                    modifier = Modifier
                      .weight(1f)
                      .height(42.dp)
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.Center
                    ) {
                      Box(
                        modifier = Modifier
                          .size(15.dp)
                          .clip(CircleShape)
                          .background(Color.Transparent)
                          .let { mod ->
                            mod
                          },
                        contentAlignment = Alignment.Center
                      ) {
                        Surface(
                          shape = CircleShape,
                          color = Color.Transparent,
                          border = BorderStroke(1.5.dp, if (isSelected) BurgundyPrimary else TextSecondary),
                          modifier = Modifier.size(15.dp)
                        ) {
                          if (isSelected) {
                            Box(
                              modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(BurgundyPrimary)
                            )
                          }
                        }
                      }
                      Spacer(Modifier.width(5.dp))
                      Text(
                        text = status,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) BurgundyPrimary else TextPrimary,
                        maxLines = 1,
                        softWrap = false
                      )
                    }
                  }
                }
              }
            }

            // Jumlah Pembayaran
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              RentTapFieldLabel("Jumlah Pembayaran")
              RentTapTextField(
                value = paidAmountInput,
                onValueChange = { txt ->
                  val digits = txt.filter { it.isDigit() }
                  paidAmountInput = digits
                  val amt = digits.toLongOrNull() ?: 0L
                  if (grandTotal > 0L && amt >= grandTotal) {
                    paymentStatus = "Lunas"
                  }
                },
                placeholder = "0",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
              )
              val currentPaid = paidAmountInput.toLongOrNull() ?: 0L
              val sisaTagihan = (grandTotal - currentPaid).coerceAtLeast(0L)
              Row(modifier = Modifier.padding(top = 2.dp)) {
                Text("Sisa tagihan: ", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(
                  formatRupiah(sisaTagihan),
                  style = MaterialTheme.typography.bodySmall,
                  color = DestructiveRed,
                  fontWeight = FontWeight.Bold
                )
              }
            }

            // Sync with profile.activePaymentMethods
            val configuredMethods = remember(workspace.profile.activePaymentMethods) {
              val raw = workspace.profile.activePaymentMethods.ifEmpty { listOf("Tunai", "QRIS", "Transfer") }
              val mapped = raw.map { if (it.equals("E-Wallet", ignoreCase = true)) "Wallet" else it }.distinct()
              mapped.ifEmpty { listOf("Tunai", "QRIS", "Transfer") }
            }

            // Metode Pembayaran
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              RentTapFieldLabel("Metode Pembayaran")
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                configuredMethods.forEach { method ->
                  val isSelected = paymentMethod.equals(method, ignoreCase = true)
                  Surface(
                    onClick = { paymentMethod = method },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) BurgundyPrimary else SurfaceWhite,
                    border = BorderStroke(1.dp, if (isSelected) BurgundyPrimary else CardBorderLight),
                    modifier = Modifier
                      .weight(1f)
                      .height(40.dp)
                  ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 2.dp)) {
                      Text(
                        text = method,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color.White else BurgundyPrimary,
                        fontSize = if (configuredMethods.size >= 4) 11.sp else 13.sp,
                        maxLines = 1
                      )
                    }
                  }
                }
              }
            }

            // Info Banner
            val infoText = when {
              paymentMethod.equals("QRIS", ignoreCase = true) ->
                "Info QRIS: Scan kode QRIS ${workspace.profile.qrisName.ifBlank { workspace.profile.businessName }}."
              paymentMethod.equals("Transfer", ignoreCase = true) ->
                "Info Transfer: Pembayaran transfer ke rekening kasir ${workspace.profile.businessName}."
              paymentMethod.equals("Wallet", ignoreCase = true) || paymentMethod.equals("E-Wallet", ignoreCase = true) ->
                "Info Wallet: Pembayaran digital dompet elektronik (Dana, GoPay, OVO, ShopeePay)."
              else ->
                "Info Tunai: Pembayaran tunai langsung di kasir ${workspace.profile.businessName}."
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = Color(0xFFF9FAFB),
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = infoText,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                modifier = Modifier.padding(12.dp)
              )
            }

            // Kas (Opsional)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              RentTapFieldLabel("Kas (Opsional)")
              var showCashDropdownInDialog by remember { mutableStateOf(false) }
              Box {
                RentTapDropdownSelector(
                  text = selectedCashbookName,
                  placeholder = "Masukkan Kas",
                  onClick = { showCashDropdownInDialog = true }
                )
                DropdownMenu(
                  expanded = showCashDropdownInDialog,
                  onDismissRequest = { showCashDropdownInDialog = false },
                  containerColor = SurfaceWhite
                ) {
                  DropdownMenuItem(
                    text = { Text("Tanpa Buku Kas") },
                    onClick = {
                      selectedCashbookId = ""
                      selectedCashbookName = ""
                      showCashDropdownInDialog = false
                    }
                  )
                  workspace.cashbooks.forEach { book ->
                    DropdownMenuItem(
                      text = { Text(book.name) },
                      onClick = {
                        selectedCashbookId = book.id
                        selectedCashbookName = book.name
                        showCashDropdownInDialog = false
                      }
                    )
                  }
                }
              }
            }

            // Tanggal Pembayaran
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              RentTapFieldLabel("Tanggal Pembayaran")
              DateField(
                text = formatDateSlash(paymentDateMillis),
                onClick = { pickingDateType = "payment" }
              )
            }

            }
            HorizontalDivider(color = DividerLight)
            // Sticky Simpan Button Footer
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
            ) {
              Button(
                onClick = {
                  if (selectedItems.isEmpty() && extraFees.isEmpty()) {
                    viewModel.emitMessage("Tambahkan minimal 1 produk atau biaya")
                    return@Button
                  }
                  val paidVal = when (paymentStatus) {
                    "Lunas" -> paidAmountInput.toLongOrNull()?.takeIf { it > 0L } ?: grandTotal
                    "Sebagian" -> (paidAmountInput.toLongOrNull() ?: 0L).coerceAtMost(grandTotal)
                    else -> 0L
                  }
                  val effectivePaymentStatus = if (grandTotal > 0L && paidVal >= grandTotal && paymentStatus != "Terhutang") {
                    "Lunas"
                  } else {
                    paymentStatus.ifBlank { "Sebagian" }
                  }
                  if (transactionStatus == "Selesai" && effectivePaymentStatus != "Lunas") {
                    viewModel.emitMessage("Transaksi belum lunas tidak dapat diselesaikan. Harap pilih status Lunas terlebih dahulu.")
                    return@Button
                  }
                  val effectiveTrxStatus = transactionStatus
                  val resolvedCustomerId = selectedCustomerId.ifBlank {
                    val normPhone = normalizePhoneTo62(selectedCustomerPhone)
                    if (normPhone.isBlank()) ""
                    else workspace.customers.firstOrNull { cust ->
                      isSamePhone(cust.phone, normPhone)
                    }?.id.orEmpty()
                  }
                  val receiptNo = existing?.receiptNumber ?: viewModel.generateNextReceiptNumber(
                    existingTransactions = workspace.transactions,
                    format = workspace.profile.receiptNumberFormat,
                    prefix = workspace.profile.receiptCustomPrefix,
                    city = workspace.profile.city
                  )
                  val op = workspace.activeOperator
                  val fallbackOwnerName = workspace.profile.ownerName.ifBlank { "Pemilik" }
                  val resolvedCashierName = existing?.cashierName?.takeIf { it.isNotBlank() } ?: if (
                    op.isAdmin && (op.displayName.isBlank() || op.displayName == "Admin / Pemilik")
                  ) {
                    fallbackOwnerName
                  } else {
                    op.displayName.ifBlank { fallbackOwnerName }
                  }
                  val trx = RentalTransaction(
                    id = existing?.id ?: "",
                    receiptNumber = receiptNo,
                    saleOnly = saleOnly,
                    customTimeEnabled = customTimeEnabled,
                    startMillis = if (customTimeEnabled) transactionDateMillis else startMillis,
                    endMillis = if (saleOnly) (if (customTimeEnabled) transactionDateMillis else startMillis) else endMillis,
                    durationValue = if (saleOnly) 1L else durationValue,
                    rentUnit = rentUnit,
                    customerId = resolvedCustomerId,
                    customerName = selectedCustomerName.ifBlank { "Umum / Non-Member" },
                    customerPhone = normalizePhoneTo62(selectedCustomerPhone),
                    cashierName = resolvedCashierName,
                    deliveryEnabled = deliveryEnabled,
                    paymentStatus = effectivePaymentStatus,
                    transactionStatus = effectiveTrxStatus,
                    paymentMethod = if (effectivePaymentStatus == "Terhutang") "" else paymentMethod,
                    paidAmount = paidVal,
                    cashbookId = selectedCashbookId,
                    cashbookName = selectedCashbookName,
                    collateralUri = collateralUri,
                    collateralName = collateralName.trim().ifBlank { "KTP" },
                    notes = notes.trim(),
                    promoCode = promoCode.trim(),
                    discountEnabled = discountEnabled,
                    discountType = discountType,
                    discountValue = rawDisc,
                    subtotal = subtotal,
                    discountAmount = discountAmount,
                    rewardVoucherId = if (rewardDiscountAmount > 0L) selectedRewardVoucherId else "",
                    rewardLabel = rewardLabel,
                    rewardDiscountAmount = rewardDiscountAmount,
                    totalAmount = grandTotal,
                    items = selectedItems.toList(),
                    extraFees = extraFees.toList()
                  )
                  showPaymentDialog = false
                  viewModel.saveTransaction(trx) { savedId ->
                    if (effectivePaymentStatus == "Lunas" && BluetoothPrinterManager.isConnected()) {
                      scope.launch {
                        try {
                          val paperW = workspace.profile.printerPaperWidth.ifBlank { "58mm" }
                          val bytes = EscPosBuilder.buildTransactionReceipt(
                            trx.copy(id = savedId),
                            workspace.profile,
                            isInvoice = false,
                            paperWidth = paperW
                          )
                          // Print Copy 1 (Pelanggan)
                          BluetoothPrinterManager.sendBytes(bytes)
                          delay(1000L)
                          // Print Copy 2 (Toko / Kasir)
                          BluetoothPrinterManager.sendBytes(bytes)
                          viewModel.emitMessage("Transaksi lunas: Struk berhasil dicetak 2x ke printer Bluetooth.")
                        } catch (_: Exception) {}
                      }
                    }
                    onSaved(savedId)
                  }
                },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BurgundyPrimary),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("btn_save_payment_dialog")
              ) {
                Text(
                  text = "Simpan",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color.White
                )
              }
            }
          }
        }
      }
    }
  }

  // Product Picker Modal (inline stepper + Opsi Jual on every product)
  if (showProductPicker) {
    var search by remember { mutableStateOf("") }
    var onlySaleFilter by remember { mutableStateOf(false) }
    val selectedModeByProduct = remember { mutableStateMapOf<String, Boolean>() }
    val customSalePriceByProduct = remember { mutableStateMapOf<String, String>() }

    ModalBottomSheet(
      onDismissRequest = { showProductPicker = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = "Pilih Produk",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.align(Alignment.CenterHorizontally)
          )
          RentTapTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = "Cari nama produk",
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) }
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onlySaleFilter = !onlySaleFilter }
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Hanya Produk Dijual",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              color = TextPrimary
            )
            Switch(
              checked = onlySaleFilter,
              onCheckedChange = { onlySaleFilter = it },
              colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = BurgundyPrimary
              )
            )
          }
        }

        Spacer(Modifier.height(4.dp))

        val availableProducts = workspace.products.filter { prod ->
          prod.available &&
            (!onlySaleFilter || prod.forSale) &&
            (search.isBlank() || prod.name.contains(search, ignoreCase = true))
        }

        if (availableProducts.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 180.dp, max = 300.dp)
              .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
          ) {
            RentTapEmptyState(
              icon = Icons.Outlined.Inventory2,
              message = if (search.isBlank()) "Belum ada produk tersedia" else "Produk tidak ditemukan"
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f, fill = false)
              .heightIn(max = 420.dp)
              .padding(horizontal = 16.dp)
          ) {
            itemsIndexed(availableProducts, key = { idx, prod -> "${prod.id}_$idx" }) { _, prod ->
              val rentQty = selectedItems
                .filter { it.productId == prod.id && !it.productId.startsWith("pkg_") && !it.isSale }
                .sumOf { it.quantity }
              val saleQty = selectedItems
                .filter { it.productId == prod.id && !it.productId.startsWith("pkg_") && it.isSale }
                .sumOf { it.quantity }

              val activeIsSale = when {
                saleOnly || onlySaleFilter -> true
                !prod.forRent -> true
                else -> selectedModeByProduct[prod.id] ?: (saleQty > 0L && rentQty == 0L)
              }

              val existingSaleUnitPrice = selectedItems
                .firstOrNull { it.productId == prod.id && !it.productId.startsWith("pkg_") && it.isSale }
                ?.unitPrice ?: 0L
              val salePriceText = customSalePriceByProduct[prod.id] ?: when {
                existingSaleUnitPrice > 0L -> existingSaleUnitPrice.toString()
                prod.salePrice > 0L -> prod.salePrice.toString()
                else -> ""
              }
              val effectiveSalePrice = salePriceText.toLongOrNull() ?: prod.salePrice

              val perQtyPrice = if (activeIsSale) {
                effectiveSalePrice
              } else {
                resolveProductTotalPerQty(
                  prod = prod,
                  fallbackUnitPrice = prod.rentPrice,
                  fallbackLineTotal = 0L,
                  fallbackQty = 1L,
                  fallbackDiscount = 0L,
                  isSale = false,
                  targetDuration = durationValue,
                  targetUnit = rentUnit
                )
              }

              val currentQty = if (activeIsSale) saleQty else rentQty
              val hasPackageRate = !activeIsSale && durationValue > 1L && prod.packagePrices.any {
                it.duration == durationValue && it.unit.equals(rentUnit, ignoreCase = true) && it.price > 0L
              }
              val priceLabel = when {
                activeIsSale && effectiveSalePrice > 0L -> "${formatRupiah(effectiveSalePrice)} / Item (Jual)"
                activeIsSale -> "Isi harga jual di bawah"
                hasPackageRate -> "${formatRupiah(perQtyPrice)} ($durationValue $rentUnit • Paket)"
                durationValue > 1L -> "${formatRupiah(perQtyPrice)} ($durationValue $rentUnit)"
                else -> "${formatRupiah(perQtyPrice)}/${prod.rentUnit}"
              }

              Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  ProductThumbnail(
                    imageKey = prod.imageKey,
                    contentDescription = prod.name,
                    modifier = Modifier.size(46.dp)
                  )
                  Spacer(Modifier.width(12.dp))
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                  ) {
                    Text(
                      text = prod.name,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = TextPrimary,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis
                    )
                    if (prod.useStock) {
                      Text(
                        text = "Stock : ${prod.stock}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                      )
                    }
                    Text(
                      text = priceLabel,
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.Medium,
                      color = if (activeIsSale) BadgeProGreen else BurgundyPrimary
                    )
                    if (!saleOnly) {
                      Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                      ) {
                        if (prod.forRent && !onlySaleFilter) {
                          val rentSelected = !activeIsSale
                          Surface(
                            onClick = { selectedModeByProduct[prod.id] = false },
                            shape = RoundedCornerShape(6.dp),
                            color = if (rentSelected) BurgundyPrimary else SurfaceWhite,
                            border = BorderStroke(1.dp, if (rentSelected) BurgundyPrimary else CardBorderLight),
                            modifier = Modifier.testTag("chip_mode_sewa_${prod.id}")
                          ) {
                            Text(
                              text = if (rentQty > 0L) "Sewa ($rentQty)" else "Sewa",
                              style = MaterialTheme.typography.labelSmall,
                              fontWeight = FontWeight.SemiBold,
                              color = if (rentSelected) Color.White else TextSecondary,
                              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                          }
                        }
                        Surface(
                          onClick = { selectedModeByProduct[prod.id] = true },
                          shape = RoundedCornerShape(6.dp),
                          color = if (activeIsSale) BadgeProGreen else SurfaceWhite,
                          border = BorderStroke(1.dp, if (activeIsSale) BadgeProGreen else CardBorderLight),
                          modifier = Modifier.testTag("chip_mode_jual_${prod.id}")
                        ) {
                          Text(
                            text = if (saleQty > 0L) "Jual ($saleQty)" else "Jual",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (activeIsSale) Color.White else TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                          )
                        }
                      }
                    }
                  }
                  Spacer(Modifier.width(8.dp))
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                  ) {
                    IconButton(
                      onClick = {
                        val existingIdx = selectedItems.indexOfLast {
                          it.productId == prod.id && !it.productId.startsWith("pkg_") && it.isSale == activeIsSale
                        }
                        if (existingIdx >= 0) {
                          val prev = selectedItems[existingIdx]
                          if (prev.quantity > 1L) {
                            val newQty = prev.quantity - 1L
                            val unitBase = if (activeIsSale) effectiveSalePrice else prod.rentPrice
                            val newLine = (perQtyPrice * newQty - prev.discountAmount).coerceAtLeast(0L)
                            selectedItems[existingIdx] = prev.copy(
                              unitPrice = unitBase,
                              quantity = newQty,
                              durationValue = if (activeIsSale) 1L else durationValue,
                              rentUnit = if (activeIsSale) "Item" else rentUnit,
                              lineTotal = newLine,
                              isSale = activeIsSale
                            )
                          } else {
                            selectedItems.removeAt(existingIdx)
                          }
                        }
                      },
                      enabled = currentQty > 0L,
                      modifier = Modifier
                        .size(42.dp)
                        .testTag("btn_picker_minus_${prod.id}")
                    ) {
                      Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Kurangi ${prod.name}",
                        tint = if (currentQty > 0L) DestructiveRed else TextMuted,
                        modifier = Modifier.size(20.dp)
                      )
                    }
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = SurfaceWhite,
                      border = BorderStroke(
                        1.dp,
                        when {
                          currentQty > 0L && activeIsSale -> BadgeProGreen
                          currentQty > 0L -> BurgundyPrimary
                          else -> CardBorderLight
                        }
                      ),
                      modifier = Modifier
                        .widthIn(min = 38.dp)
                        .height(32.dp)
                    ) {
                      Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                      ) {
                        Text(
                          text = currentQty.toString(),
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.SemiBold,
                          color = when {
                            currentQty > 0L && activeIsSale -> BadgeProGreen
                            currentQty > 0L -> BurgundyPrimary
                            else -> TextPrimary
                          },
                          textAlign = TextAlign.Center
                        )
                      }
                    }
                    IconButton(
                      onClick = {
                        val unitBase = if (activeIsSale) effectiveSalePrice else prod.rentPrice
                        val existingIdx = selectedItems.indexOfFirst {
                          it.productId == prod.id && !it.productId.startsWith("pkg_") && it.isSale == activeIsSale
                        }
                        if (existingIdx >= 0) {
                          val prev = selectedItems[existingIdx]
                          val newQty = prev.quantity + 1L
                          val newLine = (perQtyPrice * newQty - prev.discountAmount).coerceAtLeast(0L)
                          selectedItems[existingIdx] = prev.copy(
                            unitPrice = unitBase,
                            quantity = newQty,
                            durationValue = if (activeIsSale) 1L else durationValue,
                            rentUnit = if (activeIsSale) "Item" else rentUnit,
                            lineTotal = newLine,
                            isSale = activeIsSale
                          )
                        } else {
                          selectedItems.add(
                            TransactionItem(
                              productId = prod.id,
                              productName = prod.name,
                              unitPrice = unitBase,
                              quantity = 1L,
                              durationValue = if (activeIsSale) 1L else durationValue,
                              rentUnit = if (activeIsSale) "Item" else rentUnit,
                              discountAmount = 0L,
                              notes = "",
                              lineTotal = perQtyPrice,
                              imageKey = prod.imageKey,
                              isSale = activeIsSale
                            )
                          )
                        }
                      },
                      modifier = Modifier
                        .size(42.dp)
                        .testTag("btn_picker_plus_${prod.id}")
                    ) {
                      Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Tambah ${prod.name}",
                        tint = DestructiveRed,
                        modifier = Modifier.size(20.dp)
                      )
                    }
                  }
                }

                if (activeIsSale && (prod.salePrice == 0L || customSalePriceByProduct.containsKey(prod.id))) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(start = 58.dp, bottom = 10.dp)
                  ) {
                    RentTapTextField(
                      value = salePriceText,
                      onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }
                        customSalePriceByProduct[prod.id] = digits
                        val newPrice = digits.toLongOrNull() ?: 0L
                        for (idx in selectedItems.indices) {
                          val prev = selectedItems[idx]
                          if (prev.productId == prod.id && !prev.productId.startsWith("pkg_") && prev.isSale) {
                            selectedItems[idx] = prev.copy(
                              unitPrice = newPrice,
                              lineTotal = (newPrice * prev.quantity - prev.discountAmount).coerceAtLeast(0L)
                            )
                          }
                        }
                      },
                      placeholder = "Harga Jual (Rp)",
                      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                  }
                }
              }
              HorizontalDivider(color = DividerLight)
            }
          }
        }

        val pickedProductItems = selectedItems.filter { !it.productId.startsWith("pkg_") }
        val pickedQty = pickedProductItems.sumOf { it.quantity }
        val pickedRentQty = pickedProductItems.filter { !it.isSale }.sumOf { it.quantity }
        val pickedSaleQty = pickedProductItems.filter { it.isSale }.sumOf { it.quantity }
        val pickedSubtotal = pickedProductItems.sumOf { it.lineTotal }
        val summaryLabel = when {
          pickedRentQty > 0L && pickedSaleQty > 0L -> "$pickedQty produk dipilih ($pickedRentQty Sewa, $pickedSaleQty Jual)"
          pickedSaleQty > 0L -> "$pickedQty produk dipilih (Jual)"
          else -> "$pickedQty produk dipilih"
        }
        HorizontalDivider(color = DividerLight)
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = summaryLabel,
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary
            )
            Text(
              text = formatRupiah(pickedSubtotal),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = BurgundyPrimary
            )
          }
          RentTapPrimaryButton(
            text = "Selesai",
            onClick = { showProductPicker = false },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_finish_product_picker"
          )
        }
      }
    }
  }

  // Package Picker Modal
  if (showPackagePicker) {
    ModalBottomSheet(
      onDismissRequest = { showPackagePicker = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = SurfaceWhite
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp)
          .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          text = "Pilih Paket Produk",
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        val availablePackages = workspace.packages.filter {
          it.available && (saleOnly || (it.duration.coerceAtLeast(1L) == durationValue.coerceAtLeast(1L) && it.rentUnit.equals(rentUnit, ignoreCase = true)))
        }
        if (availablePackages.isEmpty()) {
          Text(
            text = if (workspace.packages.any { it.available }) {
              "Tidak ada paket produk untuk durasi $durationValue $rentUnit. Sesuaikan durasi sewa transaksi atau buat paket baru."
            } else {
              "Belum ada paket produk. Buat paket melalui Menu > Paket Produk."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
          )
        } else {
          availablePackages.forEach { pkg ->
            val pkgDur = pkg.duration.coerceAtLeast(1L)
            val resolvedComponents = if (pkg.items.isNotEmpty()) {
              pkg.items
            } else {
              pkg.itemNames.mapNotNull { raw ->
                val matched = workspace.products.find { p ->
                  raw.contains(p.name, ignoreCase = true) || p.name.equals(raw, ignoreCase = true)
                }
                matched?.let { com.example.data.model.PackageComponentItem(it.id, it.name, 1L) }
              }
            }
            val isiDisplay = when {
              pkg.items.isNotEmpty() -> pkg.items.joinToString(", ") { "${it.quantity}x ${it.productName}" }
              pkg.itemNames.isNotEmpty() -> pkg.itemNames.joinToString(", ")
              else -> ""
            }
            Surface(
              onClick = {
                if (!saleOnly) {
                  durationValue = pkgDur
                  rentUnit = pkg.rentUnit
                  endMillis = computeEndMillis(startMillis, pkgDur, pkg.rentUnit)
                }
                val pkgItemId = "pkg_${pkg.id}"
                val existingIdx = selectedItems.indexOfFirst { it.productId == pkgItemId }
                if (existingIdx >= 0) {
                  val prev = selectedItems[existingIdx]
                  val nextQty = prev.quantity + 1L
                  selectedItems[existingIdx] = prev.copy(
                    quantity = nextQty,
                    lineTotal = pkg.price * nextQty,
                    componentItems = resolvedComponents
                  )
                } else {
                  selectedItems.add(
                    TransactionItem(
                      productId = pkgItemId,
                      productName = "Paket: ${pkg.name}",
                      unitPrice = pkg.price,
                      quantity = 1L,
                      durationValue = if (saleOnly) 1L else pkgDur,
                      rentUnit = if (saleOnly) "Item" else pkg.rentUnit,
                      lineTotal = pkg.price,
                      imageKey = "icon_tent",
                      isSale = saleOnly,
                      componentItems = resolvedComponents
                    )
                  )
                }
                if (!saleOnly) {
                  recalculateItemsForDuration(pkgDur, pkg.rentUnit)
                }
                showPackagePicker = false
              },
              shape = RoundedCornerShape(10.dp),
              color = SurfaceWhite,
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = pkg.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                  )
                  Text(
                    text = "${formatRupiah(pkg.price)} / $pkgDur ${pkg.rentUnit}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BurgundyPrimary
                  )
                }
                if (isiDisplay.isNotBlank()) {
                  Text(
                    text = "Isi: $isiDisplay",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                  )
                }
                if (pkg.description.isNotBlank()) {
                  Text(
                    text = pkg.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                  )
                }
              }
            }
          }
        }
        }
      }
    }
  }

  // Extra Fee Dialog
  if (showExtraFeeDialog) {
    var feeName by remember { mutableStateOf("") }
    var feeAmount by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showExtraFeeDialog = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Tambah Biaya Tambahan", style = MaterialTheme.typography.titleMedium) },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          RentTapTextField(value = feeName, onValueChange = { feeName = it }, placeholder = "Contoh: Ongkir / Kebersihan")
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
            if (saleOnly && transactionStatus == "Booking" && feeName.contains("denda", ignoreCase = true)) {
              viewModel.emitMessage("Untuk penjualan dengan status booking tidak ada denda")
              return@TextButton
            }
            extraFees.add(ExtraFee(feeName.trim(), amt))
            showExtraFeeDialog = false
          }
        }) { Text("Tambah", color = BurgundyPrimary) }
      },
      dismissButton = {
        TextButton(onClick = { showExtraFeeDialog = false }) { Text("Batal", color = TextSecondary) }
      }
    )
  }

  // Pilih Pelanggan Bottom Sheet (matching Pelanggan & Member layout)
  if (showCustomerSheet) {
    var search by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Member, 1 = Pelanggan Baru
    val allMembers = remember(workspace.customers) {
      workspace.customers.filter { it.isMember }
    }
    val allNonMembers = remember(workspace.customers) {
      workspace.customers.filter { !it.isMember }
    }
    val filteredCust = remember(allMembers, allNonMembers, selectedTab, search) {
      val base = if (selectedTab == 0) allMembers else allNonMembers
      if (search.isBlank()) {
        base
      } else {
        base.filter {
          it.name.contains(search, ignoreCase = true) ||
            it.phone.contains(search, ignoreCase = true) ||
            it.address.contains(search, ignoreCase = true)
        }
      }
    }

    ModalBottomSheet(
      onDismissRequest = { showCustomerSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = SurfaceWhite
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
      ) {
        // Header: Back icon + Pelanggan & Member
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          IconButton(
            onClick = { showCustomerSheet = false },
            modifier = Modifier.align(Alignment.CenterStart)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Tutup",
              tint = TextPrimary
            )
          }
          Text(
            text = "Pelanggan & Member",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            modifier = Modifier.align(Alignment.Center)
          )
        }

        // Tabs: Member [count] | Pelanggan Baru [count]
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceWhite)
            .padding(horizontal = 16.dp),
          horizontalArrangement = Arrangement.SpaceAround
        ) {
          val tabs = listOf(
            "Member" to allMembers.size,
            "Pelanggan Baru" to allNonMembers.size
          )
          tabs.forEachIndexed { idx, (label, count) ->
            val selected = selectedTab == idx
            Column(
              modifier = Modifier
                .weight(1f)
                .clickable { selectedTab = idx }
                .padding(top = 10.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = if (selected) BurgundyPrimary else TextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(6.dp))
                Surface(
                  shape = CircleShape,
                  color = if (selected) Color(0xFFFDEEF2) else Color(0xFFF3F4F6)
                ) {
                  Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) BurgundyPrimary else TextSecondary,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                  )
                }
              }
              Spacer(Modifier.height(10.dp))
              Box(
                modifier = Modifier
                  .fillMaxWidth(0.85f)
                  .height(3.dp)
                  .background(if (selected) BurgundyPrimary else Color.Transparent, RoundedCornerShape(1.5.dp))
              )
            }
          }
        }

        HorizontalDivider(color = DividerLight)

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
          RentTapTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = "Cari nama atau nomor HP pelanggan...",
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) }
          )
        }

        if (filteredCust.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f, fill = false)
              .heightIn(min = 180.dp, max = 260.dp),
            contentAlignment = Alignment.Center
          ) {
            RentTapEmptyState(
              icon = Icons.Outlined.PeopleOutline,
              message = if (selectedTab == 0) {
                if (search.isBlank()) "Belum ada Member" else "Member tidak ditemukan"
              } else {
                if (search.isBlank()) "Belum ada Pelanggan Baru" else "Pelanggan tidak ditemukan"
              }
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f, fill = false)
              .heightIn(max = 300.dp)
          ) {
            itemsIndexed(filteredCust, key = { idx, cust -> "${cust.id}_$idx" }) { _, cust ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    if (selectedCustomerId != cust.id) {
                      selectedRewardVoucherId = ""
                    }
                    selectedCustomerId = cust.id
                    selectedCustomerName = cust.name
                    selectedCustomerPhone = cust.phone
                    val currentPromo = workspace.promos.find { it.code.equals(promoCode.trim(), ignoreCase = true) }
                    val currentPromoAllowedForCust = currentPromo == null || (
                      if (cust.isMember) currentPromo.effectiveApplyToMember() else currentPromo.effectiveApplyToNewCustomer()
                    )
                    if (!currentPromoAllowedForCust || !canUseDiscount) {
                      promoCode = ""
                      discountValueText = ""
                    }
                    val hasApplicablePromo = workspace.promos.any { p ->
                      p.active &&
                        (if (cust.isMember) p.effectiveApplyToMember() else p.effectiveApplyToNewCustomer()) &&
                        (if (saleOnly) p.effectiveApplyToSale() else p.effectiveApplyToRent())
                    }
                    val hasManualOrPromo = promoCode.isNotBlank() || (discountValueText.toLongOrNull() ?: 0L) > 0L
                    showCustomerSheet = false
                  }
                  .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Box(
                  modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(BurgundyLight),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = cust.name.trim().take(2).uppercase().ifBlank { if (cust.isMember) "M" else "P" },
                    style = MaterialTheme.typography.titleSmall,
                    color = BurgundyPrimary,
                    fontWeight = FontWeight.Bold
                  )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = cust.name.ifBlank { "Pelanggan" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = cust.phone.ifBlank { "-" },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                  )
                }
              }
              HorizontalDivider(color = DividerLight)
            }
          }
        }

        if (canAddCust) {
          HorizontalDivider(color = DividerLight)
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp)
          ) {
            RentTapPrimaryButton(
              text = if (selectedTab == 0) "Tambah Member" else "Tambah Pelanggan",
              onClick = {
                addCustomerAsMember = selectedTab == 0
                showCustomerSheet = false
                showAddCustomerDialog = true
              },
              modifier = Modifier.fillMaxWidth(),
              tag = "btn_sheet_add_customer"
            )
          }
        }
      }
    }
  }

  if (showAddCustomerDialog && canAddCust) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    val normalizedDialogPhone = normalizePhoneTo62(phone)
    val duplicateCustomer = remember(normalizedDialogPhone, workspace.customers) {
      if (normalizedDialogPhone.isBlank()) null
      else workspace.customers.firstOrNull { isSamePhone(it.phone, normalizedDialogPhone) }
    }
    AlertDialog(
      onDismissRequest = { showAddCustomerDialog = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      containerColor = SurfaceWhite,
      title = {
        Text(
          text = if (addCustomerAsMember) "Tambah Member" else "Tambah Pelanggan",
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary
        )
      },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          RentTapTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = if (addCustomerAsMember) "Nama Member" else "Nama Pelanggan"
          )
          RentTapTextField(
            value = phone,
            onValueChange = { s -> phone = s.filter { it.isDigit() || it == '+' } },
            placeholder = "No. Handphone (Cth: 628123456789)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
          )
          if (duplicateCustomer != null) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "No. HP sudah terdaftar atas nama \"${duplicateCustomer.name}\".",
                style = MaterialTheme.typography.labelSmall,
                color = DestructiveRed
              )
              TextButton(
                onClick = {
                  if (selectedCustomerId != duplicateCustomer.id) {
                    selectedRewardVoucherId = ""
                  }
                  selectedCustomerId = duplicateCustomer.id
                  selectedCustomerName = duplicateCustomer.name
                  selectedCustomerPhone = duplicateCustomer.phone
                  val currentPromo = workspace.promos.find { it.code.equals(promoCode.trim(), ignoreCase = true) }
                  val currentPromoAllowedForCust = currentPromo == null || (
                    if (duplicateCustomer.isMember) currentPromo.effectiveApplyToMember() else currentPromo.effectiveApplyToNewCustomer()
                  )
                  if (!currentPromoAllowedForCust || !canUseDiscount) {
                    promoCode = ""
                    discountValueText = ""
                  }
                  showAddCustomerDialog = false
                },
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
              ) {
                Text(
                  text = "Gunakan ${duplicateCustomer.name}",
                  color = BurgundyPrimary,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
          RentTapTextField(
            value = address,
            onValueChange = { address = it },
            placeholder = "Alamat (Opsional)"
          )
        }
      },
      confirmButton = {
        TextButton(onClick = {
          if (name.isBlank() || phone.isBlank()) {
            viewModel.emitMessage("Nama dan no. handphone wajib diisi")
            return@TextButton
          }
          if (duplicateCustomer != null) {
            viewModel.emitMessage("No. HP sudah terdaftar atas nama \"${duplicateCustomer.name}\".")
            return@TextButton
          }
          val msg = if (addCustomerAsMember) "Member berhasil ditambahkan" else "Pelanggan disimpan"
          viewModel.saveCustomer(
            customer = Customer(
              name = name.trim(),
              phone = normalizePhoneTo62(phone),
              address = address.trim(),
              isMember = addCustomerAsMember
            ),
            successMessage = msg
          ) { saved ->
            if (selectedCustomerId != saved.id) {
              selectedRewardVoucherId = ""
            }
            selectedCustomerId = saved.id
            selectedCustomerName = saved.name
            selectedCustomerPhone = saved.phone
            val currentPromo = workspace.promos.find { it.code.equals(promoCode.trim(), ignoreCase = true) }
            val currentPromoAllowedForCust = currentPromo == null || (
              if (saved.isMember) currentPromo.effectiveApplyToMember() else currentPromo.effectiveApplyToNewCustomer()
            )
            if (!currentPromoAllowedForCust || !canUseDiscount) {
              promoCode = ""
              discountValueText = ""
            }
            showAddCustomerDialog = false
          }
        }) { Text("Simpan", color = BurgundyPrimary) }
      },
      dismissButton = {
        TextButton(onClick = { showAddCustomerDialog = false }) { Text("Batal", color = TextSecondary) }
      }
    )
  }

  // Info Pembayaran Bottom Sheet (matching screenshot 5e7866cd)
  if (showPaymentInfoSheet) {
    val configured = workspace.profile.activePaymentMethods.ifEmpty { listOf("Tunai", "QRIS", "Transfer") }.toMutableList()
    if ((workspace.profile.walletAccounts.isNotEmpty() || "Wallet" in workspace.profile.activePaymentMethods || "E-Wallet" in workspace.profile.activePaymentMethods) &&
        !configured.contains("Wallet") && !configured.contains("E-Wallet")) {
      configured.add("Wallet")
    }
    val activeMethods = configured
    var selectedBankIndex by remember { mutableIntStateOf(0) }
    var selectedWalletIndex by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
      onDismissRequest = { showPaymentInfoSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = SurfaceWhite
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
      ) {
        Text(
          text = "Info Pembayaran",
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier
            .align(Alignment.CenterHorizontally)
            .padding(horizontal = 16.dp, vertical = 10.dp)
        )
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

        RentTapFieldLabel("Metode Pembayaran")
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          activeMethods.forEach { method ->
            val selected = paymentMethod == method
            Surface(
              onClick = { paymentMethod = method },
              shape = RoundedCornerShape(6.dp),
              color = if (selected) BurgundyPrimary else SurfaceWhite,
              border = BorderStroke(1.dp, if (selected) BurgundyPrimary else TextPrimary.copy(alpha = 0.6f)),
              modifier = Modifier.height(40.dp)
            ) {
              Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                Text(
                  text = method,
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) Color.White else TextPrimary
                )
              }
            }
          }
        }

        // Transfer Bank Detail
        if (paymentMethod.equals("Transfer", ignoreCase = true) || paymentMethod.equals("Transfer Bank", ignoreCase = true)) {
          val banks = workspace.profile.bankAccounts
          val hasValidBank = banks.isNotEmpty() && banks.any { it.accountNumber.isNotBlank() }
          if (!hasValidBank) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = BurgundyLight.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "No & Nama belum diisi. Lengkapi di Akun > Metode Pembayaran Aktif.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextPrimary,
                  modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                RentTapOutlinedButton(
                  text = "Lengkapi",
                  onClick = {
                    showPaymentInfoSheet = false
                    viewModel.emitMessage("Buka Tab Akun > Metode Pembayaran Aktif untuk melengkapi rekening")
                  }
                )
              }
            }
          } else {
            val currentBank = banks.getOrNull(selectedBankIndex) ?: banks.firstOrNull()
            if (currentBank != null) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = BurgundyLight.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (banks.size > 1) {
                  Text("Pilih Rekening Tujuan:", style = MaterialTheme.typography.labelSmall, color = BurgundyPrimary, fontWeight = FontWeight.Bold)
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    banks.forEachIndexed { idx, acc ->
                      Surface(
                        onClick = { selectedBankIndex = idx },
                        shape = RoundedCornerShape(6.dp),
                        color = if (selectedBankIndex == idx) BurgundyPrimary else SurfaceWhite,
                        border = BorderStroke(1.dp, if (selectedBankIndex == idx) BurgundyPrimary else CardBorderLight)
                      ) {
                        Text(
                          text = acc.bankName.ifBlank { "Bank ${idx + 1}" },
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                          style = MaterialTheme.typography.labelSmall,
                          color = if (selectedBankIndex == idx) Color.White else TextPrimary
                        )
                      }
                    }
                  }
                  Spacer(Modifier.height(2.dp))
                }
                Text(
                  text = "${currentBank.bankName.ifBlank { "Bank" }} - ${currentBank.accountNumber} - a.n. ${currentBank.accountHolder}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = TextPrimary
                )
                Text(
                  text = "Transfer sebesar ${formatRupiah(grandTotal)} ke rekening di atas",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary
                )
              }
            }
            }
          }
        }

        // Wallet / E-Wallet Detail
        if (paymentMethod.equals("Wallet", ignoreCase = true) || paymentMethod.equals("E-Wallet", ignoreCase = true)) {
          val wallets = workspace.profile.walletAccounts
          val hasValidWallet = wallets.isNotEmpty() && wallets.any { it.accountNumber.isNotBlank() }
          if (!hasValidWallet) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = BurgundyLight.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "No & Nama belum diisi. Lengkapi di Akun > Metode Pembayaran Aktif.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextPrimary,
                  modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                RentTapOutlinedButton(
                  text = "Lengkapi",
                  onClick = {
                    showPaymentInfoSheet = false
                    viewModel.emitMessage("Buka Tab Akun > Metode Pembayaran Aktif untuk melengkapi e-wallet")
                  }
                )
              }
            }
          } else {
            val currentWallet = wallets.getOrNull(selectedWalletIndex) ?: wallets.firstOrNull()
            if (currentWallet != null) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = BurgundyLight.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (wallets.size > 1) {
                  Text("Pilih E-Wallet Tujuan:", style = MaterialTheme.typography.labelSmall, color = BurgundyPrimary, fontWeight = FontWeight.Bold)
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    wallets.forEachIndexed { idx, wal ->
                      Surface(
                        onClick = { selectedWalletIndex = idx },
                        shape = RoundedCornerShape(6.dp),
                        color = if (selectedWalletIndex == idx) BurgundyPrimary else SurfaceWhite,
                        border = BorderStroke(1.dp, if (selectedWalletIndex == idx) BurgundyPrimary else CardBorderLight)
                      ) {
                        Text(
                          text = wal.walletName.ifBlank { "Wallet ${idx + 1}" },
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                          style = MaterialTheme.typography.labelSmall,
                          color = if (selectedWalletIndex == idx) Color.White else TextPrimary
                        )
                      }
                    }
                  }
                  Spacer(Modifier.height(2.dp))
                }
                Text(
                  text = "${currentWallet.walletName.ifBlank { "Wallet" }} - ${currentWallet.accountNumber} - a.n. ${currentWallet.accountHolder}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = TextPrimary
                )
                Text(
                  text = "Kirim saldo sebesar ${formatRupiah(grandTotal)} ke wallet di atas",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary
                )
              }
            }
            }
          }
        }

        Column {
          RentTapFieldLabel("Jumlah Pembayaran")
          RentTapTextField(
            value = paidAmountInput,
            onValueChange = { txt -> paidAmountInput = txt.filter { it.isDigit() } },
            placeholder = "0",
            leadingIcon = { Text("Rp", style = MaterialTheme.typography.bodyMedium, color = TextPrimary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
          )
        }

        if (paymentMethod.equals("QRIS", ignoreCase = true)) {
          val resolvedTrxQris = remember(workspace.profile.qrisUri) {
            ImageCompressionUtils.resolveImageModel(workspace.profile.qrisUri)
          }
          if (resolvedTrxQris != null) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = BurgundyLight.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                AsyncImage(
                  model = resolvedTrxQris,
                  contentDescription = "QRIS ${workspace.profile.qrisName}",
                  contentScale = ContentScale.Fit,
                  modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(8.dp))
                )
                Column {
                  Text(
                    text = workspace.profile.qrisName.ifBlank { workspace.profile.businessName },
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                  )
                  Text(
                    text = "Scan QRIS untuk pembayaran ${formatRupiah(grandTotal)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                  )
                }
              }
            }
          } else {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = BurgundyLight.copy(alpha = 0.45f),
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(
                  text = "Gambar QRIS belum diunggah. Lengkapi di Akun > Metode Pembayaran Aktif.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextPrimary,
                  modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                RentTapOutlinedButton(
                  text = "Lengkapi",
                  onClick = {
                    showPaymentInfoSheet = false
                    viewModel.emitMessage("Buka Tab Akun > Metode Pembayaran Aktif untuk mengunggah QRIS")
                  }
                )
              }
            }
          }
        }

        Column {
          RentTapFieldLabel(if (workspace.profile.cashbookRequired) "Buku Kas (Wajib)" else "Buku Kas (Opsional)")
          var showCashbookDropdown by remember { mutableStateOf(false) }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f)) {
              RentTapDropdownSelector(
                text = selectedCashbookName,
                placeholder = "Pilih Buku Kas",
                onClick = { showCashbookDropdown = true }
              )
              DropdownMenu(
                expanded = showCashbookDropdown,
                onDismissRequest = { showCashbookDropdown = false },
                containerColor = SurfaceWhite
              ) {
                workspace.cashbooks.forEach { book ->
                  DropdownMenuItem(
                    text = { Text(book.name) },
                    onClick = {
                      selectedCashbookId = book.id
                      selectedCashbookName = book.name
                      showCashbookDropdown = false
                    }
                  )
                }
              }
            }
            Surface(
              onClick = {
                selectedCashbookId = ""
                selectedCashbookName = ""
              },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, CardBorderLight),
              modifier = Modifier.size(50.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Close, contentDescription = "Hapus pilihan buku kas", tint = TextPrimary)
              }
            }
          }
        }

        }

        HorizontalDivider(color = DividerLight)

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text(formatRupiah(subtotal), style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Diskon", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text("-${formatRupiah(discountAmount)}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
          }
          if (rewardDiscountAmount > 0L) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Reward $rewardLabel", style = MaterialTheme.typography.bodyMedium, color = BadgeProGreen)
              Text("-${formatRupiah(rewardDiscountAmount)}", style = MaterialTheme.typography.bodyMedium, color = BadgeProGreen)
            }
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text("Total", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
              Text(
                text = formatRupiah(grandTotal),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
              )
            }
            RentTapPrimaryButton(
              text = "Simpan",
              onClick = { showPaymentInfoSheet = false },
              modifier = Modifier.width(150.dp),
              tag = "btn_save_payment_info"
            )
          }
        }
      }
    }
  }

  // Pilih Promo BottomSheet matching screenshot 14-04-57-247
  if (showPromoSheet) {
    val activePromos = workspace.promos.filter { it.active }
    ModalBottomSheet(
      onDismissRequest = { showPromoSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = SurfaceWhite
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp)
          .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "Pilih Promo",
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Column(
          modifier = Modifier
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        Surface(
          onClick = {
            promoCode = ""
            discountEnabled = false
            discountValueText = ""
            showPromoSheet = false
          },
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, CardBorderLight),
          color = SurfaceWhite,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = "Tidak Ada Promo",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(14.dp)
          )
        }
        if (activePromos.isEmpty()) {
          Text(
            text = "Belum ada promo aktif di menu Promo.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
          )
        }
        activePromos.forEach { p: Promo ->
          val discBadge = if (p.discountType == "Persentase") "-${p.discountValue}%" else "-${formatRupiah(p.discountValue)}"
          val isCustomerMember = selectedCustomer?.isMember == true
          val allowedForCustomer = if (isCustomerMember) {
            p.effectiveApplyToMember()
          } else {
            p.effectiveApplyToNewCustomer()
          }
          val allowedForTransaction = if (saleOnly) {
            p.effectiveApplyToSale()
          } else {
            p.effectiveApplyToRent()
          }
          val isBlocked = !allowedForCustomer || !allowedForTransaction
          val blockedReason = when {
            !allowedForCustomer && !p.effectiveApplyToMember() -> "Non-Aktif (Khusus Pelanggan Baru)"
            !allowedForCustomer && !p.effectiveApplyToNewCustomer() -> "Non-Aktif (Khusus Member)"
            !allowedForTransaction && !p.effectiveApplyToSale() -> "Non-Aktif (Khusus Sewa)"
            !allowedForTransaction && !p.effectiveApplyToRent() -> "Non-Aktif (Khusus Jual)"
            else -> ""
          }
          val minCheckBase = if (!saleOnly && hasSaleItems) rentItemsSubtotal else subtotal
          val meetsMin = minCheckBase >= p.minTransaction
          Surface(
            onClick = {
              if (isBlocked) {
                viewModel.emitMessage("Promo ${p.code} tidak berlaku: ${blockedReason.removePrefix("Non-Aktif ").trim('(', ')')}")
                return@Surface
              }
              if (!meetsMin) {
                val scopeHint = if (!saleOnly && hasSaleItems) " (total barang Disewa)" else ""
                viewModel.emitMessage("Minimal transaksi ${formatRupiah(p.minTransaction)}$scopeHint untuk promo ${p.code}")
                return@Surface
              }
              promoCode = p.code
              discountEnabled = true
              discountType = p.discountType
              discountValueText = p.discountValue.toString()
              showPromoSheet = false
            },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
              1.dp,
              when {
                isBlocked -> DividerLight
                promoCode == p.code -> BurgundyPrimary
                else -> CardBorderLight
              }
            ),
            color = when {
              isBlocked -> Color(0xFFF3F4F6)
              promoCode == p.code -> BurgundyLight.copy(alpha = 0.4f)
              else -> SurfaceWhite
            },
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "${p.code} ($discBadge)",
                  style = MaterialTheme.typography.titleSmall,
                  color = if (isBlocked) TextMuted else BurgundyPrimary
                )
                if (isBlocked) {
                  Text(
                    text = blockedReason,
                    style = MaterialTheme.typography.labelSmall,
                    color = DestructiveRed,
                    fontWeight = FontWeight.Medium
                  )
                } else if (p.minTransaction > 0L) {
                  Text(
                    text = "Min. ${formatRupiah(p.minTransaction)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (meetsMin) TextSecondary else DestructiveRed
                  )
                }
              }
              Text(
                text = p.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isBlocked) TextMuted else TextPrimary
              )
              val extraInfo = "Transaksi: ${p.transactionScopeLabel()} • Berlaku: ${p.customerScopeLabel()}"
              Text(extraInfo, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              if (p.description.isNotBlank()) {
                Text(p.description, style = MaterialTheme.typography.bodySmall, color = TextMuted)
              }
            }
          }
        }
        }
      }
    }
  }

  if (showStatusInfoDialog) {
    AlertDialog(
      onDismissRequest = { showStatusInfoDialog = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Info Status Transaksi", style = MaterialTheme.typography.titleMedium) },
      text = {
        Text(
          "• Booking: Pesanan terjadwal belum diambil.\n" +
            "• Aktif: Barang sedang disewa pelanggan.\n" +
            "• Selesai: Barang telah dikembalikan atau penjualan selesai.",
          style = MaterialTheme.typography.bodyMedium
        )
      },
      confirmButton = {
        TextButton(onClick = { showStatusInfoDialog = false }) {
          Text("Mengerti", color = BurgundyPrimary)
        }
      }
    )
  }
}

@Composable
private fun SwitchSettingRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
      Spacer(Modifier.height(2.dp))
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BurgundyPrimary)
    )
  }
}

@Composable
private fun DateField(
  text: String,
  onClick: () -> Unit
) {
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
        .padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
      Icon(
        imageVector = Icons.Outlined.CalendarToday,
        contentDescription = "Pilih tanggal",
        tint = TextSecondary,
        modifier = Modifier.size(18.dp)
      )
    }
  }
}

private fun formatDateSlash(millis: Long): String {
  val cal = wibCalendar(millis)
  return String.format(
    Locale.getDefault(),
    "%02d/%02d/%04d",
    cal.get(Calendar.DAY_OF_MONTH),
    cal.get(Calendar.MONTH) + 1,
    cal.get(Calendar.YEAR)
  )
}

private fun formatDisplayPhone(raw: String): String {
  val d = raw.filter { it.isDigit() }
  return if (d.startsWith("62") && d.length > 2) "62-${d.drop(2)}" else raw
}
