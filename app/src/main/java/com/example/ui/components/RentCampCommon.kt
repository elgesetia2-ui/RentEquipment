package com.example.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OutdoorGrill
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BusinessProfile
import com.example.data.model.RentalTransaction
import com.example.data.printer.BluetoothPrinterManager
import com.example.data.printer.EscPosBuilder
import com.example.util.ImageCompressionUtils
import com.example.data.model.computeLateDays
import com.example.data.model.computeRecordedLatePenalty
import com.example.data.model.computeTotalLatePenalty
import com.example.data.model.effectivePaymentStatus
import com.example.data.model.effectiveRemainingAmount
import com.example.data.model.effectiveTotalWithPenalty
import com.example.data.model.isTransactionAlmostDue
import com.example.data.model.isTransactionOverdue
import com.example.ui.theme.BadgeActiveCyan
import com.example.ui.theme.BadgeOverdueOrange
import com.example.ui.theme.BadgeProGreen
import com.example.ui.theme.BadgeWarningAmber
import com.example.ui.theme.BurgundyLight
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DestructiveRed
import com.example.ui.theme.DividerLight
import com.example.ui.theme.FabInactiveSlate
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun formatRupiah(amount: Long): String {
  val fmt = NumberFormat.getNumberInstance(Locale("id", "ID"))
  return "Rp${fmt.format(amount)}"
}

val WIB_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")

fun resolveTimeZoneForCity(city: String): TimeZone {
  val lower = city.lowercase()
  return when {
    // WIT (UTC+9)
    lower.contains("papua") || lower.contains("maluku") || lower.contains("jayapura") ||
      lower.contains("merauke") || lower.contains("sorong") || lower.contains("ambon") ||
      lower.contains("ternate") || lower.contains("manokwari") || lower.contains("timika") ||
      lower.contains("biak") -> TimeZone.getTimeZone("Asia/Jayapura")

    // WITA (UTC+8)
    lower.contains("bali") || lower.contains("denpasar") || lower.contains("badung") ||
      lower.contains("nusa tenggara") || lower.contains("mataram") || lower.contains("lombok") ||
      lower.contains("sumbawa") || lower.contains("bima") || lower.contains("kupang") ||
      lower.contains("flores") || lower.contains("kalimantan timur") || lower.contains("kaltim") ||
      lower.contains("samarinda") || lower.contains("balikpapan") || lower.contains("kalimantan selatan") ||
      lower.contains("kalsel") || lower.contains("banjarmasin") || lower.contains("banjarbaru") ||
      lower.contains("kalimantan utara") || lower.contains("kaltara") || lower.contains("tarakan") ||
      lower.contains("sulawesi") || lower.contains("makassar") || lower.contains("manado") ||
      lower.contains("palu") || lower.contains("kendari") || lower.contains("gorontalo") ||
      lower.contains("mamuju") || lower.contains("bitung") || lower.contains("palopo") ||
      lower.contains("parepare") || lower.contains("baubau") -> TimeZone.getTimeZone("Asia/Makassar")

    // Default WIB (UTC+7)
    else -> WIB_TIME_ZONE
  }
}

fun getTimeZoneLabelForCity(city: String): String {
  val tz = resolveTimeZoneForCity(city)
  return when (tz.id) {
    "Asia/Jayapura" -> "WIT"
    "Asia/Makassar" -> "WITA"
    else -> "WIB"
  }
}

fun formatReceiptDateDmy(city: String, millis: Long = System.currentTimeMillis()): String {
  val tz = resolveTimeZoneForCity(city)
  return SimpleDateFormat("ddMMyy", Locale("id", "ID")).apply {
    timeZone = tz
  }.format(Date(millis))
}

fun wibCalendar(millis: Long? = null): Calendar =
  Calendar.getInstance(WIB_TIME_ZONE).apply {
    if (millis != null) timeInMillis = millis
  }

fun isSameWibDay(millisA: Long, millisB: Long): Boolean {
  val a = wibCalendar(millisA)
  val b = wibCalendar(millisB)
  return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
    a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

fun formatShortDateTime(millis: Long): String =
  SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")).apply {
    timeZone = WIB_TIME_ZONE
  }.format(Date(millis)) + " WIB"

fun formatFullDateTime(millis: Long): String =
  SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).apply {
    timeZone = WIB_TIME_ZONE
  }.format(Date(millis)) + " WIB"

fun formatDateOnly(millis: Long): String =
  SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).apply {
    timeZone = WIB_TIME_ZONE
  }.format(Date(millis))

fun computeEndMillis(startMillis: Long, duration: Long, unit: String): Long {
  val d = duration.coerceAtLeast(1L)
  val cal = wibCalendar(startMillis).apply {
    when (unit) {
      "Menit" -> {
        add(Calendar.MINUTE, d.toInt())
        return timeInMillis
      }
      "Jam" -> {
        add(Calendar.HOUR_OF_DAY, d.toInt())
        return timeInMillis
      }
      "Pekan" -> {
        add(Calendar.WEEK_OF_YEAR, d.toInt())
      }
      "Bulan" -> {
        add(Calendar.MONTH, d.toInt())
      }
      else -> {
        // Hari: 1 hari = hari yang sama pukul 23:59:59 WIB; 2 hari = keesokan harinya pukul 23:59:59 WIB, dst.
        add(Calendar.DAY_OF_YEAR, (d - 1L).toInt())
      }
    }
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
  }
  return cal.timeInMillis
}

fun transactionStatusColor(trx: RentalTransaction, nowMillis: Long = System.currentTimeMillis()): Color {
  return when {
    trx.deleted -> DestructiveRed
    trx.transactionStatus == "Dibatalkan" -> DestructiveRed
    trx.transactionStatus == "Selesai" -> BadgeProGreen
    trx.transactionStatus == "Booking" -> BurgundyPrimary
    isTransactionOverdue(trx, nowMillis) -> BadgeOverdueOrange
    isTransactionAlmostDue(trx, nowMillis) -> BadgeWarningAmber
    else -> BadgeActiveCyan
  }
}

fun effectiveTransactionDisplayLabel(
  trx: RentalTransaction,
  nowMillis: Long = System.currentTimeMillis()
): String {
  if (trx.deleted) return "Dihapus"
  if (isTransactionOverdue(trx, nowMillis)) return "Terlambat"
  if (isTransactionAlmostDue(trx, nowMillis)) return "Hampir Selesai"
  return trx.transactionStatus
}

@Composable
fun RentTapTopBar(
  title: String,
  onBack: (() -> Unit)? = null,
  actions: @Composable RowScope.() -> Unit = {}
) {
  Surface(
    color = SurfaceWhite,
    modifier = Modifier.fillMaxWidth()
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .height(56.dp)
          .padding(horizontal = 8.dp)
      ) {
        if (onBack != null) {
          IconButton(
            onClick = onBack,
            modifier = Modifier
              .align(Alignment.CenterStart)
              .size(48.dp)
              .testTag("top_bar_back")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Kembali",
              tint = TextPrimary
            )
          }
        }

        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier
            .align(Alignment.Center)
            .padding(horizontal = 52.dp)
        )

        Row(
          modifier = Modifier.align(Alignment.CenterEnd),
          verticalAlignment = Alignment.CenterVertically,
          content = actions
        )
      }
      HorizontalDivider(color = DividerLight, thickness = 1.dp)
    }
  }
}

@Composable
fun RentTapBottomBar(
  currentRoute: String,
  onNavigate: (String) -> Unit
) {
  val isAddActive = currentRoute == "tambah_transaksi"
  val fabGradient = if (isAddActive) {
    Brush.verticalGradient(listOf(Color(0xFFA82855), BurgundyPrimary, Color(0xFF6B1431)))
  } else {
    Brush.verticalGradient(listOf(Color(0xFF8E2147), BurgundyPrimary, Color(0xFF5E122B)))
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .navigationBarsPadding(),
    contentAlignment = Alignment.BottomCenter
  ) {
    // 1. Navigation bar body with top padding to allow the FAB to float freely without clipping
    Surface(
      color = SurfaceWhite,
      shadowElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 16.dp)
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = DividerLight, thickness = 1.dp)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceAround
        ) {
          BottomNavItem(
            label = "Dashboard",
            selected = currentRoute == "dashboard",
            icon = if (currentRoute == "dashboard") Icons.Rounded.GridView else Icons.Outlined.GridView,
            tag = "nav_dashboard",
            onClick = { onNavigate("dashboard") }
          )
          BottomNavItem(
            label = "Transaksi",
            selected = currentRoute == "transaksi",
            icon = if (currentRoute == "transaksi") Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong,
            tag = "nav_transaksi",
            onClick = { onNavigate("transaksi") }
          )
          Spacer(modifier = Modifier.width(72.dp))
          BottomNavItem(
            label = "Laporan",
            selected = currentRoute == "laporan",
            icon = if (currentRoute == "laporan") Icons.Rounded.Assessment else Icons.Outlined.Assessment,
            tag = "nav_laporan",
            onClick = { onNavigate("laporan") }
          )
          BottomNavItem(
            label = "Akun",
            selected = currentRoute == "akun",
            icon = if (currentRoute == "akun") Icons.Rounded.Person else Icons.Outlined.Person,
            tag = "nav_akun",
            onClick = { onNavigate("akun") }
          )
        }
      }
    }

    // 2. Center elevated floating squircle FAB (completely unclipped at the top)
    Surface(
      onClick = { onNavigate("tambah_transaksi") },
      shape = RoundedCornerShape(20.dp),
      color = Color.Transparent,
      border = BorderStroke(
        width = if (isAddActive) 3.dp else 2.5.dp,
        color = Color.White
      ),
      shadowElevation = if (isAddActive) 10.dp else 8.dp,
      modifier = Modifier
        .align(Alignment.TopCenter)
        .size(58.dp)
        .testTag("nav_add_transaction")
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(fabGradient),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = "Tambah Transaksi",
          tint = Color.White,
          modifier = Modifier.size(32.dp)
        )
      }
    }
  }
}

@Composable
private fun RowScope.BottomNavItem(
  label: String,
  selected: Boolean,
  icon: ImageVector,
  tag: String,
  onClick: () -> Unit
) {
  val tint = if (selected) BurgundyPrimary else TextSecondary
  Column(
    modifier = Modifier
      .weight(1f)
      .height(58.dp)
      .clickable(onClick = onClick)
      .testTag(tag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(14.dp))
        .background(if (selected) BurgundyLight else Color.Transparent)
        .padding(horizontal = 12.dp, vertical = 4.dp),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier.size(22.dp)
      )
    }
    Spacer(Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = tint,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1
    )
  }
}

@Composable
fun RentTapPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  tag: String = "primary_button"
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(10.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = BurgundyPrimary,
      contentColor = Color.White,
      disabledContainerColor = BurgundyPrimary.copy(alpha = 0.45f),
      disabledContentColor = Color.White.copy(alpha = 0.8f)
    ),
    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 18.dp),
    modifier = modifier
      .height(48.dp)
      .testTag(tag)
  ) {
    Text(text = text, style = MaterialTheme.typography.labelLarge)
  }
}

@Composable
fun RentTapOutlinedButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  tag: String = "outlined_button"
) {
  OutlinedButton(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, BurgundyPrimary),
    colors = ButtonDefaults.outlinedButtonColors(contentColor = BurgundyPrimary),
    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 18.dp),
    modifier = modifier
      .height(48.dp)
      .testTag(tag)
  ) {
    Text(text = text, style = MaterialTheme.typography.labelLarge)
  }
}

@Composable
fun RentTapFieldLabel(text: String, modifier: Modifier = Modifier) {
  Text(
    text = text,
    style = MaterialTheme.typography.titleSmall,
    color = TextPrimary,
    modifier = modifier.padding(bottom = 6.dp)
  )
}

@Composable
fun RentTapTextField(
  value: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  placeholder: String = "",
  singleLine: Boolean = true,
  minLines: Int = 1,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  leadingIcon: @Composable (() -> Unit)? = null,
  trailingIcon: @Composable (() -> Unit)? = null,
  readOnly: Boolean = false,
  visualTransformation: VisualTransformation = VisualTransformation.None
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier.fillMaxWidth(),
    placeholder = {
      if (placeholder.isNotEmpty()) {
        Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
      }
    },
    singleLine = singleLine,
    minLines = minLines,
    readOnly = readOnly,
    visualTransformation = visualTransformation,
    keyboardOptions = keyboardOptions,
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    shape = RoundedCornerShape(8.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = BurgundyPrimary,
      unfocusedBorderColor = CardBorderLight,
      focusedContainerColor = SurfaceWhite,
      unfocusedContainerColor = SurfaceWhite,
      cursorColor = BurgundyPrimary
    ),
    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary)
  )
}

@Composable
fun RentTapDropdownSelector(
  text: String,
  placeholder: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(8.dp),
    color = SurfaceWhite,
    border = BorderStroke(1.dp, CardBorderLight),
    modifier = modifier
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
        text = text.ifBlank { placeholder },
        style = MaterialTheme.typography.bodyMedium,
        color = if (text.isBlank()) TextSecondary else TextPrimary,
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
}

@Composable
fun RentTapEmptyState(
  icon: ImageVector,
  message: String,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 28.dp, horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = TextMuted,
      modifier = Modifier.size(52.dp)
    )
    Text(
      text = message,
      style = MaterialTheme.typography.bodyLarge,
      color = TextPrimary
    )
  }
}

@Composable
fun ProductThumbnail(
  imageKey: String,
  contentDescription: String,
  modifier: Modifier = Modifier
) {
  val shape = RoundedCornerShape(8.dp)
  Box(
    modifier = modifier
      .clip(shape)
      .background(Color.White)
      .border(1.dp, DividerLight, shape),
    contentAlignment = Alignment.Center
  ) {
    when {
      imageKey == "gear_sleeping_bag" -> AsyncImage(
        model = R.drawable.img_gear_sleeping_bag_1795803774935,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
      imageKey == "gear_trekking_pole" -> AsyncImage(
        model = R.drawable.img_gear_trekking_pole_1795803775154,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
      imageKey == "gear_headlamp" -> AsyncImage(
        model = R.drawable.img_gear_headlamp_1795803775670,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
      imageKey == "icon_tent" || imageKey == "icon_backpack" || imageKey == "icon_cookset" ||
        imageKey == "icon_boots" || imageKey == "icon_jacket" -> {
        val vector = when (imageKey) {
          "icon_tent" -> Icons.Outlined.Terrain
          "icon_backpack" -> Icons.Default.Backpack
          "icon_cookset" -> Icons.Default.OutdoorGrill
          "icon_boots" -> Icons.Default.Hiking
          else -> Icons.Default.Checkroom
        }
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(BurgundyLight),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = vector,
            contentDescription = contentDescription,
            tint = BurgundyPrimary,
            modifier = Modifier.size(28.dp)
          )
        }
      }
      imageKey.startsWith("content://") ||
        imageKey.startsWith("file://") ||
        imageKey.startsWith("http") ||
        imageKey.startsWith("data:image", ignoreCase = true) -> AsyncImage(
        model = ImageCompressionUtils.resolveImageModel(imageKey),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
      else -> Box(
        modifier = Modifier
          .fillMaxSize()
          .background(BurgundyLight),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Outlined.Inventory2,
          contentDescription = contentDescription,
          tint = BurgundyPrimary.copy(alpha = 0.7f),
          modifier = Modifier.size(24.dp)
        )
      }
    }
  }
}

@Composable
fun StatusPillBadge(
  text: String,
  color: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    color = color.copy(alpha = 0.14f),
    shape = RoundedCornerShape(6.dp),
    modifier = modifier
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = color,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
    )
  }
}

@Composable
fun RentTapDismissibleDialog(
  onDismissRequest: () -> Unit,
  dismissOnClickOutside: Boolean = true,
  dismissOnBackPress: Boolean = true,
  maxWidth: Dp = 520.dp,
  content: @Composable () -> Unit
) {
  Dialog(
    onDismissRequest = onDismissRequest,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = dismissOnBackPress,
      dismissOnClickOutside = dismissOnClickOutside,
      decorFitsSystemWindows = false
    )
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.5f))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          enabled = dismissOnClickOutside
        ) { onDismissRequest() }
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 20.dp, vertical = 24.dp),
      contentAlignment = Alignment.Center
    ) {
      Box(
        modifier = Modifier
          .widthIn(max = maxWidth)
          .fillMaxWidth()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { /* Consume taps inside the dialog card so outside tap dismiss doesn't fire */ }
      ) {
        content()
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RentTapDatePickerDialog(
  initialMillis: Long,
  onDismiss: () -> Unit,
  onConfirmDate: (Long) -> Unit
) {
  val localCal = remember(initialMillis) {
    wibCalendar(initialMillis)
  }
  val initialUtcMillis = remember(initialMillis) {
    Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      clear()
      set(
        localCal.get(Calendar.YEAR),
        localCal.get(Calendar.MONTH),
        localCal.get(Calendar.DAY_OF_MONTH),
        0,
        0,
        0
      )
    }.timeInMillis
  }
  val state = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
  DatePickerDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      dismissOnBackPress = true,
      dismissOnClickOutside = true
    ),
    confirmButton = {
      TextButton(onClick = {
        val pickedUtc = state.selectedDateMillis ?: initialUtcMillis
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
          timeInMillis = pickedUtc
        }
        val localResult = wibCalendar(initialMillis).apply {
          set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH)
          )
        }.timeInMillis
        onConfirmDate(localResult)
      }) {
        Text("Pilih", color = BurgundyPrimary)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Batal", color = TextSecondary)
      }
    }
  ) {
    DatePicker(state = state)
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RentTapTimePickerDialog(
  initialMillis: Long,
  onDismiss: () -> Unit,
  onConfirmTime: (hour: Int, minute: Int) -> Unit
) {
  val cal = wibCalendar(initialMillis)
  val state = rememberTimePickerState(
    initialHour = cal.get(Calendar.HOUR_OF_DAY),
    initialMinute = cal.get(Calendar.MINUTE),
    is24Hour = true
  )
  AlertDialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      dismissOnBackPress = true,
      dismissOnClickOutside = true
    ),
    title = { Text("Pilih Jam (WIB)", style = MaterialTheme.typography.titleMedium) },
    text = {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
      ) {
        TimePicker(state = state)
      }
    },
    confirmButton = {
      TextButton(onClick = { onConfirmTime(state.hour, state.minute) }) {
        Text("Simpan", color = BurgundyPrimary)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Batal", color = TextSecondary)
      }
    }
  )
}

fun mergeDateAndTime(dateMillis: Long, hour: Int, minute: Int): Long {
  val dateCal = wibCalendar(dateMillis)
  return wibCalendar().apply {
    set(Calendar.YEAR, dateCal.get(Calendar.YEAR))
    set(Calendar.MONTH, dateCal.get(Calendar.MONTH))
    set(Calendar.DAY_OF_MONTH, dateCal.get(Calendar.DAY_OF_MONTH))
    set(Calendar.HOUR_OF_DAY, hour)
    set(Calendar.MINUTE, minute)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
}

fun buildFormattedReceiptText(
  trx: RentalTransaction,
  profile: BusinessProfile,
  isInvoice: Boolean = false
): String {
  val isEn = profile.receiptLanguage == "Bahasa Inggris"
  val sb = StringBuilder()
  if (!profile.receiptHideBusinessName) {
    sb.appendLine("*${profile.businessName}*")
  }
  if (!profile.receiptHideAddress && profile.address.isNotBlank()) {
    sb.appendLine(profile.address)
  }
  if (profile.receiptNote.isNotBlank() && !isInvoice) {
    sb.appendLine(profile.receiptNote)
  }
  sb.appendLine("--------------------------------")
  sb.appendLine("${if (isInvoice) "INVOICE" else if (isEn) "RECEIPT" else "STRUK"}: ${trx.receiptNumber}")
  sb.appendLine("${if (isEn) "Date" else "Tanggal"}: ${formatFullDateTime(trx.startMillis)}")
  if (!trx.saleOnly) {
    sb.appendLine("${if (isEn) "Return" else "Kembali"}: ${formatFullDateTime(trx.endMillis)}")
  }
  if (!profile.receiptHideCashier) {
    sb.appendLine("${if (isEn) "Cashier" else "Kasir"}: ${trx.cashierName.ifBlank { profile.ownerName.ifBlank { "Pemilik" } }}")
  }
  if (!profile.receiptHideCustomerName && trx.customerName.isNotBlank()) {
    sb.appendLine("${if (isEn) "Customer" else "Pelanggan"}: ${trx.customerName}")
  }
  if (profile.receiptShowCustomerPhone && trx.customerPhone.isNotBlank()) {
    sb.appendLine("HP: ${trx.customerPhone}")
  }
  sb.appendLine("--------------------------------")
  trx.items.forEach { item ->
    sb.appendLine("${item.productName}")
    val perQty = if (item.quantity > 0L) (item.lineTotal + item.discountAmount) / item.quantity else item.unitPrice
    val itemIsSale = trx.saleOnly || item.isSale
    val isPackageRate = !itemIsSale && !item.productId.startsWith("pkg_") && item.durationValue > 1L && perQty != item.unitPrice * item.durationValue
    when {
      item.productId.startsWith("pkg_") -> {
        sb.appendLine("  ${formatRupiah(item.unitPrice)} (${item.durationValue} ${item.rentUnit}) x ${item.quantity} = ${formatRupiah(item.lineTotal)}")
      }
      itemIsSale -> {
        sb.appendLine("  ${formatRupiah(perQty)} x ${item.quantity} Item (Jual) = ${formatRupiah(item.lineTotal)}")
      }
      isPackageRate -> {
        sb.appendLine("  ${formatRupiah(perQty)} (Paket ${item.durationValue} ${item.rentUnit}) x ${item.quantity} = ${formatRupiah(item.lineTotal)}")
      }
      else -> {
        sb.appendLine("  ${formatRupiah(item.unitPrice)} x ${item.durationValue} ${item.rentUnit} x ${item.quantity} = ${formatRupiah(item.lineTotal)}")
      }
    }
  }
  val nowMillis = System.currentTimeMillis()
  val lateDays = computeLateDays(trx, nowMillis)
  val recordedDenda = computeRecordedLatePenalty(trx)
  val totalDenda = computeTotalLatePenalty(trx, nowMillis)
  val effectiveTotal = effectiveTotalWithPenalty(trx, nowMillis)
  val remaining = effectiveRemainingAmount(trx, nowMillis)
  val payStatus = effectivePaymentStatus(trx, nowMillis)
  val trxDisplayStatus = effectiveTransactionDisplayLabel(trx, nowMillis)
  val baseSubtotal = (trx.subtotal - recordedDenda).coerceAtLeast(0L)

  trx.extraFees
    .filterNot { it.name.contains("denda", ignoreCase = true) }
    .forEach { fee ->
      sb.appendLine("+ ${fee.name}: ${formatRupiah(fee.amount)}")
    }
  sb.appendLine("--------------------------------")
  sb.appendLine("Subtotal: ${formatRupiah(baseSubtotal)}")
  if (trx.discountAmount > 0L) {
    val discText = if (trx.promoCode.isNotBlank()) {
      "${if (isEn) "Discount" else "Diskon"} (${trx.promoCode})"
    } else {
      if (isEn) "Discount" else "Diskon"
    }
    sb.appendLine("$discText: -${formatRupiah(trx.discountAmount)}")
  }
  if (trx.rewardDiscountAmount > 0L) {
    val rewardText = trx.rewardLabel.ifBlank { "Free Reward" }
    sb.appendLine("Reward $rewardText: -${formatRupiah(trx.rewardDiscountAmount)}")
  }
  if (totalDenda > 0L) {
    val dendaLabel = if (lateDays > 0L) {
      "Denda Keterlambatan ($lateDays Hari)"
    } else {
      "Denda Keterlambatan"
    }
    sb.appendLine("$dendaLabel: ${formatRupiah(totalDenda)}")
    sb.appendLine("*TOTAL AKHIR + DENDA: ${formatRupiah(effectiveTotal)}*")
  } else {
    sb.appendLine("*TOTAL: ${formatRupiah(trx.totalAmount)}*")
  }
  sb.appendLine("${if (isEn) "Paid" else "Dibayar"} (${trx.paymentMethod.ifBlank { "-" }}): ${formatRupiah(trx.paidAmount)}")
  if (remaining > 0L) {
    sb.appendLine("${if (isEn) "Remaining Bill" else "Sisa Tagihan"}: ${formatRupiah(remaining)}")
  }
  sb.appendLine("Status: $payStatus | $trxDisplayStatus")
  if (isInvoice && profile.invoiceNote.isNotBlank()) {
    sb.appendLine("\n${profile.invoiceNote}")
  } else if (profile.receiptFooterMessage.isNotBlank()) {
    sb.appendLine("\n${profile.receiptFooterMessage}")
  }
  return sb.toString().trim()
}

fun sharePlainText(context: Context, title: String, content: String) {
  val launchContext = context.findActivityOrNull() ?: context
  val intent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_SUBJECT, title)
    putExtra(Intent.EXTRA_TEXT, content)
  }
  val chooser = Intent.createChooser(intent, title).apply {
    if (launchContext !is Activity) {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }
  try {
    launchContext.startActivity(chooser)
  } catch (_: Exception) {}
}

fun sendViaWhatsAppOrShare(context: Context, phone: String, text: String) {
  val digits = phone.filter { it.isDigit() }
  val normalized = when {
    digits.startsWith("62") -> digits
    digits.startsWith("0") -> "62" + digits.drop(1)
    digits.startsWith("8") -> "62" + digits
    digits.isNotBlank() -> digits
    else -> ""
  }
  val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
  if (normalized.isNotBlank()) {
    val directUri = Uri.parse("whatsapp://send?phone=$normalized&text=${Uri.encode(text)}")
    for (pkg in waPackages) {
      try {
        val pkgIntent = Intent(Intent.ACTION_VIEW, directUri).apply {
          setPackage(pkg)
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(pkgIntent)
        return
      } catch (_: Exception) {}
    }

    try {
      val directIntent = Intent(Intent.ACTION_VIEW, directUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(directIntent)
      return
    } catch (_: Exception) {}

    for (pkg in waPackages) {
      try {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          setPackage(pkg)
          putExtra(Intent.EXTRA_TEXT, text)
          putExtra("jid", "$normalized@s.whatsapp.net")
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(sendIntent)
        return
      } catch (_: Exception) {}
    }
  }
  sharePlainText(context, "Kirim Pesan", text)
}

fun normalizeWhatsAppPhone(phone: String): String =
  com.example.data.model.normalizePhoneTo62(phone)

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivityOrNull()
  else -> null
}

fun sendReceiptImageViaWhatsAppOrShare(
  context: Context,
  phone: String,
  imageUri: Uri
) {
  val normalized = normalizeWhatsAppPhone(phone)
  val uriGrantFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
  val sharedClip = ClipData.newUri(context.contentResolver, "Struk Transaksi", imageUri)
  val launchContext = context.findActivityOrNull() ?: context
  val newTaskFlag = if (launchContext is Activity) 0 else Intent.FLAG_ACTIVITY_NEW_TASK

  val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
  for (pkg in waPackages) {
    try {
      context.grantUriPermission(pkg, imageUri, uriGrantFlags)
    } catch (_: Exception) {}
    try {
      val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        setPackage(pkg)
        putExtra(Intent.EXTRA_STREAM, imageUri)
        if (normalized.isNotBlank()) {
          putExtra("jid", "$normalized@s.whatsapp.net")
        }
        clipData = sharedClip
        addFlags(uriGrantFlags or newTaskFlag)
      }
      if (sendIntent.resolveActivity(context.packageManager) != null) {
        launchContext.startActivity(sendIntent)
        return
      }
    } catch (_: Exception) {}
  }

  // Fallback jika WhatsApp tidak terpasang di perangkat: bagikan sebagai gambar struk (bukan teks)
  val shareIntent = Intent(Intent.ACTION_SEND).apply {
    type = "image/png"
    putExtra(Intent.EXTRA_STREAM, imageUri)
    clipData = sharedClip
    addFlags(uriGrantFlags)
  }

  // Berikan izin eksplisit ke semua target activity yang mendukung image/png
  try {
    val resolved = context.packageManager.queryIntentActivities(shareIntent, PackageManager.MATCH_DEFAULT_ONLY)
    resolved.forEach { info ->
      val pkgName = info.activityInfo?.packageName
      if (!pkgName.isNullOrBlank()) {
        try {
          context.grantUriPermission(pkgName, imageUri, uriGrantFlags)
        } catch (_: Exception) {}
      }
    }
  } catch (_: Exception) {}

  val chooser = Intent.createChooser(shareIntent, "Kirim Gambar Struk").apply {
    clipData = sharedClip
    addFlags(uriGrantFlags or newTaskFlag)
  }
  try {
    launchContext.startActivity(chooser)
  } catch (_: Exception) {}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderNotificationBell(
  transactions: List<RentalTransaction>,
  profile: BusinessProfile,
  onOpenTransactionDetail: (String) -> Unit = {}
) {
  val context = LocalContext.current
  val nowMillis = System.currentTimeMillis()
  val leadMillis = profile.reminderHoursBefore.coerceAtLeast(1L) * 3_600_000L
  val alerts = remember(transactions, nowMillis, leadMillis) {
    transactions.filter { trx ->
      isTransactionOverdue(trx, nowMillis) ||
        (!trx.saleOnly && (trx.transactionStatus == "Aktif" || trx.transactionStatus == "Hampir Selesai") &&
          trx.endMillis - nowMillis <= leadMillis)
    }.sortedBy { it.endMillis }
  }
  var showSheet by remember { mutableStateOf(false) }

  IconButton(
    onClick = { showSheet = true },
    modifier = Modifier
      .size(48.dp)
      .testTag("btn_reminder_bell")
  ) {
    BadgedBox(
      badge = {
        if (alerts.isNotEmpty()) {
          Badge(containerColor = DestructiveRed, contentColor = Color.White) {
            Text(alerts.size.toString(), style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    ) {
      Icon(
        imageVector = if (alerts.isNotEmpty()) Icons.Filled.Notifications else Icons.Outlined.NotificationsNone,
        contentDescription = "Pengingat Sewa",
        tint = TextPrimary
      )
    }
  }

  if (showSheet) {
    ModalBottomSheet(
      onDismissRequest = { showSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = SurfaceWhite
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          text = "Pengingat Masa Sewa (${alerts.size})",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary
        )
        if (alerts.isEmpty()) {
          RentTapEmptyState(
            icon = Icons.Outlined.NotificationsNone,
            message = "Belum ada sewa terlambat atau hampir selesai"
          )
        } else {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f, fill = false)
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            alerts.forEach { trx ->
              val isOverdue = isTransactionOverdue(trx, nowMillis)
              val custName = trx.customerName.ifBlank { "Kak" }
              val bizName = profile.businessName.ifBlank { "Usaha Saya" }
              val msg = profile.reminderMessage
                .replace("{nama}", custName)
                .replace("{usaha}", bizName)
              Surface(
                onClick = {
                  showSheet = false
                  onOpenTransactionDetail(trx.id)
                },
                shape = RoundedCornerShape(10.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, CardBorderLight),
                modifier = Modifier.fillMaxWidth()
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = trx.customerName.ifBlank { "Pelanggan Umum" },
                      style = MaterialTheme.typography.titleSmall,
                      color = TextPrimary
                    )
                    StatusPillBadge(
                      text = if (isOverdue) "Terlambat" else "Hampir Selesai",
                      color = if (isOverdue) BadgeOverdueOrange else BadgeWarningAmber
                    )
                  }
                  Text(
                    text = "${trx.receiptNumber} • Selesai: ${formatFullDateTime(trx.endMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                  )
                  Button(
                    onClick = {
                      sendViaWhatsAppOrShare(context, trx.customerPhone, msg)
                    },
                    colors = ButtonDefaults.buttonColors(
                      containerColor = BadgeProGreen,
                      contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ingatkan via WhatsApp")
                  }
                }
              }
            }
          }
        }
        Spacer(Modifier.height(8.dp))
      }
    }
  }
}

@Composable
fun VisualReceiptInvoiceDialog(
  trx: RentalTransaction,
  profile: BusinessProfile,
  isInvoice: Boolean,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val textFallback = remember(trx, profile, isInvoice) {
    buildFormattedReceiptText(trx, profile, isInvoice = isInvoice)
  }
  val hideLogo = if (isInvoice) profile.invoiceHideLogo else profile.receiptHideLogo
  val hideBizName = if (isInvoice) profile.invoiceHideBusinessName else profile.receiptHideBusinessName
  val hideAddress = if (isInvoice) profile.invoiceHideAddress else profile.receiptHideAddress
  val hideCustomerName = if (isInvoice) profile.invoiceHideCustomerName else profile.receiptHideCustomerName
  val showCustomerPhone = if (isInvoice) profile.invoiceShowCustomerPhone else profile.receiptShowCustomerPhone
  val customLogoUri = if (isInvoice) {
    profile.invoiceLogoUri.ifBlank { profile.businessLogoUri }
  } else {
    profile.businessLogoUri
  }

  RentTapDismissibleDialog(onDismissRequest = onDismiss, maxWidth = 480.dp) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = SurfaceWhite,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = if (isInvoice) "Invoice Transaksi" else "Struk Transaksi",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Tutup preview", tint = TextPrimary)
          }
        }

        Spacer(Modifier.height(8.dp))

        // White Printable Paper Card matching screenshot 11-25-09-184
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color.White,
          border = BorderStroke(1.dp, CardBorderLight),
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            if (!hideLogo) {
              Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val resolvedLogoModel = remember(customLogoUri) {
                  ImageCompressionUtils.resolveImageModel(customLogoUri)
                }
                if (resolvedLogoModel != null) {
                  AsyncImage(
                    model = resolvedLogoModel,
                    contentDescription = "Logo Usaha",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .size(56.dp)
                      .clip(CircleShape)
                      .border(1.5.dp, BurgundyPrimary, CircleShape)
                  )
                } else {
                  AsyncImage(
                    model = R.drawable.img_store_logo_1795803774595,
                    contentDescription = "Logo Usaha",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                      .size(56.dp)
                      .clip(CircleShape)
                      .border(1.5.dp, BurgundyPrimary, CircleShape)
                  )
                }
              }
            }

            if (!hideBizName) {
              Text(
                text = profile.businessName.ifBlank { "Nama Usaha" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
              )
            }
            if (!hideAddress && (profile.address.isNotBlank() || profile.city.isNotBlank())) {
              Text(
                text = listOf(profile.address, profile.city).filter { it.isNotBlank() }.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
              )
            }
            if (profile.phone.isNotBlank()) {
              Text(
                text = profile.phone,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
              )
            }
            if (!isInvoice && profile.receiptNote.isNotBlank()) {
              Text(
                text = profile.receiptNote,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
              )
            }

            HorizontalDivider(color = DividerLight)

            Text(
              text = if (isInvoice) "INVOICE" else "STRUK PEMBAYARAN",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = TextPrimary,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth()
            )

            InvoiceMetaRow("No. Transaksi", trx.receiptNumber)
            InvoiceMetaRow("Mulai", formatFullDateTime(trx.startMillis))
            if (!trx.saleOnly) {
              InvoiceMetaRow("Selesai", formatFullDateTime(trx.endMillis))
              InvoiceMetaRow("Durasi", "${trx.durationValue} ${trx.rentUnit}")
            }
            if (!hideCustomerName && trx.customerName.isNotBlank()) {
              InvoiceMetaRow("Pelanggan", trx.customerName)
            }
            if (showCustomerPhone && trx.customerPhone.isNotBlank()) {
              InvoiceMetaRow("No. Handphone", trx.customerPhone)
            }
            if (!isInvoice && !profile.receiptHideCashier) {
              InvoiceMetaRow("Kasir", trx.cashierName.ifBlank { profile.ownerName.ifBlank { "Pemilik" } })
            }

            HorizontalDivider(color = DividerLight)

            Text(
              text = "Produk",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = TextPrimary
            )
            trx.items.forEach { item ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
              ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                  Text(item.productName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = TextPrimary)
                  Text(
                    text = when {
                      trx.saleOnly -> "${formatRupiah(item.unitPrice)} x ${item.quantity} Item"
                      item.productId.startsWith("pkg_") -> "(${formatRupiah(item.unitPrice)} / ${item.durationValue} ${item.rentUnit}) x ${item.quantity} Paket"
                      else -> "(${formatRupiah(item.unitPrice)} x ${item.durationValue} ${item.rentUnit}) x ${item.quantity} Item"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                  )
                  if (item.notes.isNotBlank()) {
                    Text("Catatan: ${item.notes}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                  }
                }
                Text(
                  text = formatRupiah(item.lineTotal),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = TextPrimary
                )
              }
            }
            val nowMillis = System.currentTimeMillis()
            val lateDays = computeLateDays(trx, nowMillis)
            val recordedDenda = computeRecordedLatePenalty(trx)
            val totalDenda = computeTotalLatePenalty(trx, nowMillis)
            val effectiveTotal = effectiveTotalWithPenalty(trx, nowMillis)
            val remaining = effectiveRemainingAmount(trx, nowMillis)
            val payStatus = effectivePaymentStatus(trx, nowMillis)
            val baseSubtotal = (trx.subtotal - recordedDenda).coerceAtLeast(0L)

            trx.extraFees
              .filterNot { it.name.contains("denda", ignoreCase = true) }
              .forEach { fee ->
                InvoiceMetaRow("+ ${fee.name}", formatRupiah(fee.amount))
              }

            HorizontalDivider(color = DividerLight)

            InvoiceMetaRow("Subtotal", formatRupiah(baseSubtotal))
            if (trx.discountAmount > 0L) {
              val discLabel = if (trx.promoCode.isNotBlank()) "Diskon (${trx.promoCode})" else "Diskon"
              InvoiceMetaRow(discLabel, "-${formatRupiah(trx.discountAmount)}")
            }
            if (trx.rewardDiscountAmount > 0L) {
              val rLabel = trx.rewardLabel.ifBlank { "Free Reward" }
              InvoiceMetaRow("Reward $rLabel", "-${formatRupiah(trx.rewardDiscountAmount)}")
            }
            if (totalDenda > 0L) {
              val dendaLabel = if (lateDays > 0L) "Denda Keterlambatan ($lateDays Hari)" else "Denda Keterlambatan"
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text(dendaLabel, style = MaterialTheme.typography.bodySmall, color = DestructiveRed, fontWeight = FontWeight.SemiBold)
                Text(formatRupiah(totalDenda), style = MaterialTheme.typography.bodySmall, color = DestructiveRed, fontWeight = FontWeight.SemiBold)
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text("Total Akhir + Denda", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(formatRupiah(effectiveTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BurgundyPrimary)
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text("Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(formatRupiah(trx.totalAmount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BurgundyPrimary)
              }
            }
            InvoiceMetaRow("Dibayar (${trx.paymentMethod.ifBlank { "-" }})", formatRupiah(trx.paidAmount))
            if (remaining > 0L) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Text("Sisa Tagihan", style = MaterialTheme.typography.bodySmall, color = DestructiveRed, fontWeight = FontWeight.Bold)
                Text(formatRupiah(remaining), style = MaterialTheme.typography.bodySmall, color = DestructiveRed, fontWeight = FontWeight.Bold)
              }
            }

            if (payStatus == "Lunas" && profile.invoiceShowPaidStamp) {
              Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Surface(
                  color = BadgeProGreen.copy(alpha = 0.14f),
                  border = BorderStroke(1.5.dp, BadgeProGreen),
                  shape = RoundedCornerShape(6.dp)
                ) {
                  Text(
                    text = "LUNAS",
                    style = MaterialTheme.typography.labelMedium,
                    color = BadgeProGreen,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                  )
                }
              }
            }

            if (isInvoice && profile.invoiceSignatureUri.isNotBlank()) {
              val resolvedSig = remember(profile.invoiceSignatureUri) {
                ImageCompressionUtils.resolveImageModel(profile.invoiceSignatureUri)
              }
              Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End
              ) {
                AsyncImage(
                  model = resolvedSig,
                  contentDescription = "Tanda Tangan",
                  contentScale = ContentScale.Fit,
                  modifier = Modifier.size(68.dp)
                )
              }
            }

            val footerNote = if (isInvoice) profile.invoiceNote else profile.receiptFooterMessage
            if (footerNote.isNotBlank()) {
              HorizontalDivider(color = DividerLight)
              Text(
                text = footerNote,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
              )
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        var isPrintingTest by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        RentTapPrimaryButton(
          text = if (isPrintingTest) "Mencetak ke Printer..." else "Test Print Struk (${profile.printerPaperWidth.ifBlank { "58mm" }})",
          enabled = !isPrintingTest,
          onClick = {
            isPrintingTest = true
            scope.launch {
              val paperW = profile.printerPaperWidth.ifBlank { "58mm" }
              val bytes = EscPosBuilder.buildTransactionReceipt(trx, profile, isInvoice = false, paperWidth = paperW)
              val res = BluetoothPrinterManager.sendBytes(bytes)
              isPrintingTest = false
              // Toast or msg
            }
          },
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
  }
}

@Composable
private fun InvoiceMetaRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = TextPrimary)
  }
}
