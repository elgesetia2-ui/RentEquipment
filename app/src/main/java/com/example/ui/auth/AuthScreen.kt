package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.local.PreviewAuthStore
import com.example.data.local.PreviewLoginCheckResult
import com.example.data.model.INDONESIA_CITY_OPTIONS
import com.example.data.model.PendingAuthCredentials
import com.example.data.model.normalizeEmail
import com.example.data.model.normalizePhoneTo08
import com.example.ui.components.RentTapDropdownSelector
import com.example.ui.components.RentTapFieldLabel
import com.example.ui.components.RentTapTextField
import com.example.ui.components.RentTapTopBar
import com.example.ui.theme.BackgroundOffWhite
import com.example.ui.theme.BadgeProGreen
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DestructiveRed
import com.example.ui.theme.DividerLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private val LoginBrandBg = Color(0xFFFDFDFD)

@Composable
fun AuthScreen(
  onAuthSuccess: (PendingAuthCredentials?) -> Unit,
  onPreviewLogin: (PendingAuthCredentials?) -> Unit = {}
) {
  val context = LocalContext.current

  var selectedTab by remember { mutableIntStateOf(0) } // 0 = No HP, 1 = Email
  var isRegisterMode by remember { mutableStateOf(false) }

  // Login inputs
  var loginEmailInput by remember { mutableStateOf("") }
  var loginPhoneInput by remember { mutableStateOf("") }
  var loginPasswordInput by remember { mutableStateOf("") }
  var loginPasswordVisible by remember { mutableStateOf(false) }

  // Register ("Daftar") inputs matching Data Usaha + Data Pemilik
  var regBusinessName by remember { mutableStateOf("") }
  var regCity by remember { mutableStateOf("") }
  var regAddress by remember { mutableStateOf("") }
  var regBusinessPhone by remember { mutableStateOf("") }
  var regRentalUnit by remember { mutableStateOf("Hari") }
  var regOwnerName by remember { mutableStateOf("") }
  var regOwnerPhone by remember { mutableStateOf("") }
  var regOwnerEmail by remember { mutableStateOf("") }
  var regPassword by remember { mutableStateOf("") }
  var regConfirmPassword by remember { mutableStateOf("") }
  var regPasswordVisible by remember { mutableStateOf(false) }
  var regConfirmPasswordVisible by remember { mutableStateOf(false) }
  var showCityPickerDialog by remember { mutableStateOf(false) }

  var errorMessage by remember { mutableStateOf<String?>(null) }
  var isLoading by remember { mutableStateOf(false) }
  var showForgotDialog by remember { mutableStateOf(false) }
  var forgotEmailInput by remember { mutableStateOf("") }
  var forgotIsSubmitting by remember { mutableStateOf(false) }
  var forgotStatusMessage by remember { mutableStateOf<String?>(null) }
  var forgotIsSuccess by remember { mutableStateOf(false) }
  var showHelpDialog by remember { mutableStateOf(false) }

  if (isRegisterMode) {
    BackHandler {
      isRegisterMode = false
      errorMessage = null
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(SurfaceWhite)
        .imePadding()
    ) {
      RentTapTopBar(
        title = "Daftar",
        onBack = {
          isRegisterMode = false
          errorMessage = null
        }
      )

      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          text = "Data Usaha",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = TextPrimary
        )

        Column {
          RentTapFieldLabel("Nama Usaha")
          RentTapTextField(
            value = regBusinessName,
            onValueChange = {
              regBusinessName = it
              errorMessage = null
            },
            placeholder = "",
            modifier = Modifier.testTag("reg_business_name")
          )
        }

        Column {
          RentTapFieldLabel("Kota/Kabupaten Usaha")
          RentTapDropdownSelector(
            text = regCity,
            placeholder = "Pilih Kota/Kabupaten Usaha",
            onClick = { showCityPickerDialog = true },
            modifier = Modifier.testTag("reg_city_selector")
          )
        }

        Column {
          RentTapFieldLabel("Alamat Usaha")
          RentTapTextField(
            value = regAddress,
            onValueChange = {
              regAddress = it
              errorMessage = null
            },
            placeholder = "",
            modifier = Modifier.testTag("reg_address")
          )
        }

        Column {
          RentTapFieldLabel("No. Handphone Usaha (Opsional)")
          RentTapTextField(
            value = regBusinessPhone,
            onValueChange = { s ->
              regBusinessPhone = s.filter { it.isDigit() || it == '+' }
              errorMessage = null
            },
            placeholder = "",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.testTag("reg_business_phone")
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Cth: 62892813123",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }

        Column {
          RentTapFieldLabel("Satuan Penyewaan")
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            listOf("Menit", "Jam", "Hari", "Pekan", "Bulan").forEach { unit ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .clickable { regRentalUnit = unit }
                  .padding(end = 6.dp)
              ) {
                RadioButton(
                  selected = regRentalUnit == unit,
                  onClick = { regRentalUnit = unit },
                  colors = RadioButtonDefaults.colors(
                    selectedColor = BurgundyPrimary,
                    unselectedColor = TextSecondary
                  ),
                  modifier = Modifier.size(36.dp)
                )
                Text(
                  text = unit,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextPrimary
                )
              }
            }
          }
        }

        Spacer(Modifier.height(2.dp))

        Text(
          text = "Data Pemilik",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = TextPrimary
        )

        Column {
          RentTapFieldLabel("Nama")
          RentTapTextField(
            value = regOwnerName,
            onValueChange = {
              regOwnerName = it
              errorMessage = null
            },
            placeholder = "",
            modifier = Modifier.testTag("reg_owner_name")
          )
        }

        Column {
          RentTapFieldLabel("No. Handphone")
          RentTapTextField(
            value = regOwnerPhone,
            onValueChange = { s ->
              regOwnerPhone = s.filter { it.isDigit() || it == '+' }
              errorMessage = null
            },
            placeholder = "",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.testTag("reg_owner_phone")
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Cth: 62892813123",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }

        Column {
          RentTapFieldLabel("Email")
          RentTapTextField(
            value = regOwnerEmail,
            onValueChange = {
              regOwnerEmail = it
              errorMessage = null
            },
            placeholder = "nama@email.com",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.testTag("reg_owner_email")
          )
        }

        Column {
          RentTapFieldLabel("Password")
          RegisterPasswordField(
            value = regPassword,
            onValueChange = {
              regPassword = it
              errorMessage = null
            },
            visible = regPasswordVisible,
            onToggleVisibility = { regPasswordVisible = !regPasswordVisible },
            placeholder = "Minimal 6 karakter",
            tag = "reg_password"
          )
          if (regPassword.length < 6) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Password minimal 6 karakter",
              style = MaterialTheme.typography.bodySmall,
              color = if (regPassword.isEmpty()) TextSecondary else Color(0xFFB91C1C)
            )
          }
        }

        Column {
          RentTapFieldLabel("Konfirmasi Password")
          RegisterPasswordField(
            value = regConfirmPassword,
            onValueChange = {
              regConfirmPassword = it
              errorMessage = null
            },
            visible = regConfirmPasswordVisible,
            onToggleVisibility = { regConfirmPasswordVisible = !regConfirmPasswordVisible },
            placeholder = "Minimal 6 karakter",
            tag = "reg_confirm_password"
          )
          if (regConfirmPassword.length < 6) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Password minimal 6 karakter",
              style = MaterialTheme.typography.bodySmall,
              color = if (regConfirmPassword.isEmpty()) TextSecondary else Color(0xFFB91C1C)
            )
          } else if (regConfirmPassword != regPassword) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Konfirmasi password tidak sama dengan password",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFB91C1C)
            )
          }
        }

        if (!errorMessage.isNullOrBlank()) {
          Surface(
            color = Color(0x1AD93025),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFB91C1C),
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(12.dp)
            )
          }
        }
      }

      Surface(
        color = SurfaceWhite,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
          Button(
            onClick = {
              val cleanBiz = regBusinessName.trim()
              val cleanCity = regCity.trim()
              val cleanAddress = regAddress.trim()
              val cleanBizPhone = regBusinessPhone.trim()
              val cleanOwnerName = regOwnerName.trim()
              val cleanOwnerPhone = normalizePhoneTo08(regOwnerPhone)
              val cleanOwnerEmail = normalizeEmail(regOwnerEmail)

              when {
                cleanBiz.isBlank() -> {
                  errorMessage = "Nama usaha wajib diisi."
                  return@Button
                }
                cleanCity.isBlank() -> {
                  errorMessage = "Pilih Kota/Kabupaten usaha terlebih dahulu."
                  return@Button
                }
                cleanAddress.isBlank() -> {
                  errorMessage = "Alamat usaha wajib diisi."
                  return@Button
                }
                cleanBizPhone.isNotBlank() && normalizePhoneTo08(cleanBizPhone).length < 8 -> {
                  errorMessage = "Format No. Handphone usaha belum sesuai."
                  return@Button
                }
                cleanOwnerName.isBlank() -> {
                  errorMessage = "Nama pemilik wajib diisi."
                  return@Button
                }
                cleanOwnerPhone.length < 8 || !cleanOwnerPhone.startsWith("0") -> {
                  errorMessage = "Masukkan No. Handphone pemilik yang valid (08... / 628...)."
                  return@Button
                }
                cleanOwnerEmail.isBlank() -> {
                  errorMessage = "Email pemilik wajib diisi."
                  return@Button
                }
                !cleanOwnerEmail.contains("@") || !cleanOwnerEmail.substringAfter("@").contains(".") -> {
                  errorMessage = "Format email pemilik belum sesuai."
                  return@Button
                }
                regPassword.length < 6 -> {
                  errorMessage = "Password minimal 6 karakter."
                  return@Button
                }
                regConfirmPassword.length < 6 -> {
                  errorMessage = "Konfirmasi password minimal 6 karakter."
                  return@Button
                }
                regConfirmPassword != regPassword -> {
                  errorMessage = "Konfirmasi password tidak sama dengan password."
                  return@Button
                }
              }

              val pending = PendingAuthCredentials(
                isRegister = true,
                adminName = cleanOwnerName,
                businessName = cleanBiz,
                city = cleanCity,
                address = cleanAddress,
                businessPhone = cleanBizPhone,
                defaultRentalUnit = regRentalUnit,
                email = cleanOwnerEmail,
                phone = cleanOwnerPhone,
                identifier = cleanOwnerPhone,
                password = regPassword
              )

              if (Firebase.auth.currentUser != null) {
                onAuthSuccess(pending)
              } else {
                val conflict = PreviewAuthStore.checkEmployeeConflict(
                  context = context,
                  rawPhone = cleanOwnerPhone,
                  rawEmail = cleanOwnerEmail
                )
                if (conflict != null) {
                  errorMessage = conflict
                  return@Button
                }
                errorMessage = null
                onPreviewLogin(pending)
              }
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = BurgundyPrimary,
              contentColor = Color.White,
              disabledContainerColor = BurgundyPrimary.copy(alpha = 0.6f),
              disabledContentColor = Color.White
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("register_submit_button")
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.dp
              )
            } else {
              Text(
                text = "Daftar",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
        }
      }
    }

    if (showCityPickerDialog) {
      var cityQuery by remember { mutableStateOf("") }
      val filteredCities = remember(cityQuery) {
        if (cityQuery.isBlank()) INDONESIA_CITY_OPTIONS
        else INDONESIA_CITY_OPTIONS.filter { it.contains(cityQuery, ignoreCase = true) }
      }
      AlertDialog(
        onDismissRequest = { showCityPickerDialog = false },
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
                    color = if (itemCity == regCity) BurgundyPrimary else TextPrimary,
                    fontWeight = if (itemCity == regCity) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable {
                        regCity = itemCity
                        errorMessage = null
                        showCityPickerDialog = false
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
                        regCity = cityQuery.trim()
                        errorMessage = null
                        showCityPickerDialog = false
                      }
                      .padding(vertical = 12.dp, horizontal = 4.dp)
                  )
                }
              }
            }
          }
        },
        confirmButton = {
          TextButton(onClick = { showCityPickerDialog = false }) {
            Text("Tutup", color = TextSecondary)
          }
        }
      )
    }
    return
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(LoginBrandBg)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding()
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .heightIn(min = maxHeight),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Spacer(Modifier.height(16.dp))

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 440.dp)
          .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
      // RentCamp Custom Logo + Brand Wordmark
      Image(
        painter = painterResource(id = R.drawable.rentcamp_login_logo),
        contentDescription = "Logo RentCamp",
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .width(340.dp)
          .height(138.dp)
          .testTag("rentcamp_brand_logo")
      )

      Spacer(Modifier.height(18.dp))

      Text(
        text = "Masuk",
        fontSize = 24.sp,
        fontWeight = FontWeight.Medium,
        color = TextPrimary,
        textAlign = TextAlign.Center
      )

      Spacer(Modifier.height(22.dp))

      // Light Pill Toggle: No. Handphone | Email
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = BackgroundOffWhite,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier
          .fillMaxWidth()
          .height(44.dp)
      ) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(3.dp)
        ) {
          LoginSegmentTab(
            label = "No. Handphone",
            selected = selectedTab == 0,
            onClick = {
              selectedTab = 0
              errorMessage = null
            },
            modifier = Modifier.weight(1f)
          )
          LoginSegmentTab(
            label = "Email",
            selected = selectedTab == 1,
            onClick = {
              selectedTab = 1
              errorMessage = null
            },
            modifier = Modifier.weight(1f)
          )
        }
      }

      Spacer(Modifier.height(18.dp))

      // No. Handphone or Email Input
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Text(
          text = if (selectedTab == 0) "No. Handphone" else "Email",
          style = MaterialTheme.typography.bodyMedium,
          color = TextPrimary,
          fontWeight = FontWeight.Medium
        )
        RentTapTextField(
          value = if (selectedTab == 0) loginPhoneInput else loginEmailInput,
          onValueChange = { value ->
            if (selectedTab == 0) {
              loginPhoneInput = value.filter { it.isDigit() || it == '+' }
            } else {
              loginEmailInput = value
            }
            errorMessage = null
          },
          placeholder = if (selectedTab == 0) "628987654321" else "nama@email.com",
          keyboardOptions = KeyboardOptions(
            keyboardType = if (selectedTab == 0) KeyboardType.Phone else KeyboardType.Email
          ),
          modifier = Modifier.testTag("login_identifier_input")
        )
        if (selectedTab == 0) {
          val normPreview = normalizePhoneTo08(loginPhoneInput)
          if (normPreview.isNotBlank() && normPreview != loginPhoneInput) {
            Text(
              text = "Format tersimpan: $normPreview",
              style = MaterialTheme.typography.bodySmall,
              color = BurgundyPrimary
            )
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      // Password Input (bordered white box with right eye toggle matching screenshot)
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Text(
          text = "Password",
          style = MaterialTheme.typography.bodyMedium,
          color = TextPrimary,
          fontWeight = FontWeight.Medium
        )
        RegisterPasswordField(
          value = loginPasswordInput,
          onValueChange = {
            loginPasswordInput = it
            errorMessage = null
          },
          visible = loginPasswordVisible,
          onToggleVisibility = { loginPasswordVisible = !loginPasswordVisible },
          placeholder = "Password (min. 6 karakter)",
          tag = "login_password_input"
        )
        if (loginPasswordInput.length < 6) {
          Text(
            text = "Password minimal 6 karakter",
            style = MaterialTheme.typography.bodySmall,
            color = if (loginPasswordInput.isEmpty()) TextSecondary else Color(0xFFB91C1C)
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Lupa password ?",
          style = MaterialTheme.typography.bodyMedium,
          color = BurgundyPrimary,
          fontWeight = FontWeight.Medium,
          modifier = Modifier
            .clickable {
              forgotEmailInput = loginEmailInput.trim()
              forgotStatusMessage = null
              forgotIsSuccess = false
              forgotIsSubmitting = false
              showForgotDialog = true
            }
            .padding(vertical = 4.dp)
        )
      }

      Spacer(Modifier.height(18.dp))

      if (!errorMessage.isNullOrBlank()) {
        Surface(
          color = Color(0x1AD93025),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
        ) {
          Text(
            text = errorMessage.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFB91C1C),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(12.dp)
          )
        }
      }

      // Primary Burgundy Button ("Masuk")
      Button(
        onClick = {
          val rawIdentifier = if (selectedTab == 0) loginPhoneInput.trim() else loginEmailInput.trim()
          val isPreviewAdminShortcut = rawIdentifier.equals("admin", ignoreCase = true)
          if (rawIdentifier.isBlank()) {
            errorMessage = if (selectedTab == 0) {
              "Masukkan nomor handphone terlebih dahulu."
            } else {
              "Masukkan email terlebih dahulu."
            }
            return@Button
          }
          if (selectedTab == 0 && !isPreviewAdminShortcut && normalizePhoneTo08(rawIdentifier).length < 8) {
            errorMessage = "Format nomor handphone belum sesuai."
            return@Button
          }
          if (selectedTab == 1 && !isPreviewAdminShortcut && !rawIdentifier.contains("@")) {
            errorMessage = "Format email belum sesuai."
            return@Button
          }
          if (loginPasswordInput.length < 6) {
            errorMessage = "Password minimal 6 karakter."
            return@Button
          }

          val normalizedIdentifier = when {
            isPreviewAdminShortcut -> "admin"
            selectedTab == 0 -> normalizePhoneTo08(rawIdentifier)
            else -> normalizeEmail(rawIdentifier)
          }
          val pending = PendingAuthCredentials(
            isRegister = false,
            identifier = normalizedIdentifier,
            password = loginPasswordInput
          )

          if (Firebase.auth.currentUser != null) {
            errorMessage = null
            onAuthSuccess(pending)
            return@Button
          }

          // Deteksi akun preview admin (bisa via "admin", "admin@rentcamp.local", atau "081234567890")
          if ((normalizedIdentifier == "admin" ||
               normalizedIdentifier == "admin@rentcamp.local" ||
               normalizedIdentifier == "081234567890") &&
              (loginPasswordInput == "123456" || loginPasswordInput == "admin123")) {
            errorMessage = null
            onPreviewLogin(pending)
            return@Button
          }

          when (val check = PreviewAuthStore.verifyLogin(context, normalizedIdentifier, loginPasswordInput)) {
            is PreviewLoginCheckResult.Matched -> {
              errorMessage = null
              onPreviewLogin(pending)
            }
            is PreviewLoginCheckResult.Error -> {
              errorMessage = check.message
            }
          }
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = BurgundyPrimary,
          contentColor = Color.White,
          disabledContainerColor = BurgundyPrimary.copy(alpha = 0.6f),
          disabledContentColor = Color.White
        ),
        contentPadding = PaddingValues(vertical = 12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("login_submit_button")
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = Color.White,
            strokeWidth = 2.dp
          )
        } else {
          Text(
            text = "Masuk",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = DividerLight)
        Text(
          text = "atau",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = DividerLight)
      }

      Spacer(Modifier.height(14.dp))

      GoogleSignInButton(
        onAuthSuccess = {
          errorMessage = null
          onAuthSuccess(null)
        },
        onAuthError = { msg ->
          errorMessage = msg
        }
      )

      Spacer(Modifier.height(10.dp))

      // Quick Preview Login Button
      OutlinedButton(
        onClick = {
          errorMessage = null
          val pending = PendingAuthCredentials(
            isRegister = false,
            identifier = "admin",
            password = "123456",
            adminName = "Admin / Pemilik"
          )
          onPreviewLogin(pending)
        },
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, BurgundyPrimary.copy(alpha = 0.6f)),
        modifier = Modifier
          .fillMaxWidth()
          .height(46.dp)
          .testTag("btn_quick_preview_login")
      ) {
        Icon(
          imageVector = Icons.Default.Visibility,
          contentDescription = null,
          tint = BurgundyPrimary,
          modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "Masuk Akun Preview (Admin)",
          style = MaterialTheme.typography.bodyMedium,
          color = BurgundyPrimary,
          fontWeight = FontWeight.SemiBold
        )
      }

      Spacer(Modifier.height(16.dp))

      Text(
        text = "Butuh bantuan ?",
        style = MaterialTheme.typography.bodyMedium,
        color = BurgundyPrimary,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
          .clickable { showHelpDialog = true }
          .padding(horizontal = 12.dp, vertical = 6.dp)
          .testTag("login_help_button")
      )
      }

      Text(
        text = stringResource(R.string.app_version_label, BuildConfig.VERSION_NAME),
        style = MaterialTheme.typography.bodySmall,
        color = TextMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier
          .padding(top = 8.dp, bottom = 16.dp)
          .testTag("app_version_text")
      )
    }
  }

  if (showForgotDialog) {
    AlertDialog(
      onDismissRequest = {
        if (!forgotIsSubmitting) {
          showForgotDialog = false
        }
      },
      properties = DialogProperties(
        dismissOnBackPress = !forgotIsSubmitting,
        dismissOnClickOutside = !forgotIsSubmitting
      ),
      title = {
        Text(
          text = if (forgotIsSuccess) "Email Terkirim" else "Lupa Password",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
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
          if (forgotIsSuccess) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = BadgeProGreen.copy(alpha = 0.12f),
              border = BorderStroke(1.dp, BadgeProGreen.copy(alpha = 0.3f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = "Tautan reset password berhasil dikirim ke:",
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextPrimary
                )
                Text(
                  text = forgotEmailInput,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = BurgundyPrimary
                )
                Text(
                  text = "Silakan periksa kotak masuk (inbox) atau folder spam pada email Anda, lalu ikuti instruksi untuk mengatur ulang password.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary
                )
              }
            }
          } else {
            Text(
              text = "Masukkan email akun Anda yang terdaftar. Kami akan mengirimkan tautan untuk mengatur ulang password.",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary
            )

            RentTapFieldLabel("Email Terdaftar")
            RentTapTextField(
              value = forgotEmailInput,
              onValueChange = {
                forgotEmailInput = it.trim()
                forgotStatusMessage = null
              },
              placeholder = "contoh@email.com",
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )

            if (!forgotStatusMessage.isNullOrBlank()) {
              Surface(
                color = DestructiveRed.copy(alpha = 0.12f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, DestructiveRed.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
              ) {
                Text(
                  text = forgotStatusMessage.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = DestructiveRed,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
              }
            }

            Surface(
              color = BackgroundOffWhite,
              shape = RoundedCornerShape(6.dp),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = "Catatan: Untuk akun Karyawan, silakan hubungi Pemilik/Admin toko Anda untuk mengatur ulang password.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(8.dp)
              )
            }
          }
        }
      },
      confirmButton = {
        if (forgotIsSuccess) {
          TextButton(
            onClick = {
              showForgotDialog = false
              forgotIsSuccess = false
            }
          ) {
            Text("Tutup", color = BurgundyPrimary, fontWeight = FontWeight.Bold)
          }
        } else {
          Button(
            onClick = {
              val clean = forgotEmailInput.trim()
              if (clean.isBlank() || !clean.contains("@") || !clean.contains(".")) {
                forgotStatusMessage = "Masukkan alamat email yang valid."
                return@Button
              }
              forgotIsSubmitting = true
              forgotStatusMessage = null
              val auth = Firebase.auth
              auth.sendPasswordResetEmail(clean)
                .addOnCompleteListener { task ->
                  forgotIsSubmitting = false
                  if (task.isSuccessful) {
                    forgotIsSuccess = true
                    forgotStatusMessage = null
                  } else {
                    val exMsg = task.exception?.localizedMessage ?: "Gagal mengirim email reset password."
                    forgotStatusMessage = when {
                      exMsg.contains("user-not-found", ignoreCase = true) || exMsg.contains("no user", ignoreCase = true) ->
                        "Email tidak ditemukan di sistem. Pastikan email sudah terdaftar."
                      exMsg.contains("invalid-email", ignoreCase = true) ->
                        "Format email tidak valid."
                      exMsg.contains("network", ignoreCase = true) ->
                        "Koneksi internet bermasalah. Periksa jaringan Anda."
                      else -> exMsg
                    }
                  }
                }
            },
            enabled = !forgotIsSubmitting && forgotEmailInput.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = BurgundyPrimary)
          ) {
            if (forgotIsSubmitting) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.White,
                strokeWidth = 2.dp
              )
            } else {
              Text("Kirim Tautan", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      },
      dismissButton = {
        if (!forgotIsSuccess) {
          TextButton(
            onClick = { showForgotDialog = false },
            enabled = !forgotIsSubmitting
          ) {
            Text("Batal", color = TextSecondary)
          }
        }
      }
    )
  }

  if (showHelpDialog) {
    AlertDialog(
      onDismissRequest = { showHelpDialog = false },
      properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true),
      title = { Text("Bantuan RentCamp", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "• Masuk dengan Google: Hubungkan usaha Anda ke Firebase Cloud dan aktifkan sinkronisasi antar perangkat & cache offline.\n\n" +
          "• Pemilik/Admin & Karyawan: Setelah terhubung, gunakan No. Handphone atau Email beserta Password yang terdaftar.\n\n" +
          "• Akun Preview (Uji Coba Lokal):\n" +
          "  - Login: admin atau admin@rentcamp.local atau 081234567890\n" +
          "  - Password: 123456\n" +
          "  (Atau klik tombol 'Masuk Akun Preview (Admin)' di layar utama login)",
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.verticalScroll(rememberScrollState())
        )
      },
      confirmButton = {
        TextButton(onClick = { showHelpDialog = false }) {
          Text("Mengerti", color = BurgundyPrimary, fontWeight = FontWeight.SemiBold)
        }
      }
    )
  }
}

@Composable
private fun RegisterPasswordField(
  value: String,
  onValueChange: (String) -> Unit,
  visible: Boolean,
  onToggleVisibility: () -> Unit,
  tag: String,
  placeholder: String = ""
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = SurfaceWhite,
    border = BorderStroke(1.dp, CardBorderLight),
    modifier = Modifier
      .fillMaxWidth()
      .height(50.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxSize(),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight()
          .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
      ) {
        if (value.isEmpty() && placeholder.isNotEmpty()) {
          Text(
            text = placeholder,
            color = TextMuted,
            fontSize = 15.sp
          )
        }
        BasicTextField(
          value = value,
          onValueChange = onValueChange,
          singleLine = true,
          visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          textStyle = TextStyle(
            color = TextPrimary,
            fontSize = 15.sp
          ),
          cursorBrush = SolidColor(BurgundyPrimary),
          modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
        )
      }
      VerticalDivider(color = CardBorderLight)
      IconButton(
        onClick = onToggleVisibility,
        modifier = Modifier.size(48.dp)
      ) {
        Icon(
          imageVector = if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
          contentDescription = if (visible) "Sembunyikan password" else "Tampilkan password",
          tint = TextPrimary,
          modifier = Modifier.size(20.dp)
        )
      }
    }
  }
}

@Composable
private fun LoginSegmentTab(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .clip(RoundedCornerShape(8.dp))
      .background(if (selected) BurgundyPrimary else Color.Transparent)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = if (selected) Color.White else TextSecondary,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
    )
  }
}
