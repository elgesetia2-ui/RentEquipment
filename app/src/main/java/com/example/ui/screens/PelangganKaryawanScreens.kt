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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Customer
import com.example.data.model.Employee
import com.example.data.model.RewardVoucher
import com.example.data.model.hasPermission
import com.example.data.model.isSamePhone
import com.example.data.model.normalizeEmail
import com.example.data.model.normalizePhoneTo08
import com.example.data.model.normalizePhoneTo62
import com.example.data.model.computeCustomerCycleAccumulation
import com.example.data.model.computeCustomerLifetimeAccumulation
import com.example.data.model.isTierClaimedInCurrentCycle
import com.example.ui.components.RentTapEmptyState
import com.example.ui.components.RentTapFieldLabel
import com.example.ui.components.RentTapPrimaryButton
import com.example.ui.components.RentTapTextField
import com.example.ui.components.RentTapTopBar
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.WIB_TIME_ZONE
import com.example.ui.components.formatRupiah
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PelangganScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val operator = workspace.activeOperator
  val canAdd = operator.hasPermission("cust_add")
  val canEdit = operator.hasPermission("cust_edit")
  val canDelete = operator.hasPermission("cust_delete")
  val canManageMember = operator.hasPermission("cust_member")
  val canManageReward = operator.hasPermission("cust_reward")
  var searchQuery by remember { mutableStateOf("") }
  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Member, 1 = Pelanggan Baru
  var editingCustomer by remember { mutableStateOf<Customer?>(null) }
  var showAddSheet by remember { mutableStateOf(false) }
  var addAsMember by remember { mutableStateOf(false) }
  var deletingCustomer by remember { mutableStateOf<Customer?>(null) }
  var removingMemberCustomer by remember { mutableStateOf<Customer?>(null) }

  val allMembers = remember(workspace.customers) {
    workspace.customers.filter { it.isMember }
  }
  val allNonMembers = remember(workspace.customers) {
    workspace.customers.filter { !it.isMember }
  }

  val displayedCustomers = remember(allMembers, allNonMembers, selectedTab, searchQuery) {
    val base = if (selectedTab == 0) allMembers else allNonMembers
    if (searchQuery.isBlank()) {
      base
    } else {
      base.filter {
        it.name.contains(searchQuery, ignoreCase = true) ||
          it.phone.contains(searchQuery, ignoreCase = true) ||
          it.address.contains(searchQuery, ignoreCase = true)
      }
    }
  }

  val paidRentalByCustomer = remember(workspace.transactions, workspace.customers) {
    workspace.customers.associate { cust ->
      cust.id to computeCustomerCycleAccumulation(cust, workspace.transactions)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = "Pelanggan & Member", onBack = onBack)

    // Tabs Header: Member vs Pelanggan Baru with actual counts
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
            .padding(top = 12.dp),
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
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      RentTapTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = "Cari nama atau nomor HP pelanggan...",
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) }
      )
    }

    if (displayedCustomers.isEmpty()) {
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        RentTapEmptyState(
          icon = Icons.Outlined.PeopleOutline,
          message = if (selectedTab == 0) {
            if (searchQuery.isBlank()) "Belum ada Member" else "Member tidak ditemukan"
          } else {
            if (searchQuery.isBlank()) "Belum ada Pelanggan Baru" else "Pelanggan tidak ditemukan"
          }
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(bottom = 16.dp)
      ) {
        itemsIndexed(displayedCustomers, key = { idx, cust -> "${cust.id}_$idx" }) { _, cust ->
          val paidSum = paidRentalByCustomer[cust.id] ?: 0L
          val accum = if (cust.rewardCycle > 0 || cust.rewardAccumulationBaseline > 0L) {
            paidSum
          } else {
            maxOf(cust.rewardAccumulation, paidSum)
          }
          val tiers = remember(workspace.profile.rewardTiers) {
            workspace.profile.rewardTiers
              .filter { it.threshold > 0L || it.bonusAmount > 0L }
              .sortedBy { it.threshold }
          }
          val currentTier = tiers.lastOrNull { accum >= it.threshold }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { editingCustomer = cust }
              .padding(horizontal = 16.dp, vertical = 14.dp),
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
              Text(
                text = if (cust.isMember) {
                  "Akumulasi sewa: ${formatRupiah(accum)}"
                } else {
                  "Akumulasi sewa: ${formatRupiah(accum)} • Terdaftar: ${formatCustomerDate(cust.createdAt?.toDate())}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
              )
            }
            if (currentTier != null) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (cust.isMember) BurgundyPrimary else Color(0xFF6B7280)
              ) {
                Text(
                  text = if (cust.isMember) "Tier ${currentTier.tierLevel}" else "Tier ${currentTier.tierLevel} • Terkunci",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
              }
              Spacer(Modifier.width(8.dp))
            }
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = "Buka detail",
              tint = TextSecondary
            )
          }
          HorizontalDivider(color = DividerLight)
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
            text = if (selectedTab == 0) "+ Tambah Member" else "+ Tambah Pelanggan",
            onClick = {
              addAsMember = selectedTab == 0
              showAddSheet = true
            },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_add_customer"
          )
        }
      }
    }
  }

  if ((showAddSheet && canAdd) || editingCustomer != null) {
    val current = editingCustomer?.let { ed ->
      workspace.customers.find { it.id == ed.id } ?: ed
    }
    val isEditingMember = current?.isMember ?: addAsMember
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val paidSumForCurrent = if (current != null) (paidRentalByCustomer[current.id] ?: 0L) else 0L
    val initialAccum = when {
      current == null -> 0L
      current.rewardCycle > 0 || current.rewardAccumulationBaseline > 0L -> paidSumForCurrent
      else -> maxOf(current.rewardAccumulation, paidSumForCurrent)
    }

    var name by remember(showAddSheet, addAsMember, current?.id) { mutableStateOf(current?.name ?: "") }
    var phone by remember(showAddSheet, addAsMember, current?.id) { mutableStateOf(current?.phone ?: "") }
    var address by remember(showAddSheet, addAsMember, current?.id) { mutableStateOf(current?.address ?: "") }
    var voucherTab by remember(current?.id) { mutableIntStateOf(0) }
    val normalizedPhoneInput = normalizePhoneTo62(phone)
    val duplicatePhoneCustomer = remember(normalizedPhoneInput, current?.id, workspace.customers) {
      if (normalizedPhoneInput.isBlank()) null
      else workspace.customers.firstOrNull {
        it.id != current?.id && isSamePhone(it.phone, normalizedPhoneInput)
      }
    }
    val phoneChangedOnEdit = current != null &&
      normalizedPhoneInput.isNotBlank() &&
      !isSamePhone(current.phone, normalizedPhoneInput)

    val accumVal = initialAccum
    val tiers = remember(workspace.profile.rewardTiers) {
      workspace.profile.rewardTiers
        .filter { it.threshold > 0L || it.bonusAmount > 0L }
        .sortedBy { it.threshold }
    }
    val currentTier = tiers.lastOrNull { accumVal >= it.threshold }
    val nextTier = tiers.firstOrNull { accumVal < it.threshold }
    val claimableTiers = if (isEditingMember) {
      tiers
        .filter { tier ->
          accumVal >= tier.threshold && !isTierClaimedInCurrentCycle(current, tier.tierLevel)
        }
        .sortedWith(compareByDescending<com.example.data.model.RewardTierItem> { it.threshold }.thenByDescending { it.tierLevel })
    } else {
      emptyList()
    }
    val claimableTier = claimableTiers.firstOrNull()

    ModalBottomSheet(
      onDismissRequest = {
        showAddSheet = false
        editingCustomer = null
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
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        Text(
          text = when {
            current == null && addAsMember -> "Tambah Member"
            current == null -> "Tambah Pelanggan"
            current.isMember -> "Ubah Member"
            else -> "Ubah Pelanggan"
          },
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
          modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Column {
          RentTapFieldLabel("Nama")
          RentTapTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = if (isEditingMember) "Nama member" else "Nama pelanggan"
          )
        }

        Column {
          RentTapFieldLabel("No. Handphone")
          RentTapTextField(
            value = phone,
            onValueChange = { s -> phone = s.filter { it.isDigit() || it == '+' } },
            placeholder = "Cth: 6281234567890",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
          )
          if (duplicatePhoneCustomer != null) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "No. HP sudah terdaftar atas nama \"${duplicatePhoneCustomer.name}\".",
              style = MaterialTheme.typography.labelSmall,
              color = DestructiveRed
            )
          } else if (phoneChangedOnEdit) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Mengganti no. HP tidak menghilangkan akumulasi & voucher reward.",
              style = MaterialTheme.typography.labelSmall,
              color = BadgeProGreen
            )
          }
        }

        Column {
          RentTapFieldLabel("Alamat (Opsional)")
          RentTapTextField(
            value = address,
            onValueChange = { address = it },
            placeholder = "Alamat pelanggan"
          )
        }

        if (current != null || isEditingMember) {
          // 1. Kartu Total Akumulasi Transaksi Sewa Selesai & Lunas (untuk Member maupun Pelanggan Baru)
          val progress = when {
            nextTier != null && nextTier.threshold > 0L ->
              (accumVal.toFloat() / nextTier.threshold.toFloat()).coerceIn(0f, 1f)
            tiers.isNotEmpty() && currentTier != null -> 1f
            else -> 0f
          }
          val pct = (progress * 100).toInt()

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, Color(0xFFE2E4E9)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(
                  modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                  verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                  Text(
                    text = "Total Akumulasi Sewa Selesai",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                  )
                  Text(
                    text = formatRupiah(accumVal),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = BurgundyPrimary
                  )
                }
                if (!isEditingMember) {
                  Surface(
                    onClick = {
                      viewModel.emitMessage("Klaim reward terkunci. Ubah status menjadi Member terlebih dahulu.")
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFE5E7EB)
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                      Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Terkunci",
                        tint = Color(0xFF4B5563),
                        modifier = Modifier.size(14.dp)
                      )
                      Text(
                        text = "Terkunci",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4B5563)
                      )
                    }
                  }
                } else if (current != null && claimableTier != null && canManageReward) {
                  val carryOverPreview = (accumVal - claimableTier.threshold).coerceAtLeast(0L)
                  Surface(
                    onClick = {
                      val codeNum = (100..999).random()
                      val now = System.currentTimeMillis()
                      val lifetimeSum = computeCustomerLifetimeAccumulation(current, workspace.transactions)
                      val effectiveTotal = maxOf(lifetimeSum, current.rewardAccumulationBaseline + accumVal)
                      val carryOver = (accumVal - claimableTier.threshold).coerceAtLeast(0L)
                      val newBaseline = (effectiveTotal - carryOver).coerceAtLeast(0L)
                      val newVoucher = RewardVoucher(
                        id = "REW-SOLO-$codeNum",
                        customerId = current.id,
                        tierName = "Tier ${claimableTier.tierLevel} • Free Reward ${formatRupiah(claimableTier.bonusAmount)}",
                        bonusAmount = claimableTier.bonusAmount,
                        createdAtMillis = now,
                        status = "Tersedia",
                        cycle = current.rewardCycle
                      )
                      val claimMsg = if (carryOver > 0L) {
                        "Reward Tier ${claimableTier.tierLevel} (${formatRupiah(claimableTier.bonusAmount)}) diklaim! Sisa akumulasi: ${formatRupiah(carryOver)}"
                      } else {
                        "Reward Tier ${claimableTier.tierLevel} (${formatRupiah(claimableTier.bonusAmount)}) diklaim! Akumulasi reset ke Rp0"
                      }
                      viewModel.saveCustomer(
                        customer = current.copy(
                          rewardAccumulation = carryOver,
                          rewardAccumulationBaseline = newBaseline,
                          rewardCycle = current.rewardCycle + 1,
                          rewardResetAtMillis = now,
                          rewardVouchers = current.rewardVouchers + newVoucher
                        ),
                        successMessage = claimMsg
                      ) { saved ->
                        editingCustomer = saved
                      }
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF16A34A),
                    shadowElevation = 2.dp
                  ) {
                    Text(
                      text = "Klaim Tier ${claimableTier.tierLevel} • ${formatRupiah(claimableTier.bonusAmount)}",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                  }
                } else {
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFD1D5DB)
                  ) {
                    Text(
                      text = "Klaim",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = Color(0xFF6B7280),
                      modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                  }
                }
              }

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(8.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .background(Color(0xFFE5E7EB))
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(8.dp)
                    .background(BurgundyPrimary, RoundedCornerShape(4.dp))
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = if (nextTier != null) {
                    val remaining = (nextTier.threshold - accumVal).coerceAtLeast(0L)
                    buildAnnotatedString {
                      withStyle(SpanStyle(color = TextSecondary)) { append("Kurang ") }
                      withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Bold)) {
                        append(formatRupiah(remaining))
                      }
                      withStyle(SpanStyle(color = TextSecondary)) { append(" ke ") }
                      withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Bold)) {
                        append("Tier ${nextTier.tierLevel}")
                      }
                      withStyle(SpanStyle(color = TextSecondary)) { append(" (") }
                      withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Bold)) {
                        append(formatRupiah(nextTier.threshold))
                      }
                      withStyle(SpanStyle(color = TextSecondary)) { append(" → Bonus ") }
                      withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Bold)) {
                        append(formatRupiah(nextTier.bonusAmount))
                      }
                      withStyle(SpanStyle(color = TextSecondary)) { append(")") }
                    }
                  } else {
                    buildAnnotatedString {
                      withStyle(SpanStyle(color = TextPrimary, fontWeight = FontWeight.Bold)) {
                        append("Semua tier reward telah tercapai!")
                      }
                    }
                  },
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
                )
                Text(
                  text = "$pct%",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = BurgundyPrimary
                )
              }

              if (!isEditingMember) {
                Text(
                  text = "Akumulasi & tier tetap tercatat di sistem, namun klaim reward dikunci sampai pelanggan terdaftar sebagai Member.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary
                )
              } else if (claimableTier != null) {
                val carryPreview = (accumVal - claimableTier.threshold).coerceAtLeast(0L)
                Text(
                  text = "Sisa akumulasi setelah klaim Tier ${claimableTier.tierLevel}: ${formatRupiah(carryPreview)}",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Medium,
                  color = Color(0xFF15803D)
                )
              }
            }
          }
        }

        if (isEditingMember) {

          // 2. Daftar Voucher Member (di bawah kartu akumulasi, sesuai gambar)
          val vouchers = current?.rewardVouchers ?: emptyList()
          val availableVouchers = vouchers.filter { it.status == "Tersedia" }
          val usedVouchers = vouchers.filter { it.status == "Sudah Dipakai" }

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Daftar Voucher Member",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFDCFCE7)
              ) {
                Text(
                  text = "Berlaku Selamanya",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFF15803D),
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
              }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Surface(
                onClick = { voucherTab = 0 },
                shape = RoundedCornerShape(20.dp),
                color = if (voucherTab == 0) BurgundyPrimary else SurfaceWhite,
                border = if (voucherTab == 0) null else BorderStroke(1.dp, Color(0xFFD1D5DB))
              ) {
                Text(
                  text = "Tersedia (${availableVouchers.size})",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (voucherTab == 0) FontWeight.Bold else FontWeight.Medium,
                  color = if (voucherTab == 0) Color.White else TextPrimary,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
              }
              Surface(
                onClick = { voucherTab = 1 },
                shape = RoundedCornerShape(20.dp),
                color = if (voucherTab == 1) BurgundyPrimary else SurfaceWhite,
                border = if (voucherTab == 1) null else BorderStroke(1.dp, Color(0xFFD1D5DB))
              ) {
                Text(
                  text = "Sudah Dipakai (${usedVouchers.size})",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (voucherTab == 1) FontWeight.Bold else FontWeight.Medium,
                  color = if (voucherTab == 1) Color.White else TextPrimary,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
              }
            }

            if (current == null) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color(0xFFFAFAFB))
                  .drawBehind {
                    drawRoundRect(
                      color = Color(0xFFD1D5DB),
                      cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                      style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                      )
                    )
                  }
                  .padding(14.dp)
              ) {
                Text(
                  text = "Voucher reward otomatis tersedia setelah member disimpan dan akumulasi mencapai target tier.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary
                )
              }
            } else {
              val shownVouchers = if (voucherTab == 0) availableVouchers else usedVouchers
              if (shownVouchers.isEmpty()) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFAFAFB))
                    .drawBehind {
                      drawRoundRect(
                        color = Color(0xFFD1D5DB),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(
                          width = 1.2.dp.toPx(),
                          pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                      )
                    }
                    .padding(14.dp)
                ) {
                  Text(
                    text = if (voucherTab == 0) "Belum ada voucher tersedia" else "Belum ada voucher yang sudah dipakai",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                  )
                }
              } else {
                shownVouchers.forEach { v ->
                  val isAvail = v.status == "Tersedia"
                  val cardBg = if (isAvail) Color(0xFFFDF2F6) else Color(0xFFF9FAFB)
                  val dashColor = if (isAvail) Color(0xFFE5B8C7) else Color(0xFFD1D5DB)
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .background(cardBg)
                      .drawBehind {
                        drawRoundRect(
                          color = dashColor,
                          cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                          style = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                          )
                        )
                      }
                      .padding(horizontal = 14.dp, vertical = 12.dp)
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                      Column(
                        modifier = Modifier
                          .weight(1f)
                          .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                      ) {
                        Text(
                          text = "${v.id.ifBlank { "REW-SOLO-001" }} • ${v.status.uppercase()}",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.Bold,
                          color = if (isAvail) BurgundyPrimary else TextMuted
                        )
                        Text(
                          text = "Free Reward ${formatRupiah(v.bonusAmount)}",
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                          color = TextPrimary
                        )
                        Text(
                          text = buildAnnotatedString {
                            withStyle(SpanStyle(color = TextSecondary)) {
                              append("Nilai: ${formatRupiah(v.bonusAmount)} • ")
                            }
                            if (isAvail) {
                              withStyle(SpanStyle(color = Color(0xFF16A34A), fontWeight = FontWeight.Bold)) {
                                append("Berlaku Selamanya")
                              }
                            } else {
                              withStyle(SpanStyle(color = TextMuted, fontWeight = FontWeight.Medium)) {
                                append("Sudah Dipakai")
                              }
                            }
                          },
                          style = MaterialTheme.typography.bodySmall
                        )
                      }
                      if (isAvail && canManageReward) {
                        Surface(
                          onClick = {
                            val updatedList = current.rewardVouchers.map { item ->
                              if (item.id == v.id && item.createdAtMillis == v.createdAtMillis) {
                                item.copy(status = "Sudah Dipakai", usedAtMillis = System.currentTimeMillis())
                              } else {
                                item
                              }
                            }
                            viewModel.saveCustomer(
                              customer = current.copy(rewardVouchers = updatedList),
                              successMessage = "Voucher ${v.id} berhasil dipakai"
                            ) { saved ->
                              editingCustomer = saved
                            }
                          },
                          shape = RoundedCornerShape(8.dp),
                          border = BorderStroke(1.dp, Color(0xFFE2D6DC)),
                          color = SurfaceWhite
                        ) {
                          Text(
                            text = "Pakai",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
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

        if (current != null) {
          if (!current.isMember && canManageMember) {
            Surface(
              onClick = {
                if (duplicatePhoneCustomer != null) {
                  viewModel.emitMessage("No. HP sudah terdaftar atas nama \"${duplicatePhoneCustomer.name}\".")
                  return@Surface
                }
                viewModel.saveCustomer(
                  customer = current.copy(
                    name = name.trim().ifBlank { current.name },
                    phone = normalizePhoneTo62(phone.ifBlank { current.phone }),
                    address = address.trim(),
                    rewardAccumulation = accumVal,
                    isMember = true
                  ),
                  successMessage = "${current.name} sekarang menjadi Member"
                ) {
                  selectedTab = 0
                  editingCustomer = null
                }
              },
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, BurgundyPrimary),
              color = BurgundyLight.copy(alpha = 0.35f),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = "Gabung Member",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = BurgundyPrimary
                )
              }
            }
          }
          val canRemoveOrDelete = (current.isMember && canManageMember) || (!current.isMember && canDelete)
          if (canRemoveOrDelete) {
            Surface(
              onClick = {
                editingCustomer = null
                if (current.isMember) {
                  removingMemberCustomer = current
                } else {
                  deletingCustomer = current
                }
              },
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, Color(0xFFFECACA)),
              color = Color(0xFFFEF2F2),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = if (current.isMember) "Hapus Member (Pindah ke Pelanggan Baru)" else "Hapus Pelanggan",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = DestructiveRed
                )
              }
            }
          }
        }
        Spacer(Modifier.height(4.dp))
      }
      val canSaveCurrent = if (current == null) canAdd else canEdit
      if (canSaveCurrent) {
        HorizontalDivider(color = DividerLight)
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
          RentTapPrimaryButton(
            text = "Simpan",
            onClick = {
              if (name.isBlank() || phone.isBlank()) {
                viewModel.emitMessage("Nama dan no. handphone wajib diisi")
                return@RentTapPrimaryButton
              }
              if (duplicatePhoneCustomer != null) {
                viewModel.emitMessage("No. HP sudah terdaftar atas nama \"${duplicatePhoneCustomer.name}\".")
                return@RentTapPrimaryButton
              }
              val msg = when {
                current == null && addAsMember -> "Member berhasil ditambahkan"
                current == null -> "Pelanggan berhasil ditambahkan"
                isEditingMember -> "Data member diperbarui"
                else -> "Data pelanggan diperbarui"
              }
              viewModel.saveCustomer(
                customer = Customer(
                  id = current?.id ?: "",
                  userId = current?.userId ?: "",
                  name = name.trim(),
                  phone = normalizePhoneTo62(phone),
                  address = address.trim(),
                  notes = current?.notes ?: "",
                  points = current?.points ?: 0L,
                  rewardAccumulation = accumVal,
                  rewardAccumulationBaseline = current?.rewardAccumulationBaseline ?: 0L,
                  rewardCycle = current?.rewardCycle ?: 0,
                  rewardResetAtMillis = current?.rewardResetAtMillis ?: 0L,
                  isMember = isEditingMember,
                  rewardVouchers = current?.rewardVouchers ?: emptyList(),
                  createdAt = current?.createdAt
                ),
                successMessage = msg
              ) {
                if (isEditingMember) selectedTab = 0
                showAddSheet = false
                editingCustomer = null
              }
            },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_save_customer"
          )
        }
      }
      }
    }
  }

  removingMemberCustomer?.let { target ->
    AlertDialog(
      onDismissRequest = { removingMemberCustomer = null },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      containerColor = SurfaceWhite,
      title = { Text("Hapus Status Member?", color = TextPrimary) },
      text = {
        Text(
          "\"${target.name}\" akan dihapus dari daftar Member dan otomatis dipindahkan ke daftar Pelanggan Baru.",
          color = TextSecondary
        )
      },
      confirmButton = {
        TextButton(onClick = {
          viewModel.saveCustomer(
            customer = target.copy(isMember = false),
            successMessage = "${target.name} dipindahkan ke Pelanggan Baru"
          ) {
            selectedTab = 1
          }
          removingMemberCustomer = null
        }) {
          Text("Hapus Member", color = DestructiveRed, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { removingMemberCustomer = null }) {
          Text("Batal", color = TextSecondary)
        }
      }
    )
  }

  deletingCustomer?.let { target ->
    AlertDialog(
      onDismissRequest = { deletingCustomer = null },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      containerColor = SurfaceWhite,
      title = { Text("Hapus Pelanggan?", color = TextPrimary) },
      text = {
        Text(
          "Pelanggan \"${target.name}\" akan dihapus permanen dari daftar.",
          color = TextSecondary
        )
      },
      confirmButton = {
        TextButton(onClick = {
          viewModel.deleteCustomer(target.id)
          deletingCustomer = null
        }) {
          Text("Hapus", color = DestructiveRed, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingCustomer = null }) {
          Text("Batal", color = TextSecondary)
        }
      }
    )
  }
}

private fun formatCustomerDate(date: Date?): String {
  val target = date ?: Date()
  return SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).apply {
    timeZone = WIB_TIME_ZONE
  }.format(target)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaryawanScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  val operator = workspace.activeOperator
  val canAdd = workspace.isWorkspaceOwner && operator.hasPermission("emp_add")
  val canEdit = workspace.isWorkspaceOwner && operator.hasPermission("emp_edit")
  val canDelete = workspace.isWorkspaceOwner && operator.hasPermission("emp_delete")
  var editingEmployee by remember { mutableStateOf<Employee?>(null) }
  var showAddSheet by remember { mutableStateOf(false) }
  var showPermissionsStep by remember { mutableStateOf(false) }
  var deletingEmployee by remember { mutableStateOf<Employee?>(null) }

  var draftName by remember { mutableStateOf("") }
  var draftPhone by remember { mutableStateOf("") }
  var draftEmail by remember { mutableStateOf("") }
  var draftPassword by remember { mutableStateOf("") }
  var draftConfirmPassword by remember { mutableStateOf("") }
  var draftRole by remember { mutableStateOf("Kasir") }
  var draftActive by remember { mutableStateOf(true) }
  var draftContactError by remember { mutableStateOf<String?>(null) }
  var isValidatingContact by remember { mutableStateOf(false) }
  val defaultKasirPermissions = remember {
    setOf(
      "dashboard_view", "reminder_view",
      "cat_view", "prod_view", "pkg_view",
      "cust_view", "cust_add", "cust_edit", "cust_reward",
      "trx_view", "trx_add", "trx_edit", "trx_pay", "trx_complete",
      "trx_extend", "trx_share_wa", "trx_discount", "trx_reward",
      "trx_prod_add", "trx_prod_edit", "trx_prod_delete",
      "trx_pkg_add", "trx_pkg_edit", "trx_pkg_delete",
      "trx_fee_add", "trx_fee_edit", "trx_fee_delete",
      "printer_edit"
    )
  }
  var draftPermissions by remember { mutableStateOf(defaultKasirPermissions) }

  fun openEmployeeStep1(emp: Employee?) {
    editingEmployee = emp
    draftName = emp?.name ?: ""
    draftPhone = emp?.phone ?: ""
    draftEmail = emp?.email ?: ""
    draftPassword = ""
    draftConfirmPassword = ""
    draftRole = emp?.role ?: "Kasir"
    draftActive = emp?.active ?: true
    draftContactError = null
    isValidatingContact = false
    draftPermissions = emp?.permissions?.toSet() ?: defaultKasirPermissions
    showAddSheet = emp == null
    showPermissionsStep = false
  }

  BackHandler {
    if (showPermissionsStep) {
      showPermissionsStep = false
      showAddSheet = true
    } else {
      onBack()
    }
  }

  if (showPermissionsStep) {
    EmployeePermissionsStepScreen(
      isEditing = editingEmployee != null,
      selectedPermissions = draftPermissions,
      onUpdatePermissions = { draftPermissions = it },
      onPrevious = {
        showPermissionsStep = false
        showAddSheet = true
      },
      onSave = {
        val current = editingEmployee
        val passwordHash = if (draftPassword.isNotBlank()) {
          sha256Hex(draftPassword)
        } else {
          current?.accessCodeHash.orEmpty()
        }
        viewModel.saveEmployee(
          Employee(
            id = current?.id ?: "",
            workspaceId = workspace.activeWorkspaceId,
            name = draftName.trim(),
            phone = normalizePhoneTo08(draftPhone),
            email = normalizeEmail(draftEmail),
            role = draftRole,
            permissions = draftPermissions.toList(),
            accessCodeHash = passwordHash,
            active = draftActive
          )
        ) {
          showPermissionsStep = false
          showAddSheet = false
          editingEmployee = null
        }
      }
    )
    return
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = "Karyawan", onBack = onBack)

    if (!workspace.isWorkspaceOwner) {
      Surface(
        color = BurgundyLight.copy(alpha = 0.45f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp)
      ) {
        Text(
          text = "Penambahan, perubahan, dan penghapusan akun karyawan hanya dapat dilakukan dari akun Pemilik usaha.",
          style = MaterialTheme.typography.bodySmall,
          color = BurgundyPrimary,
          modifier = Modifier.padding(12.dp)
        )
      }
    }

    if (workspace.employees.isEmpty()) {
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
        RentTapEmptyState(
          icon = Icons.Outlined.Groups,
          message = "Karyawan Kosong"
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(vertical = 8.dp)
      ) {
        itemsIndexed(workspace.employees, key = { idx, emp -> "${emp.id}_$idx" }) { _, emp ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { if (canEdit) openEmployeeStep1(emp) }
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Outlined.Person,
              contentDescription = null,
              tint = TextPrimary,
              modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Text(
                  text = emp.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary
                )
                StatusPillBadge(
                  text = emp.role.ifBlank { "Kasir" },
                  color = if (emp.active) BurgundyPrimary else TextMuted
                )
              }
              Text(
                text = listOfNotNull(
                  emp.phone.takeIf { it.isNotBlank() },
                  emp.email.takeIf { it.isNotBlank() }
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
              )
              if (emp.permissions.isNotEmpty()) {
                Text(
                  text = "${emp.permissions.size} hak akses aktif",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextMuted
                )
              }
            }
            if (canEdit) {
              IconButton(
                onClick = { openEmployeeStep1(emp) },
                modifier = Modifier.size(48.dp)
              ) {
                Icon(Icons.Default.Edit, contentDescription = "Ubah karyawan", tint = TextSecondary)
              }
            }
            if (canDelete) {
              IconButton(
                onClick = { deletingEmployee = emp },
                modifier = Modifier.size(48.dp)
              ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus karyawan", tint = DestructiveRed)
              }
            }
          }
          HorizontalDivider(color = DividerLight)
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
            text = "Tambah Karyawan",
            onClick = { openEmployeeStep1(null) },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_add_employee"
          )
        }
      }
    }
  }

  if ((showAddSheet && canAdd) || (editingEmployee != null && canEdit)) {
    val current = editingEmployee
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }

    ModalBottomSheet(
      onDismissRequest = {
        showAddSheet = false
        editingEmployee = null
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
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        Text(
          text = if (current == null) "Tambah Karyawan" else "Ubah Karyawan",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
          modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Column {
          RentTapFieldLabel("Nama")
          RentTapTextField(
            value = draftName,
            onValueChange = { draftName = it },
            placeholder = "Nama karyawan"
          )
        }

        Column {
          RentTapFieldLabel("No. Handphone (Unik)")
          RentTapTextField(
            value = draftPhone,
            onValueChange = { s ->
              draftPhone = s.filter { it.isDigit() || it == '+' }
              draftContactError = null
            },
            placeholder = "081234567890",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
          )
          Spacer(Modifier.height(4.dp))
          val previewNorm = normalizePhoneTo08(draftPhone)
          Text(
            text = if (previewNorm.isNotBlank() && previewNorm != draftPhone) {
              "Dinormalisasi otomatis menjadi: $previewNorm"
            } else {
              "Format +628... atau 628... otomatis diubah menjadi 08..."
            },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }

        Column {
          RentTapFieldLabel("Email Google Karyawan (Opsional, Unik)")
          RentTapTextField(
            value = draftEmail,
            onValueChange = {
              draftEmail = it
              draftContactError = null
            },
            placeholder = "karyawan@gmail.com",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Jika diisi dengan Gmail karyawan, karyawan dapat login di HP masing-masing lewat tombol Masuk dengan Google.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }

        Column {
          RentTapFieldLabel("Password (Ganti Karyawan)")
          RentTapTextField(
            value = draftPassword,
            onValueChange = {
              draftPassword = it
              draftContactError = null
            },
            placeholder = if (current == null) "Minimal 6 karakter" else "Kosongkan jika tidak mengubah",
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showPassword = !showPassword }) {
                Icon(
                  imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = "Tampilkan password",
                  tint = TextPrimary
                )
              }
            }
          )
          if ((current == null && draftPassword.length < 6) ||
            (current != null && draftPassword.isNotEmpty() && draftPassword.length < 6)
          ) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Password minimal 6 karakter",
              style = MaterialTheme.typography.bodySmall,
              color = if (draftPassword.isEmpty()) TextSecondary else DestructiveRed
            )
          }
        }

        Column {
          RentTapFieldLabel("Konfirmasi Password")
          RentTapTextField(
            value = draftConfirmPassword,
            onValueChange = {
              draftConfirmPassword = it
              draftContactError = null
            },
            placeholder = if (current == null) "Minimal 6 karakter" else "Konfirmasi password baru",
            visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                Icon(
                  imageVector = if (showConfirmPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = "Tampilkan konfirmasi password",
                  tint = TextPrimary
                )
              }
            }
          )
          if ((current == null && draftConfirmPassword.length < 6) ||
            (current != null && draftConfirmPassword.isNotEmpty() && draftConfirmPassword.length < 6)
          ) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Password minimal 6 karakter",
              style = MaterialTheme.typography.bodySmall,
              color = if (draftConfirmPassword.isEmpty()) TextSecondary else DestructiveRed
            )
          } else if (draftPassword.isNotEmpty() && draftConfirmPassword.isNotEmpty() && draftPassword != draftConfirmPassword) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Konfirmasi password tidak cocok",
              style = MaterialTheme.typography.bodySmall,
              color = DestructiveRed
            )
          }
        }

        Column {
          RentTapFieldLabel("Jabatan / Peran")
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf("Kasir", "Admin", "Staff").forEach { option ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .clickable { draftRole = option }
                  .padding(end = 8.dp)
              ) {
                RadioButton(
                  selected = draftRole == option,
                  onClick = { draftRole = option },
                  colors = RadioButtonDefaults.colors(selectedColor = BurgundyPrimary)
                )
                Text(option, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column {
            Text("Status Aktif", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(
              text = if (draftActive) "Karyawan dapat bertugas di kasir" else "Karyawan nonaktif",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary
            )
          }
          Switch(
            checked = draftActive,
            onCheckedChange = { draftActive = it },
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BurgundyPrimary)
          )
        }

        if (!draftContactError.isNullOrBlank()) {
          Surface(
            color = DestructiveRed.copy(alpha = 0.1f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = draftContactError.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = DestructiveRed,
              modifier = Modifier.padding(12.dp)
            )
          }
        }

        }
        HorizontalDivider(color = DividerLight)
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
          RentTapPrimaryButton(
            text = if (isValidatingContact) "Memeriksa keunikan..." else "Selanjutnya",
            enabled = !isValidatingContact,
            onClick = {
              if (draftName.isBlank() || draftPhone.isBlank()) {
                viewModel.emitMessage("Nama dan no. handphone wajib diisi")
                return@RentTapPrimaryButton
              }
              val normalizedPhone = normalizePhoneTo08(draftPhone)
              if (normalizedPhone.length < 8 || !normalizedPhone.startsWith("0")) {
                draftContactError = "Format No. Handphone tidak valid (gunakan awalan 08 / +628 / 628)."
                return@RentTapPrimaryButton
              }
              val cleanEmail = normalizeEmail(draftEmail)
              if (cleanEmail.isNotBlank() && !cleanEmail.contains("@")) {
                draftContactError = "Format email karyawan belum sesuai."
                return@RentTapPrimaryButton
              }
              if ((current == null && draftPassword.length < 6) ||
                (current != null && draftPassword.isNotEmpty() && draftPassword.length < 6)
              ) {
                draftContactError = "Password minimal 6 karakter."
                viewModel.emitMessage("Password minimal 6 karakter")
                return@RentTapPrimaryButton
              }
              if (draftPassword.isNotBlank() && draftPassword != draftConfirmPassword) {
                draftContactError = "Konfirmasi password tidak cocok."
                viewModel.emitMessage("Konfirmasi password tidak cocok")
                return@RentTapPrimaryButton
              }
              draftPhone = normalizedPhone
              draftEmail = cleanEmail
              isValidatingContact = true
              draftContactError = null
              viewModel.validateEmployeeContactUnique(
                rawPhone = normalizedPhone,
                rawEmail = cleanEmail,
                excludeEmployeeId = current?.id?.ifBlank { null }
              ) { isUnique, conflictMsg ->
                isValidatingContact = false
                if (isUnique) {
                  showAddSheet = false
                  showPermissionsStep = true
                } else {
                  draftContactError = conflictMsg ?: "No. HP atau Email sudah dipakai di usaha lain."
                }
              }
            },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_next_employee"
          )
        }
      }
    }
  }

  deletingEmployee?.let { target ->
    AlertDialog(
      onDismissRequest = { deletingEmployee = null },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Hapus Karyawan?") },
      text = { Text("Karyawan \"${target.name}\" akan dihapus dari daftar.") },
      confirmButton = {
        TextButton(onClick = {
          viewModel.deleteEmployee(target.id)
          deletingEmployee = null
        }) {
          Text("Hapus", color = DestructiveRed)
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingEmployee = null }) {
          Text("Batal", color = TextSecondary)
        }
      }
    )
  }
}
