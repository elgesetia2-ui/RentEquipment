package com.example.ui.state

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreviewAuthStore
import com.example.data.model.ActiveOperatorSession
import com.example.data.model.AdminAccount
import com.example.data.model.BusinessProfile
import com.example.data.model.CashEntry
import com.example.data.model.Cashbook
import com.example.data.model.Category
import com.example.data.model.Customer
import com.example.data.model.Employee
import com.example.data.model.ExtraFee
import com.example.data.model.PRIMARY_WORKSPACE_ID
import com.example.data.model.PackageComponentItem
import com.example.data.model.PackagePriceItem
import com.example.data.model.PendingAuthCredentials
import com.example.data.model.Product
import com.example.data.model.ProductPackage
import com.example.data.model.Promo
import com.example.data.model.RentalTransaction
import com.example.data.model.RewardTierItem
import com.example.data.model.TransactionItem
import com.example.data.model.computeCustomerCycleAccumulation
import com.example.data.model.hashPasswordSha256
import com.example.data.model.isSamePhone
import com.example.data.model.normalizeEmail
import com.example.data.model.normalizePhoneTo08
import com.example.data.model.normalizePhoneTo62
import com.example.data.model.safeRentUnit
import com.example.data.repository.RentTapRepository
import com.example.ui.components.WIB_TIME_ZONE
import com.example.ui.components.formatReceiptDateDmy
import com.example.ui.components.wibCalendar
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class ChartPoint(
  val label: String,
  val income: Long,
  val rentalCount: Int
)

data class PopularProductStat(
  val productId: String,
  val productName: String,
  val imageKey: String,
  val totalQuantity: Long,
  val totalRevenue: Long
)

data class RentTapWorkspaceState(
  val activeWorkspaceId: String = PRIMARY_WORKSPACE_ID,
  val isWorkspaceOwner: Boolean = true,
  val admins: List<AdminAccount> = emptyList(),
  val activeOperator: ActiveOperatorSession = ActiveOperatorSession(),
  val profile: BusinessProfile = BusinessProfile(),
  val categories: List<Category> = emptyList(),
  val products: List<Product> = emptyList(),
  val packages: List<ProductPackage> = emptyList(),
  val customers: List<Customer> = emptyList(),
  val employees: List<Employee> = emptyList(),
  val promos: List<Promo> = emptyList(),
  val cashbooks: List<Cashbook> = emptyList(),
  val cashEntries: List<CashEntry> = emptyList(),
  val transactions: List<RentalTransaction> = emptyList(),
  val deletedTransactions: List<RentalTransaction> = emptyList()
)

class RentTapViewModel(
  private val repository: RentTapRepository?,
  val currentUserId: String,
  val isPreviewMode: Boolean = false,
  private val appContext: Context? = null
) : ViewModel() {

  private val _messages = MutableSharedFlow<String>(
    extraBufferCapacity = 16,
    onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST
  )
  val messages = _messages.asSharedFlow()

  private val _pendingDraftItems = MutableStateFlow<List<TransactionItem>>(emptyList())
  val pendingDraftItems: StateFlow<List<TransactionItem>> = _pendingDraftItems

  private val _activeOperator = MutableStateFlow(ActiveOperatorSession())
  private val _previewAdmins = MutableStateFlow(
    if (isPreviewMode) {
      appContext?.let { PreviewAuthStore.loadAdmins(it) } ?: PreviewAuthStore.defaultAdmins()
    } else emptyList()
  )
  private val _previewWorkspace = MutableStateFlow(
    if (isPreviewMode) {
      val base = buildPreviewInitialWorkspace()
      if (appContext != null) {
        base.copy(
          profile = PreviewAuthStore.applyProfileOverrides(appContext, base.profile),
          employees = PreviewAuthStore.loadEmployees(appContext)
        )
      } else {
        base
      }
    } else RentTapWorkspaceState()
  )
  private var lastProcessedAuthKey: String? = null

  private fun updateActivePreviewWorkspace(transform: (RentTapWorkspaceState) -> RentTapWorkspaceState) {
    _previewWorkspace.update(transform)
  }

  private fun currentPreviewSnapshot(): RentTapWorkspaceState = _previewWorkspace.value

  fun setPendingDraftItems(items: List<TransactionItem>) {
    _pendingDraftItems.value = items
  }

  fun consumePendingDraftItems(): List<TransactionItem> {
    val current = _pendingDraftItems.value
    if (current.isNotEmpty()) _pendingDraftItems.value = emptyList()
    return current
  }

  private val _isInitialSeedDone = MutableStateFlow(isPreviewMode || repository == null)
  val isInitialSeedDone: StateFlow<Boolean> = _isInitialSeedDone

  private val _isWorkspaceOwner = MutableStateFlow(true)
  private val _bootstrapError = MutableStateFlow<String?>(null)

  private var initialSeedJob: Job? = null

  private fun <T> Flow<T>.toUiState(tagName: String, fallbackError: String): StateFlow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
      .retryWhen { error, attempt ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        val code = firestoreError?.code
        val isTransient = code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
          code == FirebaseFirestoreException.Code.UNAVAILABLE
        val stillSignedInAsOwner = repository?.currentAuthUid() == currentUserId
        if (attempt < 3L && isTransient && stillSignedInAsOwner) {
          Log.w(TAG, "Retrying $tagName after transient Firestore error ($code), attempt=${attempt + 1}")
          repository?.ensureAuthTokenReady(forceRefresh = true)
          delay(350L * (attempt + 1L))
          true
        } else {
          false
        }
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (repository != null && repository.currentAuthUid() != currentUserId) {
          // Sign-out/user-switch in progress; avoid flashing PERMISSION_DENIED error during unmount.
          return@catch
        }
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $tagName", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
      )

  @OptIn(ExperimentalCoroutinesApi::class)
  val workspaceState: StateFlow<UiState<RentTapWorkspaceState>> = if (isPreviewMode || repository == null) {
    combine(
      _previewWorkspace,
      _previewAdmins,
      _activeOperator
    ) { current, admins, operator ->
      UiState.Success(
        current.copy(
          activeWorkspaceId = PRIMARY_WORKSPACE_ID,
          admins = admins,
          activeOperator = operator
        )
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UiState.Success(currentPreviewSnapshot())
    )
  } else {
    _isInitialSeedDone
      .combine(_bootstrapError) { seeded, bootErr -> seeded to bootErr }
      .filter { (seeded, bootErr) -> seeded || bootErr != null }
      .take(1)
      .flatMapLatest { (seeded, bootErr) ->
        if (!seeded && bootErr != null) {
          flow<RentTapWorkspaceState> { throw IllegalStateException(bootErr) }
        } else {
          combine(
            combine(
              repository.observeBusinessProfile(),
              repository.observeCategories(),
              repository.observeProducts(),
              repository.observePackages(),
              repository.observeCustomers()
            ) { profile, categories, products, packages, customers ->
              RentTapWorkspaceState(
                profile = profile,
                categories = categories,
                products = products,
                packages = packages,
                customers = customers
              )
            },
            combine(
              repository.observeEmployees(),
              repository.observePromos(),
              repository.observeCashbooks(),
              repository.observeCashEntries(),
              repository.observeTransactions()
            ) { employees, promos, cashbooks, cashEntries, transactions ->
              Triple(employees, promos, Triple(cashbooks, cashEntries, transactions))
            },
            combine(
              repository.observeAdmins(),
              _activeOperator,
              _isWorkspaceOwner
            ) { admins, operator, isOwner ->
              Triple(admins, operator, isOwner)
            }
          ) { firstHalf, secondHalf, meta ->
            val allTransactions = secondHalf.third.third
            val employeesList = secondHalf.first
            val adminsList = meta.first
            val rawOperator = meta.second
            val isOwner = meta.third
            val currentOperator = if (rawOperator.employeeId.isNotBlank()) {
              val matchedEmp = employeesList.find { it.id == rawOperator.employeeId }
              if (matchedEmp == null || !matchedEmp.active) {
                if (!isOwner) {
                  throw IllegalStateException("Akun karyawan Anda (${rawOperator.displayName}) dinonaktifkan atau dihapus oleh Pemilik usaha.")
                } else {
                  rawOperator.copy(workspaceId = PRIMARY_WORKSPACE_ID)
                }
              } else {
                rawOperator.copy(
                  isAdmin = false,
                  displayName = matchedEmp.name.ifBlank { rawOperator.displayName },
                  email = matchedEmp.email,
                  phone = matchedEmp.phone,
                  roleLabel = matchedEmp.role.ifBlank { "Kasir" },
                  workspaceId = PRIMARY_WORKSPACE_ID,
                  employeeId = matchedEmp.id,
                  permissions = matchedEmp.permissions.toSet()
                )
              }
            } else if (rawOperator.isAdmin && rawOperator.email.isBlank() && adminsList.isNotEmpty()) {
              val primaryAdmin = adminsList.first()
              rawOperator.copy(
                displayName = primaryAdmin.name.ifBlank { rawOperator.displayName },
                email = primaryAdmin.email,
                phone = primaryAdmin.phone,
                workspaceId = PRIMARY_WORKSPACE_ID
              )
            } else {
              rawOperator.copy(workspaceId = PRIMARY_WORKSPACE_ID)
            }
            firstHalf.copy(
              activeWorkspaceId = PRIMARY_WORKSPACE_ID,
              isWorkspaceOwner = isOwner,
              admins = adminsList,
              activeOperator = currentOperator,
              employees = employeesList,
              promos = secondHalf.second,
              cashbooks = secondHalf.third.first,
              cashEntries = secondHalf.third.second,
              transactions = allTransactions.filter { !it.deleted },
              deletedTransactions = allTransactions
                .filter { it.deleted }
                .sortedByDescending { if (it.deletedAtMillis > 0L) it.deletedAtMillis else it.startMillis }
            )
          }
        }
      }.toUiState("workspace", "Gagal memuat data usaha")
  }

  init {
    if (!isPreviewMode && repository != null) {
      initialSeedJob = viewModelScope.launch {
        repository.ensureInitialWorkspaceSeeded()
          .onSuccess { bootstrap ->
            _isWorkspaceOwner.value = bootstrap.isWorkspaceOwner
            if (!bootstrap.isWorkspaceOwner && bootstrap.linkedEmployee != null) {
              val emp = bootstrap.linkedEmployee
              _activeOperator.value = ActiveOperatorSession(
                isAdmin = false,
                displayName = emp.name,
                email = emp.email,
                phone = emp.phone,
                roleLabel = emp.role.ifBlank { "Kasir" },
                workspaceId = PRIMARY_WORKSPACE_ID,
                employeeId = emp.id,
                permissions = emp.permissions.toSet()
              )
            } else {
              _activeOperator.value = ActiveOperatorSession(
                isAdmin = true,
                displayName = "Admin / Pemilik",
                workspaceId = PRIMARY_WORKSPACE_ID
              )
            }
            _isInitialSeedDone.value = true
          }
          .onFailure { err ->
            val msg = err.localizedMessage ?: "Gagal menyiapkan data awal"
            _bootstrapError.value = msg
            _messages.tryEmit(msg)
          }
      }
    }
  }

  fun emitMessage(message: String) {
    _messages.tryEmit(message)
  }

  fun processPendingAuth(pending: PendingAuthCredentials?, onDone: () -> Unit = {}) {
    if (pending == null) return
    val key = "${pending.isRegister}|${pending.adminName}|${pending.identifier}|${pending.email}|${pending.phone}|${pending.businessName}|${pending.city}|${pending.address}|${pending.businessPhone}|${pending.defaultRentalUnit}|${pending.password.hashCode()}"
    if (lastProcessedAuthKey == key) return
    lastProcessedAuthKey = key

    viewModelScope.launch {
      initialSeedJob?.join()
      if (pending.isRegister) {
        registerOrUpdateAdminAccount(
          name = pending.adminName.ifBlank { "Admin / Pemilik" },
          rawEmail = pending.email,
          rawPhone = pending.phone,
          rawPassword = pending.password,
          businessName = pending.businessName,
          city = pending.city,
          address = pending.address,
          businessPhone = pending.businessPhone,
          defaultRentalUnit = pending.defaultRentalUnit,
          adminIdToUpdate = "primary_admin"
        ) { ok, msg ->
          if (!ok) _messages.tryEmit(msg)
          else _messages.tryEmit("Akun Admin & usaha \"${pending.businessName.ifBlank { "Usaha Utama" }}\" siap digunakan")
          onDone()
        }
      } else if (pending.identifier.isNotBlank() && pending.password.isNotBlank()) {
        loginOperator(pending.identifier, pending.password) { ok, msg ->
          if (!ok) _messages.tryEmit(msg)
          onDone()
        }
      } else {
        onDone()
      }
    }
  }

  private fun checkPreviewUniqueContact(
    rawPhone: String,
    rawEmail: String,
    excludeAdminId: String? = null,
    excludeEmployeeId: String? = null
  ): String? {
    val normPhone = normalizePhoneTo08(rawPhone)
    val normEmail = normalizeEmail(rawEmail)
    if (normPhone.isBlank() && normEmail.isBlank()) return null

    for (admin in _previewAdmins.value) {
      if (!excludeAdminId.isNullOrBlank() && admin.id == excludeAdminId) continue
      if (normPhone.isNotBlank() && normalizePhoneTo08(admin.phone) == normPhone) {
        return "No. HP $normPhone sudah terdaftar pada akun Admin (${admin.name.ifBlank { "Pemilik" }})."
      }
      if (normEmail.isNotBlank() && normalizeEmail(admin.email) == normEmail) {
        return "Email $normEmail sudah terdaftar pada akun Admin (${admin.name.ifBlank { "Pemilik" }})."
      }
    }

    for (emp in _previewWorkspace.value.employees) {
      if (!excludeEmployeeId.isNullOrBlank() && emp.id == excludeEmployeeId) continue
      if (normPhone.isNotBlank() && normalizePhoneTo08(emp.phone) == normPhone) {
        return "No. HP $normPhone sudah dipakai oleh karyawan ${emp.name}."
      }
      if (normEmail.isNotBlank() && normalizeEmail(emp.email) == normEmail) {
        return "Email $normEmail sudah dipakai oleh karyawan ${emp.name}."
      }
    }
    return null
  }

  fun validateEmployeeContactUnique(
    rawPhone: String,
    rawEmail: String,
    excludeEmployeeId: String?,
    onResult: (Boolean, String?) -> Unit
  ) {
    val normPhone = normalizePhoneTo08(rawPhone)
    val normEmail = normalizeEmail(rawEmail)
    if (normPhone.isBlank()) {
      onResult(false, "No. handphone wajib diisi dengan format yang valid.")
      return
    }
    if (isPreviewMode || repository == null) {
      val conflict = checkPreviewUniqueContact(
        rawPhone = normPhone,
        rawEmail = normEmail,
        excludeEmployeeId = excludeEmployeeId
      )
      onResult(conflict == null, conflict)
      return
    }
    viewModelScope.launch {
      repository.validateUniqueContact(
        rawPhone = normPhone,
        rawEmail = normEmail,
        excludeEmployeeId = excludeEmployeeId
      )
        .onSuccess { onResult(true, null) }
        .onFailure { err -> onResult(false, err.localizedMessage ?: "No. HP atau Email sudah terdaftar.") }
    }
  }

  fun registerOrUpdateAdminAccount(
    name: String,
    rawEmail: String,
    rawPhone: String,
    rawPassword: String,
    businessName: String = "",
    city: String = "",
    address: String = "",
    businessPhone: String? = null,
    defaultRentalUnit: String = "",
    adminIdToUpdate: String? = null,
    onResult: (Boolean, String) -> Unit = { _, _ -> }
  ) {
    val cleanEmail = normalizeEmail(rawEmail)
    val cleanPhone = normalizePhoneTo08(rawPhone)
    if (cleanEmail.isBlank() && cleanPhone.isBlank()) {
      onResult(false, "Email atau No. HP wajib diisi.")
      return
    }
    if (rawPassword.isNotBlank() && rawPassword.length < 6) {
      onResult(false, "Password admin minimal 6 karakter.")
      return
    }
    if (isPreviewMode || repository == null) {
      val targetId = adminIdToUpdate?.takeIf { it.isNotBlank() } ?: "primary_admin"
      val conflict = checkPreviewUniqueContact(
        rawPhone = cleanPhone,
        rawEmail = cleanEmail,
        excludeAdminId = targetId
      )
      if (conflict != null) {
        onResult(false, conflict)
        return
      }
      val existing = _previewAdmins.value.find { it.id == targetId }
      val finalHash = if (rawPassword.isNotBlank()) hashPasswordSha256(rawPassword) else existing?.passwordHash.orEmpty()
      val updatedAdmin = AdminAccount(
        id = targetId,
        userId = currentUserId,
        name = name.trim().ifBlank { existing?.name.orEmpty().ifBlank { "Admin / Pemilik" } },
        email = cleanEmail.ifBlank { if (businessName.isNotBlank()) "" else existing?.email.orEmpty() },
        phone = cleanPhone,
        passwordHash = finalHash,
        primaryWorkspaceId = PRIMARY_WORKSPACE_ID
      )
      _previewAdmins.update { list ->
        if (list.any { it.id == targetId }) list.map { if (it.id == targetId) updatedAdmin else it }
        else list + updatedAdmin
      }
      _previewWorkspace.update { ws ->
        ws.copy(
          profile = ws.profile.copy(
            ownerAdminId = targetId,
            businessName = if (businessName.isNotBlank()) businessName.trim() else ws.profile.businessName,
            city = if (city.isNotBlank()) city.trim() else ws.profile.city,
            address = if (address.isNotBlank()) address.trim() else ws.profile.address,
            defaultRentalUnit = if (defaultRentalUnit.isNotBlank()) safeRentUnit(defaultRentalUnit) else ws.profile.defaultRentalUnit,
            ownerEmail = if (businessName.isNotBlank()) cleanEmail else cleanEmail.ifBlank { ws.profile.ownerEmail },
            ownerName = updatedAdmin.name,
            phone = if (businessPhone != null) {
              businessPhone.trim().take(30)
            } else if (businessName.isNotBlank()) {
              cleanPhone
            } else {
              ws.profile.phone.ifBlank { cleanPhone }
            }
          )
        )
      }
      appContext?.let { ctx ->
        PreviewAuthStore.saveAdmins(ctx, _previewAdmins.value)
        PreviewAuthStore.saveProfile(ctx, _previewWorkspace.value.profile)
      }
      _activeOperator.value = ActiveOperatorSession(
        isAdmin = true,
        displayName = updatedAdmin.name,
        email = updatedAdmin.email,
        phone = updatedAdmin.phone,
        roleLabel = "Admin",
        workspaceId = PRIMARY_WORKSPACE_ID
      )
      onResult(true, "Akun Admin berhasil diperbarui")
      return
    }
    viewModelScope.launch {
      repository.registerOrUpdateAdminAccount(
        name = name,
        rawEmail = cleanEmail,
        rawPhone = cleanPhone,
        rawPassword = rawPassword,
        businessName = businessName,
        city = city,
        address = address,
        businessPhone = businessPhone,
        defaultRentalUnit = defaultRentalUnit,
        adminIdToUpdate = adminIdToUpdate
      )
        .onSuccess { saved ->
          _activeOperator.value = ActiveOperatorSession(
            isAdmin = true,
            displayName = saved.name,
            email = saved.email,
            phone = saved.phone,
            roleLabel = "Admin",
            workspaceId = PRIMARY_WORKSPACE_ID
          )
          onResult(true, "Akun Admin berhasil diperbarui")
        }
        .onFailure { err ->
          onResult(false, err.localizedMessage ?: "Gagal menyimpan akun Admin")
        }
    }
  }

  /**
   * Alur Login Otomatis (Single Usaha):
   * 1) Cek daftar Admin -> cocokkan Email / No. HP (08...) + Password.
   * 2) Jika bukan Admin, cek daftar Karyawan pada usaha ini.
   */
  fun loginOperator(
    identifier: String,
    password: String,
    onResult: (Boolean, String) -> Unit
  ) {
    val rawId = identifier.trim()
    if (rawId.isBlank() || password.isBlank()) {
      onResult(false, "Email / No. HP dan password wajib diisi.")
      return
    }
    if (isPreviewMode || repository == null) {
      val isEmail = rawId.contains("@")
      val normEmail = if (isEmail) normalizeEmail(rawId) else ""
      val normPhone = if (!isEmail) normalizePhoneTo08(rawId) else ""
      val pwHash = hashPasswordSha256(password)
      val bizName = _previewWorkspace.value.profile.businessName.ifBlank { "Usaha Utama" }

      // Shortcut & deteksi Akun Preview Admin
      if ((rawId.equals("admin", ignoreCase = true) ||
           normEmail == "admin@rentcamp.local" ||
           normPhone == "081234567890") &&
          (password == "123456" || password == "admin123")) {
        val admin = _previewAdmins.value.firstOrNull() ?: PreviewAuthStore.defaultAdmins().first()
        _activeOperator.value = ActiveOperatorSession(
          isAdmin = true,
          displayName = admin.name.ifBlank { "Admin / Pemilik" },
          email = admin.email.ifBlank { "admin@rentcamp.local" },
          phone = admin.phone.ifBlank { "081234567890" },
          roleLabel = "Admin",
          workspaceId = PRIMARY_WORKSPACE_ID
        )
        _messages.tryEmit("Masuk sebagai Admin Preview")
        onResult(true, "Masuk sebagai Admin Preview")
        return
      }

      // Langkah 1: Deteksi Admin
      val matchedAdmin = _previewAdmins.value.find { admin ->
        val matchesContact = if (isEmail) {
          normalizeEmail(admin.email) == normEmail
        } else {
          normPhone.isNotBlank() && normalizePhoneTo08(admin.phone) == normPhone
        }
        matchesContact && admin.passwordHash.isNotBlank() && admin.passwordHash == pwHash
      }
      if (matchedAdmin != null) {
        _activeOperator.value = ActiveOperatorSession(
          isAdmin = true,
          displayName = matchedAdmin.name.ifBlank { "Admin / Pemilik" },
          email = matchedAdmin.email,
          phone = matchedAdmin.phone,
          roleLabel = "Admin",
          workspaceId = PRIMARY_WORKSPACE_ID
        )
        _messages.tryEmit("Masuk sebagai Admin ke $bizName")
        onResult(true, "Masuk sebagai Admin ke $bizName")
        return
      }

      // Langkah 2: Deteksi Karyawan
      val matchedEmp = _previewWorkspace.value.employees.find { emp ->
        val matchesContact = if (isEmail) {
          normalizeEmail(emp.email) == normEmail
        } else {
          normPhone.isNotBlank() && normalizePhoneTo08(emp.phone) == normPhone
        }
        matchesContact && emp.accessCodeHash.isNotBlank() && emp.accessCodeHash == pwHash
      }
      if (matchedEmp != null) {
        if (!matchedEmp.active) {
          onResult(false, "Akun karyawan \"${matchedEmp.name}\" sedang nonaktif. Hubungi Admin.")
          return
        }
        _activeOperator.value = ActiveOperatorSession(
          isAdmin = false,
          displayName = matchedEmp.name,
          email = matchedEmp.email,
          phone = matchedEmp.phone,
          roleLabel = matchedEmp.role.ifBlank { "Kasir" },
          workspaceId = PRIMARY_WORKSPACE_ID,
          employeeId = matchedEmp.id,
          permissions = matchedEmp.permissions.toSet()
        )
        _messages.tryEmit("Login Karyawan (${matchedEmp.name}) • $bizName")
        onResult(true, "Login Karyawan (${matchedEmp.name}) • $bizName")
        return
      }

      onResult(false, "Email / No. HP atau password tidak cocok dengan akun Admin maupun Karyawan.")
      return
    }

    viewModelScope.launch {
      repository.resolveAutoLogin(rawId, password)
        .onSuccess { session ->
          _activeOperator.value = session
          val label = if (session.isAdmin) "Admin" else "${session.roleLabel} (${session.displayName})"
          val bizName = (workspaceState.value as? UiState.Success)?.data?.profile?.businessName?.ifBlank { "Usaha" } ?: "Usaha"
          val msg = "Terdeteksi $label • Masuk ke $bizName"
          _messages.tryEmit(msg)
          onResult(true, msg)
        }
        .onFailure { err ->
          onResult(false, err.localizedMessage ?: "Gagal login.")
        }
    }
  }

  @Suppress("UNCHECKED_CAST")
  fun updateProfile(fields: Map<String, Any>, successMsg: String = "Pengaturan disimpan") {
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws ->
        var p = ws.profile
        fields["ownerEmail"]?.let { p = p.copy(ownerEmail = it as String) }
        fields["ownerName"]?.let { p = p.copy(ownerName = it as String) }
        fields["businessName"]?.let { p = p.copy(businessName = it as String) }
        fields["businessCategory"]?.let { p = p.copy(businessCategory = it as String) }
        fields["phone"]?.let { p = p.copy(phone = it as String) }
        fields["city"]?.let { p = p.copy(city = it as String) }
        fields["address"]?.let { p = p.copy(address = it as String) }
        fields["defaultRentalUnit"]?.let { p = p.copy(defaultRentalUnit = it as String) }
        fields["cashbookRequired"]?.let { p = p.copy(cashbookRequired = it as Boolean) }
        fields["defaultCashbookId"]?.let { p = p.copy(defaultCashbookId = it as String) }
        fields["qrisUri"]?.let { p = p.copy(qrisUri = it as String) }
        fields["qrisName"]?.let { p = p.copy(qrisName = it as String) }
        fields["businessLogoUri"]?.let { p = p.copy(businessLogoUri = it as String) }
        fields["receiptBannerUri"]?.let { p = p.copy(receiptBannerUri = it as String) }
        fields["activePaymentMethods"]?.let { p = p.copy(activePaymentMethods = it as List<String>) }
        fields["receiptNote"]?.let { p = p.copy(receiptNote = it as String) }
        fields["receiptFooterMessage"]?.let { p = p.copy(receiptFooterMessage = it as String) }
        fields["receiptHideLogo"]?.let { p = p.copy(receiptHideLogo = it as Boolean) }
        fields["receiptHideBusinessName"]?.let { p = p.copy(receiptHideBusinessName = it as Boolean) }
        fields["receiptHideAddress"]?.let { p = p.copy(receiptHideAddress = it as Boolean) }
        fields["receiptHideCashier"]?.let { p = p.copy(receiptHideCashier = it as Boolean) }
        fields["receiptHideCustomerName"]?.let { p = p.copy(receiptHideCustomerName = it as Boolean) }
        fields["receiptShowCustomerPhone"]?.let { p = p.copy(receiptShowCustomerPhone = it as Boolean) }
        fields["receiptLanguage"]?.let { p = p.copy(receiptLanguage = it as String) }
        fields["receiptNumberFormat"]?.let { p = p.copy(receiptNumberFormat = it as String) }
        fields["invoiceLogoUri"]?.let { p = p.copy(invoiceLogoUri = it as String) }
        fields["invoiceSignatureUri"]?.let { p = p.copy(invoiceSignatureUri = it as String) }
        fields["invoiceNote"]?.let { p = p.copy(invoiceNote = it as String) }
        fields["invoiceHideLogo"]?.let { p = p.copy(invoiceHideLogo = it as Boolean) }
        fields["invoiceHideBusinessName"]?.let { p = p.copy(invoiceHideBusinessName = it as Boolean) }
        fields["invoiceHideAddress"]?.let { p = p.copy(invoiceHideAddress = it as Boolean) }
        fields["invoiceHideCustomerName"]?.let { p = p.copy(invoiceHideCustomerName = it as Boolean) }
        fields["invoiceShowCustomerPhone"]?.let { p = p.copy(invoiceShowCustomerPhone = it as Boolean) }
        fields["invoiceShowPaidStamp"]?.let { p = p.copy(invoiceShowPaidStamp = it as Boolean) }
        fields["printerName"]?.let { p = p.copy(printerName = it as String) }
        fields["printerPaperWidth"]?.let { p = p.copy(printerPaperWidth = it as String) }
        fields["pointsEnabled"]?.let { p = p.copy(pointsEnabled = it as Boolean) }
        fields["pointsPerRupiah"]?.let { p = p.copy(pointsPerRupiah = (it as Number).toLong()) }
        fields["pointsMinRedeem"]?.let { p = p.copy(pointsMinRedeem = (it as Number).toLong()) }
        fields["pointsValidityDays"]?.let { p = p.copy(pointsValidityDays = (it as Number).toLong()) }
        fields["bankAccounts"]?.let { raw ->
          val list = (raw as? List<*>)?.mapNotNull { item ->
            when (item) {
              is com.example.data.model.BankAccount -> item
              is Map<*, *> -> com.example.data.model.BankAccount(
                id = item["id"] as? String ?: "",
                bankName = item["bankName"] as? String ?: "",
                accountNumber = item["accountNumber"] as? String ?: "",
                accountHolder = item["accountHolder"] as? String ?: ""
              )
              else -> null
            }
          } ?: p.bankAccounts
          p = p.copy(bankAccounts = list)
        }
        fields["walletAccounts"]?.let { raw ->
          val list = (raw as? List<*>)?.mapNotNull { item ->
            when (item) {
              is com.example.data.model.EWalletAccount -> item
              is Map<*, *> -> com.example.data.model.EWalletAccount(
                id = item["id"] as? String ?: "",
                walletName = item["walletName"] as? String ?: "",
                accountNumber = item["accountNumber"] as? String ?: "",
                accountHolder = item["accountHolder"] as? String ?: ""
              )
              else -> null
            }
          } ?: p.walletAccounts
          p = p.copy(walletAccounts = list)
        }
        fields["rewardTiers"]?.let { raw ->
          val list = (raw as? List<*>)?.mapNotNull { item ->
            when (item) {
              is com.example.data.model.RewardTierItem -> item
              is Map<*, *> -> com.example.data.model.RewardTierItem(
                tierLevel = (item["tierLevel"] as? Number)?.toInt() ?: 1,
                threshold = (item["threshold"] as? Number)?.toLong() ?: 500_000L,
                bonusAmount = (item["bonusAmount"] as? Number)?.toLong() ?: 30_000L,
                expiryDays = (item["expiryDays"] as? Number)?.toLong() ?: 90L
              )
              else -> null
            }
          } ?: p.rewardTiers
          p = p.copy(rewardTiers = list)
        }
        fields["receiptCustomPrefix"]?.let { p = p.copy(receiptCustomPrefix = it as String) }
        fields["operatingHours"]?.let { p = p.copy(operatingHours = it as String) }
        fields["reminderHoursBefore"]?.let { p = p.copy(reminderHoursBefore = (it as Number).toLong()) }
        fields["reminderMessage"]?.let { p = p.copy(reminderMessage = it as String) }
        ws.copy(profile = p)
      }
      appContext?.let { PreviewAuthStore.saveProfile(it, _previewWorkspace.value.profile) }
      _messages.tryEmit(successMsg)
      return
    }
    viewModelScope.launch {
      repository.updateBusinessProfile(fields)
        .onSuccess { _messages.tryEmit(successMsg) }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menyimpan pengaturan") }
    }
  }

  fun saveCategory(id: String?, name: String, onDone: () -> Unit = {}) {
    if (isPreviewMode || repository == null) {
      val clean = name.trim()
      if (clean.isBlank()) return
      updateActivePreviewWorkspace { ws ->
        val oldName = if (!id.isNullOrBlank()) {
          ws.categories.find { it.id == id }?.name?.trim().orEmpty()
        } else ""
        val updatedCategories = if (id.isNullOrBlank()) {
          ws.categories + Category(id = UUID.randomUUID().toString(), userId = currentUserId, name = clean)
        } else {
          ws.categories.map { if (it.id == id) it.copy(name = clean) else it }
        }
        val updatedProducts = if (!id.isNullOrBlank()) {
          ws.products.map { prod ->
            val matchesId = prod.categoryId == id
            val matchesLegacyName = prod.categoryId.isBlank() && oldName.isNotBlank() &&
              prod.categoryName.equals(oldName, ignoreCase = true)
            if (matchesId || matchesLegacyName) {
              prod.copy(categoryId = id, categoryName = clean)
            } else {
              prod
            }
          }
        } else {
          ws.products
        }
        ws.copy(
          categories = updatedCategories.sortedBy { it.name.lowercase() },
          products = updatedProducts
        )
      }
      _messages.tryEmit(if (id.isNullOrBlank()) "Kategori ditambahkan" else "Kategori diperbarui")
      onDone()
      return
    }
    viewModelScope.launch {
      repository.saveCategory(id, name)
        .onSuccess {
          _messages.tryEmit(if (id.isNullOrBlank()) "Kategori ditambahkan" else "Kategori diperbarui")
          onDone()
        }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menyimpan kategori") }
    }
  }

  fun deleteCategory(id: String) {
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws -> ws.copy(categories = ws.categories.filterNot { it.id == id }) }
      _messages.tryEmit("Kategori dihapus")
      return
    }
    viewModelScope.launch {
      repository.deleteCategory(id)
        .onSuccess { _messages.tryEmit("Kategori dihapus") }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menghapus kategori") }
    }
  }

  fun saveProduct(
    product: Product,
    successMessage: String? = null,
    onDone: () -> Unit = {}
  ) {
    val doneMessage = successMessage ?: if (product.id.isBlank()) "Produk ditambahkan" else "Produk diperbarui"
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws ->
        val item = if (product.id.isBlank()) {
          product.copy(id = UUID.randomUUID().toString(), userId = currentUserId)
        } else {
          product
        }
        val updated = if (product.id.isBlank()) {
          ws.products + item
        } else {
          ws.products.map { if (it.id == item.id) item else it }
        }
        ws.copy(products = updated.sortedBy { it.name.lowercase() })
      }
      _messages.tryEmit(doneMessage)
      onDone()
      return
    }
    viewModelScope.launch {
      repository.saveProduct(product)
        .onSuccess {
          _messages.tryEmit(doneMessage)
          onDone()
        }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menyimpan produk") }
    }
  }

  fun deleteProduct(id: String, onDone: () -> Unit = {}) {
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws -> ws.copy(products = ws.products.filterNot { it.id == id }) }
      _messages.tryEmit("Produk dihapus")
      onDone()
      return
    }
    viewModelScope.launch {
      repository.deleteProduct(id)
        .onSuccess {
          _messages.tryEmit("Produk dihapus")
          onDone()
        }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menghapus produk") }
    }
  }

  fun savePackage(pkg: ProductPackage, onDone: () -> Unit = {}) {
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws ->
        val item = if (pkg.id.isBlank()) pkg.copy(id = UUID.randomUUID().toString(), userId = currentUserId) else pkg
        val updated = if (pkg.id.isBlank()) ws.packages + item else ws.packages.map { if (it.id == item.id) item else it }
        ws.copy(packages = updated.sortedBy { it.name.lowercase() })
      }
      _messages.tryEmit("Paket produk disimpan")
      onDone()
      return
    }
    viewModelScope.launch {
      repository.savePackage(pkg)
        .onSuccess {
          _messages.tryEmit("Paket produk disimpan")
          onDone()
        }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menyimpan paket") }
    }
  }

  fun deletePackage(id: String) {
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws -> ws.copy(packages = ws.packages.filterNot { it.id == id }) }
      _messages.tryEmit("Paket produk dihapus")
      return
    }
    viewModelScope.launch {
      repository.deletePackage(id)
        .onSuccess { _messages.tryEmit("Paket produk dihapus") }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menghapus paket") }
    }
  }

  fun saveCustomer(
    customer: Customer,
    successMessage: String = "Pelanggan disimpan",
    onSaved: (Customer) -> Unit = {}
  ) {
    val cleanName = customer.name.trim().take(100)
    val cleanPhone = normalizePhoneTo62(customer.phone).take(30)
    if (cleanName.isBlank() || cleanPhone.isBlank()) {
      _messages.tryEmit("Nama dan no. handphone wajib diisi")
      return
    }
    val sanitized = customer.copy(name = cleanName, phone = cleanPhone)
    if (isPreviewMode || repository == null) {
      val currentWs = currentPreviewSnapshot()
      val duplicate = currentWs.customers.firstOrNull {
        it.id != sanitized.id && isSamePhone(it.phone, cleanPhone)
      }
      if (duplicate != null) {
        _messages.tryEmit("No. HP sudah terdaftar atas nama \"${duplicate.name}\".")
        return
      }
      val item = if (sanitized.id.isBlank()) {
        sanitized.copy(id = UUID.randomUUID().toString(), userId = currentUserId)
      } else {
        sanitized
      }
      updateActivePreviewWorkspace { ws ->
        val oldCustomer = if (sanitized.id.isNotBlank()) ws.customers.find { it.id == item.id } else null
        val updatedTransactions = if (
          oldCustomer != null &&
          oldCustomer.phone.isNotBlank() &&
          !isSamePhone(oldCustomer.phone, cleanPhone)
        ) {
          ws.transactions.map { trx ->
            if (trx.customerId.isBlank() && isSamePhone(trx.customerPhone, oldCustomer.phone)) {
              trx.copy(customerId = item.id)
            } else {
              trx
            }
          }
        } else {
          ws.transactions
        }
        val finalItem = if (oldCustomer != null) {
          val recomputedAccum = computeCustomerCycleAccumulation(item, updatedTransactions)
          item.copy(rewardAccumulation = maxOf(item.rewardAccumulation, recomputedAccum))
        } else {
          item
        }
        val updated = if (sanitized.id.isBlank()) {
          ws.customers + finalItem
        } else {
          ws.customers.map { if (it.id == finalItem.id) finalItem else it }
        }
        ws.copy(
          customers = updated.sortedBy { it.name.lowercase() },
          transactions = updatedTransactions
        )
      }
      _messages.tryEmit(successMessage)
      onSaved(item)
      return
    }
    viewModelScope.launch {
      repository.saveCustomer(sanitized)
        .onSuccess { saved ->
          _messages.tryEmit(successMessage)
          onSaved(saved)
        }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menyimpan pelanggan") }
    }
  }

  fun deleteCustomer(id: String) {
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws -> ws.copy(customers = ws.customers.filterNot { it.id == id }) }
      _messages.tryEmit("Pelanggan dihapus")
      return
    }
    viewModelScope.launch {
      repository.deleteCustomer(id)
        .onSuccess { _messages.tryEmit("Pelanggan dihapus") }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menghapus pelanggan") }
    }
  }

  fun saveEmployee(employee: Employee, onDone: () -> Unit = {}) {
    val normPhone = normalizePhoneTo08(employee.phone)
    val normEmail = normalizeEmail(employee.email)
    val sanitized = employee.copy(
      phone = normPhone,
      email = normEmail
    )
    if (isPreviewMode || repository == null) {
      val wsId = PRIMARY_WORKSPACE_ID
      val conflict = checkPreviewUniqueContact(
        rawPhone = normPhone,
        rawEmail = normEmail,
        excludeEmployeeId = sanitized.id.ifBlank { null }
      )
      if (conflict != null) {
        _messages.tryEmit(conflict)
        return
      }
      val item = if (sanitized.id.isBlank()) {
        sanitized.copy(id = UUID.randomUUID().toString(), userId = currentUserId, workspaceId = wsId)
      } else {
        sanitized.copy(workspaceId = wsId)
      }
      updateActivePreviewWorkspace { ws ->
        val updated = if (sanitized.id.isBlank()) ws.employees + item else ws.employees.map { if (it.id == item.id) item else it }
        ws.copy(employees = updated.sortedBy { it.name.lowercase() })
      }
      appContext?.let { PreviewAuthStore.saveEmployees(it, _previewWorkspace.value.employees) }
      _messages.tryEmit("Karyawan disimpan")
      onDone()
      return
    }
    viewModelScope.launch {
      repository.saveEmployee(sanitized)
        .onSuccess {
          _messages.tryEmit("Karyawan disimpan")
          onDone()
        }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menyimpan karyawan") }
    }
  }

  fun deleteEmployee(id: String) {
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws -> ws.copy(employees = ws.employees.filterNot { it.id == id }) }
      appContext?.let { PreviewAuthStore.saveEmployees(it, _previewWorkspace.value.employees) }
      _messages.tryEmit("Karyawan dihapus")
      return
    }
    viewModelScope.launch {
      repository.deleteEmployee(id)
        .onSuccess { _messages.tryEmit("Karyawan dihapus") }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menghapus karyawan") }
    }
  }

  fun savePromo(promo: Promo, onDone: () -> Unit = {}) {
    if (isPreviewMode || repository == null) {
      val item = if (promo.id.isBlank()) promo.copy(id = UUID.randomUUID().toString(), userId = currentUserId) else promo
      updateActivePreviewWorkspace { ws ->
        val updated = if (promo.id.isBlank()) ws.promos + item else ws.promos.map { if (it.id == item.id) item else it }
        ws.copy(promos = updated.sortedBy { it.code.lowercase() })
      }
      _messages.tryEmit("Promo disimpan")
      onDone()
      return
    }
    viewModelScope.launch {
      repository.savePromo(promo)
        .onSuccess {
          _messages.tryEmit("Promo disimpan")
          onDone()
        }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menyimpan promo") }
    }
  }

  fun deletePromo(id: String) {
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws -> ws.copy(promos = ws.promos.filterNot { it.id == id }) }
      _messages.tryEmit("Promo dihapus")
      return
    }
    viewModelScope.launch {
      repository.deletePromo(id)
        .onSuccess { _messages.tryEmit("Promo dihapus") }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menghapus promo") }
    }
  }

  fun saveCashbook(cashbook: Cashbook, onDone: () -> Unit = {}) {
    if (isPreviewMode || repository == null) {
      val item = if (cashbook.id.isBlank()) cashbook.copy(id = UUID.randomUUID().toString(), userId = currentUserId) else cashbook
      updateActivePreviewWorkspace { ws ->
        val updated = if (cashbook.id.isBlank()) ws.cashbooks + item else ws.cashbooks.map { if (it.id == item.id) item else it }
        ws.copy(cashbooks = updated.sortedBy { it.name.lowercase() })
      }
      _messages.tryEmit("Buku kas disimpan")
      onDone()
      return
    }
    viewModelScope.launch {
      repository.saveCashbook(cashbook)
        .onSuccess {
          _messages.tryEmit("Buku kas disimpan")
          onDone()
        }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menyimpan buku kas") }
    }
  }

  fun deleteCashbook(id: String) {
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws -> ws.copy(cashbooks = ws.cashbooks.filterNot { it.id == id }) }
      _messages.tryEmit("Buku kas dihapus")
      return
    }
    viewModelScope.launch {
      repository.deleteCashbook(id)
        .onSuccess { _messages.tryEmit("Buku kas dihapus") }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menghapus buku kas") }
    }
  }

  fun saveCashEntry(entry: CashEntry, onDone: () -> Unit = {}) {
    if (isPreviewMode || repository == null) {
      val item = if (entry.id.isBlank()) entry.copy(id = UUID.randomUUID().toString(), userId = currentUserId) else entry
      updateActivePreviewWorkspace { ws ->
        val updated = if (entry.id.isBlank()) ws.cashEntries + item else ws.cashEntries.map { if (it.id == item.id) item else it }
        ws.copy(cashEntries = updated.sortedByDescending { it.occurredAtMillis })
      }
      _messages.tryEmit("${entry.entryType} disimpan")
      onDone()
      return
    }
    viewModelScope.launch {
      repository.saveCashEntry(entry)
        .onSuccess {
          _messages.tryEmit("${entry.entryType} disimpan")
          onDone()
        }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menyimpan catatan kas") }
    }
  }

  fun deleteCashEntry(id: String) {
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws -> ws.copy(cashEntries = ws.cashEntries.filterNot { it.id == id }) }
      _messages.tryEmit("Catatan kas dihapus")
      return
    }
    viewModelScope.launch {
      repository.deleteCashEntry(id)
        .onSuccess { _messages.tryEmit("Catatan kas dihapus") }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menghapus catatan kas") }
    }
  }

  fun saveTransaction(trx: RentalTransaction, onSaved: (String) -> Unit = {}) {
    val activeState = (workspaceState.value as? UiState.Success)?.data
    val profile = activeState?.profile ?: currentPreviewSnapshot().profile
    val activeOp = activeState?.activeOperator ?: _activeOperator.value
    val fallbackOwner = profile.ownerName.ifBlank { "Pemilik" }
    val resolvedOperatorName = if (
      activeOp.isAdmin && (activeOp.displayName.isBlank() || activeOp.displayName == "Admin / Pemilik")
    ) {
      fallbackOwner
    } else {
      activeOp.displayName.ifBlank { fallbackOwner }
    }
    val effectiveTrx = if (trx.cashierName.isBlank()) {
      trx.copy(cashierName = resolvedOperatorName)
    } else {
      trx
    }
    val pointsAwarded = if (
      effectiveTrx.id.isBlank() &&
      profile.pointsEnabled &&
      profile.pointsPerRupiah > 0L &&
      effectiveTrx.customerId.isNotBlank() &&
      effectiveTrx.transactionStatus != "Dibatalkan"
    ) {
      (effectiveTrx.totalAmount / profile.pointsPerRupiah).coerceAtLeast(0L)
    } else {
      0L
    }

    if (isPreviewMode || repository == null) {
      val savedId = effectiveTrx.id.ifBlank { UUID.randomUUID().toString() }
      val shouldDeductNow = effectiveTrx.transactionStatus != "Dibatalkan"
      updateActivePreviewWorkspace { ws ->
        val oldTrx = ws.transactions.find { it.id == savedId }
        val item = effectiveTrx.copy(
          id = savedId,
          userId = currentUserId,
          cashierName = oldTrx?.cashierName?.takeIf { it.isNotBlank() } ?: effectiveTrx.cashierName,
          stockDeducted = shouldDeductNow,
          createdAt = oldTrx?.createdAt ?: Timestamp.now()
        )
        val updated = if (effectiveTrx.id.isBlank()) ws.transactions + item else ws.transactions.map { if (it.id == savedId) item else it }
        val updatedProducts = applyPreviewStockDelta(
          products = ws.products,
          packages = ws.packages,
          oldItems = oldTrx?.items.orEmpty(),
          wasDeducted = oldTrx?.stockDeducted == true,
          newItems = item.items,
          shouldDeduct = shouldDeductNow
        )
        var updatedCustomers = recalculatePreviewCustomers(ws.customers, updated, pointsCustomerId = effectiveTrx.customerId, pointsAwarded = pointsAwarded)
        if (oldTrx != null && oldTrx.rewardVoucherId.isNotBlank() &&
          (oldTrx.rewardVoucherId != item.rewardVoucherId || !shouldDeductNow || oldTrx.customerId != item.customerId)
        ) {
          updatedCustomers = updatePreviewCustomerVoucherStatus(updatedCustomers, oldTrx.customerId, oldTrx.rewardVoucherId, markUsed = false)
        }
        if (shouldDeductNow && item.customerId.isNotBlank() && item.rewardVoucherId.isNotBlank() && item.rewardDiscountAmount > 0L) {
          updatedCustomers = updatePreviewCustomerVoucherStatus(updatedCustomers, item.customerId, item.rewardVoucherId, markUsed = true)
        }
        ws.copy(
          transactions = updated.sortedByDescending { it.startMillis },
          products = updatedProducts,
          customers = updatedCustomers
        )
      }
      _messages.tryEmit("Transaksi berhasil disimpan")
      onSaved(savedId)
      return
    }
    viewModelScope.launch {
      repository.saveTransaction(effectiveTrx, pointsAwarded)
        .onSuccess { savedId ->
          _messages.tryEmit("Transaksi berhasil disimpan")
          onSaved(savedId)
        }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menyimpan transaksi") }
    }
  }

  private fun computePreviewStockUsage(
    items: List<TransactionItem>,
    packages: List<ProductPackage>,
    products: List<Product>
  ): Map<String, Long> {
    val usage = mutableMapOf<String, Long>()
    items.forEach { item ->
      val qty = item.quantity.coerceAtLeast(0L)
      if (qty <= 0L) return@forEach
      if (!item.productId.startsWith("pkg_")) {
        if (item.productId.isNotBlank()) {
          usage[item.productId] = (usage[item.productId] ?: 0L) + qty
        }
      } else {
        val pkgId = item.productId.removePrefix("pkg_")
        val pkg = packages.find { it.id == pkgId }
        val components = when {
          item.componentItems.isNotEmpty() -> item.componentItems
          pkg != null && pkg.items.isNotEmpty() -> pkg.items
          pkg != null -> pkg.itemNames.mapNotNull { raw ->
            val matched = products.find { p ->
              raw.contains(p.name, ignoreCase = true) || p.name.equals(raw, ignoreCase = true)
            }
            matched?.let { PackageComponentItem(it.id, it.name, 1L) }
          }
          else -> emptyList()
        }
        components.forEach { comp ->
          val pid = comp.productId.ifBlank {
            products.find { it.name.equals(comp.productName, ignoreCase = true) }?.id.orEmpty()
          }
          if (pid.isNotBlank()) {
            usage[pid] = (usage[pid] ?: 0L) + comp.quantity.coerceAtLeast(1L) * qty
          }
        }
      }
    }
    return usage
  }

  private fun applyPreviewStockDelta(
    products: List<Product>,
    packages: List<ProductPackage>,
    oldItems: List<TransactionItem>,
    wasDeducted: Boolean,
    newItems: List<TransactionItem>,
    shouldDeduct: Boolean
  ): List<Product> {
    if (!wasDeducted && !shouldDeduct) return products
    val oldUsage = if (wasDeducted) computePreviewStockUsage(oldItems, packages, products) else emptyMap()
    val newUsage = if (shouldDeduct) computePreviewStockUsage(newItems, packages, products) else emptyMap()
    return products.map { prod ->
      if (!prod.useStock) prod
      else {
        val delta = (oldUsage[prod.id] ?: 0L) - (newUsage[prod.id] ?: 0L)
        if (delta == 0L) prod else prod.copy(stock = (prod.stock + delta).coerceAtLeast(0L))
      }
    }
  }

  private fun updatePreviewCustomerVoucherStatus(
    customers: List<Customer>,
    customerId: String,
    voucherId: String,
    markUsed: Boolean
  ): List<Customer> {
    if (customerId.isBlank() || voucherId.isBlank()) return customers
    val now = System.currentTimeMillis()
    return customers.map { cust ->
      if (cust.id != customerId) cust
      else cust.copy(
        rewardVouchers = cust.rewardVouchers.map { v ->
          if (v.id == voucherId) {
            if (markUsed && v.status == "Tersedia") v.copy(status = "Sudah Dipakai", usedAtMillis = now)
            else if (!markUsed && v.status == "Sudah Dipakai") v.copy(status = "Tersedia", usedAtMillis = 0L)
            else v
          } else v
        }
      )
    }
  }

  private fun recalculatePreviewCustomers(
    customers: List<Customer>,
    transactions: List<RentalTransaction>,
    pointsCustomerId: String = "",
    pointsAwarded: Long = 0L
  ): List<Customer> {
    return customers.map { cust ->
      val newAccum = computeCustomerCycleAccumulation(cust, transactions)
      val newPoints = if (cust.id == pointsCustomerId && pointsAwarded > 0L) cust.points + pointsAwarded else cust.points
      cust.copy(
        points = newPoints,
        rewardAccumulation = newAccum
      )
    }
  }

  @Suppress("UNCHECKED_CAST")
  fun updateTransactionFields(id: String, fields: Map<String, Any>, successMsg: String = "Transaksi diperbarui") {
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws ->
        val oldTrx = ws.transactions.find { it.id == id }
        val updated = ws.transactions.map { existing ->
          if (existing.id != id) {
            existing
          } else {
            var trx = existing
            fields["durationValue"]?.let { trx = trx.copy(durationValue = (it as Number).toLong()) }
            fields["endMillis"]?.let { trx = trx.copy(endMillis = (it as Number).toLong()) }
            fields["paymentStatus"]?.let { trx = trx.copy(paymentStatus = it as String) }
            fields["transactionStatus"]?.let { trx = trx.copy(transactionStatus = it as String) }
            fields["paymentMethod"]?.let { trx = trx.copy(paymentMethod = it as String) }
            fields["paidAmount"]?.let { trx = trx.copy(paidAmount = (it as Number).toLong()) }
            fields["subtotal"]?.let { trx = trx.copy(subtotal = (it as Number).toLong()) }
            fields["discountAmount"]?.let { trx = trx.copy(discountAmount = (it as Number).toLong()) }
            fields["rewardDiscountAmount"]?.let { trx = trx.copy(rewardDiscountAmount = (it as Number).toLong()) }
            fields["totalAmount"]?.let { trx = trx.copy(totalAmount = (it as Number).toLong()) }
            fields["promoCode"]?.let { trx = trx.copy(promoCode = it as String) }
            fields["collateralName"]?.let { trx = trx.copy(collateralName = it as String) }
            fields["items"]?.let { rawList ->
              val list = (rawList as List<Map<String, Any>>).map { m ->
                val rawComps = (m["componentItems"] as? List<Map<String, Any>>).orEmpty()
                TransactionItem(
                  productId = m["productId"] as? String ?: "",
                  productName = m["productName"] as? String ?: "",
                  unitPrice = (m["unitPrice"] as? Number)?.toLong() ?: 0L,
                  quantity = (m["quantity"] as? Number)?.toLong() ?: 1L,
                  durationValue = (m["durationValue"] as? Number)?.toLong() ?: 1L,
                  rentUnit = m["rentUnit"] as? String ?: "Hari",
                  discountAmount = (m["discountAmount"] as? Number)?.toLong() ?: 0L,
                  notes = m["notes"] as? String ?: "",
                  lineTotal = (m["lineTotal"] as? Number)?.toLong() ?: 0L,
                  imageKey = m["imageKey"] as? String ?: "",
                  isSale = m["isSale"] as? Boolean ?: false,
                  componentItems = rawComps.map { cm ->
                    PackageComponentItem(
                      productId = cm["productId"] as? String ?: "",
                      productName = cm["productName"] as? String ?: "",
                      quantity = (cm["quantity"] as? Number)?.toLong() ?: 1L
                    )
                  }
                )
              }
              trx = trx.copy(items = list)
            }
            fields["extraFees"]?.let { rawList ->
              val list = (rawList as List<Map<String, Any>>).map { m ->
                ExtraFee(
                  name = m["name"] as? String ?: "",
                  amount = (m["amount"] as? Number)?.toLong() ?: 0L
                )
              }
              trx = trx.copy(extraFees = list)
            }
            val shouldDeductNow = trx.transactionStatus != "Dibatalkan"
            trx = trx.copy(stockDeducted = shouldDeductNow)
            trx
          }
        }
        val newTrx = updated.find { it.id == id }
        val updatedProducts = if (oldTrx != null && newTrx != null) {
          applyPreviewStockDelta(
            products = ws.products,
            packages = ws.packages,
            oldItems = oldTrx.items,
            wasDeducted = oldTrx.stockDeducted,
            newItems = newTrx.items,
            shouldDeduct = newTrx.transactionStatus != "Dibatalkan"
          )
        } else ws.products

        var updatedCustomers = recalculatePreviewCustomers(ws.customers, updated)
        if (oldTrx != null && oldTrx.transactionStatus != "Dibatalkan" &&
          newTrx?.transactionStatus == "Dibatalkan" && oldTrx.rewardVoucherId.isNotBlank()
        ) {
          updatedCustomers = updatePreviewCustomerVoucherStatus(updatedCustomers, oldTrx.customerId, oldTrx.rewardVoucherId, markUsed = false)
        }
        ws.copy(
          transactions = updated,
          products = updatedProducts,
          customers = updatedCustomers
        )
      }
      _messages.tryEmit(successMsg)
      return
    }
    viewModelScope.launch {
      repository.updateTransactionFields(id, fields)
        .onSuccess { _messages.tryEmit(successMsg) }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal memperbarui transaksi") }
    }
  }

  fun deleteTransaction(id: String, onDone: () -> Unit = {}) {
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace { ws ->
        val oldTrx = ws.transactions.find { it.id == id }
        val remaining = ws.transactions.filterNot { it.id == id }
        val updatedDeleted = if (oldTrx != null) {
          val archived = oldTrx.copy(
            deleted = true,
            deletedAtMillis = System.currentTimeMillis(),
            stockDeducted = false
          )
          (listOf(archived) + ws.deletedTransactions.filterNot { it.id == id })
            .sortedByDescending { if (it.deletedAtMillis > 0L) it.deletedAtMillis else it.startMillis }
        } else {
          ws.deletedTransactions
        }
        val updatedProducts = if (oldTrx != null && oldTrx.stockDeducted) {
          applyPreviewStockDelta(
            products = ws.products,
            packages = ws.packages,
            oldItems = oldTrx.items,
            wasDeducted = true,
            newItems = emptyList(),
            shouldDeduct = false
          )
        } else ws.products
        var updatedCustomers = recalculatePreviewCustomers(ws.customers, remaining)
        if (oldTrx != null && oldTrx.transactionStatus != "Dibatalkan" && oldTrx.rewardVoucherId.isNotBlank()) {
          updatedCustomers = updatePreviewCustomerVoucherStatus(updatedCustomers, oldTrx.customerId, oldTrx.rewardVoucherId, markUsed = false)
        }
        ws.copy(
          transactions = remaining,
          deletedTransactions = updatedDeleted,
          products = updatedProducts,
          customers = updatedCustomers
        )
      }
      _messages.tryEmit("Transaksi dihapus")
      onDone()
      return
    }
    viewModelScope.launch {
      repository.deleteTransaction(id)
        .onSuccess {
          _messages.tryEmit("Transaksi dihapus")
          onDone()
        }
        .onFailure { _messages.tryEmit(it.localizedMessage ?: "Gagal menghapus transaksi") }
    }
  }

  fun generateNextReceiptNumber(
    existingTransactions: List<RentalTransaction>,
    format: String,
    prefix: String = "TRX",
    city: String = ""
  ): String {
    val dateStamp = formatReceiptDateDmy(city, System.currentTimeMillis())

    // Numbering 001-unlimited, continues increasing across all transactions even if date changes
    val maxSeq = existingTransactions.mapNotNull { trx ->
      val numStr = trx.receiptNumber.takeLastWhile { it.isDigit() }
      numStr.toIntOrNull()
    }.maxOrNull() ?: 0

    val nextNumber = maxOf(maxSeq + 1, existingTransactions.size + 1)
    val seq = if (nextNumber < 1000) nextNumber.toString().padStart(3, '0') else nextNumber.toString()
    val cleanPrefix = prefix.ifBlank { "TRX" }

    return if (format == "Kustom") {
      "$cleanPrefix$dateStamp$seq"
    } else {
      "$cleanPrefix/$dateStamp/$seq"
    }
  }

  fun buildDailyChartPoints(transactions: List<RentalTransaction>): List<ChartPoint> {
    val cal = wibCalendar()
    val validTrx = transactions.filter { it.transactionStatus != "Dibatalkan" }
    val points = mutableListOf<ChartPoint>()
    for (offset in 7 downTo 0) {
      val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
      val dayStart = (dayCal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
      }.timeInMillis
      val dayEnd = dayStart + 86_400_000L
      val matching = validTrx.filter { it.startMillis in dayStart until dayEnd }
      val label = dayCal.get(Calendar.DAY_OF_MONTH).toString()
      points.add(
        ChartPoint(
          label = label,
          income = matching.sumOf { it.paidAmount },
          rentalCount = matching.count { !it.saleOnly }
        )
      )
    }
    return points
  }

  fun buildMonthlyChartPoints(transactions: List<RentalTransaction>): List<ChartPoint> {
    val cal = wibCalendar()
    val monthFmt = SimpleDateFormat("MMM", Locale("id", "ID")).apply {
      timeZone = WIB_TIME_ZONE
    }
    val validTrx = transactions.filter { it.transactionStatus != "Dibatalkan" }
    val points = mutableListOf<ChartPoint>()
    for (offset in 5 downTo 0) {
      val monthCal = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -offset) }
      val targetMonth = monthCal.get(Calendar.MONTH)
      val targetYear = monthCal.get(Calendar.YEAR)
      val matching = validTrx.filter { trx ->
        val c = wibCalendar(trx.startMillis)
        c.get(Calendar.MONTH) == targetMonth && c.get(Calendar.YEAR) == targetYear
      }
      points.add(
        ChartPoint(
          label = monthFmt.format(monthCal.time),
          income = matching.sumOf { it.paidAmount },
          rentalCount = matching.count { !it.saleOnly }
        )
      )
    }
    return points
  }

  fun buildPopularProducts(
    transactions: List<RentalTransaction>,
    periodFilter: String
  ): List<PopularProductStat> {
    val now = System.currentTimeMillis()
    val cal = wibCalendar()
    val filtered = transactions.filter { trx ->
      if (trx.transactionStatus == "Dibatalkan") return@filter false
      when (periodFilter) {
        "Bulan Ini" -> {
          val c = wibCalendar(trx.startMillis)
          c.get(Calendar.MONTH) == cal.get(Calendar.MONTH) && c.get(Calendar.YEAR) == cal.get(Calendar.YEAR)
        }
        "Tahun Ini" -> {
          val c = wibCalendar(trx.startMillis)
          c.get(Calendar.YEAR) == cal.get(Calendar.YEAR)
        }
        else -> trx.transactionStatus == "Aktif" && trx.endMillis >= now
      }
    }
    val grouped = mutableMapOf<String, PopularProductStat>()
    filtered.forEach { trx ->
      trx.items.forEach { item ->
        val key = item.productId.ifBlank { item.productName }
        val prev = grouped[key]
        grouped[key] = PopularProductStat(
          productId = item.productId,
          productName = item.productName,
          imageKey = item.imageKey,
          totalQuantity = (prev?.totalQuantity ?: 0L) + item.quantity,
          totalRevenue = (prev?.totalRevenue ?: 0L) + item.lineTotal
        )
      }
    }
    return grouped.values.sortedByDescending { it.totalQuantity }.take(10)
  }

  fun triggerCloudBackupSync(onDone: (Boolean, String) -> Unit) {
    if (isPreviewMode || repository == null) {
      appContext?.let { ctx ->
        PreviewAuthStore.saveProfile(ctx, _previewWorkspace.value.profile)
        PreviewAuthStore.saveEmployees(ctx, _previewWorkspace.value.employees)
      }
      val msg = "Data lokal berhasil disinkronkan dan dicatat"
      _messages.tryEmit(msg)
      onDone(true, msg)
      return
    }
    viewModelScope.launch {
      repository.syncBackupSnapshotTimestamp()
        .onSuccess {
          val msg = "Backup & sinkronisasi cloud berhasil diperbarui"
          _messages.tryEmit(msg)
          onDone(true, msg)
        }
        .onFailure { err ->
          val msg = err.localizedMessage ?: "Gagal menyinkronkan backup ke cloud"
          _messages.tryEmit(msg)
          onDone(false, msg)
        }
    }
  }

  fun restoreFromBackupPayload(
    parsed: com.example.data.local.ParsedWorkspaceBackup,
    onResult: (Boolean, String) -> Unit
  ) {
    val restored = parsed.workspace
    if (isPreviewMode || repository == null) {
      updateActivePreviewWorkspace {
        restored.copy(
          activeWorkspaceId = PRIMARY_WORKSPACE_ID,
          admins = it.admins,
          activeOperator = it.activeOperator
        )
      }
      appContext?.let { ctx ->
        PreviewAuthStore.saveProfile(ctx, restored.profile)
        PreviewAuthStore.saveEmployees(ctx, restored.employees)
      }
      val msg = "Data berhasil dipulihkan dari file backup lokal"
      _messages.tryEmit(msg)
      onResult(true, msg)
      return
    }
    viewModelScope.launch {
      repository.restoreWorkspaceBackup(restored)
        .onSuccess {
          val msg = "Data berhasil dipulihkan ke aplikasi & cloud"
          _messages.tryEmit(msg)
          onResult(true, msg)
        }
        .onFailure { err ->
          val msg = err.localizedMessage ?: "Gagal memulihkan data backup"
          _messages.tryEmit(msg)
          onResult(false, msg)
        }
    }
  }

  private fun buildPreviewInitialWorkspace(): RentTapWorkspaceState {
    val uid = "preview-admin"
    return RentTapWorkspaceState(
      profile = BusinessProfile(
        id = uid,
        userId = uid,
        ownerAdminId = "primary_admin",
        ownerEmail = "",
        ownerName = "",
        businessName = "",
        businessCategory = "",
        phone = "",
        city = "",
        address = "",
        defaultRentalUnit = "Hari",
        activePaymentMethods = listOf("Tunai", "QRIS", "Transfer"),
        rewardTiers = emptyList(),
        seededDemoData = true
      ),
      categories = emptyList(),
      products = emptyList(),
      packages = emptyList(),
      customers = emptyList(),
      employees = emptyList(),
      promos = emptyList(),
      cashbooks = emptyList()
    )
  }

  private companion object {
    const val TAG = "RentTapVM"
  }
}
