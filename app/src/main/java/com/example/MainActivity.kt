package com.example

import android.app.Application
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.unit.dp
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
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.CompleteGoogleProfileScreen
import com.example.ui.auth.attemptAutoSignIn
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
  var currentUserId by remember { mutableStateOf(Firebase.auth.currentUser?.uid) }
  var isPreviewMode by remember { mutableStateOf(false) }
  var hasSignedOutManually by remember { mutableStateOf(false) }
  var previewSessionNonce by remember { mutableIntStateOf(0) }
  var pendingAuthCredentials by remember { mutableStateOf<PendingAuthCredentials?>(null) }

  DisposableEffect(Unit) {
    val auth = Firebase.auth
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      currentUserId = firebaseAuth.currentUser?.uid
    }
    auth.addAuthStateListener(listener)
    onDispose {
      auth.removeAuthStateListener(listener)
    }
  }

  var autoUpdateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }

  val context = LocalContext.current
  val credentialManager = remember(context) { CredentialManager.create(context) }

  LaunchedEffect(Unit) {
    if (currentUserId == null && !isPreviewMode && !hasSignedOutManually) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = {
          currentUserId = Firebase.auth.currentUser?.uid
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

  val activeUid = currentUserId
  if (activeUid == null && !isPreviewMode) {
    AuthScreen(
      onAuthSuccess = { pending ->
        hasSignedOutManually = false
        pendingAuthCredentials = pending
        currentUserId = Firebase.auth.currentUser?.uid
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
    key(sessionKey) {
      RentTapAuthenticatedShell(
        currentUserId = sessionKey,
        isPreviewMode = activeUid == null && isPreviewMode,
        pendingAuthCredentials = pendingAuthCredentials,
        onClearPendingAuth = { pendingAuthCredentials = null },
        onSignedOut = {
          hasSignedOutManually = true
          pendingAuthCredentials = null
          isPreviewMode = false
          currentUserId = Firebase.auth.currentUser?.uid
        }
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
  isPreviewMode: Boolean,
  pendingAuthCredentials: PendingAuthCredentials?,
  onClearPendingAuth: () -> Unit,
  onSignedOut: () -> Unit
) {
  val context = LocalContext.current
  val app = context.applicationContext as Application
  val viewModel: RentTapViewModel = viewModel(
    key = currentUserId,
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
  val snackbarHostState = remember { SnackbarHostState() }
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
      snackbarHostState.showSnackbar(msg)
    }
  }

  val successWorkspace = (workspaceUiState as? UiState.Success)?.data
  val needsGoogleOnboarding = successWorkspace != null &&
    !isPreviewMode &&
    isInitialSeedDone &&
    successWorkspace.profile.businessName.isBlank() &&
    pendingAuthCredentials == null

  if (needsGoogleOnboarding && successWorkspace != null) {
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

  val density = LocalDensity.current
  val imeBottomPx = WindowInsets.ime.getBottom(density)
  val navBottomPx = WindowInsets.navigationBars.getBottom(density)
  val bottomBarHeightPx = with(density) { 64.dp.roundToPx() }
  val snackbarImeBottomDp = with(density) {
    val consumedBottomPx = if (showBottomBar) navBottomPx + bottomBarHeightPx else navBottomPx
    (imeBottomPx - consumedBottomPx).coerceAtLeast(0).toDp()
  }

  @OptIn(ExperimentalLayoutApi::class)
  Scaffold(
    containerColor = SurfaceWhite,
    snackbarHost = {
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.padding(bottom = snackbarImeBottomDp)
      )
    },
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
          Text(
            text = state.message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
          )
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
              onRentProduct = {
                navController.navigate("tambah_transaksi") {
                  popUpTo("dashboard") { saveState = true }
                  launchSingleTop = true
                }
              }
            )
          }

          composable(
            route = "tambah_produk?id={id}",
            arguments = listOf(
              navArgument("id") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
              }
            )
          ) { entry ->
            val prodId = entry.arguments?.getString("id")
            TambahProdukScreen(
              workspace = workspace,
              viewModel = viewModel,
              editingProductId = prodId,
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
