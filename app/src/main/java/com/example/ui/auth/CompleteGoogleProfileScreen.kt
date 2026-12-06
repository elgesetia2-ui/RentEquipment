package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import com.example.data.model.BusinessProfile
import com.example.data.model.INDONESIA_CITY_OPTIONS
import com.example.data.model.normalizeEmail
import com.example.data.model.normalizePhoneTo08
import com.example.ui.components.RentTapDropdownSelector
import com.example.ui.components.RentTapFieldLabel
import com.example.ui.components.RentTapTextField
import com.example.ui.components.RentTapTopBar
import com.example.ui.state.RentTapViewModel
import com.example.ui.theme.BadgeProGreen
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DividerLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun CompleteGoogleProfileScreen(
  profile: BusinessProfile,
  viewModel: RentTapViewModel,
  onSignedOut: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val firebaseUser = Firebase.auth.currentUser

  var businessName by remember(profile.businessName) { mutableStateOf(profile.businessName) }
  var city by remember(profile.city) { mutableStateOf(profile.city) }
  var address by remember(profile.address) { mutableStateOf(profile.address) }
  var businessPhone by remember(profile.phone) { mutableStateOf(profile.phone) }
  var rentalUnit by remember(profile.defaultRentalUnit) {
    mutableStateOf(profile.defaultRentalUnit.ifBlank { "Hari" })
  }

  val initialOwnerName = remember(profile.ownerName, firebaseUser?.displayName) {
    val pName = profile.ownerName.trim()
    if (pName.isNotBlank() && pName != "Pemilik" && pName != "Admin / Pemilik") pName
    else firebaseUser?.displayName?.trim().orEmpty()
  }
  val initialEmail = remember(profile.ownerEmail, firebaseUser?.email) {
    profile.ownerEmail.trim().ifBlank { firebaseUser?.email?.trim().orEmpty() }
  }

  var ownerName by remember(initialOwnerName) { mutableStateOf(initialOwnerName) }
  var ownerPhone by remember { mutableStateOf("") }
  var ownerEmail by remember(initialEmail) { mutableStateOf(initialEmail) }
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var confirmPasswordVisible by remember { mutableStateOf(false) }

  var showCityPickerDialog by remember { mutableStateOf(false) }
  var isSaving by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
      .imePadding()
  ) {
    RentTapTopBar(
      title = "Lengkapi Data Usaha",
      actions = {
        TextButton(
          onClick = { signOut(credentialManager, scope, onSignedOut) },
          enabled = !isSaving
        ) {
          Text("Keluar", color = BurgundyPrimary, fontWeight = FontWeight.SemiBold)
        }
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
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = BadgeProGreen.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, BadgeProGreen.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Icon(
            imageVector = Icons.Default.CloudDone,
            contentDescription = null,
            tint = BadgeProGreen,
            modifier = Modifier.size(22.dp)
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Terhubung ke Firebase Cloud",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )
            Text(
              text = "Akun: ${firebaseUser?.email ?: initialEmail.ifBlank { "Google" }}. Lengkapi data usaha & nomor HP pemilik untuk mulai menggunakan aplikasi.",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary
            )
          }
        }
      }

      Text(
        text = "Data Usaha",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary
      )

      Column {
        RentTapFieldLabel("Nama Usaha")
        RentTapTextField(
          value = businessName,
          onValueChange = {
            businessName = it
            errorMessage = null
          },
          placeholder = "Contoh: Camp Outdoor Nusantara",
          modifier = Modifier.testTag("onboarding_business_name")
        )
      }

      Column {
        RentTapFieldLabel("Kota/Kabupaten Usaha")
        RentTapDropdownSelector(
          text = city,
          placeholder = "Pilih Kota/Kabupaten Usaha",
          onClick = { showCityPickerDialog = true },
          modifier = Modifier.testTag("onboarding_city_selector")
        )
      }

      Column {
        RentTapFieldLabel("Alamat Usaha")
        RentTapTextField(
          value = address,
          onValueChange = {
            address = it
            errorMessage = null
          },
          placeholder = "Alamat lengkap toko / basecamp",
          modifier = Modifier.testTag("onboarding_address")
        )
      }

      Column {
        RentTapFieldLabel("No. Handphone Usaha (Opsional)")
        RentTapTextField(
          value = businessPhone,
          onValueChange = { s ->
            businessPhone = s.filter { it.isDigit() || it == '+' }
            errorMessage = null
          },
          placeholder = "08... / 628...",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.testTag("onboarding_business_phone")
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
                .clickable { rentalUnit = unit }
                .padding(end = 6.dp)
            ) {
              RadioButton(
                selected = rentalUnit == unit,
                onClick = { rentalUnit = unit },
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
        RentTapFieldLabel("Nama Pemilik")
        RentTapTextField(
          value = ownerName,
          onValueChange = {
            ownerName = it
            errorMessage = null
          },
          placeholder = "Nama lengkap pemilik",
          modifier = Modifier.testTag("onboarding_owner_name")
        )
      }

      Column {
        RentTapFieldLabel("No. Handphone Pemilik")
        RentTapTextField(
          value = ownerPhone,
          onValueChange = { s ->
            ownerPhone = s.filter { it.isDigit() || it == '+' }
            errorMessage = null
          },
          placeholder = "081234567890",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.testTag("onboarding_owner_phone")
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Cth: 081234567890 atau 6281234567890",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )
      }

      Column {
        RentTapFieldLabel("Email")
        RentTapTextField(
          value = ownerEmail,
          onValueChange = {
            ownerEmail = it
            errorMessage = null
          },
          placeholder = "nama@email.com",
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          modifier = Modifier.testTag("onboarding_owner_email")
        )
      }

      Column {
        RentTapFieldLabel("Password Akun Admin (Opsional)")
        OnboardingPasswordField(
          value = password,
          onValueChange = {
            password = it
            errorMessage = null
          },
          visible = passwordVisible,
          onToggleVisibility = { passwordVisible = !passwordVisible },
          placeholder = "Minimal 6 karakter (untuk ganti operator/kasir)",
          tag = "onboarding_password"
        )
        if (password.isNotEmpty() && password.length < 6) {
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Password minimal 6 karakter",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFB91C1C)
          )
        }
      }

      if (password.isNotEmpty()) {
        Column {
          RentTapFieldLabel("Konfirmasi Password")
          OnboardingPasswordField(
            value = confirmPassword,
            onValueChange = {
              confirmPassword = it
              errorMessage = null
            },
            visible = confirmPasswordVisible,
            onToggleVisibility = { confirmPasswordVisible = !confirmPasswordVisible },
            placeholder = "Ulangi password",
            tag = "onboarding_confirm_password"
          )
          if (confirmPassword.isNotEmpty() && confirmPassword != password) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Konfirmasi password tidak sama",
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFB91C1C)
            )
          }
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
            val cleanBiz = businessName.trim()
            val cleanCity = city.trim()
            val cleanAddress = address.trim()
            val cleanBizPhone = businessPhone.trim()
            val cleanOwnerName = ownerName.trim()
            val cleanOwnerPhone = normalizePhoneTo08(ownerPhone)
            val cleanOwnerEmail = normalizeEmail(ownerEmail)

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
              password.isNotEmpty() && password.length < 6 -> {
                errorMessage = "Password minimal 6 karakter."
                return@Button
              }
              password.isNotEmpty() && confirmPassword != password -> {
                errorMessage = "Konfirmasi password tidak sama dengan password."
                return@Button
              }
            }

            isSaving = true
            errorMessage = null
            viewModel.registerOrUpdateAdminAccount(
              name = cleanOwnerName,
              rawEmail = cleanOwnerEmail,
              rawPhone = cleanOwnerPhone,
              rawPassword = password,
              businessName = cleanBiz,
              city = cleanCity,
              address = cleanAddress,
              businessPhone = cleanBizPhone.ifBlank { cleanOwnerPhone },
              defaultRentalUnit = rentalUnit,
              adminIdToUpdate = "primary_admin"
            ) { ok, msg ->
              isSaving = false
              if (!ok) {
                errorMessage = msg
              } else {
                viewModel.emitMessage("Usaha \"$cleanBiz\" siap digunakan")
              }
            }
          },
          enabled = !isSaving,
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
            .testTag("onboarding_submit_button")
        ) {
          if (isSaving) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = Color.White,
              strokeWidth = 2.dp
            )
          } else {
            Text(
              text = "Simpan & Mulai",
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
                  color = if (itemCity == city) BurgundyPrimary else TextPrimary,
                  fontWeight = if (itemCity == city) FontWeight.SemiBold else FontWeight.Normal,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      city = itemCity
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
                      city = cityQuery.trim()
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
}

@Composable
private fun OnboardingPasswordField(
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
            fontSize = 14.sp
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
