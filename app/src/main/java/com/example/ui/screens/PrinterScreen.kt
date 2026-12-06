package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.state.RentTapWorkspaceState
import com.example.data.printer.BluetoothPrinterDevice
import com.example.data.printer.BluetoothPrinterManager
import com.example.data.printer.EscPosBuilder
import com.example.data.printer.PrinterConnectionStatus
import com.example.ui.components.RentTapFieldLabel
import com.example.ui.components.RentTapOutlinedButton
import com.example.ui.components.RentTapPrimaryButton
import com.example.ui.components.RentTapTopBar
import com.example.ui.state.RentTapViewModel
import com.example.ui.theme.BadgeProGreen
import com.example.ui.theme.BadgeWarningAmber
import com.example.ui.theme.BurgundyLight
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DestructiveRed
import com.example.ui.theme.DividerLight
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun PrinterScreen(
  workspace: RentTapWorkspaceState,
  viewModel: RentTapViewModel,
  onBack: () -> Unit
) {
  BackHandler { onBack() }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val profile = workspace.profile

  var paperWidth by remember(profile.printerPaperWidth) {
    mutableStateOf(profile.printerPaperWidth.ifBlank { "58mm" })
  }

  // Initialize BluetoothPrinterManager
  LaunchedEffect(Unit) {
    BluetoothPrinterManager.initialize(context)
  }

  val connectionState by BluetoothPrinterManager.connectionState.collectAsStateWithLifecycle()
  val isBluetoothEnabled by BluetoothPrinterManager.isBluetoothEnabled.collectAsStateWithLifecycle()
  val isScanning by BluetoothPrinterManager.isScanning.collectAsStateWithLifecycle()
  val pairedDevices by BluetoothPrinterManager.pairedDevices.collectAsStateWithLifecycle()
  val discoveredDevices by BluetoothPrinterManager.discoveredDevices.collectAsStateWithLifecycle()

  var hasPermissions by remember {
    mutableStateOf(BluetoothPrinterManager.hasRequiredPermissions(context))
  }

  var isTestingPrint by remember { mutableStateOf(false) }

  val enableBluetoothLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { _ ->
    BluetoothPrinterManager.checkBluetoothState()
    BluetoothPrinterManager.refreshPairedDevices()
  }

  // Runtime Permission Launcher (Supports Android 12+ BLUETOOTH_SCAN, BLUETOOTH_CONNECT & Legacy Location)
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { perms ->
    val granted = perms.values.all { it }
    hasPermissions = granted
    if (granted) {
      BluetoothPrinterManager.checkBluetoothState()
      BluetoothPrinterManager.refreshPairedDevices()
      try {
        enableBluetoothLauncher.launch(Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE))
      } catch (_: Exception) {
        try {
          context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          })
        } catch (_: Exception) {}
      }
      viewModel.emitMessage("Izin Bluetooth diberikan.")
    } else {
      viewModel.emitMessage("Izin Bluetooth ditolak. Fitur printer Bluetooth memerlukan izin ini.")
    }
  }

  fun triggerTurnOnBluetooth() {
    if (!BluetoothPrinterManager.hasRequiredPermissions(context)) {
      permissionLauncher.launch(BluetoothPrinterManager.getRequiredPermissions())
    } else {
      try {
        enableBluetoothLauncher.launch(Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE))
      } catch (_: Exception) {
        try {
          context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          })
        } catch (_: Exception) {}
      }
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      BluetoothPrinterManager.stopScan()
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(SurfaceWhite)
  ) {
    RentTapTopBar(
      title = "Setting Printer Bluetooth",
      onBack = onBack
    )

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // 1. Connection Status Banner Card (Based on Real Device State)
      ConnectionStatusBanner(
        connectionState = connectionState,
        isBluetoothEnabled = isBluetoothEnabled,
        hasPermissions = hasPermissions
      )

      // 2. Hardware Bluetooth State Card
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Box(
              modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(if (isBluetoothEnabled) BadgeProGreen else DestructiveRed)
            )
            Column {
              Text(
                text = if (isBluetoothEnabled) "Bluetooth Perangkat Aktif" else "Bluetooth Dimatikan",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
              Text(
                text = if (isBluetoothEnabled) "Siap mendeteksi printer termal SPP" else "Harap nyalakan Bluetooth HP Anda",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
              )
            }
          }

          if (!isBluetoothEnabled) {
            Button(
              onClick = { triggerTurnOnBluetooth() },
              colors = ButtonDefaults.buttonColors(containerColor = BurgundyPrimary),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.testTag("btn_enable_bluetooth")
            ) {
              Text("Nyalakan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          } else {
            OutlinedButton(
              onClick = {
                BluetoothPrinterManager.refreshPairedDevices()
              },
              shape = RoundedCornerShape(8.dp)
            ) {
              Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Segarkan", fontSize = 12.sp)
            }
          }
        }
      }

      // 3. Active Printer Configuration (If Connected or Configured)
      if (connectionState is PrinterConnectionStatus.Connected) {
        val connected = connectionState as PrinterConnectionStatus.Connected
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color(0xFFF9FDF9),
          border = BorderStroke(1.dp, BadgeProGreen.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Surface(
                shape = CircleShape,
                color = BadgeProGreen.copy(alpha = 0.12f),
                modifier = Modifier.size(44.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.BluetoothConnected,
                    contentDescription = null,
                    tint = BadgeProGreen,
                    modifier = Modifier.size(26.dp)
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = connected.deviceName,
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "MAC: ${connected.address} • Socket SPP Terhubung",
                  style = MaterialTheme.typography.bodySmall,
                  color = BadgeProGreen,
                  fontWeight = FontWeight.Medium
                )
              }
            }

            HorizontalDivider(color = DividerLight)

            // Paper Width Configuration
            RentTapFieldLabel("Ukuran Lebar Kertas Struk")
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
              listOf("58mm", "80mm").forEach { size ->
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.clickable {
                    paperWidth = size
                    viewModel.updateProfile(mapOf("printerPaperWidth" to size))
                  }
                ) {
                  RadioButton(
                    selected = paperWidth == size,
                    onClick = {
                      paperWidth = size
                      viewModel.updateProfile(mapOf("printerPaperWidth" to size))
                    },
                    colors = RadioButtonDefaults.colors(selectedColor = BurgundyPrimary)
                  )
                  Text(
                    text = if (size == "58mm") "58 mm (Standar Kasir)" else "80 mm (Kertas Lebar)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = if (paperWidth == size) FontWeight.Bold else FontWeight.Normal
                  )
                }
              }
            }

            // Action Buttons: Test Print & Disconnect
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              RentTapPrimaryButton(
                text = if (isTestingPrint) "Mengirim ESC/POS..." else "Test Cetak Struk ($paperWidth)",
                enabled = !isTestingPrint,
                onClick = {
                  isTestingPrint = true
                  scope.launch {
                    val bytes = EscPosBuilder.buildTestReceipt(profile, paperWidth)
                    val result = BluetoothPrinterManager.sendBytes(bytes)
                    isTestingPrint = false
                    if (result.isSuccess) {
                      viewModel.emitMessage("Berhasil mencetak struk uji coba ke ${connected.deviceName}!")
                    } else {
                      viewModel.emitMessage("Gagal mencetak: ${result.exceptionOrNull()?.localizedMessage}")
                    }
                  }
                },
                modifier = Modifier.weight(1f).testTag("btn_test_print_escpos")
              )

              RentTapOutlinedButton(
                text = "Putuskan",
                onClick = {
                  BluetoothPrinterManager.disconnect()
                  viewModel.updateProfile(mapOf("printerName" to ""), "Koneksi printer diputuskan")
                },
                modifier = Modifier.testTag("btn_disconnect_printer")
              )
            }
          }
        }
      }

      // 4. Paired Devices List (Perangkat Terpasang)
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Perangkat Terpasang (Paired)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )
            Text(
              text = "${pairedDevices.size} perangkat",
              style = MaterialTheme.typography.labelMedium,
              color = TextSecondary
            )
          }

          if (pairedDevices.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "Belum ada perangkat Bluetooth yang dipasangkan.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              pairedDevices.forEach { device ->
                DeviceItemRow(
                  device = device,
                  isConnecting = connectionState is PrinterConnectionStatus.Connecting &&
                    (connectionState as PrinterConnectionStatus.Connecting).address == device.address,
                  isConnected = connectionState is PrinterConnectionStatus.Connected &&
                    (connectionState as PrinterConnectionStatus.Connected).address == device.address,
                  onConnect = {
                    scope.launch {
                      val result = BluetoothPrinterManager.connect(device)
                      if (result.isSuccess) {
                        viewModel.updateProfile(
                          mapOf(
                            "printerName" to device.name,
                            "printerPaperWidth" to paperWidth
                          ),
                          "Printer ${device.name} tersambung"
                        )
                      } else {
                        viewModel.emitMessage("Gagal menghubungkan: ${result.exceptionOrNull()?.localizedMessage}")
                      }
                    }
                  },
                  onDisconnect = {
                    BluetoothPrinterManager.disconnect()
                    viewModel.updateProfile(mapOf("printerName" to ""), "Printer diputuskan")
                  }
                )
              }
            }
          }
        }
      }

      // 5. Discovery & Scan Section (Mencari Perangkat Baru)
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, CardBorderLight),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = "Pindai Perangkat Baru",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
              )
              Text(
                text = "Cari printer termal di sekitar Anda",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
              )
            }

            if (isScanning) {
              OutlinedButton(
                onClick = { BluetoothPrinterManager.stopScan() },
                shape = RoundedCornerShape(8.dp)
              ) {
                CircularProgressIndicator(
                  modifier = Modifier.size(14.dp),
                  strokeWidth = 2.dp,
                  color = BurgundyPrimary
                )
                Spacer(Modifier.width(6.dp))
                Text("Berhenti", fontSize = 12.sp, color = DestructiveRed)
              }
            } else {
              Button(
                onClick = {
                  if (!hasPermissions) {
                    permissionLauncher.launch(BluetoothPrinterManager.getRequiredPermissions())
                  } else {
                    val started = BluetoothPrinterManager.startScan(context)
                    if (!started) {
                      viewModel.emitMessage("Gagal memulai scan. Pastikan Bluetooth aktif.")
                    }
                  }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BurgundyPrimary),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("btn_scan_bluetooth")
              ) {
                Icon(Icons.Default.BluetoothSearching, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pindai", fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
            }
          }

          if (isScanning) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = BurgundyLight.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth()
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = BurgundyPrimary)
                Text(
                  text = "Sedang mencari perangkat Bluetooth di sekitar...",
                  style = MaterialTheme.typography.bodySmall,
                  color = BurgundyPrimary,
                  fontWeight = FontWeight.Medium
                )
              }
            }
          }

          if (discoveredDevices.isEmpty()) {
            if (!isScanning) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "Tekan 'Pindai' untuk menemukan printer Bluetooth baru.",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextMuted
                )
              }
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              discoveredDevices.forEach { device ->
                DiscoveredDeviceRow(
                  device = device,
                  isConnecting = connectionState is PrinterConnectionStatus.Connecting &&
                    (connectionState as PrinterConnectionStatus.Connecting).address == device.address,
                  isConnected = connectionState is PrinterConnectionStatus.Connected &&
                    (connectionState as PrinterConnectionStatus.Connected).address == device.address,
                  onPair = {
                    val success = BluetoothPrinterManager.pairDevice(device.address)
                    if (success) {
                      viewModel.emitMessage("Meminta pairing ke ${device.name}...")
                    } else {
                      viewModel.emitMessage("Gagal meminta pairing.")
                    }
                  },
                  onConnect = {
                    scope.launch {
                      val result = BluetoothPrinterManager.connect(device)
                      if (result.isSuccess) {
                        viewModel.updateProfile(
                          mapOf(
                            "printerName" to device.name,
                            "printerPaperWidth" to paperWidth
                          ),
                          "Printer ${device.name} tersambung"
                        )
                      } else {
                        viewModel.emitMessage("Gagal menghubungkan: ${result.exceptionOrNull()?.localizedMessage}")
                      }
                    }
                  }
                )
              }
            }
          }
        }
      }

      // 6. Thermal Receipt Visual Preview (Preview Struk)
      Text(
        text = "Preview Format Struk ($paperWidth)",
        style = MaterialTheme.typography.titleSmall,
        color = BurgundyPrimary,
        fontWeight = FontWeight.Bold
      )

      Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFFFBFBFB),
        border = BorderStroke(1.dp, Color(0xFFDDDDDD)),
        modifier = Modifier
          .width(if (paperWidth == "80mm") 320.dp else 240.dp)
          .align(Alignment.CenterHorizontally)
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Text(
            text = profile.businessName.ifBlank { "RentCamp Outdoor" },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center
          )
          if (profile.address.isNotBlank() || profile.city.isNotBlank()) {
            Text(
              text = listOf(profile.address, profile.city).filter { it.isNotBlank() }.joinToString(", "),
              style = MaterialTheme.typography.bodySmall,
              fontSize = 10.sp,
              fontFamily = FontFamily.Monospace,
              textAlign = TextAlign.Center
            )
          }
          if (profile.phone.isNotBlank()) {
            Text(
              text = "Telp: ${profile.phone}",
              style = MaterialTheme.typography.bodySmall,
              fontSize = 10.sp,
              fontFamily = FontFamily.Monospace
            )
          }
          Text("--------------------------------", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
          Text("STRUK SEWA & TRANSAKSI", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
          Text("--------------------------------", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("No: TRX261128001", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            Text("Ksr: Kasir", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
          }
          Text("--------------------------------", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Tenda Dome 4P (1x)", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            Text("45.000", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Sleeping Bag (2x)", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            Text("24.000", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
          }
          Text("--------------------------------", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TOTAL:", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            Text("Rp 69.000", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
          }
          Text("--------------------------------", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
          Text(
            text = profile.receiptFooterMessage.ifBlank { "Terima kasih telah menyewa :)" },
            textAlign = TextAlign.Center,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp
          )
        }
      }

      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun ConnectionStatusBanner(
  connectionState: PrinterConnectionStatus,
  isBluetoothEnabled: Boolean,
  hasPermissions: Boolean
) {
  val (bgColor, borderColor, icon, title, subtitle) = when {
    !isBluetoothEnabled -> {
      StatusBannerData(
        bgColor = Color(0xFFFFEBEE),
        borderColor = DestructiveRed,
        icon = Icons.Default.BluetoothDisabled,
        title = "Bluetooth Mati",
        subtitle = "Tekan tombol 'Nyalakan' pada kartu status di bawah untuk mengaktifkan Bluetooth."
      )
    }
    connectionState is PrinterConnectionStatus.Connected -> {
      val device = connectionState
      StatusBannerData(
        bgColor = Color(0xFFE8F5E9),
        borderColor = BadgeProGreen,
        icon = Icons.Default.CheckCircle,
        title = "Terhubung: ${device.deviceName}",
        subtitle = "Printer termal siap digunakan untuk cetak struk kasir."
      )
    }
    connectionState is PrinterConnectionStatus.Connecting -> {
      val dev = connectionState
      StatusBannerData(
        bgColor = Color(0xFFEDE7F6),
        borderColor = BurgundyPrimary,
        icon = Icons.Default.BluetoothSearching,
        title = "Menghubungkan...",
        subtitle = "Membuka socket SPP ke ${dev.deviceName} (${dev.address})"
      )
    }
    connectionState is PrinterConnectionStatus.Error -> {
      val err = connectionState
      StatusBannerData(
        bgColor = Color(0xFFFFEBEE),
        borderColor = DestructiveRed,
        icon = Icons.Outlined.Info,
        title = "Koneksi Terputus / Gagal",
        subtitle = err.message
      )
    }
    else -> {
      StatusBannerData(
        bgColor = SurfaceWhite,
        borderColor = CardBorderLight,
        icon = Icons.Outlined.Print,
        title = "Printer Belum Terhubung",
        subtitle = "Pilih salah satu printer di bawah untuk menghubungkan."
      )
    }
  }

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = bgColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (connectionState is PrinterConnectionStatus.Connected) BadgeProGreen else BurgundyPrimary,
        modifier = Modifier.size(28.dp)
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      }
    }
  }
}

private data class StatusBannerData(
  val bgColor: Color,
  val borderColor: Color,
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
  val title: String,
  val subtitle: String
)

@Composable
private fun DeviceItemRow(
  device: BluetoothPrinterDevice,
  isConnecting: Boolean,
  isConnected: Boolean,
  onConnect: () -> Unit,
  onDisconnect: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = if (isConnected) BadgeProGreen.copy(alpha = 0.08f) else Color(0xFFFAFAFA),
    border = BorderStroke(1.dp, if (isConnected) BadgeProGreen.copy(alpha = 0.4f) else CardBorderLight),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f)
      ) {
        Icon(
          imageVector = if (isConnected) Icons.Default.BluetoothConnected else Icons.Default.Print,
          contentDescription = null,
          tint = if (isConnected) BadgeProGreen else BurgundyPrimary,
          modifier = Modifier.size(24.dp)
        )
        Column {
          Text(
            text = device.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
          Text(
            text = "${device.address} • Paired",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }
      }

      when {
        isConnected -> {
          OutlinedButton(
            onClick = onDisconnect,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DestructiveRed)
          ) {
            Icon(Icons.Outlined.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Putus", fontSize = 12.sp)
          }
        }
        isConnecting -> {
          CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            strokeWidth = 2.dp,
            color = BurgundyPrimary
          )
        }
        else -> {
          Button(
            onClick = onConnect,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BurgundyPrimary)
          ) {
            Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Sambung", fontSize = 12.sp)
          }
        }
      }
    }
  }
}

@Composable
private fun DiscoveredDeviceRow(
  device: BluetoothPrinterDevice,
  isConnecting: Boolean,
  isConnected: Boolean,
  onPair: () -> Unit,
  onConnect: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = Color(0xFFFAFAFA),
    border = BorderStroke(1.dp, CardBorderLight),
    modifier = Modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f)
      ) {
        Icon(
          imageVector = if (device.isPrinterType) Icons.Default.Print else Icons.Default.Bluetooth,
          contentDescription = null,
          tint = if (device.isPrinterType) BurgundyPrimary else TextSecondary,
          modifier = Modifier.size(24.dp)
        )
        Column {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = device.name,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Bold,
              color = TextPrimary
            )
            if (device.isPrinterType) {
              Surface(
                shape = RoundedCornerShape(4.dp),
                color = BurgundyPrimary.copy(alpha = 0.1f)
              ) {
                Text(
                  text = "Printer",
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  color = BurgundyPrimary,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
              }
            }
          }
          Text(
            text = device.address,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
          )
        }
      }

      when {
        isConnected -> {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = BadgeProGreen.copy(alpha = 0.15f)
          ) {
            Text(
              text = "Terhubung",
              color = BadgeProGreen,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
          }
        }
        isConnecting -> {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.dp,
            color = BurgundyPrimary
          )
        }
        device.isBonding -> {
          Text("Memasangkan...", fontSize = 12.sp, color = BurgundyPrimary)
        }
        device.isBonded -> {
          Button(
            onClick = onConnect,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BurgundyPrimary)
          ) {
            Text("Sambung", fontSize = 12.sp)
          }
        }
        else -> {
          OutlinedButton(
            onClick = onPair,
            shape = RoundedCornerShape(8.dp)
          ) {
            Text("Pairing", fontSize = 12.sp)
          }
        }
      }
    }
  }
}
