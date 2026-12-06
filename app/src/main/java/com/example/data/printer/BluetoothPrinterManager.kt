package com.example.data.printer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

data class BluetoothPrinterDevice(
  val name: String,
  val address: String,
  val bondState: Int = BluetoothDevice.BOND_NONE,
  val isConnected: Boolean = false,
  val isPrinterType: Boolean = true
) {
  val isBonded: Boolean get() = bondState == BluetoothDevice.BOND_BONDED
  val isBonding: Boolean get() = bondState == BluetoothDevice.BOND_BONDING
}

sealed interface PrinterConnectionStatus {
  data object BluetoothDisabled : PrinterConnectionStatus
  data object PermissionRequired : PrinterConnectionStatus
  data object Disconnected : PrinterConnectionStatus
  data class Connecting(val deviceName: String, val address: String) : PrinterConnectionStatus
  data class Connected(val deviceName: String, val address: String) : PrinterConnectionStatus
  data class Error(val message: String) : PrinterConnectionStatus
}

object BluetoothPrinterManager {
  private const val TAG = "BluetoothPrinterMgr"
  private const val PREFS_NAME = "rentcamp_printer_prefs"
  private const val KEY_LAST_DEVICE_ADDRESS = "last_printer_address"
  private const val KEY_LAST_DEVICE_NAME = "last_printer_name"

  // Standard Serial Port Profile (SPP) UUID for thermal Bluetooth printers
  private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

  private var appContext: Context? = null
  private var bluetoothManager: BluetoothManager? = null
  private var bluetoothAdapter: BluetoothAdapter? = null

  private var activeSocket: BluetoothSocket? = null
  private var activeDevice: BluetoothPrinterDevice? = null

  private val _connectionState = MutableStateFlow<PrinterConnectionStatus>(PrinterConnectionStatus.Disconnected)
  val connectionState: StateFlow<PrinterConnectionStatus> = _connectionState.asStateFlow()

  fun isConnected(): Boolean = _connectionState.value is PrinterConnectionStatus.Connected

  private val _isBluetoothEnabled = MutableStateFlow(false)
  val isBluetoothEnabled: StateFlow<Boolean> = _isBluetoothEnabled.asStateFlow()

  private val _isScanning = MutableStateFlow(false)
  val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

  private val _pairedDevices = MutableStateFlow<List<BluetoothPrinterDevice>>(emptyList())
  val pairedDevices: StateFlow<List<BluetoothPrinterDevice>> = _pairedDevices.asStateFlow()

  private val _discoveredDevices = MutableStateFlow<List<BluetoothPrinterDevice>>(emptyList())
  val discoveredDevices: StateFlow<List<BluetoothPrinterDevice>> = _discoveredDevices.asStateFlow()

  private var isReceiverRegistered = false

  private val bluetoothReceiver = object : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context?, intent: Intent?) {
      val action = intent?.action ?: return
      when (action) {
        BluetoothAdapter.ACTION_STATE_CHANGED -> {
          val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
          val enabled = state == BluetoothAdapter.STATE_ON
          _isBluetoothEnabled.value = enabled
          if (enabled) {
            refreshPairedDevices()
            if (_connectionState.value is PrinterConnectionStatus.BluetoothDisabled) {
              _connectionState.value = PrinterConnectionStatus.Disconnected
            }
          } else {
            disconnect()
            _connectionState.value = PrinterConnectionStatus.BluetoothDisabled
            _isScanning.value = false
            _discoveredDevices.value = emptyList()
          }
        }

        BluetoothAdapter.ACTION_DISCOVERY_STARTED -> {
          _isScanning.value = true
        }

        BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
          _isScanning.value = false
        }

        BluetoothDevice.ACTION_FOUND -> {
          val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
          } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
          }
          if (device != null) {
            handleDeviceFound(device)
          }
        }

        BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
          val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
          } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
          }
          val bondState = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
          if (device != null) {
            updateDeviceBondState(device.address, bondState)
            refreshPairedDevices()
          }
        }

        BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
          val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
          } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
          }
          if (device != null && activeDevice?.address == device.address) {
            Log.d(TAG, "Active printer disconnected via ACL: ${device.address}")
            disconnect()
          }
        }
      }
    }
  }

  fun initialize(context: Context) {
    if (appContext != null) return
    val app = context.applicationContext
    appContext = app

    bluetoothManager = app.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    bluetoothAdapter = bluetoothManager?.adapter ?: BluetoothAdapter.getDefaultAdapter()

    registerReceivers(app)
    checkBluetoothState()
    refreshPairedDevices()
  }

  fun hasRequiredPermissions(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
    } else {
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
  }

  fun getRequiredPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      arrayOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_CONNECT
      )
    } else {
      arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION
      )
    }
  }

  fun checkBluetoothState() {
    val adapter = bluetoothAdapter
    if (adapter == null) {
      _isBluetoothEnabled.value = false
      _connectionState.value = PrinterConnectionStatus.Error("Perangkat tidak memiliki hardware Bluetooth")
      return
    }

    val enabled = adapter.isEnabled
    _isBluetoothEnabled.value = enabled
    if (!enabled) {
      _connectionState.value = PrinterConnectionStatus.BluetoothDisabled
    } else if (_connectionState.value is PrinterConnectionStatus.BluetoothDisabled) {
      _connectionState.value = PrinterConnectionStatus.Disconnected
    }
  }

  @SuppressLint("MissingPermission")
  fun refreshPairedDevices() {
    val ctx = appContext ?: return
    if (!hasRequiredPermissions(ctx)) {
      _connectionState.value = PrinterConnectionStatus.PermissionRequired
      return
    }
    val adapter = bluetoothAdapter ?: return
    if (!adapter.isEnabled) {
      _pairedDevices.value = emptyList()
      return
    }

    try {
      val bonded = adapter.bondedDevices.orEmpty()
      val list = bonded.map { device ->
        val name = try { device.name.orEmpty().ifBlank { "Printer Bluetooth" } } catch (_: Exception) { "Printer Bluetooth" }
        BluetoothPrinterDevice(
          name = name,
          address = device.address,
          bondState = device.bondState,
          isConnected = activeDevice?.address == device.address && activeSocket?.isConnected == true
        )
      }.sortedBy { it.name }
      _pairedDevices.value = list
    } catch (e: Exception) {
      Log.e(TAG, "Error fetching bonded devices", e)
    }
  }

  @SuppressLint("MissingPermission")
  fun startScan(context: Context): Boolean {
    if (!hasRequiredPermissions(context)) {
      _connectionState.value = PrinterConnectionStatus.PermissionRequired
      return false
    }
    val adapter = bluetoothAdapter
    if (adapter == null || !adapter.isEnabled) {
      _isBluetoothEnabled.value = false
      _connectionState.value = PrinterConnectionStatus.BluetoothDisabled
      return false
    }

    try {
      if (adapter.isDiscovering) {
        adapter.cancelDiscovery()
      }
      _discoveredDevices.value = emptyList()
      val started = adapter.startDiscovery()
      _isScanning.value = started
      return started
    } catch (e: Exception) {
      Log.e(TAG, "Error starting bluetooth discovery", e)
      _isScanning.value = false
      return false
    }
  }

  @SuppressLint("MissingPermission")
  fun stopScan() {
    val adapter = bluetoothAdapter ?: return
    try {
      if (adapter.isDiscovering) {
        adapter.cancelDiscovery()
      }
    } catch (e: Exception) {
      Log.e(TAG, "Error canceling discovery", e)
    } finally {
      _isScanning.value = false
    }
  }

  @SuppressLint("MissingPermission")
  fun pairDevice(address: String): Boolean {
    val adapter = bluetoothAdapter ?: return false
    val ctx = appContext ?: return false
    if (!hasRequiredPermissions(ctx)) return false

    try {
      val device = adapter.getRemoteDevice(address)
      if (device.bondState == BluetoothDevice.BOND_BONDED) return true
      return device.createBond()
    } catch (e: Exception) {
      Log.e(TAG, "Error pairing device $address", e)
      return false
    }
  }

  @SuppressLint("MissingPermission")
  suspend fun connect(device: BluetoothPrinterDevice): Result<BluetoothPrinterDevice> = withContext(Dispatchers.IO) {
    val ctx = appContext ?: return@withContext Result.failure(IllegalStateException("App context belum diinisialisasi"))
    if (!hasRequiredPermissions(ctx)) {
      withContext(Dispatchers.Main) {
        _connectionState.value = PrinterConnectionStatus.PermissionRequired
      }
      return@withContext Result.failure(SecurityException("Izin Bluetooth belum diberikan"))
    }

    val adapter = bluetoothAdapter ?: return@withContext Result.failure(IllegalStateException("Bluetooth tidak tersedia"))
    if (!adapter.isEnabled) {
      withContext(Dispatchers.Main) {
        _connectionState.value = PrinterConnectionStatus.BluetoothDisabled
      }
      return@withContext Result.failure(IllegalStateException("Bluetooth belum aktif"))
    }

    withContext(Dispatchers.Main) {
      _connectionState.value = PrinterConnectionStatus.Connecting(device.name, device.address)
    }

    // Cancel discovery before connecting as it drastically impacts socket speed/reliability
    try {
      if (adapter.isDiscovering) {
        adapter.cancelDiscovery()
      }
    } catch (_: Exception) {}

    // Close existing socket if any
    disconnectInternal()

    return@withContext try {
      val remoteDevice = adapter.getRemoteDevice(device.address)

      // Primary: standard secure RFCOMM SPP socket
      var socket: BluetoothSocket? = null
      var connectException: Exception? = null

      try {
        socket = remoteDevice.createRfcommSocketToServiceRecord(SPP_UUID)
        socket.connect()
      } catch (e: Exception) {
        connectException = e
        try { socket?.close() } catch (_: Exception) {}
        socket = null
      }

      // Fallback 1: Insecure RFCOMM socket
      if (socket == null || !socket.isConnected) {
        try {
          socket = remoteDevice.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
          socket.connect()
        } catch (e: Exception) {
          connectException = e
          try { socket?.close() } catch (_: Exception) {}
          socket = null
        }
      }

      // Fallback 2: Hidden reflection port 1 for thermal receipt printers
      if (socket == null || !socket.isConnected) {
        try {
          val method = remoteDevice.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
          socket = method.invoke(remoteDevice, 1) as? BluetoothSocket
          socket?.connect()
        } catch (e: Exception) {
          connectException = e
          try { socket?.close() } catch (_: Exception) {}
          socket = null
        }
      }

      if (socket != null && socket.isConnected) {
        activeSocket = socket
        val connectedDevice = device.copy(isConnected = true, bondState = remoteDevice.bondState)
        activeDevice = connectedDevice

        saveLastConnectedDevice(connectedDevice.name, connectedDevice.address)

        withContext(Dispatchers.Main) {
          _connectionState.value = PrinterConnectionStatus.Connected(connectedDevice.name, connectedDevice.address)
          refreshPairedDevices()
        }
        Result.success(connectedDevice)
      } else {
        val msg = connectException?.localizedMessage ?: "Gagal membuka socket SPP ke printer"
        withContext(Dispatchers.Main) {
          _connectionState.value = PrinterConnectionStatus.Error("Gagal terhubung: $msg")
        }
        Result.failure(IOException(msg, connectException))
      }
    } catch (e: Exception) {
      Log.e(TAG, "Connection failed to ${device.address}", e)
      withContext(Dispatchers.Main) {
        _connectionState.value = PrinterConnectionStatus.Error("Gagal terhubung: ${e.localizedMessage ?: "Koneksi ditolak"}")
      }
      Result.failure(e)
    }
  }

  fun disconnect() {
    disconnectInternal()
    _connectionState.value = PrinterConnectionStatus.Disconnected
    refreshPairedDevices()
  }

  private fun disconnectInternal() {
    try {
      activeSocket?.close()
    } catch (e: Exception) {
      Log.w(TAG, "Error closing printer socket", e)
    } finally {
      activeSocket = null
      activeDevice = null
    }
  }

  suspend fun sendBytes(bytes: ByteArray): Result<Unit> = withContext(Dispatchers.IO) {
    val socket = activeSocket
    if (socket == null || !socket.isConnected) {
      // Try to reconnect to last known device if possible
      val lastAddress = getLastConnectedAddress()
      if (!lastAddress.isNullOrBlank()) {
        val lastName = getLastConnectedName() ?: "Printer Bluetooth"
        val reconnectResult = connect(BluetoothPrinterDevice(name = lastName, address = lastAddress))
        if (reconnectResult.isFailure) {
          return@withContext Result.failure(IOException("Printer belum terhubung. Sambungkan printer terlebih dahulu."))
        }
      } else {
        return@withContext Result.failure(IOException("Printer belum terhubung. Sambungkan printer terlebih dahulu."))
      }
    }

    val currentSocket = activeSocket ?: return@withContext Result.failure(IOException("Socket printer tidak tersedia"))

    return@withContext try {
      val out = currentSocket.outputStream
      out.write(bytes)
      out.flush()
      Result.success(Unit)
    } catch (e: Exception) {
      Log.e(TAG, "Error writing ESC/POS bytes to printer", e)
      withContext(Dispatchers.Main) {
        disconnect()
        _connectionState.value = PrinterConnectionStatus.Error("Gagal mengirim data cetak: ${e.localizedMessage}")
      }
      Result.failure(e)
    }
  }

  @SuppressLint("MissingPermission")
  private fun handleDeviceFound(device: BluetoothDevice) {
    val name = try {
      device.name.orEmpty()
    } catch (_: Exception) {
      ""
    }
    val address = device.address ?: return

    val displayName = name.ifBlank { "Perangkat Bluetooth (${address.takeLast(5)})" }
    val isPrinter = name.contains("print", ignoreCase = true) ||
                    name.contains("pos", ignoreCase = true) ||
                    name.contains("rpp", ignoreCase = true) ||
                    name.contains("mpt", ignoreCase = true) ||
                    name.contains("thermal", ignoreCase = true) ||
                    name.contains("bt", ignoreCase = true)

    val item = BluetoothPrinterDevice(
      name = displayName,
      address = address,
      bondState = device.bondState,
      isConnected = activeDevice?.address == address && activeSocket?.isConnected == true,
      isPrinterType = isPrinter
    )

    _discoveredDevices.update { current ->
      if (current.any { it.address == address }) {
        current.map { if (it.address == address) item else it }
      } else {
        current + item
      }
    }
  }

  private fun updateDeviceBondState(address: String, bondState: Int) {
    _pairedDevices.update { list ->
      list.map { if (it.address == address) it.copy(bondState = bondState) else it }
    }
    _discoveredDevices.update { list ->
      list.map { if (it.address == address) it.copy(bondState = bondState) else it }
    }
  }

  private fun registerReceivers(context: Context) {
    if (isReceiverRegistered) return
    val filter = IntentFilter().apply {
      addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
      addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
      addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
      addAction(BluetoothDevice.ACTION_FOUND)
      addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
      addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
    }

    try {
      ContextCompat.registerReceiver(
        context,
        bluetoothReceiver,
        filter,
        ContextCompat.RECEIVER_EXPORTED
      )
      isReceiverRegistered = true
    } catch (e: Exception) {
      Log.e(TAG, "Error registering bluetooth broadcast receiver", e)
    }
  }

  private fun saveLastConnectedDevice(name: String, address: String) {
    appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      ?.edit()
      ?.putString(KEY_LAST_DEVICE_NAME, name)
      ?.putString(KEY_LAST_DEVICE_ADDRESS, address)
      ?.apply()
  }

  fun getLastConnectedName(): String? =
    appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.getString(KEY_LAST_DEVICE_NAME, null)

  fun getLastConnectedAddress(): String? =
    appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.getString(KEY_LAST_DEVICE_ADDRESS, null)
}
