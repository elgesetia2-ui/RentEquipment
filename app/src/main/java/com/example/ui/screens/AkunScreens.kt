package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.BuildConfig
import com.example.data.local.BackupLocalManager
import com.example.data.local.ParsedWorkspaceBackup
import com.example.data.model.BankAccount
import com.example.data.model.Customer
import com.example.data.model.EWalletAccount
import com.example.data.update.AppUpdateDialog
import com.example.data.update.AppUpdateInfo
import com.example.data.update.fetchAppUpdateInfo
import com.example.data.model.INDONESIA_CITY_OPTIONS
import com.example.data.model.RentalTransaction
import com.example.data.model.RewardTierItem
import com.example.data.model.TransactionItem
import com.example.data.model.normalizeEmail
import com.example.data.model.normalizePhoneTo08
import com.example.data.model.hasPermission
import com.example.ui.auth.signOut
import com.example.ui.components.ProductThumbnail
import com.example.util.ImageCompressionUtils
import com.example.ui.components.ReminderNotificationBell
import com.example.ui.components.RentTapDropdownSelector
import com.example.ui.components.RentTapEmptyState
import com.example.ui.components.RentTapFieldLabel
import com.example.ui.components.RentTapOutlinedButton
import com.example.ui.components.RentTapPrimaryButton
import com.example.ui.components.RentTapTextField
import com.example.ui.components.RentTapTopBar
import com.example.ui.components.VisualReceiptInvoiceDialog
import com.example.ui.components.buildFormattedReceiptText
import com.example.ui.components.formatFullDateTime
import com.example.ui.components.formatReceiptDateDmy
import com.example.ui.components.formatRupiah
import com.example.ui.components.getTimeZoneLabelForCity
import com.example.ui.components.sendViaWhatsAppOrShare
import com.example.ui.components.sharePlainText
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.state.RentTapViewModel
import com.example.ui.state.RentTapWorkspaceState
import com.example.ui.theme.BackgroundOffWhite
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
fun AkunScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onNavigateRoute: (String) -> Unit,
  onOpenTransactionDetail: (String) -> Unit = {},
  onOpenCashier: () -> Unit = {},
  onSignedOut: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var showOperatingHoursDialog by remember { mutableStateOf(false) }
  var showSignOutConfirm by remember { mutableStateOf(false) }
  var showEditAdminDialog by remember { mutableStateOf(false) }
  var showSwitchOperatorDialog by remember { mutableStateOf(false) }
  var manualUpdateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
  var isCheckingUpdate by remember { mutableStateOf(false) }

  val profile = workspace.profile
  val operator = workspace.activeOperator
  val primaryAdmin = workspace.admins.firstOrNull()

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(
      title = "Akun",
      actions = {
        if (operator.hasPermission("reminder_view")) {
          ReminderNotificationBell(
            transactions = workspace.transactions,
            profile = profile,
            onOpenTransactionDetail = onOpenTransactionDetail
          )
        }
      }
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
    ) {
      // 1. Kartu paling atas dengan label kecil "Akun Login"
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp)
      ) {
        Text(
          text = "Akun Login",
          style = MaterialTheme.typography.labelSmall,
          color = BurgundyPrimary,
          fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = SurfaceWhite,
          border = BorderStroke(1.dp, CardBorderLight),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .border(2.dp, BurgundyPrimary, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Outlined.Person,
                  contentDescription = "Akun Login",
                  tint = BurgundyPrimary,
                  modifier = Modifier.size(24.dp)
                )
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Text(
                    text = operator.displayName.ifBlank {
                      profile.ownerName.ifBlank { "Admin / Pemilik" }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                  )
                  Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (operator.isAdmin) BurgundyLight else BadgeProGreen.copy(alpha = 0.16f)
                  ) {
                    Text(
                      text = operator.roleLabel.ifBlank { if (operator.isAdmin) "Admin" else "Kasir" },
                      style = MaterialTheme.typography.labelSmall,
                      color = if (operator.isAdmin) BurgundyPrimary else BadgeProGreen,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                  }
                }
                val contactLine = listOfNotNull(
                  operator.email.ifBlank { if (operator.isAdmin) profile.ownerEmail else "" }.takeIf { it.isNotBlank() },
                  operator.phone.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (contactLine.isNotBlank()) {
                  Text(
                    text = contactLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                  )
                }
                Text(
                  text = "Usaha aktif: ${profile.businessName.ifBlank { "Belum diatur" }}",
                  style = MaterialTheme.typography.labelSmall,
                  color = BurgundyPrimary,
                  fontWeight = FontWeight.Medium
                )
              }
            }

            if (operator.isAdmin && workspace.isWorkspaceOwner) {
              RentTapOutlinedButton(
                text = "Akun Admin",
                onClick = { showEditAdminDialog = true },
                modifier = Modifier.fillMaxWidth(),
                tag = "btn_edit_admin_account"
              )
            }
            RentTapOutlinedButton(
              text = "Ganti Karyawan",
              onClick = { showSwitchOperatorDialog = true },
              modifier = Modifier.fillMaxWidth(),
              tag = "btn_switch_operator"
            )
          }
        }
      }

      Spacer(Modifier.height(4.dp))

      // 2. Kartu kedua: Data Usaha
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp)
      ) {
        Text(
          text = "Data Usaha",
          style = MaterialTheme.typography.labelSmall,
          color = BurgundyPrimary,
          fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Surface(
          shape = RoundedCornerShape(12.dp),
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
            val resolvedBizLogo = remember(profile.businessLogoUri) {
              ImageCompressionUtils.resolveImageModel(profile.businessLogoUri)
            }
            if (resolvedBizLogo != null) {
              AsyncImage(
                model = resolvedBizLogo,
                contentDescription = "Logo ${profile.businessName}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(56.dp)
                  .clip(CircleShape)
                  .border(2.dp, BurgundyPrimary, CircleShape)
              )
            } else {
              Box(
                modifier = Modifier
                  .size(56.dp)
                  .clip(CircleShape)
                  .background(BurgundyLight)
                  .border(2.dp, BurgundyPrimary, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Outlined.Storefront,
                  contentDescription = "Logo Usaha",
                  tint = BurgundyPrimary,
                  modifier = Modifier.size(28.dp)
                )
              }
            }
            Spacer(Modifier.width(14.dp))
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
              Text(
                text = profile.businessName.ifBlank { "Usaha Belum Diatur" },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = listOf(profile.address, profile.city).filter { it.isNotBlank() }.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
              )
              if (profile.phone.isNotBlank()) {
                Text(
                  text = profile.phone,
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary
                )
              }
            }
          }
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .background(DividerLight)
      )

      Text(
        text = "Menu",
        style = MaterialTheme.typography.titleMedium,
        color = TextPrimary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
      )

      val canEditBiz = operator.hasPermission("biz_edit")
      val canEditPrinter = operator.hasPermission("printer_edit")
      val canEditReceipt = operator.hasPermission("receipt_edit")
      val canEditPayment = operator.hasPermission("payment_edit")
      val canEditReward = operator.hasPermission("reward_edit")
      val canEditHours = operator.hasPermission("hours_edit")
      val canManageBackup = operator.hasPermission("backup_manage")

      if (canEditBiz) {
        AccountMenuRow(
          icon = Icons.Outlined.Storefront,
          title = "Ubah Data Usaha",
          onClick = { onNavigateRoute("ubah_data_usaha") }
        )
      }
      if (canEditPrinter) {
        AccountMenuRow(
          icon = Icons.Outlined.Print,
          title = "Printer",
          onClick = { onNavigateRoute("printer") }
        )
      }
      if (canEditReceipt) {
        AccountMenuRow(
          icon = Icons.Outlined.ReceiptLong,
          title = "Atur Struk",
          onClick = { onNavigateRoute("atur_struk") }
        )
      }
      if (canEditPayment) {
        AccountMenuRow(
          icon = Icons.Outlined.Payments,
          title = "Metode Pembayaran Aktif",
          onClick = { onNavigateRoute("metode_pembayaran_aktif") }
        )
      }
      if (canEditReward) {
        AccountMenuRow(
          icon = Icons.Outlined.CardGiftcard,
          title = "Pengaturan Reward Member",
          onClick = { onNavigateRoute("pengaturan_reward") }
        )
      }
      if (canEditHours) {
        AccountMenuRow(
          icon = Icons.Outlined.AccessTime,
          title = "Jam Operasional",
          onClick = { showOperatingHoursDialog = true }
        )
      }
      if (canManageBackup) {
        AccountMenuRow(
          icon = Icons.Outlined.Language,
          title = "Backup & Pemulihan",
          onClick = { onNavigateRoute("backup") }
        )
      }
      AccountMenuRow(
        icon = Icons.Outlined.SystemUpdate,
        title = if (isCheckingUpdate) "Memeriksa Pembaruan..." else "Cek Pembaruan Aplikasi",
        onClick = {
          if (!isCheckingUpdate) {
            isCheckingUpdate = true
            scope.launch {
              val res = fetchAppUpdateInfo(context)
              isCheckingUpdate = false
              val info = res.getOrNull()
              if (info != null) {
                if (info.isUpdateAvailable(BuildConfig.VERSION_CODE.toLong())) {
                  manualUpdateInfo = info
                } else {
                  viewModel.emitMessage("Aplikasi Anda sudah versi terbaru (${BuildConfig.VERSION_NAME})")
                }
              } else {
                viewModel.emitMessage("Gagal memeriksa pembaruan. Periksa koneksi internet.")
              }
            }
          }
        }
      )
      AccountMenuRow(
        icon = Icons.AutoMirrored.Filled.Logout,
        title = "Exit / Keluar Aplikasi",
        onClick = { showSignOutConfirm = true }
      )

      Spacer(Modifier.height(24.dp))
    }
  }

  if (showOperatingHoursDialog) {
    OperatingHoursBottomSheet(
      rawOperatingHours = profile.operatingHours,
      timeZoneLabel = getTimeZoneLabelForCity(profile.city),
      onDismiss = { showOperatingHoursDialog = false },
      onSave = { serialized ->
        viewModel.updateProfile(
          mapOf("operatingHours" to serialized),
          "Jam operasional harian disimpan"
        )
        showOperatingHoursDialog = false
      }
    )
  }

  if (showSignOutConfirm) {
    AlertDialog(
      onDismissRequest = { showSignOutConfirm = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Keluar dari Akun?") },
      text = { Text("Anda perlu masuk kembali untuk mengakses data usaha ini.") },
      confirmButton = {
        TextButton(onClick = {
          showSignOutConfirm = false
          onSignedOut()
        }) { Text("Keluar", color = DestructiveRed) }
      },
      dismissButton = {
        TextButton(onClick = { showSignOutConfirm = false }) { Text("Batal", color = TextSecondary) }
      }
    )
  }

  manualUpdateInfo?.let { updateInfo ->
    AppUpdateDialog(
      updateInfo = updateInfo,
      onDismiss = { manualUpdateInfo = null }
    )
  }

  // Dialog Atur Kredensial Admin (Validasi Unik No. HP & Email)
  if (showEditAdminDialog) {
    var adminName by remember(primaryAdmin) { mutableStateOf(primaryAdmin?.name ?: profile.ownerName.ifBlank { "Admin / Pemilik" }) }
    var adminEmail by remember(primaryAdmin) { mutableStateOf(primaryAdmin?.email ?: profile.ownerEmail) }
    var adminPhone by remember(primaryAdmin) { mutableStateOf(primaryAdmin?.phone ?: "") }
    var adminPassword by remember { mutableStateOf("") }
    var showAdminPw by remember { mutableStateOf(false) }
    var adminError by remember { mutableStateOf<String?>(null) }
    var isSavingAdmin by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { if (!isSavingAdmin) showEditAdminDialog = false },
      properties = DialogProperties(dismissOnBackPress = !isSavingAdmin, dismissOnClickOutside = !isSavingAdmin),
      title = {
        Text(
          "Pengaturan Akun Admin",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = "Email dan No. HP Admin harus unik dan tidak sama dengan akun karyawan.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
          Column {
            RentTapFieldLabel("Nama Admin")
            RentTapTextField(
              value = adminName,
              onValueChange = { adminName = it; adminError = null },
              placeholder = "Nama pemilik"
            )
          }
          Column {
            RentTapFieldLabel("Email Admin (Unik)")
            RentTapTextField(
              value = adminEmail,
              onValueChange = { adminEmail = it; adminError = null },
              placeholder = "admin@usaha.com",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
          }
          Column {
            RentTapFieldLabel("No. HP Admin (Unik)")
            RentTapTextField(
              value = adminPhone,
              onValueChange = { s -> adminPhone = s.filter { it.isDigit() || it == '+' }; adminError = null },
              placeholder = "081234567890",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            val normPhone = normalizePhoneTo08(adminPhone)
            if (normPhone.isNotBlank() && normPhone != adminPhone) {
              Text(
                text = "Dinormalisasi otomatis menjadi: $normPhone",
                style = MaterialTheme.typography.labelSmall,
                color = BurgundyPrimary
              )
            }
          }
          Column {
            RentTapFieldLabel("Password Login Admin")
            RentTapTextField(
              value = adminPassword,
              onValueChange = { adminPassword = it; adminError = null },
              placeholder = if (primaryAdmin?.passwordHash.orEmpty().isNotBlank()) "Kosongkan jika tidak mengubah" else "Minimal 6 karakter",
              visualTransformation = if (showAdminPw) VisualTransformation.None else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(onClick = { showAdminPw = !showAdminPw }) {
                  Icon(
                    imageVector = if (showAdminPw) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = "Tampilkan password",
                    tint = TextSecondary
                  )
                }
              }
            )
            if ((primaryAdmin?.passwordHash.isNullOrBlank() && adminPassword.length < 6) ||
              (adminPassword.isNotEmpty() && adminPassword.length < 6)
            ) {
              Spacer(Modifier.height(4.dp))
              Text(
                text = "Password minimal 6 karakter",
                style = MaterialTheme.typography.bodySmall,
                color = if (adminPassword.isEmpty()) TextSecondary else DestructiveRed
              )
            }
          }
          if (!adminError.isNullOrBlank()) {
            Text(
              text = adminError.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = DestructiveRed
            )
          }
        }
      },
      confirmButton = {
        RentTapPrimaryButton(
          text = if (isSavingAdmin) "Menyimpan..." else "Simpan Admin",
          enabled = !isSavingAdmin,
          onClick = {
            val cleanEmail = normalizeEmail(adminEmail)
            val cleanPhone = normalizePhoneTo08(adminPhone)
            if (cleanEmail.isBlank() && cleanPhone.isBlank()) {
              adminError = "Email atau No. HP wajib diisi."
              return@RentTapPrimaryButton
            }
            if ((primaryAdmin?.passwordHash.isNullOrBlank() && adminPassword.length < 6) ||
              (adminPassword.isNotEmpty() && adminPassword.length < 6)
            ) {
              adminError = "Password admin minimal 6 karakter."
              return@RentTapPrimaryButton
            }
            isSavingAdmin = true
            adminError = null
            viewModel.registerOrUpdateAdminAccount(
              name = adminName,
              rawEmail = cleanEmail,
              rawPhone = cleanPhone,
              rawPassword = adminPassword,
              adminIdToUpdate = primaryAdmin?.id ?: "primary_admin"
            ) { ok, msg ->
              isSavingAdmin = false
              if (ok) showEditAdminDialog = false else adminError = msg
            }
          }
        )
      },
      dismissButton = {
        TextButton(
          onClick = { showEditAdminDialog = false },
          enabled = !isSavingAdmin
        ) {
          Text("Batal", color = TextSecondary)
        }
      }
    )
  }

  if (showSwitchOperatorDialog) {
    var switchIdentifier by remember { mutableStateOf("") }
    var switchPassword by remember { mutableStateOf("") }
    var showSwitchPw by remember { mutableStateOf(false) }
    var switchError by remember { mutableStateOf<String?>(null) }
    var isSwitching by remember { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { if (!isSwitching) showSwitchOperatorDialog = false },
      properties = DialogProperties(dismissOnBackPress = !isSwitching, dismissOnClickOutside = !isSwitching),
      title = {
        Text(
          "Ganti Karyawan",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = "Masuk sebagai Admin atau Karyawan menggunakan No. Handphone / Email dan Password yang terdaftar.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
          Column {
            RentTapFieldLabel("No. Handphone atau Email")
            RentTapTextField(
              value = switchIdentifier,
              onValueChange = {
                switchIdentifier = it
                switchError = null
              },
              placeholder = "08... / nama@email.com",
              modifier = Modifier.testTag("switch_operator_identifier")
            )
          }
          Column {
            RentTapFieldLabel("Password")
            RentTapTextField(
              value = switchPassword,
              onValueChange = {
                switchPassword = it
                switchError = null
              },
              placeholder = "Masukkan password",
              visualTransformation = if (showSwitchPw) VisualTransformation.None else PasswordVisualTransformation(),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
              trailingIcon = {
                IconButton(onClick = { showSwitchPw = !showSwitchPw }) {
                  Icon(
                    imageVector = if (showSwitchPw) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = "Tampilkan password",
                    tint = TextSecondary
                  )
                }
              },
              modifier = Modifier.testTag("switch_operator_password")
            )
          }
          if (!switchError.isNullOrBlank()) {
            Text(
              text = switchError.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = DestructiveRed
            )
          }
        }
      },
      confirmButton = {
        RentTapPrimaryButton(
          text = if (isSwitching) "Memeriksa..." else "Masuk",
          enabled = !isSwitching,
          onClick = {
            if (switchIdentifier.isBlank() || switchPassword.isBlank()) {
              switchError = "No. HP / Email dan password wajib diisi."
              return@RentTapPrimaryButton
            }
            isSwitching = true
            switchError = null
            viewModel.loginOperator(switchIdentifier, switchPassword) { ok, msg ->
              isSwitching = false
              if (ok) showSwitchOperatorDialog = false else switchError = msg
            }
          }
        )
      },
      dismissButton = {
        TextButton(
          onClick = { showSwitchOperatorDialog = false },
          enabled = !isSwitching
        ) {
          Text("Batal", color = TextSecondary)
        }
      }
    )
  }

}

@Composable
private fun AccountMenuRow(
  icon: ImageVector,
  title: String,
  onClick: () -> Unit
) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = TextPrimary,
        modifier = Modifier.size(24.dp)
      )
      Spacer(Modifier.width(14.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = TextPrimary,
        modifier = Modifier.weight(1f)
      )
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = TextSecondary
      )
    }
    HorizontalDivider(color = DividerLight)
  }
}

@Composable
fun UbahDataUsahaScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val profile = workspace.profile
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var isCompressingMedia by remember { mutableStateOf(false) }

  var businessName by remember(profile.userId) { mutableStateOf(profile.businessName) }
  var phone by remember(profile.userId) { mutableStateOf(profile.phone) }
  var city by remember(profile.userId) { mutableStateOf(profile.city) }
  var showCityMenu by remember { mutableStateOf(false) }
  var address by remember(profile.userId) { mutableStateOf(profile.address) }
  var defaultRentalUnit by remember(profile.userId) { mutableStateOf(profile.defaultRentalUnit) }
  var cashbookRequired by remember(profile.userId) { mutableStateOf(profile.cashbookRequired) }
  var defaultCashbookId by remember(profile.userId) { mutableStateOf(profile.defaultCashbookId) }
  var showCashbookMenu by remember { mutableStateOf(false) }
  var qrisUri by remember(profile.userId) { mutableStateOf(profile.qrisUri) }
  var qrisName by remember(profile.userId) { mutableStateOf(profile.qrisName) }
  var businessLogoUri by remember(profile.userId) { mutableStateOf(profile.businessLogoUri) }

  val qrisPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        isCompressingMedia = true
        val compressed = withContext(Dispatchers.IO) {
          ImageCompressionUtils.compressToDataUri(context, uri, maxDimension = 512, maxBytes = 60_000)
        }
        qrisUri = compressed
        isCompressingMedia = false
      }
    }
  }
  val businessLogoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        isCompressingMedia = true
        val compressed = withContext(Dispatchers.IO) {
          ImageCompressionUtils.compressToDataUri(context, uri, maxDimension = 400, maxBytes = 55_000)
        }
        businessLogoUri = compressed
        isCompressingMedia = false
      }
    }
  }

  val cityOptions = remember(profile.city) {
    if (profile.city.isNotBlank() && profile.city !in INDONESIA_CITY_OPTIONS) {
      listOf(profile.city) + INDONESIA_CITY_OPTIONS
    } else {
      INDONESIA_CITY_OPTIONS
    }
  }
  val selectedCashbookName = workspace.cashbooks.find { it.id == defaultCashbookId }?.name ?: ""

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = "Ubah Data Usaha", onBack = onBack)

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Business Logo Picker
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        val resolvedBusinessLogo = remember(businessLogoUri) {
          ImageCompressionUtils.resolveImageModel(businessLogoUri)
        }
        Surface(
          onClick = {
            businessLogoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          shape = CircleShape,
          border = BorderStroke(2.dp, BurgundyPrimary),
          color = SurfaceWhite,
          modifier = Modifier.size(88.dp)
        ) {
          if (resolvedBusinessLogo != null) {
            AsyncImage(
              model = resolvedBusinessLogo,
              contentDescription = "Logo Usaha",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize()
            )
          } else {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(BurgundyLight),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Outlined.Storefront,
                contentDescription = "Logo Usaha",
                tint = BurgundyPrimary,
                modifier = Modifier.size(40.dp)
              )
            }
          }
        }
        Text(
          text = if (isCompressingMedia) "Memproses gambar..." else "Ketuk untuk ubah logo usaha",
          style = MaterialTheme.typography.labelMedium,
          color = BurgundyPrimary
        )
      }

      Column {
        RentTapFieldLabel("Nama Usaha")
        RentTapTextField(
          value = businessName,
          onValueChange = { businessName = it },
          placeholder = "Contoh: Toko Outdoor Kita"
        )
      }

      Column {
        RentTapFieldLabel("No. Handphone")
        RentTapTextField(
          value = phone,
          onValueChange = { s -> phone = s.filter { it.isDigit() || it == '+' } },
          placeholder = "62812345678",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
        )
        Spacer(Modifier.height(4.dp))
        Text("Cth: 62812345678", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      }

      Column {
        RentTapFieldLabel("Kota/Kabupaten")
        RentTapDropdownSelector(
          text = city,
          placeholder = "Pilih Kota/Kabupaten",
          onClick = { showCityMenu = true }
        )
      }

      Column {
        RentTapFieldLabel("Alamat")
        RentTapTextField(
          value = address,
          onValueChange = { address = it },
          placeholder = "Alamat lengkap usaha",
          singleLine = false,
          minLines = 2
        )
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
                .clickable { defaultRentalUnit = unit }
                .padding(end = 8.dp)
            ) {
              RadioButton(
                selected = defaultRentalUnit == unit,
                onClick = { defaultRentalUnit = unit },
                colors = RadioButtonDefaults.colors(selectedColor = BurgundyPrimary)
              )
              Text(unit, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text("Buku Kas Wajib Diisi", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
          Switch(
            checked = cashbookRequired,
            onCheckedChange = { cashbookRequired = it },
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BurgundyPrimary)
          )
        }
        Text(
          text = "Jika diaktifkan maka buku kas wajib diisi pada saat menambahkan transaksi",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        RentTapFieldLabel("Buku Kas Default (Opsional)")
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(modifier = Modifier.weight(1f)) {
            RentTapDropdownSelector(
              text = selectedCashbookName,
              placeholder = "Pilih Buku Kas Default",
              onClick = { showCashbookMenu = true }
            )
            DropdownMenu(
              expanded = showCashbookMenu,
              onDismissRequest = { showCashbookMenu = false },
              containerColor = SurfaceWhite
            ) {
              workspace.cashbooks.forEach { book ->
                DropdownMenuItem(
                  text = { Text(book.name) },
                  onClick = {
                    defaultCashbookId = book.id
                    showCashbookMenu = false
                  }
                )
              }
            }
          }
          Surface(
            onClick = { defaultCashbookId = "" },
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, CardBorderLight),
            color = SurfaceWhite,
            modifier = Modifier.size(50.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.Default.Close, contentDescription = "Hapus buku kas default", tint = TextPrimary)
            }
          }
        }
        Text(
          text = "Buku kas ini akan dijadikan pilihan utama untuk semua pencatatan transaksi",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )
      }

      }

    Surface(color = SurfaceWhite, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(16.dp)
      ) {
        RentTapPrimaryButton(
          text = if (isCompressingMedia) "Memproses gambar..." else "Simpan",
          enabled = !isCompressingMedia,
          onClick = {
            if (businessName.isBlank()) {
              viewModel.emitMessage("Nama usaha wajib diisi")
              return@RentTapPrimaryButton
            }
            viewModel.updateProfile(
              mapOf(
                "businessName" to businessName.trim().take(100),
                "phone" to phone.trim().take(30),
                "city" to city.take(100),
                "address" to address.trim().take(300),
                "defaultRentalUnit" to defaultRentalUnit,
                "cashbookRequired" to cashbookRequired,
                "defaultCashbookId" to defaultCashbookId.take(128),
                "qrisUri" to qrisUri.take(150_000),
                "qrisName" to qrisName.trim().take(120),
                "businessLogoUri" to businessLogoUri.take(150_000)
              ),
              "Data usaha & logo diperbarui"
            )
            onBack()
          },
          modifier = Modifier.fillMaxWidth(),
          tag = "btn_save_business"
        )
      }
    }
  }

  if (showCityMenu) {
    var cityQuery by remember { mutableStateOf("") }
    val filteredCities = remember(cityQuery, cityOptions) {
      if (cityQuery.isBlank()) cityOptions
      else cityOptions.filter { it.contains(cityQuery, ignoreCase = true) }
    }
    AlertDialog(
      onDismissRequest = { showCityMenu = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = {
        Text(
          text = "Pilih Kota/Kabupaten Usaha",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          RentTapTextField(
            value = cityQuery,
            onValueChange = { cityQuery = it },
            placeholder = "Cari kota/kabupaten...",
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) }
          )
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 300.dp)
          ) {
            items(filteredCities) { itemCity ->
              Column {
                Text(
                  text = itemCity,
                  style = MaterialTheme.typography.bodyMedium,
                  color = if (itemCity == city) BurgundyPrimary else TextPrimary,
                  fontWeight = if (itemCity == city) FontWeight.SemiBold else FontWeight.Normal,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      city = itemCity
                      showCityMenu = false
                    }
                    .padding(vertical = 12.dp, horizontal = 4.dp)
                )
                HorizontalDivider(color = DividerLight)
              }
            }
            if (filteredCities.isEmpty() && cityQuery.isNotBlank()) {
              item {
                Text(
                  text = "Gunakan \"${cityQuery.trim()}\"",
                  style = MaterialTheme.typography.bodyMedium,
                  color = BurgundyPrimary,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      city = cityQuery.trim()
                      showCityMenu = false
                    }
                    .padding(vertical = 12.dp, horizontal = 4.dp)
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showCityMenu = false }) {
          Text("Tutup", color = TextSecondary)
        }
      }
    )
  }
}

@Composable
fun AturStrukInvoiceScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val profile = workspace.profile

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var isCompressingBanner by remember { mutableStateOf(false) }

  // Struk state
  var receiptNote by remember(profile.userId) { mutableStateOf(profile.receiptNote) }
  var receiptFooter by remember(profile.userId) { mutableStateOf(profile.receiptFooterMessage) }
  var receiptHideLogo by remember(profile.userId) { mutableStateOf(profile.receiptHideLogo) }
  var receiptHideBusinessName by remember(profile.userId) { mutableStateOf(profile.receiptHideBusinessName) }
  var receiptHideAddress by remember(profile.userId) { mutableStateOf(profile.receiptHideAddress) }
  var receiptHideCashier by remember(profile.userId) { mutableStateOf(profile.receiptHideCashier) }
  var receiptHideCustomerName by remember(profile.userId) { mutableStateOf(profile.receiptHideCustomerName) }
  var receiptShowCustomerPhone by remember(profile.userId) { mutableStateOf(profile.receiptShowCustomerPhone) }
  var receiptLanguage by remember(profile.userId) { mutableStateOf(profile.receiptLanguage) }
  var receiptNumberFormat by remember(profile.userId) { mutableStateOf(profile.receiptNumberFormat) }
  var receiptCustomPrefix by remember(profile.userId) { mutableStateOf(profile.receiptCustomPrefix.ifBlank { "TRX" }) }
  var receiptBannerUri by remember(profile.userId) { mutableStateOf(profile.receiptBannerUri) }
  val liveDmy = remember(profile.city) { formatReceiptDateDmy(profile.city) }

  var showPreviewDialog by remember { mutableStateOf(false) }

  val bannerPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        isCompressingBanner = true
        val compressed = withContext(Dispatchers.IO) {
          ImageCompressionUtils.compressToDataUri(context, uri, maxDimension = 440, maxBytes = 55_000)
        }
        receiptBannerUri = compressed
        isCompressingBanner = false
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = "Atur Struk", onBack = onBack)

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Store logo / banner matching dc45c78b
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          val resolvedBanner = remember(receiptBannerUri, profile.businessLogoUri) {
            ImageCompressionUtils.resolveImageModel(receiptBannerUri.ifBlank { profile.businessLogoUri })
          }
          Surface(
            onClick = {
              bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CardBorderLight),
            color = SurfaceWhite,
            modifier = Modifier.size(96.dp)
          ) {
            if (resolvedBanner != null) {
              AsyncImage(
                model = resolvedBanner,
                contentDescription = if (receiptBannerUri.isNotBlank()) "Banner Struk" else "Logo Toko",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
              )
            } else {
              Image(
                painter = painterResource(id = R.drawable.img_store_logo_1795803774595),
                contentDescription = "Logo Toko",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
              )
            }
          }
          Text(
            text = if (isCompressingBanner) "Memproses banner..." else "Ketuk untuk ubah banner/logo struk",
            style = MaterialTheme.typography.labelSmall,
            color = BurgundyPrimary
          )
        }

        Column {
          RentTapFieldLabel("Keterangan Tambahan (Opsional)")
          RentTapTextField(
            value = receiptNote,
            onValueChange = { if (it.length <= 100) receiptNote = it },
            placeholder = "Rental Outdoor Solo",
            trailingIcon = {
              Icon(Icons.Outlined.Info, contentDescription = null, tint = TextPrimary)
            }
          )
          Text(
            text = "${receiptNote.length}/100",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.align(Alignment.End)
          )
        }

        Column {
          RentTapFieldLabel("Pesan (Opsional)")
          RentTapTextField(
            value = receiptFooter,
            onValueChange = { if (it.length <= 100) receiptFooter = it },
            placeholder = "Terima Kasih Telah Menjadi Bagian Kami :)",
            trailingIcon = {
              Icon(Icons.Outlined.Info, contentDescription = null, tint = TextPrimary)
            }
          )
          Text(
            text = "${receiptFooter.length}/100",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.align(Alignment.End)
          )
        }

        ReceiptToggleRow("Sembunyikan Logo", receiptHideLogo) { receiptHideLogo = it }
        ReceiptToggleRow("Sembunyikan Nama Usaha", receiptHideBusinessName) { receiptHideBusinessName = it }
        ReceiptToggleRow("Sembunyikan Alamat", receiptHideAddress) { receiptHideAddress = it }
        ReceiptToggleRow("Sembunyikan Nama Kasir", receiptHideCashier) { receiptHideCashier = it }
        ReceiptToggleRow("Sembunyikan Nama Pelanggan", receiptHideCustomerName) { receiptHideCustomerName = it }
        ReceiptToggleRow("Tampilkan No. Handphone Pelanggan", receiptShowCustomerPhone) { receiptShowCustomerPhone = it }

        Column {
          RentTapFieldLabel("Bahasa")
          Row(verticalAlignment = Alignment.CenterVertically) {
            listOf("Bahasa Indonesia", "Bahasa Inggris").forEach { lang ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .clickable { receiptLanguage = lang }
                  .padding(end = 16.dp)
              ) {
                RadioButton(
                  selected = receiptLanguage == lang,
                  onClick = { receiptLanguage = lang },
                  colors = RadioButtonDefaults.colors(selectedColor = BurgundyPrimary)
                )
                Text(lang, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
              }
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          RentTapFieldLabel("Format Nomor Struk")
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            ReceiptFormatCard(
              title = "Default",
              example = "TRX/$liveDmy/001",
              selected = receiptNumberFormat == "Default",
              onClick = { receiptNumberFormat = "Default" },
              modifier = Modifier.weight(1f)
            )
            ReceiptFormatCard(
              title = "Kustom",
              example = "${receiptCustomPrefix.ifBlank { "TRX" }}${liveDmy}001",
              selected = receiptNumberFormat == "Kustom",
              onClick = { receiptNumberFormat = "Kustom" },
              modifier = Modifier.weight(1f)
            )
          }
          if (receiptNumberFormat == "Kustom") {
            RentTapFieldLabel("Prefix Nomor Kustom")
            RentTapTextField(
              value = receiptCustomPrefix,
              onValueChange = { receiptCustomPrefix = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(10) },
              placeholder = "Cth: TRX, INV, RENT"
            )
          }
        }
    }

    // Bottom sticky action bar
    Surface(color = SurfaceWhite, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        RentTapOutlinedButton(
          text = "Lihat Preview",
          onClick = { showPreviewDialog = true },
          modifier = Modifier.weight(1f),
          tag = "btn_preview_receipt"
        )
        RentTapPrimaryButton(
          text = if (isCompressingBanner) "Memproses..." else "Simpan",
          enabled = !isCompressingBanner,
          onClick = {
            viewModel.updateProfile(
              mapOf(
                "receiptNote" to receiptNote.take(120),
                "receiptFooterMessage" to receiptFooter.take(120),
                "receiptHideLogo" to receiptHideLogo,
                "receiptHideBusinessName" to receiptHideBusinessName,
                "receiptHideAddress" to receiptHideAddress,
                "receiptHideCashier" to receiptHideCashier,
                "receiptHideCustomerName" to receiptHideCustomerName,
                "receiptShowCustomerPhone" to receiptShowCustomerPhone,
                "receiptLanguage" to receiptLanguage,
                "receiptNumberFormat" to receiptNumberFormat,
                "receiptCustomPrefix" to receiptCustomPrefix.take(20),
                "receiptBannerUri" to receiptBannerUri.take(150_000)
              ),
              "Pengaturan struk disimpan"
            )
            onBack()
          },
          modifier = Modifier.weight(1f),
          tag = "btn_save_receipt_settings"
        )
      }
    }
  }

  if (showPreviewDialog) {
    val previewProfile = profile.copy(
      receiptNote = receiptNote,
      receiptFooterMessage = receiptFooter,
      receiptHideLogo = receiptHideLogo,
      receiptHideBusinessName = receiptHideBusinessName,
      receiptHideAddress = receiptHideAddress,
      receiptHideCashier = receiptHideCashier,
      receiptHideCustomerName = receiptHideCustomerName,
      receiptShowCustomerPhone = receiptShowCustomerPhone,
      receiptLanguage = receiptLanguage,
      receiptNumberFormat = receiptNumberFormat,
      receiptCustomPrefix = receiptCustomPrefix,
      receiptBannerUri = receiptBannerUri
    )
    val sampleTrx = RentalTransaction(
      receiptNumber = if (receiptNumberFormat == "Kustom") "${receiptCustomPrefix.ifBlank { "TRX" }}${liveDmy}001" else "TRX/$liveDmy/001",
      startMillis = System.currentTimeMillis(),
      endMillis = System.currentTimeMillis() + 2L * 86_400_000L,
      customerName = "Iza",
      customerPhone = "081234567890",
      paymentStatus = "Lunas",
      transactionStatus = "Aktif",
      paymentMethod = "QRIS",
      paidAmount = 20000L,
      subtotal = 20000L,
      totalAmount = 20000L,
      items = listOf(
        TransactionItem(
          productName = "Sleping Bag Polar",
          unitPrice = 4000L,
          quantity = 2L,
          durationValue = 2L,
          rentUnit = "Hari",
          lineTotal = 16000L
        ),
        TransactionItem(
          productName = "Headlamp Baterai",
          unitPrice = 4000L,
          quantity = 1L,
          durationValue = 1L,
          rentUnit = "Hari",
          lineTotal = 4000L
        )
      )
    )
    VisualReceiptInvoiceDialog(
      trx = sampleTrx,
      profile = previewProfile,
      isInvoice = false,
      onDismiss = { showPreviewDialog = false }
    )
  }
}

@Composable
private fun ReceiptToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, modifier = Modifier.weight(1f))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BurgundyPrimary)
    )
  }
}

@Composable
private fun ReceiptFormatCard(
  title: String,
  example: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = if (selected) BurgundyLight else SurfaceWhite,
    border = BorderStroke(1.5.dp, if (selected) BurgundyPrimary else CardBorderLight),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Text(title, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      Text(
        text = example,
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary,
        fontWeight = FontWeight.SemiBold
      )
    }
  }
}

@Composable
fun BackupScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var backupPrefs by remember { mutableStateOf(BackupLocalManager.loadPrefs(context)) }
  var showRestoreCloudDialog by remember { mutableStateOf(false) }
  var pendingLocalRestore by remember { mutableStateOf<ParsedWorkspaceBackup?>(null) }
  var isBusyCloud by remember { mutableStateOf(false) }
  var isBusyLocal by remember { mutableStateOf(false) }

  val firebaseEmail = remember {
    runCatching { Firebase.auth.currentUser?.email.orEmpty() }.getOrDefault("")
  }
  val connectedEmail = firebaseEmail.ifBlank { workspace.profile.ownerEmail }
  val isCloudAccountReady = connectedEmail.isNotBlank() && backupPrefs.autoBackupEnabled

  val lastCloudBackupText = remember(backupPrefs.lastCloudBackupMillis) {
    if (backupPrefs.lastCloudBackupMillis > 0L) {
      formatFullDateTime(backupPrefs.lastCloudBackupMillis)
    } else {
      "Belum ada riwayat manual"
    }
  }
  val lastLocalBackupText = remember(backupPrefs.lastLocalBackupMillis) {
    if (backupPrefs.lastLocalBackupMillis > 0L) {
      formatFullDateTime(backupPrefs.lastLocalBackupMillis)
    } else {
      "Belum pernah diekspor"
    }
  }

  val createLocalBackupLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    isBusyLocal = true
    scope.launch {
      val result = withContext(Dispatchers.IO) {
        runCatching {
          val json = BackupLocalManager.encodeWorkspaceToJson(workspace)
          context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(json.toByteArray(Charsets.UTF_8))
            stream.flush()
          } ?: error("Tidak dapat membuka lokasi penyimpanan file.")
        }
      }
      isBusyLocal = false
      result.onSuccess {
        val updated = backupPrefs.copy(lastLocalBackupMillis = System.currentTimeMillis())
        backupPrefs = updated
        BackupLocalManager.savePrefs(context, updated)
        viewModel.emitMessage("File backup lokal (.json) berhasil disimpan")
      }.onFailure { err ->
        viewModel.emitMessage(err.localizedMessage ?: "Gagal menyimpan file backup lokal")
      }
    }
  }

  val openLocalBackupLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    isBusyLocal = true
    scope.launch {
      val parsedResult = withContext(Dispatchers.IO) {
        runCatching {
          val rawText = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
          } ?: error("Tidak dapat membaca file backup yang dipilih.")
          BackupLocalManager.decodeWorkspaceFromJson(rawText).getOrThrow()
        }
      }
      isBusyLocal = false
      parsedResult.onSuccess { parsed ->
        pendingLocalRestore = parsed
      }.onFailure { err ->
        viewModel.emitMessage(err.localizedMessage ?: "File backup tidak valid")
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = "Backup & Pemulihan", onBack = onBack)

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Status Koneksi & Sinkronisasi Otomatis Card
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Backup Otomatis Cloud", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
              Text(
                text = when {
                  connectedEmail.isNotBlank() && backupPrefs.autoBackupEnabled -> "Terhubung: $connectedEmail"
                  connectedEmail.isNotBlank() -> "Sinkronisasi dijeda ($connectedEmail)"
                  else -> "Mode lokal (belum login akun)"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isCloudAccountReady) BadgeProGreen else TextSecondary
              )
            }
            Switch(
              checked = backupPrefs.autoBackupEnabled,
              onCheckedChange = { checked ->
                val updated = backupPrefs.copy(autoBackupEnabled = checked)
                backupPrefs = updated
                BackupLocalManager.savePrefs(context, updated)
                viewModel.emitMessage(
                  if (checked) "Backup otomatis diaktifkan" else "Backup otomatis dijeda"
                )
              },
              colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BurgundyPrimary)
            )
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = BurgundyLight,
        border = BorderStroke(1.dp, BurgundyPrimary.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.CloudDone, contentDescription = null, tint = BurgundyPrimary, modifier = Modifier.size(20.dp))
            Text("Info Backup Cloud", style = MaterialTheme.typography.titleMedium, color = BurgundyPrimary, fontWeight = FontWeight.Bold)
          }
          Text(
            "Menyimpan seluruh profil usaha, kategori, produk, paket, pelanggan, karyawan, promo, buku kas, pemasukan/pengeluaran, serta transaksi aktif & terhapus secara aman ke cloud.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
          Spacer(Modifier.height(4.dp))
          Text("Info Backup Terakhir: $lastCloudBackupText", style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RentTapFieldLabel("Frekuensi Backup Otomatis")
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          listOf("Setiap Hari", "Setiap Minggu", "Setiap Bulan").forEach { freq ->
            val selected = backupPrefs.frequency == freq
            Surface(
              onClick = {
                val updated = backupPrefs.copy(frequency = freq)
                backupPrefs = updated
                BackupLocalManager.savePrefs(context, updated)
              },
              shape = RoundedCornerShape(8.dp),
              color = if (selected) BurgundyPrimary else SurfaceWhite,
              border = BorderStroke(1.dp, if (selected) BurgundyPrimary else CardBorderLight),
              modifier = Modifier.weight(1f)
            ) {
              Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text(
                  text = freq,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (selected) Color.White else TextPrimary
                )
              }
            }
          }
        }
      }

      RentTapPrimaryButton(
        text = if (isBusyCloud) "Menyinkronkan..." else "Backup Sekarang",
        enabled = !isBusyCloud && !isBusyLocal,
        onClick = {
          if (!backupPrefs.autoBackupEnabled) {
            viewModel.emitMessage("Aktifkan terlebih dahulu Backup Otomatis Cloud di atas")
            return@RentTapPrimaryButton
          }
          isBusyCloud = true
          viewModel.triggerCloudBackupSync { success, _ ->
            isBusyCloud = false
            if (success) {
              val updated = backupPrefs.copy(lastCloudBackupMillis = System.currentTimeMillis())
              backupPrefs = updated
              BackupLocalManager.savePrefs(context, updated)
            }
          }
        },
        modifier = Modifier.fillMaxWidth(),
        tag = "btn_backup_cloud_now"
      )

      RentTapOutlinedButton(
        text = "Pulihkan dari Backup",
        onClick = { showRestoreCloudDialog = true },
        modifier = Modifier.fillMaxWidth(),
        tag = "btn_restore_cloud"
      )

      HorizontalDivider(color = DividerLight, modifier = Modifier.padding(vertical = 4.dp))

      // Section Backup Lokal (File HP)
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = BurgundyLight,
              modifier = Modifier.size(40.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.SaveAlt, contentDescription = null, tint = BurgundyPrimary, modifier = Modifier.size(22.dp))
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "Backup Lokal (File HP)",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
              )
              Text(
                "Ekspor seluruh data usaha menjadi file .json untuk disimpan offline atau dipindahkan ke perangkat lain.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(8.dp),
            color = BackgroundOffWhite,
            border = BorderStroke(1.dp, DividerLight),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Text(
                "Backup Lokal Terakhir: $lastLocalBackupText",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
              )
              Text(
                "Cakupan: ${workspace.categories.size} Kategori • ${workspace.products.size} Produk • ${workspace.packages.size} Paket • ${workspace.customers.size} Pelanggan • ${workspace.transactions.size + workspace.deletedTransactions.size} Transaksi",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
              )
            }
          }

          RentTapPrimaryButton(
            text = if (isBusyLocal) "Memproses File..." else "Simpan File Backup Lokal (.json)",
            enabled = !isBusyLocal && !isBusyCloud,
            onClick = {
              val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
              createLocalBackupLauncher.launch("RentCamp_Backup_$stamp.json")
            },
            modifier = Modifier.fillMaxWidth(),
            tag = "btn_export_local_backup"
          )

          Button(
            onClick = {
              openLocalBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            enabled = !isBusyLocal && !isBusyCloud,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = BurgundyLight,
              contentColor = BurgundyPrimary
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("btn_import_local_backup")
          ) {
            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Pulihkan dari File Backup Lokal", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }

  if (showRestoreCloudDialog) {
    AlertDialog(
      onDismissRequest = { showRestoreCloudDialog = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Pulihkan Data Backup?") },
      text = {
        Text(
          "Aplikasi akan menyinkronkan dan memuat ulang seluruh data terbaru dari backup cloud terakhir untuk akun ${connectedEmail.ifBlank { "aktif" }}."
        )
      },
      confirmButton = {
        TextButton(onClick = {
          showRestoreCloudDialog = false
          isBusyCloud = true
          viewModel.triggerCloudBackupSync { _, _ ->
            isBusyCloud = false
          }
        }) { Text("Pulihkan", color = BurgundyPrimary) }
      },
      dismissButton = {
        TextButton(onClick = { showRestoreCloudDialog = false }) { Text("Batal", color = TextSecondary) }
      }
    )
  }

  pendingLocalRestore?.let { parsed ->
    val summary = parsed.summary
    val exportedAtLabel = if (summary.exportedAtMillis > 0L) {
      formatFullDateTime(summary.exportedAtMillis)
    } else {
      "-"
    }
    AlertDialog(
      onDismissRequest = { pendingLocalRestore = null },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Pulihkan Backup Lokal?") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            "Data usaha \"${summary.businessName}\" akan dipulihkan dari file backup lokal (${exportedAtLabel}).",
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary
          )
          Text(
            "Berisi ${summary.productCount} Produk, ${summary.packageCount} Paket, ${summary.customerCount} Pelanggan, ${summary.employeeCount} Karyawan, ${summary.cashbookCount} Buku Kas, dan ${summary.transactionCount} Transaksi.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }
      },
      confirmButton = {
        TextButton(onClick = {
          val payload = parsed
          pendingLocalRestore = null
          isBusyLocal = true
          viewModel.restoreFromBackupPayload(payload) { _, _ ->
            isBusyLocal = false
          }
        }) { Text("Ya, Pulihkan", color = BurgundyPrimary, fontWeight = FontWeight.Bold) }
      },
      dismissButton = {
        TextButton(onClick = { pendingLocalRestore = null }) { Text("Batal", color = TextSecondary) }
      }
    )
  }
}

@Composable
fun MetodePembayaranAktifScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val profile = workspace.profile

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var isCompressingQris by remember { mutableStateOf(false) }

  var tunaiActive by remember(profile.userId) { mutableStateOf("Tunai" in profile.activePaymentMethods) }
  var transferActive by remember(profile.userId) { mutableStateOf("Transfer" in profile.activePaymentMethods || "Transfer Bank" in profile.activePaymentMethods) }
  var ewalletActive by remember(profile.userId) { mutableStateOf("E-Wallet" in profile.activePaymentMethods || "Wallet" in profile.activePaymentMethods || profile.walletAccounts.isNotEmpty()) }
  var qrisActive by remember(profile.userId) { mutableStateOf("QRIS" in profile.activePaymentMethods) }

  val bankAccounts = remember(profile.userId) {
    mutableStateListOf<BankAccount>().apply {
      addAll(profile.bankAccounts)
    }
  }

  val walletAccounts = remember(profile.userId) {
    mutableStateListOf<EWalletAccount>().apply {
      addAll(profile.walletAccounts)
    }
  }

  var qrisUri by remember(profile.userId) { mutableStateOf(profile.qrisUri) }
  var qrisName by remember(profile.userId) { mutableStateOf(profile.qrisName) }

  val qrisPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        isCompressingQris = true
        val compressed = withContext(Dispatchers.IO) {
          ImageCompressionUtils.compressToDataUri(context, uri, maxDimension = 512, maxBytes = 60_000)
        }
        qrisUri = compressed
        isCompressingQris = false
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = "Metode Pembayaran Aktif", onBack = onBack)

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      Text(
        text = "Pilih metode pembayaran yang aktif dan lengkapi detail rekening / e-wallet agar otomatis muncul saat transaksi kasir.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary
      )

      // Section Toggle Metode Pembayaran
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Pilihan Metode Pembayaran", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)

          PaymentMethodToggleItem(title = "Tunai (Cash)", subtitle = "Pembayaran tunai langsung di kasir", checked = tunaiActive) { tunaiActive = it }
          HorizontalDivider(color = DividerLight)
          PaymentMethodToggleItem(title = "Transfer Bank / Rekening", subtitle = "Transfer ke rekening bank usaha", checked = transferActive) { transferActive = it }
          HorizontalDivider(color = DividerLight)
          PaymentMethodToggleItem(title = "Wallet / E-Wallet", subtitle = "DANA, OVO, GoPay, ShopeePay, LinkAja", checked = ewalletActive) { ewalletActive = it }
          HorizontalDivider(color = DividerLight)
          PaymentMethodToggleItem(title = "QRIS", subtitle = "Scan kode QRIS merchant usaha", checked = qrisActive) { qrisActive = it }
        }
      }

      // Section QRIS
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("QRIS Pembayaran", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
          val resolvedQris = remember(qrisUri) { ImageCompressionUtils.resolveImageModel(qrisUri) }
          if (resolvedQris != null) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
              AsyncImage(
                model = resolvedQris,
                contentDescription = "QRIS",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                  .size(160.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .border(1.dp, CardBorderLight, RoundedCornerShape(10.dp))
              )
            }
          }
          Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Button(
              onClick = { qrisPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(containerColor = BurgundyPrimary, contentColor = Color.White),
              modifier = Modifier.height(44.dp)
            ) {
              Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(if (isCompressingQris) "Memproses QRIS..." else if (qrisUri.isBlank()) "Unggah Gambar QRIS" else "Ganti Gambar QRIS")
            }
          }
          Column {
            RentTapFieldLabel("Nama Merchant QRIS (a.n.)")
            RentTapTextField(
              value = qrisName,
              onValueChange = { qrisName = it },
              placeholder = "Toko Outdoor QRIS"
            )
          }
        }
      }
    }

    // Sticky Bottom Save Bar
    Surface(color = SurfaceWhite, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(16.dp)
      ) {
        RentTapPrimaryButton(
          text = if (isCompressingQris) "Memproses gambar..." else "Simpan Metode Pembayaran",
          enabled = !isCompressingQris,
          onClick = {
            val methods = mutableListOf<String>()
            if (tunaiActive) methods.add("Tunai")
            if (transferActive) methods.add("Transfer")
            if (ewalletActive) methods.add("Wallet")
            if (qrisActive) methods.add("QRIS")

            viewModel.updateProfile(
              mapOf(
                "activePaymentMethods" to methods,
                "bankAccounts" to bankAccounts.toList(),
                "walletAccounts" to walletAccounts.toList(),
                "qrisUri" to qrisUri.take(150_000),
                "qrisName" to qrisName.trim().take(120)
              ),
              "Metode pembayaran diperbarui"
            )
            onBack()
          },
          modifier = Modifier.fillMaxWidth(),
          tag = "btn_save_payment_methods"
        )
      }
    }
  }
}

@Composable
fun PengaturanRewardScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val profile = workspace.profile

  val tiers = remember(profile) {
    mutableStateListOf<RewardTierItem>().apply {
      addAll(
        profile.rewardTiers
          .filter { it.threshold > 0L || it.bonusAmount > 0L }
          .sortedBy { it.tierLevel }
      )
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(title = "Pengaturan Reward Member", onBack = onBack)

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Daftar Tier Reward
      Text(
        text = "Daftar Tier Reward",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = TextPrimary
      )

      if (tiers.isEmpty()) {
        RentTapEmptyState(
          icon = Icons.Outlined.CardGiftcard,
          message = "Belum ada tier reward. Ketuk + Tambah Reward untuk membuat reward member."
        )
      }

      tiers.forEachIndexed { index, tier ->
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = SurfaceWhite,
          border = BorderStroke(1.dp, CardBorderLight),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                  shape = CircleShape,
                  color = BurgundyPrimary,
                  modifier = Modifier.size(24.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text("${index + 1}", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                  }
                }
                Text("Tier ${index + 1}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
              }
              IconButton(
                onClick = { if (index in tiers.indices) tiers.removeAt(index) },
                modifier = Modifier.size(28.dp)
              ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus Tier", tint = DestructiveRed, modifier = Modifier.size(20.dp))
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Column(modifier = Modifier.weight(0.48f)) {
                RentTapFieldLabel("Akumulasi Belanja (Rp)")
                RentTapTextField(
                  value = if (tier.threshold > 0L) tier.threshold.toString() else "0",
                  onValueChange = { txt ->
                    val num = txt.filter { it.isDigit() }.toLongOrNull() ?: 0L
                    tiers[index] = tier.copy(threshold = num)
                  },
                  placeholder = "0",
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
              }
              Column(modifier = Modifier.weight(0.52f)) {
                RentTapFieldLabel("Bonus Reward (Rp)")
                RentTapTextField(
                  value = if (tier.bonusAmount > 0L) tier.bonusAmount.toString() else "0",
                  onValueChange = { txt ->
                    val num = txt.filter { it.isDigit() }.toLongOrNull() ?: 0L
                    tiers[index] = tier.copy(bonusAmount = num)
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
        text = "+ Tambah Reward",
        onClick = {
          val nextLevel = tiers.size + 1
          tiers.add(
            RewardTierItem(
              tierLevel = nextLevel,
              threshold = 0L,
              bonusAmount = 0L,
              expiryDays = 90L
            )
          )
        },
        modifier = Modifier.fillMaxWidth()
      )
    }

    // Sticky Bottom Save Bar
    Surface(color = SurfaceWhite, shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(16.dp)
      ) {
        RentTapPrimaryButton(
          text = "Simpan Pengaturan Reward",
          onClick = {
            viewModel.updateProfile(
              mapOf(
                "rewardTiers" to tiers.mapIndexed { idx, t -> t.copy(tierLevel = idx + 1).toMap() }
              ),
              "Pengaturan reward pelanggan disimpan"
            )
            onBack()
          },
          modifier = Modifier.fillMaxWidth(),
          tag = "btn_save_reward_settings"
        )
      }
    }
  }
}

@Composable
private fun PaymentMethodToggleItem(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = TextPrimary)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BurgundyPrimary)
    )
  }
}

private val OPERATING_DAYS = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

private fun parseOperatingHoursState(rawOp: String): Map<String, Triple<Boolean, String, String>> {
  val timeRegex = Regex("\\b(\\d{1,2}:\\d{2})\\b")
  val map = linkedMapOf<String, Triple<Boolean, String, String>>()
  OPERATING_DAYS.forEach { day ->
    val defaultClose = if (day == "Sabtu") "22:00" else "21:00"
    val found = rawOp.split(";").find { it.startsWith("$day:") }
    if (found != null) {
      val afterDay = found.removePrefix("$day:")
      val isOpen = afterDay.substringBefore(":").lowercase() != "false"
      val times = timeRegex.findAll(afterDay).map { match ->
        val (h, m) = match.value.split(":")
        "%02d:%02d".format(
          h.toIntOrNull()?.coerceIn(0, 23) ?: 8,
          m.toIntOrNull()?.coerceIn(0, 59) ?: 0
        )
      }.toList()
      map[day] = Triple(isOpen, times.getOrNull(0) ?: "08:00", times.getOrNull(1) ?: defaultClose)
    } else {
      map[day] = Triple(true, "08:00", defaultClose)
    }
  }
  return map
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OperatingHoursBottomSheet(
  rawOperatingHours: String,
  timeZoneLabel: String,
  onDismiss: () -> Unit,
  onSave: (String) -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val dayStates = remember(rawOperatingHours) {
    mutableStateMapOf<String, Triple<Boolean, String, String>>().apply {
      putAll(parseOperatingHoursState(rawOperatingHours))
    }
  }
  var editingTarget by remember { mutableStateOf<Triple<String, Boolean, String>?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = SurfaceWhite
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Jam Operasional",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
          Text(
            text = "Atur jadwal buka harian ($timeZoneLabel)",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          TextButton(
            onClick = {
              val ref = OPERATING_DAYS
                .mapNotNull { dayStates[it] }
                .firstOrNull { it.first }
                ?: Triple(true, "08:00", "21:00")
              OPERATING_DAYS.forEach { d ->
                val current = dayStates[d] ?: ref
                if (current.first) {
                  dayStates[d] = Triple(true, ref.second, ref.third)
                }
              }
            },
            modifier = Modifier.testTag("btn_sync_operating_hours")
          ) {
            Text(
              text = "Samakan",
              style = MaterialTheme.typography.labelLarge,
              color = BurgundyPrimary,
              fontWeight = FontWeight.SemiBold
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("btn_close_operating_hours")
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Tutup Jam Operasional",
              tint = TextSecondary
            )
          }
        }
      }

      Spacer(Modifier.height(8.dp))
      HorizontalDivider(color = DividerLight)

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f, fill = false)
          .verticalScroll(rememberScrollState())
      ) {
        OPERATING_DAYS.forEachIndexed { index, day ->
          val data = dayStates[day] ?: Triple(true, "08:00", "21:00")
          val isOpen = data.first
          val openTime = data.second
          val closeTime = data.third

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text(
              text = day,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (isOpen) FontWeight.SemiBold else FontWeight.Normal,
              color = if (isOpen) TextPrimary else TextMuted,
              modifier = Modifier.width(64.dp)
            )

            Box(
              modifier = Modifier.weight(1f),
              contentAlignment = Alignment.CenterStart
            ) {
              if (isOpen) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Surface(
                    onClick = { editingTarget = Triple(day, true, openTime) },
                    shape = RoundedCornerShape(8.dp),
                    color = BackgroundOffWhite,
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("btn_open_time_$day")
                  ) {
                    Text(
                      text = openTime,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = TextPrimary,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                  }
                  Text(
                    text = "–",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                  )
                  Surface(
                    onClick = { editingTarget = Triple(day, false, closeTime) },
                    shape = RoundedCornerShape(8.dp),
                    color = BackgroundOffWhite,
                    border = BorderStroke(1.dp, CardBorderLight),
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("btn_close_time_$day")
                  ) {
                    Text(
                      text = closeTime,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = TextPrimary,
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                  }
                }
              } else {
                Text(
                  text = "Tutup",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                  color = DestructiveRed.copy(alpha = 0.85f),
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { dayStates[day] = Triple(true, openTime, closeTime) }
                    .padding(vertical = 8.dp)
                )
              }
            }

            Switch(
              checked = isOpen,
              onCheckedChange = { checked ->
                dayStates[day] = Triple(checked, openTime, closeTime)
              },
              colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = BurgundyPrimary
              ),
              modifier = Modifier.testTag("switch_operating_hour_$day")
            )
          }

          if (index < OPERATING_DAYS.lastIndex) {
            HorizontalDivider(color = DividerLight)
          }
        }
      }

      Spacer(Modifier.height(12.dp))
      RentTapPrimaryButton(
        text = "Simpan Jam Operasional",
        onClick = {
          val serialized = OPERATING_DAYS.joinToString(";") { day ->
            val d = dayStates[day] ?: Triple(true, "08:00", "21:00")
            "$day:${d.first}:${d.second}:${d.third}"
          }
          onSave(serialized)
        },
        modifier = Modifier.fillMaxWidth(),
        tag = "btn_save_operating_hours"
      )
      Spacer(Modifier.height(16.dp))
    }
  }

  editingTarget?.let { (day, isOpenField, currentTime) ->
    OperatingHourTimePickerDialog(
      title = if (isOpenField) "Jam Buka • $day" else "Jam Tutup • $day",
      initialTime = currentTime,
      onDismiss = { editingTarget = null },
      onConfirm = { formatted ->
        val existing = dayStates[day] ?: Triple(true, "08:00", "21:00")
        dayStates[day] = if (isOpenField) {
          Triple(true, formatted, existing.third)
        } else {
          Triple(true, existing.second, formatted)
        }
        editingTarget = null
      }
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OperatingHourTimePickerDialog(
  title: String,
  initialTime: String,
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit
) {
  val parts = initialTime.split(":")
  val initHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
  val initMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
  val pickerState = rememberTimePickerState(
    initialHour = initHour,
    initialMinute = initMinute,
    is24Hour = true
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      dismissOnBackPress = true,
      dismissOnClickOutside = true
    ),
    title = {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
      ) {
        TimePicker(state = pickerState)
      }
    },
    confirmButton = {
      TextButton(onClick = {
        onConfirm("%02d:%02d".format(pickerState.hour, pickerState.minute))
      }) {
        Text("Pilih", color = BurgundyPrimary, fontWeight = FontWeight.SemiBold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Batal", color = TextSecondary)
      }
    }
  )
}



