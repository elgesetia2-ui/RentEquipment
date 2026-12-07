package com.example

import android.app.Application
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.data.model.PendingAuthCredentials
import com.example.data.repository.RentTapRepository
import com.example.data.update.AppUpdateDialog
import com.example.data.update.AppUpdateInfo
import com.example.data.update.fetchAppUpdateInfo
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.CompleteGoogleProfileScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOut
import com.example.ui.components.RentTapBottomBar
import com.example.ui.screens.AkunScreen
import com.example.ui.screens.AturStrukInvoiceScreen
import com.example.ui.screens.BukuKasScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DetailProdukScreen
import com.example.ui.screens.DetailTransaksiScreen
import com.example.ui.screens.KaryawanScreen
import com.example.ui.screens.KasFlowScreen
import com.example.ui.screens.KategoriScreen
import com.example.ui.screens.LaporanScreen
import com.example.ui.screens.MetodePembayaranAktifScreen
import com.example.ui.screens.PaketProdukScreen
import com.example.ui.screens.PelangganScreen
import com.example.ui.screens.PengaturanRewardScreen
import com.example.ui.screens.PrinterScreen
import com.example.ui.screens.ProdukScreen
import com.example.ui.screens.PromoScreen
import com.example.ui.screens.TambahProdukScreen
import com.example.ui.screens.TambahTransaksiScreen
import com.example.ui.screens.TransaksiScreen
import com.example.ui.screens.UbahDataUsahaScreen
import com.example.ui.state.RentTapViewModel
import com.example.ui.state.UiState
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.RentTapTheme
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      RentTapTheme {
        RentTapRootApp()
      }
    }
  }
}

@Composable
private fun RentTapRootApp() {
  var rawAuthUserId by remember { mutableStateOf(Firebase.auth.currentUser?.uid) }
  var verifiedUserId by remember { mutableStateOf<String?>(null) }
  var isSigningOut by remember { mutableStateOf(false) }
  var forceRefreshNextToken by remember { mutableStateOf(false) }
  var isPreviewMode by remember { mutableStateOf(false) }
  var hasSignedOutManually by remember { mutableStateOf(false) }
  var authSessionNonce by remember { mutableIntStateOf(0) }
  var previewSessionNonce by remember { mutableIntStateOf(0) }
  var pendingAuthCredentials by remember { mutableStateOf<PendingAuthCredentials?>(null) }
  val rootScope = rememberCoroutineScope()

  DisposableEffect(Unit) {
    val auth = Firebase.auth
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      if (!isSigningOut) {
        rawAuthUserId = firebaseAuth.currentUser?.uid
      }
    }
    auth.addAuthStateListener(listener)
    onDispose {
      auth.removeAuthStateListener(listener)
    }
  }

  LaunchedEffect(rawAuthUserId, isSigningOut) {
    if (isSigningOut || rawAuthUserId == null) {
      verifiedUserId = null
    } else {
      val user = Firebase.auth.currentUser
      if (user != null && user.uid == rawAuthUserId) {
        val shouldForce = forceRefreshNextToken
        try {
          user.getIdToken(shouldForce).await()
        } catch (_: Exception) {
        }
        if (shouldForce) {
          delay(80L)
          forceRefreshNextToken = false
        }
        if (!isSigningOut && Firebase.auth.currentUser?.uid == rawAuthUserId) {
          verifiedUserId = rawAuthUserId
        }
      } else {
        verifiedUserId = null
      }
    }
  }

  var autoUpdateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }

  val context = LocalContext.current
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val performSignOut: () -> Unit = {
    if (!isSigningOut) {
      signOut(
        credentialManager = credentialManager,
        scope = rootScope,
        onBeforeSignOut = {
          isSigningOut = true
          hasSignedOutManually = true
          pendingAuthCredentials = null
          isPreviewMode = false
          verifiedUserId = null
          rawAuthUserId = null
          authSessionNonce += 1
        },
        onSignOutComplete = {
          authSessionNonce += 1
          forceRefreshNextToken = true
          rawAuthUserId = Firebase.auth.currentUser?.uid
          isSigningOut = false
        },
        appContext = context
      )
    }
  }

  LaunchedEffect(Unit) {
    if (rawAuthUserId == null && !isPreviewMode && !hasSignedOutManually && !isSigningOut) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = {
          hasSignedOutManually = false
          forceRefreshNextToken = true
          authSessionNonce += 1
          rawAuthUserId = Firebase.auth.currentUser?.uid
        },
        onUnauthenticated = { /* Tetap di layar login */ },
        scope = this
      )
    }
  }

  LaunchedEffect(Unit) {
    val res = fetchAppUpdateInfo(context)
    res.getOrNull()?.let { info ->
      if (info.isUpdateAvailable(BuildConfig.VERSION_CODE.toLong())) {
        autoUpdateInfo = info
      }
    }
  }

  var retryNonce by remember { mutableIntStateOf(0) }
  val activeUid = verifiedUserId
  if (isSigningOut || (rawAuthUserId != null && activeUid == null && !isPreviewMode)) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        CircularProgressIndicator(color = BurgundyPrimary)
        Text(
          text = if (isSigningOut) "Mengakhiri sesi..." else "Menyiapkan sesi cloud...",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary
        )
      }
    }
  } else if (activeUid == null && !isPreviewMode) {
    AuthScreen(
      onAuthSuccess = { pending ->
        hasSignedOutManually = false
        forceRefreshNextToken = true
        authSessionNonce += 1
        pendingAuthCredentials = pending
        rawAuthUserId = Firebase.auth.currentUser?.uid
      },
      onPreviewLogin = { pending ->
        hasSignedOutManually = false
        previewSessionNonce += 1
        pendingAuthCredentials = pending
        isPreviewMode = true
      }
    )
  } else {
    val sessionKey = activeUid ?: "preview-admin-$previewSessionNonce"
    key(sessionKey, authSessionNonce, retryNonce) {
      RentTapAuthenticatedShell(
        currentUserId = sessionKey,
        viewModelKey = "$sessionKey-$authSessionNonce-$retryNonce",
        isPreviewMode = activeUid == null && isPreviewMode,
        pendingAuthCredentials = pendingAuthCredentials,
        onClearPendingAuth = { pendingAuthCredentials = null },
        onRetry = {
          forceRefreshNextToken = true
          retryNonce += 1
        },
        onSignedOut = performSignOut
      )
    }
  }

  autoUpdateInfo?.let { updateInfo ->
    AppUpdateDialog(
      updateInfo = updateInfo,
      onDismiss = { autoUpdateInfo = null }
    )
  }
}

@Composable
private fun RentTapAuthenticatedShell(
  currentUserId: String,
  viewModelKey: String,
  isPreviewMode: Boolean,
  pendingAuthCredentials: PendingAuthCredentials?,
  onClearPendingAuth: () -> Unit,
  onRetry: () -> Unit,
  onSignedOut: () -> Unit
) {
  val context = LocalContext.current
  val app = context.applicationContext as Application
  val viewModel: RentTapViewModel = viewModel(
    key = viewModelKey,
    factory = viewModelFactory {
      initializer {
        val repo = if (isPreviewMode) {
          null
        } else {
          val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
          RentTapRepository(db = db, auth = Firebase.auth)
        }
        RentTapViewModel(
          repository = repo,
          currentUserId = currentUserId,
          isPreviewMode = isPreviewMode,
          appContext = app
        )
      }
    }
  )

  val workspaceUiState by viewModel.workspaceState.collectAsStateWithLifecycle()
  val isInitialSeedDone by viewModel.isInitialSeedDone.collectAsStateWithLifecycle()
  var toastSequence by remember { mutableIntStateOf(0) }
  var activeToast by remember { mutableStateOf<Pair<Int, String>?>(null) }
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: "dashboard"

  LaunchedEffect(viewModel, pendingAuthCredentials) {
    if (pendingAuthCredentials != null) {
      viewModel.processPendingAuth(pendingAuthCredentials) {
        onClearPendingAuth()
      }
    }
  }

  LaunchedEffect(viewModel) {
    viewModel.messages.collect { msg ->
      val clean = msg.trim()
      if (clean.isNotEmpty()) {
        toastSequence += 1
        activeToast = toastSequence to clean
      }
    }
  }

  LaunchedEffect(activeToast?.first) {
    if (activeToast != null) {
      delay(2600L)
      activeToast = null
    }
  }

  val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  RentTapTopToastPopup(
    toast = activeToast,
    statusBarTopPadding = statusBarTopPadding,
    onDismiss = { activeToast = null }
  )

  val successWorkspace = (workspaceUiState as? UiState.Success)?.data
  if (successWorkspace != null &&
    !isPreviewMode &&
    isInitialSeedDone &&
    successWorkspace.isWorkspaceOwner &&
    successWorkspace.activeOperator.isAdmin &&
    successWorkspace.profile.businessName.isBlank() &&
    pendingAuthCredentials == null
  ) {
    CompleteGoogleProfileScreen(
      profile = successWorkspace.profile,
      viewModel = viewModel,
      onSignedOut = onSignedOut
    )
    return
  }

  val topLevelRoutes = setOf("dashboard", "transaksi", "tambah_transaksi", "laporan", "akun")
  val showBottomBar = currentRoute in topLevelRoutes &&
    workspaceUiState is UiState.Success &&
    (isPreviewMode || isInitialSeedDone)

  @OptIn(ExperimentalLayoutApi::class)
  Scaffold(
    containerColor = SurfaceWhite,
    bottomBar = {
      if (showBottomBar) {
        RentTapBottomBar(
          currentRoute = currentRoute,
          onNavigate = { targetRoute ->
            navController.navigate(targetRoute) {
              popUpTo("dashboard") { saveState = true }
              launchSingleTop = true
              restoreState = targetRoute != "tambah_transaksi"
            }
          }
        )
      }
    }
  ) { innerPadding ->
    val effectiveState = if (!isPreviewMode && !isInitialSeedDone && workspaceUiState is UiState.Success) {
      UiState.Loading
    } else {
      workspaceUiState
    }
    when (val state = effectiveState) {
      UiState.Loading -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding(),
          contentAlignment = Alignment.Center
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            CircularProgressIndicator(color = BurgundyPrimary)
            Text("Memuat data usaha...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
          }
        }
      }

      is UiState.Error -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding()
            .padding(24.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(
            modifier = Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Icon(
              imageVector = Icons.Default.CloudOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(48.dp)
            )
            Text(
              text = "Gagal Memuat Data Cloud",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center
            )
            Text(
              text = state.message,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Button(
              onClick = onRetry,
              colors = ButtonDefaults.buttonColors(
                containerColor = BurgundyPrimary,
                contentColor = Color.White
              ),
              modifier = Modifier.fillMaxWidth()
            ) {
              Text("Coba Lagi")
            }
            OutlinedButton(
              onClick = onSignedOut,
              modifier = Modifier.fillMaxWidth()
            ) {
              Text("Keluar Akun Google", color = BurgundyPrimary)
            }
          }
        }
      }

      is UiState.Success -> {
        val workspace = state.data
        NavHost(
          navController = navController,
          startDestination = "dashboard",
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding()
        ) {
          composable("dashboard") {
            DashboardScreen(
              workspace = workspace,
              viewModel = viewModel,
              onNavigateRoute = { route -> navController.navigate(route) },
              onOpenTransactionDetail = { trxId ->
                if (trxId.isNotBlank()) {
                  navController.navigate("detail_transaksi/${Uri.encode(trxId)}") {
                    launchSingleTop = true
                  }
                }
              }
            )
          }

          composable("transaksi") {
            TransaksiScreen(
              workspace = workspace,
              onOpenDetail = { trxId ->
                if (trxId.isNotBlank()) {
                  navController.navigate("detail_transaksi/${Uri.encode(trxId)}") {
                    launchSingleTop = true
                  }
                }
              },
              onAddTransaction = {
                navController.navigate("tambah_transaksi") {
                  popUpTo("dashboard") { saveState = true }
                  launchSingleTop = true
                }
              }
            )
          }

          composable("tambah_transaksi") {
            TambahTransaksiScreen(
              workspace = workspace,
              viewModel = viewModel,
              editingTransactionId = null,
              onBack = null,
              onSaved = { savedId ->
                if (savedId.isNotBlank()) {
                  navController.navigate("detail_transaksi/${Uri.encode(savedId)}") {
                    popUpTo("dashboard") { inclusive = false }
                    launchSingleTop = true
                  }
                } else {
                  navController.popBackStack()
                }
              }
            )
          }

          composable(
            route = "edit_transaksi/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
          ) { entry ->
            val trxId = entry.arguments?.getString("id") ?: ""
            TambahTransaksiScreen(
              workspace = workspace,
              viewModel = viewModel,
              editingTransactionId = trxId,
              onBack = { navController.popBackStack() },
              onSaved = { navController.popBackStack() }
            )
          }

          composable(
            route = "detail_transaksi/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
          ) { entry ->
            val trxId = entry.arguments?.getString("id") ?: ""
            DetailTransaksiScreen(
              transactionId = trxId,
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() },
              onEditTransaction = { id ->
                if (id.isNotBlank()) {
                  navController.navigate("edit_transaksi/${Uri.encode(id)}") { launchSingleTop = true }
                }
              }
            )
          }

          composable("laporan") {
            LaporanScreen(
              workspace = workspace,
              viewModel = viewModel,
              onOpenTransactionDetail = { trxId ->
                if (trxId.isNotBlank()) {
                  navController.navigate("detail_transaksi/${Uri.encode(trxId)}") { launchSingleTop = true }
                }
              }
            )
          }

          composable("akun") {
            AkunScreen(
              workspace = workspace,
              viewModel = viewModel,
              onNavigateRoute = { route -> navController.navigate(route) },
              onOpenTransactionDetail = { trxId ->
                if (trxId.isNotBlank()) {
                  navController.navigate("detail_transaksi/${Uri.encode(trxId)}") { launchSingleTop = true }
                }
              },
              onOpenCashier = {
                navController.navigate("tambah_transaksi") {
                  popUpTo("dashboard") { saveState = true }
                  launchSingleTop = true
                }
              },
              onSignedOut = onSignedOut
            )
          }

          composable("kategori") {
            KategoriScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

           composable("produk") {
            ProdukScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() },
              onOpenDetail = { prodId ->
                if (prodId.isNotBlank()) {
                  navController.navigate("detail_produk/${Uri.encode(prodId)}") { launchSingleTop = true }
                }
              },
              onEditProduct = { prodId ->
                if (prodId.isNotBlank()) {
                  navController.navigate("tambah_produk?id=${Uri.encode(prodId)}") { launchSingleTop = true }
                }
              },
              onCopyProduct = { prodId ->
                if (prodId.isNotBlank()) {
                  navController.navigate("tambah_produk?id=${Uri.encode(prodId)}&copy=true") { launchSingleTop = true }
                }
              },
              onAddProduct = { navController.navigate("tambah_produk") }
            )
          }

          composable(
            route = "detail_produk/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
          ) { entry ->
            val prodId = entry.arguments?.getString("id") ?: ""
            DetailProdukScreen(
              productId = prodId,
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() },
              onEdit = { id ->
                if (id.isNotBlank()) {
                  navController.navigate("tambah_produk?id=${Uri.encode(id)}") { launchSingleTop = true }
                }
              },
              onCopy = { id ->
                if (id.isNotBlank()) {
                  navController.navigate("tambah_produk?id=${Uri.encode(id)}&copy=true") { launchSingleTop = true }
                }
              },
              onRentProduct = {
                navController.navigate("tambah_transaksi") {
                  popUpTo("dashboard") { saveState = true }
                  launchSingleTop = true
                }
              }
            )
          }

          composable(
            route = "tambah_produk?id={id}&copy={copy}",
            arguments = listOf(
              navArgument("id") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
              },
              navArgument("copy") {
                type = NavType.BoolType
                defaultValue = false
              }
            )
          ) { entry ->
            val prodId = entry.arguments?.getString("id")
            val isCopy = entry.arguments?.getBoolean("copy") ?: false
            TambahProdukScreen(
              workspace = workspace,
              viewModel = viewModel,
              editingProductId = if (isCopy) null else prodId,
              copyingProductId = if (isCopy) prodId else null,
              onBack = { navController.popBackStack() }
            )
          }

          composable("paket_produk") {
            PaketProdukScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

          composable("pelanggan") {
            PelangganScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

          composable("karyawan") {
            KaryawanScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

          composable("promo") {
            PromoScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

          composable("buku_kas") {
            BukuKasScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

          composable("pemasukan") {
            KasFlowScreen(
              entryType = "Pemasukan",
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

          composable("pengeluaran") {
            KasFlowScreen(
              entryType = "Pengeluaran",
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

          composable("ubah_data_usaha") {
            UbahDataUsahaScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

          composable("printer") {
            PrinterScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

          composable("atur_struk") {
            AturStrukInvoiceScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

          composable("backup") {
            com.example.ui.screens.BackupScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

          composable("metode_pembayaran_aktif") {
            MetodePembayaranAktifScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }

          composable("pengaturan_reward") {
            PengaturanRewardScreen(
              workspace = workspace,
              viewModel = viewModel,
              onBack = { navController.popBackStack() }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RentTapTopToastPopup(
  toast: Pair<Int, String>?,
  statusBarTopPadding: androidx.compose.ui.unit.Dp,
  onDismiss: () -> Unit
) {
  val active = toast ?: return
  val (seq, message) = active
  val isError = remember(message) {
    val lower = message.lowercase()
    lower.contains("gagal") ||
      lower.contains("wajib") ||
      lower.contains("tidak ") ||
      lower.contains("belum") ||
      lower.contains("sudah terdaftar") ||
      lower.contains("terkunci") ||
      lower.contains("kurang") ||
      lower.contains("minimal") ||
      lower.contains("salah") ||
      lower.contains("tidak cocok") ||
      lower.contains("dinonaktifkan") ||
      lower.contains("hanya akun pemilik") ||
      lower.contains("hanya pemilik")
  }

  key(seq) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(seq) {
      visible = true
    }
    Popup(
      alignment = Alignment.TopCenter,
      properties = PopupProperties(
        focusable = false,
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        clippingEnabled = false
      )
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = statusBarTopPadding + 8.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.TopCenter
      ) {
        AnimatedVisibility(
          visible = visible,
          enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
          exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF1F2227),
            shadowElevation = 10.dp,
            modifier = Modifier
              .widthIn(max = 460.dp)
              .fillMaxWidth()
              .clickable { onDismiss() }
          ) {
            androidx.compose.foundation.layout.Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (isError) Color(0xFFFCA5A5) else Color(0xFF4ADE80),
                modifier = Modifier.size(20.dp)
              )
              Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Tutup notifikasi",
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
              )
            }
          }
        }
      }
    }
  }
}
