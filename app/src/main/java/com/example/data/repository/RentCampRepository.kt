package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ActiveOperatorSession
import com.example.data.model.AdminAccount
import com.example.data.model.BusinessProfile
import com.example.data.model.CashEntry
import com.example.data.model.Cashbook
import com.example.data.model.Category
import com.example.data.model.Customer
import com.example.data.model.Employee
import com.example.data.model.PRIMARY_WORKSPACE_ID
import com.example.data.model.PackageComponentItem
import com.example.data.model.PackagePriceItem
import com.example.data.model.Product
import com.example.data.model.ProductPackage
import com.example.data.model.Promo
import com.example.data.model.RentalTransaction
import com.example.data.model.RewardTierItem
import com.example.data.model.TransactionItem
import com.example.data.model.computeTransactionRewardAmount
import com.example.data.model.hashPasswordSha256
import com.example.data.model.isSamePhone
import com.example.data.model.normalizeEmail
import com.example.data.model.normalizePhoneTo08
import com.example.data.model.normalizePhoneTo62
import com.example.data.model.safePaymentStatus
import com.example.data.model.safeRentUnit
import com.example.data.model.safeTransactionStatus
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class WorkspaceBootstrapResult(
  val workspaceOwnerUid: String,
  val isWorkspaceOwner: Boolean,
  val linkedEmployee: Employee? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class RentTapRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val _activeWorkspaceId = MutableStateFlow(PRIMARY_WORKSPACE_ID)

  @Volatile
  private var resolvedWorkspaceOwnerUid: String? = null

  @Volatile
  private var workspaceOwnedByCurrentUser: Boolean = true

  fun currentAuthUid(): String? = auth.currentUser?.uid

  fun isWorkspaceOwner(): Boolean = workspaceOwnedByCurrentUser

  private fun requireWorkspaceOwnerUid(): String =
    resolvedWorkspaceOwnerUid?.takeIf { it.isNotBlank() } ?: requireUserId()

  suspend fun ensureAuthTokenReady(forceRefresh: Boolean = false) {
    try {
      auth.currentUser?.getIdToken(forceRefresh)?.await()
    } catch (_: Exception) {
    }
  }

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

  private fun userDoc(uid: String): DocumentReference = db.collection("users").document(uid)

  private fun workspaceRoot(
    uid: String,
    @Suppress("UNUSED_PARAMETER") workspaceId: String = PRIMARY_WORKSPACE_ID
  ): DocumentReference = userDoc(uid)

  private fun workspacePath(
    uid: String,
    @Suppress("UNUSED_PARAMETER") workspaceId: String = PRIMARY_WORKSPACE_ID
  ): String = "users/$uid"

  private fun isValidEmailDocId(email: String): Boolean =
    email.length in 3..150 && !email.contains("/") && email.contains("@") &&
      email.substringBefore("@").isNotBlank() && email.substringAfter("@").isNotBlank()

  private fun employeeDirectoryDoc(email: String): DocumentReference =
    db.collection("employeeDirectory").document(email)

  private fun buildEmployeeDirectoryMap(
    ownerUid: String,
    employeeId: String,
    email: String,
    name: String,
    role: String,
    active: Boolean
  ): Map<String, Any> = mapOf(
    "ownerUid" to ownerUid,
    "employeeId" to employeeId,
    "email" to email,
    "name" to name.ifBlank { "Karyawan" }.take(100),
    "role" to role.ifBlank { "Kasir" }.take(50),
    "active" to active,
    "updatedAt" to FieldValue.serverTimestamp()
  )

  private fun <T> observeSubcollection(
    collectionName: String,
    clazz: Class<T>,
    sortSelector: (T) -> String = { "" }
  ): Flow<List<T>> = _activeWorkspaceId.flatMapLatest { wsId ->
    flow {
      val authUid = requireUserId()
      val uid = requireWorkspaceOwnerUid()
      val path = "${workspacePath(uid, wsId)}/$collectionName"
      emitAll(
        workspaceRoot(uid, wsId).collection(collectionName)
          .snapshots()
          .map { snapshot ->
            snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              .sortedBy(sortSelector)
          }
          .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == authUid) {
              handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
          }
      )
    }
  }

  fun observeBusinessProfile(): Flow<BusinessProfile> = _activeWorkspaceId.flatMapLatest { wsId ->
    flow {
      val authUid = requireUserId()
      val uid = requireWorkspaceOwnerUid()
      val path = workspacePath(uid, wsId)
      emitAll(
        workspaceRoot(uid, wsId)
          .snapshots()
          .map { snapshot ->
            snapshot.toObject(
              BusinessProfile::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: BusinessProfile(id = wsId, userId = uid)
          }
          .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == authUid) {
              handleFirestoreError(exceptionToLog, OperationType.GET, path)
            }
            throw error
          }
      )
    }
  }

  fun observeAdmins(): Flow<List<AdminAccount>> = flow {
    if (!isWorkspaceOwner()) {
      emit(emptyList())
      return@flow
    }
    val authUid = requireUserId()
    val uid = requireWorkspaceOwnerUid()
    val path = "users/$uid/admins"
    emitAll(
      userDoc(uid).collection("admins")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(AdminAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.name.lowercase() }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == authUid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeCategories(): Flow<List<Category>> =
    observeSubcollection("categories", Category::class.java) { it.name.lowercase() }

  fun observeProducts(): Flow<List<Product>> =
    observeSubcollection("products", Product::class.java) { it.name.lowercase() }

  fun observePackages(): Flow<List<ProductPackage>> =
    observeSubcollection("packages", ProductPackage::class.java) { it.name.lowercase() }

  fun observeCustomers(): Flow<List<Customer>> =
    observeSubcollection("customers", Customer::class.java) { it.name.lowercase() }

  fun observeEmployees(): Flow<List<Employee>> =
    observeSubcollection("employees", Employee::class.java) { it.name.lowercase() }

  fun observePromos(): Flow<List<Promo>> =
    observeSubcollection("promos", Promo::class.java) { it.code.lowercase() }

  fun observeCashbooks(): Flow<List<Cashbook>> =
    observeSubcollection("cashbooks", Cashbook::class.java) { it.name.lowercase() }

  fun observeCashEntries(): Flow<List<CashEntry>> =
    observeSubcollection("cashEntries", CashEntry::class.java) {
      (-it.occurredAtMillis).toString().padStart(20, '0')
    }

  fun observeTransactions(): Flow<List<RentalTransaction>> = _activeWorkspaceId.flatMapLatest { wsId ->
    flow {
      val authUid = requireUserId()
      val uid = requireWorkspaceOwnerUid()
      val path = "${workspacePath(uid, wsId)}/transactions"
      emitAll(
        workspaceRoot(uid, wsId).collection("transactions")
          .snapshots()
          .map { snapshot ->
            snapshot.toObjects(
              RentalTransaction::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedByDescending { it.startMillis }
          }
          .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == authUid) {
              handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
          }
      )
    }
  }

  suspend fun ensureInitialWorkspaceSeeded(): Result<WorkspaceBootstrapResult> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val authUid = requireUserId()
      docPath = "users/$authUid"
      ensureAuthTokenReady(forceRefresh = false)
      val bootstrap = try {
        resolveOrSeedWorkspace(authUid)
      } catch (firstErr: Exception) {
        if (firstErr is CancellationException) throw firstErr
        val fsErr = generateSequence<Throwable>(firstErr) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if ((fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
              fsErr?.code == FirebaseFirestoreException.Code.UNAVAILABLE) &&
            auth.currentUser?.uid == authUid
        ) {
          ensureAuthTokenReady(forceRefresh = true)
          delay(400L)
          resolveOrSeedWorkspace(authUid)
        } else {
          throw firstErr
        }
      }
      Result.success(bootstrap)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  private suspend fun resolveOrSeedWorkspace(authUid: String): WorkspaceBootstrapResult {
    val user = auth.currentUser
    val callerEmail = normalizeEmail(user?.email.orEmpty())
    val ownProfileSnap = userDoc(authUid).get().await()
    val hasConfiguredOwnBusiness = ownProfileSnap.exists() &&
      !ownProfileSnap.getString("businessName").isNullOrBlank()

    if (!hasConfiguredOwnBusiness && isValidEmailDocId(callerEmail)) {
      val dirSnap = try {
        employeeDirectoryDoc(callerEmail).get().await()
      } catch (e: FirebaseFirestoreException) {
        if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) null else throw e
      }
      if (dirSnap != null && dirSnap.exists()) {
        val targetOwnerUid = dirSnap.getString("ownerUid").orEmpty()
        val isDirActive = dirSnap.getBoolean("active") == true
        val targetEmployeeId = dirSnap.getString("employeeId").orEmpty()
        if (targetOwnerUid.isNotBlank() && targetOwnerUid != authUid) {
          if (!isDirActive) {
            throw IllegalStateException("Akun karyawan Anda ($callerEmail) sedang dinonaktifkan oleh Pemilik usaha.")
          }
          val empCol = userDoc(targetOwnerUid).collection("employees")
          val empDoc = if (targetEmployeeId.isNotBlank()) {
            empCol.document(targetEmployeeId).get().await()
          } else {
            null
          }
          val linkedEmp = empDoc
            ?.takeIf { it.exists() }
            ?.toObject(Employee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: empCol.whereEqualTo("email", callerEmail).get().await().documents.firstOrNull()
              ?.toObject(Employee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: throw IllegalStateException("Data karyawan untuk email $callerEmail tidak ditemukan di usaha Pemilik.")

          if (!linkedEmp.active) {
            throw IllegalStateException("Akun karyawan \"${linkedEmp.name}\" sedang nonaktif. Hubungi Pemilik usaha.")
          }

          resolvedWorkspaceOwnerUid = targetOwnerUid
          workspaceOwnedByCurrentUser = false
          return WorkspaceBootstrapResult(
            workspaceOwnerUid = targetOwnerUid,
            isWorkspaceOwner = false,
            linkedEmployee = linkedEmp
          )
        }
      }
    }

    resolvedWorkspaceOwnerUid = authUid
    workspaceOwnedByCurrentUser = true
    seedWorkspaceForUid(authUid, ownProfileSnap)
    return WorkspaceBootstrapResult(
      workspaceOwnerUid = authUid,
      isWorkspaceOwner = true,
      linkedEmployee = null
    )
  }

  private suspend fun seedWorkspaceForUid(
    uid: String,
    existingProfileSnap: DocumentSnapshot? = null
  ) {
    val user = auth.currentUser
    val profileSnap = existingProfileSnap ?: userDoc(uid).get().await()
    if (profileSnap.exists()) {
      if (profileSnap.getBoolean("seededDefaultPackages") != true) {
        seedDefaultPackagesAndMissingProductsIfNeeded(uid)
      }
      ensurePrimaryAdminAccountExists(uid, profileSnap.toObject(BusinessProfile::class.java))
      syncEmployeeDirectoryForOwner(uid)
      return
    }

    val batch = db.batch()
    val profile = BusinessProfile(
      userId = uid,
      ownerAdminId = "primary_admin",
      ownerEmail = user?.email.orEmpty(),
      ownerName = user?.displayName.orEmpty().ifBlank { "Pemilik" },
      businessName = "",
      businessCategory = "",
      phone = "",
      city = "",
      address = "",
      defaultRentalUnit = "Hari",
      activePaymentMethods = listOf("Tunai", "QRIS", "Transfer"),
      rewardTiers = emptyList(),
      seededDemoData = true
    )
    batch.set(userDoc(uid), profile.toCreateMap(uid) + mapOf("seededDefaultPackages" to true))

    val adminRef = userDoc(uid).collection("admins").document("primary_admin")
    batch.set(
      adminRef,
      mapOf(
        "userId" to uid,
        "name" to profile.ownerName.ifBlank { "Admin / Pemilik" }.take(100),
        "email" to normalizeEmail(profile.ownerEmail),
        "phone" to "",
        "passwordHash" to "",
        "primaryWorkspaceId" to PRIMARY_WORKSPACE_ID,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
    )

    batch.commit().await()
  }

  private fun buildStarterPackages(prodByName: Map<String, Product>): List<ProductPackage> {
    fun comp(name: String, qty: Long): PackageComponentItem? {
      val p = prodByName.entries.find { it.key.equals(name, ignoreCase = true) }?.value ?: return null
      return PackageComponentItem(productId = p.id, productName = p.name, quantity = qty)
    }

    val tektokItems = listOfNotNull(
      comp("Daypack Hydropack 25L", 1L),
      comp("Teleskopic Bogaboo", 1L),
      comp("Headlamp Baterai", 1L),
      comp("DS200", 1L)
    )
    val camp2Items = listOfNotNull(
      comp("Tenda Dome Kap 2", 1L),
      comp("Sleping Bag Polar", 2L),
      comp("Matras Spons", 2L),
      comp("Headlamp Baterai", 2L),
      comp("DS200", 1L),
      comp("Kompor Portable", 1L),
      comp("Lampu Tenda LED", 1L)
    )
    val camp4Items = listOfNotNull(
      comp("Tenda Dome Kap 4", 1L),
      comp("Sleping Bag Polar", 4L),
      comp("Matras Spons", 4L),
      comp("Headlamp Baterai", 4L),
      comp("DS308", 1L),
      comp("Kompor Portable", 1L),
      comp("Lampu Tenda LED", 1L)
    )
    val camp6Items = listOfNotNull(
      comp("Tenda Dome Kap 6", 1L),
      comp("Sleping Bag Polar", 6L),
      comp("Matras Spons", 6L),
      comp("Headlamp Baterai", 6L),
      comp("DS308", 1L),
      comp("Kompor Portable", 2L),
      comp("Lampu Tenda LED", 2L)
    )

    return listOf(
      ProductPackage(
        name = "Paket Tektok (2 Hari 1 Malam)",
        description = "Paket pendakian tektok 2H1M praktis untuk 1 orang",
        price = 40_000L,
        duration = 2L,
        rentUnit = "Hari",
        itemNames = tektokItems.map { "${it.quantity}x ${it.productName}" },
        items = tektokItems,
        available = true
      ),
      ProductPackage(
        name = "Paket Camp 2 Orang (3 Hari 2 Malam)",
        description = "Paket camping 3H2M lengkap untuk 2 orang",
        price = 115_000L,
        duration = 3L,
        rentUnit = "Hari",
        itemNames = camp2Items.map { "${it.quantity}x ${it.productName}" },
        items = camp2Items,
        available = true
      ),
      ProductPackage(
        name = "Paket Camp 4 Orang (3 Hari 2 Malam)",
        description = "Paket camping 3H2M lengkap untuk 4 orang",
        price = 185_000L,
        duration = 3L,
        rentUnit = "Hari",
        itemNames = camp4Items.map { "${it.quantity}x ${it.productName}" },
        items = camp4Items,
        available = true
      ),
      ProductPackage(
        name = "Paket Camp 6 Orang (3 Hari 2 Malam)",
        description = "Paket camping 3H2M lengkap untuk 6 orang",
        price = 260_000L,
        duration = 3L,
        rentUnit = "Hari",
        itemNames = camp6Items.map { "${it.quantity}x ${it.productName}" },
        items = camp6Items,
        available = true
      )
    )
  }

  private suspend fun seedDefaultPackagesAndMissingProductsIfNeeded(uid: String) {
    val catSnap = userDoc(uid).collection("categories").get().await()
    val existingCats = catSnap.toObjects(Category::class.java).associateBy { it.name.lowercase() }.toMutableMap()
    val prodSnap = userDoc(uid).collection("products").get().await()
    val existingProds = prodSnap.toObjects(Product::class.java).associateBy { it.name.lowercase() }.toMutableMap()
    val pkgSnap = userDoc(uid).collection("packages").get().await()
    val existingPkgs = pkgSnap.toObjects(ProductPackage::class.java).map { it.name.lowercase() }.toSet()

    val batch = db.batch()
    val neededCatNames = listOf("Tenda", "Matras", "Cooking Set", "Lampu & Senter", "Tas 25-35L", "Emergency Gear", "Sleeping Bag")
    neededCatNames.forEach { cName ->
      if (!existingCats.containsKey(cName.lowercase())) {
        val cRef = userDoc(uid).collection("categories").document()
        existingCats[cName.lowercase()] = Category(id = cRef.id, userId = uid, name = cName)
        batch.set(
          cRef,
          mapOf(
            "userId" to uid,
            "name" to cName,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }
    }

    val requiredProds = listOf(
      Triple("Sleping Bag Polar", "Sleeping Bag", 4000L to 20L) to "gear_sleeping_bag",
      Triple("Teleskopic Bogaboo", "Emergency Gear", 6000L to 14L) to "gear_trekking_pole",
      Triple("Headlamp Baterai", "Lampu & Senter", 2000L to 30L) to "gear_headlamp",
      Triple("DS200", "Cooking Set", 4000L to 8L) to "icon_cookset",
      Triple("DS308", "Cooking Set", 6000L to 10L) to "icon_cookset",
      Triple("Daypack Hydropack 25L", "Tas 25-35L", 12000L to 10L) to "icon_backpack",
      Triple("Tenda Dome Kap 2", "Tenda", 25000L to 8L) to "icon_tent",
      Triple("Tenda Dome Kap 4", "Tenda", 35000L to 8L) to "icon_tent",
      Triple("Tenda Dome Kap 6", "Tenda", 50000L to 5L) to "icon_tent",
      Triple("Matras Spons", "Matras", 3000L to 20L) to "gear_sleeping_bag",
      Triple("Kompor Portable", "Cooking Set", 8000L to 10L) to "icon_cookset",
      Triple("Lampu Tenda LED", "Lampu & Senter", 5000L to 15L) to "gear_headlamp"
    )

    val prodByName = mutableMapOf<String, Product>()
    existingProds.values.forEach { prodByName[it.name] = it }

    requiredProds.forEach { (triple, imgKey) ->
      val (pName, cName, priceStock) = triple
      val existing = existingProds[pName.lowercase()]
      if (existing == null) {
        val pRef = userDoc(uid).collection("products").document()
        val catId = existingCats[cName.lowercase()]?.id.orEmpty()
        val created = Product(
          id = pRef.id,
          userId = uid,
          name = pName,
          categoryId = catId,
          categoryName = cName,
          rentPrice = priceStock.first,
          stock = priceStock.second,
          imageKey = imgKey
        )
        prodByName[pName] = created
        batch.set(
          pRef,
          mapOf(
            "userId" to uid,
            "name" to created.name,
            "categoryId" to created.categoryId,
            "categoryName" to created.categoryName,
            "forRent" to true,
            "forSale" to false,
            "rentPrice" to created.rentPrice,
            "rentUnit" to "Hari",
            "salePrice" to 0L,
            "description" to "",
            "useStock" to true,
            "stock" to created.stock,
            "available" to true,
            "imageKey" to created.imageKey,
            "packagePrices" to emptyList<Map<String, Any>>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }
    }

    buildStarterPackages(prodByName).forEach { pkg ->
      if (pkg.name.lowercase() !in existingPkgs) {
        val pkgRef = userDoc(uid).collection("packages").document()
        batch.set(
          pkgRef,
          mapOf(
            "userId" to uid,
            "name" to pkg.name,
            "description" to pkg.description,
            "price" to pkg.price,
            "duration" to pkg.duration,
            "rentUnit" to pkg.rentUnit,
            "itemNames" to pkg.itemNames,
            "items" to pkg.items.map { it.toMap() },
            "available" to pkg.available,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }
    }

    batch.update(userDoc(uid), mapOf("seededDefaultPackages" to true, "updatedAt" to FieldValue.serverTimestamp()))
    batch.commit().await()
  }

  private suspend fun ensurePrimaryAdminAccountExists(uid: String, profile: BusinessProfile?) {
    val adminsSnap = userDoc(uid).collection("admins").get().await()
    if (!adminsSnap.isEmpty) return
    val googleEmail = normalizeEmail(profile?.ownerEmail.orEmpty().ifBlank { auth.currentUser?.email.orEmpty() })
    val ownerName = profile?.ownerName?.ifBlank { "Admin / Pemilik" }
      ?: auth.currentUser?.displayName?.ifBlank { "Admin / Pemilik" }
      ?: "Admin / Pemilik"
    userDoc(uid).collection("admins").document("primary_admin").set(
      mapOf(
        "userId" to uid,
        "name" to ownerName,
        "email" to googleEmail,
        "phone" to "",
        "passwordHash" to "",
        "primaryWorkspaceId" to PRIMARY_WORKSPACE_ID,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
    ).await()
  }

  private suspend fun syncEmployeeDirectoryForOwner(uid: String) {
    try {
      val empSnap = userDoc(uid).collection("employees").get().await()
      empSnap.documents.forEach { doc ->
        val emp = doc.toObject(Employee::class.java) ?: return@forEach
        val email = normalizeEmail(emp.email)
        if (!isValidEmailDocId(email)) return@forEach
        val dirRef = employeeDirectoryDoc(email)
        val dirSnap = try {
          dirRef.get().await()
        } catch (_: Exception) {
          null
        } ?: return@forEach

        val payload = buildEmployeeDirectoryMap(
          ownerUid = uid,
          employeeId = doc.id,
          email = email,
          name = emp.name,
          role = emp.role,
          active = emp.active
        )
        if (!dirSnap.exists()) {
          try {
            dirRef.set(payload).await()
          } catch (_: Exception) {
          }
        } else if (dirSnap.getString("ownerUid") == uid) {
          val needsUpdate = dirSnap.getString("employeeId") != doc.id ||
            dirSnap.getString("name") != payload["name"] ||
            dirSnap.getString("role") != payload["role"] ||
            dirSnap.getBoolean("active") != emp.active
          if (needsUpdate) {
            try {
              dirRef.update(payload).await()
            } catch (_: Exception) {
            }
          }
        }
      }
    } catch (_: Exception) {
    }
  }

  suspend fun validateUniqueContact(
    rawPhone: String,
    rawEmail: String,
    excludeAdminId: String? = null,
    excludeEmployeeId: String? = null
  ): Result<Unit> {
    return try {
      val uid = requireWorkspaceOwnerUid()
      val conflict = checkUniqueContact(
        uid = uid,
        rawPhone = rawPhone,
        rawEmail = rawEmail,
        excludeAdminId = excludeAdminId,
        excludeEmployeeId = excludeEmployeeId
      )
      if (conflict != null) Result.failure(IllegalArgumentException(conflict))
      else Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private suspend fun checkUniqueContact(
    uid: String,
    rawPhone: String,
    rawEmail: String,
    excludeAdminId: String? = null,
    excludeEmployeeId: String? = null
  ): String? {
    val normPhone = normalizePhoneTo08(rawPhone)
    val normEmail = normalizeEmail(rawEmail)
    if (normPhone.isBlank() && normEmail.isBlank()) return null

    // 1. Cek seluruh daftar Admins (khusus akun Pemilik)
    if (isWorkspaceOwner()) {
      val adminDocs = userDoc(uid).collection("admins").get().await()
      adminDocs.documents.forEach { doc ->
        if (!excludeAdminId.isNullOrBlank() && doc.id == excludeAdminId) return@forEach
        val admin = doc.toObject(AdminAccount::class.java) ?: return@forEach
        val adminPhone = normalizePhoneTo08(admin.phone)
        val adminEmail = normalizeEmail(admin.email)
        if (normPhone.isNotBlank() && adminPhone == normPhone) {
          return "No. HP $normPhone sudah terdaftar pada akun Admin (${admin.name.ifBlank { "Pemilik" }})."
        }
        if (normEmail.isNotBlank() && adminEmail == normEmail) {
          return "Email $normEmail sudah terdaftar pada akun Admin (${admin.name.ifBlank { "Pemilik" }})."
        }
      }
    }

    // 2. Cek seluruh Karyawan di usaha aktif
    val empSnap = userDoc(uid).collection("employees").get().await()
    for (doc in empSnap.documents) {
      if (!excludeEmployeeId.isNullOrBlank() && doc.id == excludeEmployeeId) {
        continue
      }
      val emp = doc.toObject(Employee::class.java) ?: continue
      val empPhone = normalizePhoneTo08(emp.phone)
      val empEmail = normalizeEmail(emp.email)
      if (normPhone.isNotBlank() && empPhone == normPhone) {
        return "No. HP $normPhone sudah dipakai oleh karyawan ${emp.name}."
      }
      if (normEmail.isNotBlank() && empEmail == normEmail) {
        return "Email $normEmail sudah dipakai oleh karyawan ${emp.name}."
      }
    }

    // 3. Cek apakah email karyawan sudah dipakai di usaha lain via employeeDirectory
    if (isWorkspaceOwner() && excludeAdminId == null && normEmail.isNotBlank()) {
      if (!isValidEmailDocId(normEmail)) {
        return "Format email $normEmail tidak valid."
      }
      val dirTakenElsewhere = try {
        val dirSnap = employeeDirectoryDoc(normEmail).get().await()
        dirSnap.exists() && dirSnap.getString("ownerUid") != uid
      } catch (_: Exception) {
        false
      }
      if (dirTakenElsewhere) {
        return "Email $normEmail sudah terdaftar di usaha lain."
      }
    }
    return null
  }

  suspend fun registerOrUpdateAdminAccount(
    name: String,
    rawEmail: String,
    rawPhone: String,
    rawPassword: String,
    businessName: String = "",
    city: String = "",
    address: String = "",
    businessPhone: String? = null,
    defaultRentalUnit: String = "",
    adminIdToUpdate: String? = null
  ): Result<AdminAccount> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/admins"
    return try {
      if (!isWorkspaceOwner()) {
        return Result.failure(IllegalStateException("Hanya akun Pemilik usaha yang dapat mengubah akun Admin."))
      }
      val uid = requireUserId()
      val targetId = adminIdToUpdate?.takeIf { it.isNotBlank() } ?: "primary_admin"
      val ref = userDoc(uid).collection("admins").document(targetId)
      docPath = ref.path
      val existingSnap = ref.get().await()
      val existing = existingSnap.toObject(AdminAccount::class.java)

      var cleanEmail = normalizeEmail(rawEmail)
      val cleanPhone = normalizePhoneTo08(rawPhone)
      if (cleanEmail.isBlank() && existing?.email?.isNotBlank() == true) {
        cleanEmail = normalizeEmail(existing.email)
      }
      if (cleanEmail.isBlank()) {
        val googleEmail = normalizeEmail(auth.currentUser?.email.orEmpty())
        if (googleEmail.isNotBlank()) {
          val emailConflict = checkUniqueContact(
            uid = uid,
            rawPhone = "",
            rawEmail = googleEmail,
            excludeAdminId = targetId
          )
          if (emailConflict == null) {
            cleanEmail = googleEmail
          }
        }
      }

      require(cleanEmail.isNotBlank() || cleanPhone.isNotBlank()) {
        "Email atau No. HP wajib diisi."
      }
      if ((adminIdToUpdate.isNullOrBlank() && rawPassword.length < 6) ||
        (rawPassword.isNotBlank() && rawPassword.length < 6)
      ) {
        return Result.failure(IllegalArgumentException("Password admin minimal 6 karakter."))
      }

      val conflict = checkUniqueContact(
        uid = uid,
        rawPhone = cleanPhone,
        rawEmail = cleanEmail,
        excludeAdminId = targetId
      )
      if (conflict != null) {
        return Result.failure(IllegalArgumentException(conflict))
      }

      val finalHash = if (rawPassword.isNotBlank()) {
        hashPasswordSha256(rawPassword)
      } else {
        existing?.passwordHash.orEmpty()
      }
      val finalName = name.trim().ifBlank { existing?.name.orEmpty().ifBlank { "Admin / Pemilik" } }
      val primaryWs = PRIMARY_WORKSPACE_ID

      val payload = mapOf(
        "userId" to uid,
        "name" to finalName.take(100),
        "email" to cleanEmail.take(150),
        "phone" to cleanPhone.take(30),
        "passwordHash" to finalHash.take(128),
        "primaryWorkspaceId" to primaryWs,
        "updatedAt" to FieldValue.serverTimestamp()
      )
      if (existingSnap.exists()) {
        ref.update(payload).await()
      } else {
        ref.set(payload + mapOf("createdAt" to FieldValue.serverTimestamp())).await()
      }

      val wsUpdate = mutableMapOf<String, Any>(
        "ownerAdminId" to targetId,
        "ownerName" to finalName.take(100),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      if (businessName.isNotBlank()) {
        wsUpdate["businessName"] = businessName.trim().take(100)
      }
      if (city.isNotBlank()) {
        wsUpdate["city"] = city.trim().take(100)
      }
      if (address.isNotBlank()) {
        wsUpdate["address"] = address.trim().take(300)
      }
      if (defaultRentalUnit.isNotBlank()) {
        wsUpdate["defaultRentalUnit"] = safeRentUnit(defaultRentalUnit)
      }
      if (cleanEmail.isNotBlank()) {
        wsUpdate["ownerEmail"] = cleanEmail
      }
      if (businessPhone != null) {
        wsUpdate["phone"] = businessPhone.trim().take(30)
      } else if (businessName.isNotBlank() && cleanPhone.isNotBlank()) {
        wsUpdate["phone"] = cleanPhone
      }
      userDoc(uid).set(wsUpdate, com.google.firebase.firestore.SetOptions.merge()).await()

      Result.success(
        AdminAccount(
          id = targetId,
          userId = uid,
          name = finalName,
          email = cleanEmail,
          phone = cleanPhone,
          passwordHash = finalHash,
          primaryWorkspaceId = primaryWs
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  /**
   * Alur Login Otomatis (Single Usaha):
   * 1. Cek Daftar Admin -> cocokkan Email / No. HP (08...) & password.
   * 2. Jika bukan Admin, cek daftar Karyawan pada usaha ini.
   */
  suspend fun resolveAutoLogin(
    identifier: String,
    password: String
  ): Result<ActiveOperatorSession> {
    return try {
      val authUid = requireUserId()
      val uid = requireWorkspaceOwnerUid()
      val rawId = identifier.trim()
      if (rawId.isBlank() || password.isBlank()) {
        return Result.failure(IllegalArgumentException("Email / No. HP dan password wajib diisi."))
      }
      val isEmail = rawId.contains("@")
      val normEmail = if (isEmail) normalizeEmail(rawId) else ""
      val normPhone = if (!isEmail) normalizePhoneTo08(rawId) else ""
      val pwHash = hashPasswordSha256(password)

      // Langkah 1: Deteksi Admin (khusus perangkat/sesi Google Pemilik)
      if (authUid == uid && isWorkspaceOwner()) {
        val adminSnap = userDoc(uid).collection("admins").get().await()
        for (doc in adminSnap.documents) {
          val admin = doc.toObject(AdminAccount::class.java) ?: continue
          val matchesContact = if (isEmail) {
            normalizeEmail(admin.email) == normEmail
          } else {
            normPhone.isNotBlank() && normalizePhoneTo08(admin.phone) == normPhone
          }
          if (matchesContact && admin.passwordHash.isNotBlank() && admin.passwordHash == pwHash) {
            return Result.success(
              ActiveOperatorSession(
                isAdmin = true,
                displayName = admin.name.ifBlank { "Admin / Pemilik" },
                email = admin.email,
                phone = admin.phone,
                roleLabel = "Admin",
                workspaceId = PRIMARY_WORKSPACE_ID,
                employeeId = "",
                permissions = emptySet()
              )
            )
          }
        }
      }

      // Langkah 2: Deteksi Karyawan
      val empSnap = userDoc(uid).collection("employees").get().await()
      for (doc in empSnap.documents) {
        val emp = doc.toObject(Employee::class.java) ?: continue
        val matchesContact = if (isEmail) {
          normalizeEmail(emp.email) == normEmail
        } else {
          normPhone.isNotBlank() && normalizePhoneTo08(emp.phone) == normPhone
        }
        if (matchesContact && emp.accessCodeHash.isNotBlank() && emp.accessCodeHash == pwHash) {
          if (!emp.active) {
            return Result.failure(
              IllegalStateException("Akun karyawan \"${emp.name}\" sedang nonaktif. Hubungi Admin.")
            )
          }
          return Result.success(
            ActiveOperatorSession(
              isAdmin = false,
              displayName = emp.name,
              email = emp.email,
              phone = emp.phone,
              roleLabel = emp.role.ifBlank { "Kasir" },
              workspaceId = PRIMARY_WORKSPACE_ID,
              employeeId = emp.id,
              permissions = emp.permissions.toSet()
            )
          )
        }
      }

      val errMsg = if (isWorkspaceOwner()) {
        "Email / No. HP atau password tidak cocok dengan akun Admin maupun Karyawan."
      } else {
        "No. HP / Email atau password tidak cocok dengan akun Karyawan yang terdaftar."
      }
      Result.failure(IllegalArgumentException(errMsg))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun updateBusinessProfile(fields: Map<String, Any>): Result<Unit> {
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireWorkspaceOwnerUid()
      docPath = workspacePath(uid, wsId)
      val payload = fields.toMutableMap().apply {
        if (!isWorkspaceOwner()) {
          remove("ownerAdminId")
          remove("ownerEmail")
        }
        this["updatedAt"] = FieldValue.serverTimestamp()
      }
      workspaceRoot(uid, wsId).update(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  // --- CATEGORIES ---
  suspend fun saveCategory(id: String?, name: String): Result<Unit> {
    val cleanName = name.trim().take(80)
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/categories"
    return try {
      require(cleanName.isNotBlank()) { "Nama kategori wajib diisi." }
      val uid = requireWorkspaceOwnerUid()
      val root = workspaceRoot(uid, wsId)
      val col = root.collection("categories")
      if (id.isNullOrBlank()) {
        val ref = col.document()
        docPath = ref.path
        ref.set(
          mapOf(
            "userId" to uid,
            "name" to cleanName,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      } else {
        val ref = col.document(id)
        docPath = ref.path
        val existingCatSnap = try {
          ref.get().await()
        } catch (_: Exception) {
          null
        }
        val oldName = existingCatSnap?.getString("name")?.trim().orEmpty()
        ref.update(mapOf("name" to cleanName, "updatedAt" to FieldValue.serverTimestamp())).await()

        val productDocs = root.collection("products").get().await().documents
        val matchingProducts = productDocs.filter { pDoc ->
          val pCatId = pDoc.getString("categoryId").orEmpty()
          val pCatName = pDoc.getString("categoryName").orEmpty().trim()
          pCatId == id || (pCatId.isBlank() && oldName.isNotBlank() && pCatName.equals(oldName, ignoreCase = true))
        }
        matchingProducts.chunked(400).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { pDoc ->
            batch.update(
              pDoc.reference,
              mapOf(
                "categoryId" to id,
                "categoryName" to cleanName,
                "updatedAt" to FieldValue.serverTimestamp()
              )
            )
          }
          batch.commit().await()
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteCategory(id: String): Result<Unit> =
    deleteSubdocument("categories", id)

  // --- PRODUCTS ---
  suspend fun saveProduct(product: Product): Result<Unit> {
    val cleanName = product.name.trim().take(120)
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/products"
    return try {
      require(cleanName.isNotBlank()) { "Nama produk wajib diisi." }
      val uid = requireWorkspaceOwnerUid()
      val col = workspaceRoot(uid, wsId).collection("products")
      val baseFields = mapOf(
        "name" to cleanName,
        "categoryId" to product.categoryId.take(128),
        "categoryName" to product.categoryName.take(80),
        "forRent" to product.forRent,
        "forSale" to product.forSale,
        "rentPrice" to product.rentPrice.coerceIn(0L, 1_000_000_000L),
        "rentUnit" to safeRentUnit(product.rentUnit),
        "salePrice" to product.salePrice.coerceIn(0L, 1_000_000_000L),
        "costPrice" to product.costPrice.coerceIn(0L, 1_000_000_000L),
        "description" to product.description.take(500),
        "useStock" to product.useStock,
        "stock" to product.stock.coerceIn(0L, 1_000_000L),
        "available" to product.available,
        "imageKey" to product.imageKey.take(150_000),
        "packagePrices" to product.packagePrices.take(20).map { it.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
      )
      if (product.id.isBlank()) {
        val ref = col.document()
        docPath = ref.path
        ref.set(
          baseFields + mapOf(
            "userId" to uid,
            "createdAt" to FieldValue.serverTimestamp()
          )
        ).await()
      } else {
        val ref = col.document(product.id)
        docPath = ref.path
        ref.update(baseFields).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteProduct(id: String): Result<Unit> =
    deleteSubdocument("products", id)

  // --- PACKAGES ---
  suspend fun savePackage(pkg: ProductPackage): Result<Unit> {
    val cleanName = pkg.name.trim().take(120)
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/packages"
    return try {
      require(cleanName.isNotBlank()) { "Nama paket wajib diisi." }
      val uid = requireWorkspaceOwnerUid()
      val col = workspaceRoot(uid, wsId).collection("packages")
      val baseFields = mapOf(
        "name" to cleanName,
        "description" to pkg.description.take(400),
        "price" to pkg.price.coerceIn(0L, 1_000_000_000L),
        "duration" to pkg.duration.coerceIn(1L, 365L),
        "rentUnit" to safeRentUnit(pkg.rentUnit),
        "itemNames" to pkg.itemNames.take(30),
        "items" to pkg.items.take(30).map { it.toMap() },
        "available" to pkg.available,
        "updatedAt" to FieldValue.serverTimestamp()
      )
      if (pkg.id.isBlank()) {
        val ref = col.document()
        docPath = ref.path
        ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
      } else {
        val ref = col.document(pkg.id)
        docPath = ref.path
        ref.update(baseFields).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deletePackage(id: String): Result<Unit> =
    deleteSubdocument("packages", id)

  // --- CUSTOMERS ---
  suspend fun saveCustomer(customer: Customer): Result<Customer> {
    val cleanName = customer.name.trim().take(100)
    val cleanPhone = normalizePhoneTo62(customer.phone).take(30)
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/customers"
    return try {
      require(cleanName.isNotBlank()) { "Nama pelanggan wajib diisi." }
      require(cleanPhone.isNotBlank()) { "Nomor handphone wajib diisi." }
      val uid = requireWorkspaceOwnerUid()
      val root = workspaceRoot(uid, wsId)
      val col = root.collection("customers")
      val existingDocs = col.get().await().documents
      val duplicateDoc = existingDocs.firstOrNull { doc ->
        doc.id != customer.id && isSamePhone(doc.getString("phone").orEmpty(), cleanPhone)
      }
      if (duplicateDoc != null) {
        val existingName = duplicateDoc.getString("name").orEmpty().ifBlank { "Pelanggan lain" }
        return Result.failure(
          IllegalArgumentException("No. HP sudah terdaftar atas nama \"$existingName\".")
        )
      }
      val oldPhone = if (customer.id.isNotBlank()) {
        existingDocs.firstOrNull { it.id == customer.id }?.getString("phone").orEmpty()
      } else {
        ""
      }

      val baseFields = mapOf(
        "name" to cleanName,
        "phone" to cleanPhone,
        "address" to customer.address.take(300),
        "notes" to customer.notes.take(300),
        "points" to customer.points.coerceIn(0L, 100_000_000L),
        "rewardAccumulation" to customer.rewardAccumulation.coerceAtLeast(0L),
        "rewardAccumulationBaseline" to customer.rewardAccumulationBaseline.coerceAtLeast(0L),
        "rewardCycle" to customer.rewardCycle.coerceAtLeast(0),
        "rewardResetAtMillis" to customer.rewardResetAtMillis.coerceAtLeast(0L),
        "isMember" to customer.isMember,
        "rewardVouchers" to customer.rewardVouchers.map { it.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
      )
      val savedId: String
      if (customer.id.isBlank()) {
        val ref = col.document()
        savedId = ref.id
        docPath = ref.path
        ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
      } else {
        savedId = customer.id
        val ref = col.document(customer.id)
        docPath = ref.path
        ref.update(baseFields).await()

        if (oldPhone.isNotBlank() && !isSamePhone(oldPhone, cleanPhone)) {
          val orphanTrxSnap = root.collection("transactions")
            .whereEqualTo("customerId", "")
            .get()
            .await()
          var linkedOrphans = 0
          orphanTrxSnap.documents.forEach { trxDoc ->
            val trxPhone = trxDoc.getString("customerPhone").orEmpty()
            if (isSamePhone(trxPhone, oldPhone)) {
              trxDoc.reference.update("customerId", savedId).await()
              linkedOrphans++
            }
          }
          if (linkedOrphans > 0) {
            recalculateCustomerRewardAccumulation(uid, wsId, savedId)
          }
        }
      }
      Result.success(customer.copy(id = savedId, userId = uid, name = cleanName, phone = cleanPhone))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteCustomer(id: String): Result<Unit> =
    deleteSubdocument("customers", id)

  // --- EMPLOYEES ---
  suspend fun saveEmployee(employee: Employee): Result<Unit> {
    val cleanName = employee.name.trim().take(100)
    val cleanPhone = normalizePhoneTo08(employee.phone).take(30)
    val cleanEmail = normalizeEmail(employee.email).take(150)
    val cleanRole = employee.role.ifBlank { "Kasir" }.take(50)
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/employees"
    return try {
      require(cleanName.isNotBlank()) { "Nama karyawan wajib diisi." }
      require(cleanPhone.isNotBlank()) { "Nomor handphone wajib diisi." }
      if (!isWorkspaceOwner()) {
        return Result.failure(IllegalStateException("Hanya akun Pemilik usaha yang dapat mengelola data karyawan."))
      }
      val uid = requireUserId()
      val conflict = checkUniqueContact(
        uid = uid,
        rawPhone = cleanPhone,
        rawEmail = cleanEmail,
        excludeEmployeeId = employee.id.ifBlank { null }
      )
      if (conflict != null) {
        return Result.failure(IllegalArgumentException(conflict))
      }

      val col = workspaceRoot(uid, wsId).collection("employees")
      val previousEmail = if (employee.id.isNotBlank()) {
        normalizeEmail(col.document(employee.id).get().await().getString("email").orEmpty())
      } else {
        ""
      }

      val ref = if (employee.id.isBlank()) col.document() else col.document(employee.id)
      val empId = ref.id
      docPath = ref.path
      val baseFields = mapOf(
        "workspaceId" to wsId,
        "name" to cleanName,
        "phone" to cleanPhone,
        "email" to cleanEmail,
        "role" to cleanRole,
        "permissions" to employee.permissions.take(100),
        "accessCodeHash" to employee.accessCodeHash.take(128),
        "active" to employee.active,
        "updatedAt" to FieldValue.serverTimestamp()
      )

      val batch = db.batch()
      if (employee.id.isBlank()) {
        batch.set(ref, baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
      } else {
        batch.update(ref, baseFields)
      }

      if (previousEmail.isNotBlank() && previousEmail != cleanEmail && isValidEmailDocId(previousEmail)) {
        val oldDirRef = employeeDirectoryDoc(previousEmail)
        val oldDirSnap = try {
          oldDirRef.get().await()
        } catch (_: Exception) {
          null
        }
        if (oldDirSnap?.exists() == true && oldDirSnap.getString("ownerUid") == uid) {
          batch.delete(oldDirRef)
        }
      }

      if (cleanEmail.isNotBlank()) {
        val dirRef = employeeDirectoryDoc(cleanEmail)
        val dirPayload = buildEmployeeDirectoryMap(
          ownerUid = uid,
          employeeId = empId,
          email = cleanEmail,
          name = cleanName,
          role = cleanRole,
          active = employee.active
        )
        val dirSnap = try {
          dirRef.get().await()
        } catch (_: Exception) {
          null
        }
        if (dirSnap == null || !dirSnap.exists()) {
          batch.set(dirRef, dirPayload)
        } else if (dirSnap.getString("ownerUid") == uid) {
          batch.update(dirRef, dirPayload)
        } else {
          return Result.failure(IllegalArgumentException("Email $cleanEmail sudah terdaftar di usaha lain."))
        }
      }

      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteEmployee(id: String): Result<Unit> {
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/employees/$id"
    return try {
      if (!isWorkspaceOwner()) {
        return Result.failure(IllegalStateException("Hanya akun Pemilik usaha yang dapat menghapus karyawan."))
      }
      val uid = requireUserId()
      require(id.isNotBlank()) { "ID dokumen tidak valid." }
      val empRef = workspaceRoot(uid, _activeWorkspaceId.value).collection("employees").document(id)
      docPath = empRef.path
      val empSnap = empRef.get().await()
      val oldEmail = normalizeEmail(empSnap.getString("email").orEmpty())
      val batch = db.batch()
      batch.delete(empRef)
      if (isValidEmailDocId(oldEmail)) {
        val dirRef = employeeDirectoryDoc(oldEmail)
        val dirSnap = try {
          dirRef.get().await()
        } catch (_: Exception) {
          null
        }
        if (dirSnap?.exists() == true && dirSnap.getString("ownerUid") == uid) {
          batch.delete(dirRef)
        }
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  // --- PROMOS ---
  suspend fun savePromo(promo: Promo): Result<Unit> {
    val cleanCode = promo.code.trim().uppercase().take(40)
    val cleanName = promo.name.trim().take(100)
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/promos"
    return try {
      require(cleanCode.isNotBlank() && cleanName.isNotBlank()) { "Kode dan nama promo wajib diisi." }
      val uid = requireWorkspaceOwnerUid()
      val col = workspaceRoot(uid, wsId).collection("promos")
      val baseFields = mapOf(
        "code" to cleanCode,
        "name" to cleanName,
        "discountType" to if (promo.discountType == "Persentase") "Persentase" else "Nominal",
        "discountValue" to promo.discountValue.coerceIn(0L, 1_000_000_000L),
        "minTransaction" to promo.minTransaction.coerceIn(0L, 10_000_000_000L),
        "transactionScope" to promo.transactionScopeLabel().take(50),
        "applyToRent" to promo.effectiveApplyToRent(),
        "applyToSale" to promo.effectiveApplyToSale(),
        "applyToMember" to promo.effectiveApplyToMember(),
        "applyToNewCustomer" to promo.effectiveApplyToNewCustomer(),
        "followerRequirement" to promo.followerRequirement.take(50),
        "appliesTo" to promo.appliesTo.ifBlank { "Semua" }.take(50),
        "description" to promo.description.take(300),
        "active" to promo.active,
        "updatedAt" to FieldValue.serverTimestamp()
      )
      if (promo.id.isBlank()) {
        val ref = col.document()
        docPath = ref.path
        ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
      } else {
        val ref = col.document(promo.id)
        docPath = ref.path
        ref.update(baseFields).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deletePromo(id: String): Result<Unit> =
    deleteSubdocument("promos", id)

  // --- CASHBOOKS & ENTRIES ---
  suspend fun saveCashbook(cashbook: Cashbook): Result<Unit> {
    val cleanName = cashbook.name.trim().take(80)
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/cashbooks"
    return try {
      require(cleanName.isNotBlank()) { "Nama buku kas wajib diisi." }
      val uid = requireWorkspaceOwnerUid()
      val col = workspaceRoot(uid, wsId).collection("cashbooks")
      val baseFields = mapOf(
        "name" to cleanName,
        "balance" to cashbook.balance.coerceIn(-10_000_000_000L, 10_000_000_000L),
        "notes" to cashbook.notes.take(300),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      if (cashbook.id.isBlank()) {
        val ref = col.document()
        docPath = ref.path
        ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
      } else {
        val ref = col.document(cashbook.id)
        docPath = ref.path
        ref.update(baseFields).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteCashbook(id: String): Result<Unit> =
    deleteSubdocument("cashbooks", id)

  suspend fun saveCashEntry(entry: CashEntry): Result<Unit> {
    val cleanTitle = entry.title.trim().take(120)
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/cashEntries"
    return try {
      require(cleanTitle.isNotBlank()) { "Judul catatan kas wajib diisi." }
      val uid = requireWorkspaceOwnerUid()
      val col = workspaceRoot(uid, wsId).collection("cashEntries")
      val baseFields = mapOf(
        "cashbookId" to entry.cashbookId.take(128),
        "cashbookName" to entry.cashbookName.take(80),
        "entryType" to if (entry.entryType == "Pengeluaran") "Pengeluaran" else "Pemasukan",
        "title" to cleanTitle,
        "amount" to entry.amount.coerceIn(0L, 10_000_000_000L),
        "category" to entry.category.take(60),
        "notes" to entry.notes.take(300),
        "occurredAtMillis" to entry.occurredAtMillis.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      if (entry.id.isBlank()) {
        val ref = col.document()
        docPath = ref.path
        ref.set(baseFields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
      } else {
        val ref = col.document(entry.id)
        docPath = ref.path
        ref.update(baseFields).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteCashEntry(id: String): Result<Unit> =
    deleteSubdocument("cashEntries", id)

  // --- TRANSACTIONS ---
  private suspend fun recalculateCustomerRewardAccumulation(
    uid: String,
    wsId: String,
    customerId: String
  ) {
    val cleanCustId = customerId.trim()
    if (cleanCustId.isBlank()) return
    val root = workspaceRoot(uid, wsId)
    val custRef = root.collection("customers").document(cleanCustId)
    val custSnap = custRef.get().await()
    if (!custSnap.exists()) return
    val cust = custSnap.toObject(Customer::class.java)
    val baseline = cust?.rewardAccumulationBaseline ?: 0L
    val cycle = cust?.rewardCycle ?: 0
    val resetAt = cust?.rewardResetAtMillis ?: 0L
    val trxSnap = root.collection("transactions")
      .whereEqualTo("customerId", cleanCustId)
      .get()
      .await()
    val totalAccum = if (baseline > 0L || cycle > 0) {
      val lifetime = trxSnap.documents.sumOf { doc ->
        val trx = doc.toObject(RentalTransaction::class.java) ?: return@sumOf 0L
        if (trx.deleted) 0L else computeTransactionRewardAmount(trx)
      }.coerceAtLeast(0L)
      (lifetime - baseline).coerceAtLeast(0L)
    } else {
      trxSnap.documents.sumOf { doc ->
        val trx = doc.toObject(RentalTransaction::class.java) ?: return@sumOf 0L
        if (trx.deleted) return@sumOf 0L
        val trxTime = trx.createdAt?.toDate()?.time ?: trx.startMillis
        if (resetAt > 0L && trxTime <= resetAt) 0L else computeTransactionRewardAmount(trx)
      }.coerceAtLeast(0L)
    }
    custRef.update(
      mapOf(
        "rewardAccumulation" to totalAccum,
        "updatedAt" to FieldValue.serverTimestamp()
      )
    ).await()
  }

  private fun computeProductStockUsage(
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
            val compQty = comp.quantity.coerceAtLeast(1L) * qty
            usage[pid] = (usage[pid] ?: 0L) + compQty
          }
        }
      }
    }
    return usage
  }

  private suspend fun applyStockDeltaForItems(
    uid: String,
    wsId: String,
    oldItems: List<TransactionItem>,
    wasDeducted: Boolean,
    newItems: List<TransactionItem>,
    shouldDeduct: Boolean
  ) {
    if (!wasDeducted && !shouldDeduct) return
    val root = workspaceRoot(uid, wsId)
    val pkgSnap = root.collection("packages").get().await()
    val packages = pkgSnap.toObjects(ProductPackage::class.java)
    val prodSnap = root.collection("products").get().await()
    val products = prodSnap.toObjects(Product::class.java)

    val oldUsage = if (wasDeducted) computeProductStockUsage(oldItems, packages, products) else emptyMap()
    val newUsage = if (shouldDeduct) computeProductStockUsage(newItems, packages, products) else emptyMap()
    val allIds = oldUsage.keys + newUsage.keys
    val prodMap = products.associateBy { it.id }

    allIds.forEach { pid ->
      val prod = prodMap[pid] ?: return@forEach
      if (!prod.useStock) return@forEach
      val delta = (oldUsage[pid] ?: 0L) - (newUsage[pid] ?: 0L)
      if (delta != 0L) {
        val nextStock = (prod.stock + delta).coerceAtLeast(0L)
        root.collection("products").document(pid).update(
          mapOf(
            "stock" to nextStock,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      }
    }
  }

  private suspend fun updateCustomerRewardVoucherStatus(
    uid: String,
    wsId: String,
    customerId: String,
    voucherId: String,
    markUsed: Boolean
  ) {
    if (customerId.isBlank() || voucherId.isBlank()) return
    val custRef = workspaceRoot(uid, wsId).collection("customers").document(customerId)
    val custSnap = custRef.get().await()
    val customer = custSnap.toObject(Customer::class.java) ?: return
    val now = System.currentTimeMillis()
    var changed = false
    val updatedVouchers = customer.rewardVouchers.map { voucher ->
      if (voucher.id == voucherId) {
        if (markUsed && voucher.status == "Tersedia") {
          changed = true
          voucher.copy(status = "Sudah Dipakai", usedAtMillis = now)
        } else if (!markUsed && voucher.status == "Sudah Dipakai") {
          changed = true
          voucher.copy(status = "Tersedia", usedAtMillis = 0L)
        } else {
          voucher
        }
      } else {
        voucher
      }
    }
    if (changed) {
      custRef.update(
        mapOf(
          "rewardVouchers" to updatedVouchers.map { it.toMap() },
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
    }
  }

  suspend fun saveTransaction(trx: RentalTransaction, pointsAwarded: Long = 0L): Result<String> {
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/transactions"
    return try {
      val uid = requireWorkspaceOwnerUid()
      val root = workspaceRoot(uid, wsId)
      val col = root.collection("transactions")
      val shouldDeductNow = trx.transactionStatus != "Dibatalkan"
      val mutableFields = mapOf(
        "saleOnly" to trx.saleOnly,
        "customTimeEnabled" to trx.customTimeEnabled,
        "startMillis" to trx.startMillis.coerceAtLeast(0L),
        "endMillis" to trx.endMillis.coerceAtLeast(0L),
        "durationValue" to trx.durationValue.coerceIn(0L, 10_000L),
        "rentUnit" to safeRentUnit(trx.rentUnit),
        "customerId" to trx.customerId.take(128),
        "customerName" to trx.customerName.take(100),
        "customerPhone" to trx.customerPhone.take(30),
        "deliveryEnabled" to trx.deliveryEnabled,
        "paymentStatus" to safePaymentStatus(trx.paymentStatus),
        "transactionStatus" to safeTransactionStatus(trx.transactionStatus),
        "paymentMethod" to trx.paymentMethod.take(40),
        "paidAmount" to trx.paidAmount.coerceIn(0L, 10_000_000_000L),
        "cashbookId" to trx.cashbookId.take(128),
        "cashbookName" to trx.cashbookName.take(80),
        "collateralUri" to trx.collateralUri.take(150_000),
        "collateralName" to trx.collateralName.take(120),
        "notes" to trx.notes.take(500),
        "promoCode" to trx.promoCode.take(40),
        "discountEnabled" to trx.discountEnabled,
        "discountType" to if (trx.discountType == "Persentase") "Persentase" else "Nominal",
        "discountValue" to trx.discountValue.coerceIn(0L, 1_000_000_000L),
        "subtotal" to trx.subtotal.coerceIn(0L, 10_000_000_000L),
        "discountAmount" to trx.discountAmount.coerceIn(0L, 10_000_000_000L),
        "rewardVoucherId" to trx.rewardVoucherId.take(128),
        "rewardLabel" to trx.rewardLabel.take(80),
        "rewardDiscountAmount" to trx.rewardDiscountAmount.coerceIn(0L, 10_000_000_000L),
        "stockDeducted" to shouldDeductNow,
        "totalAmount" to trx.totalAmount.coerceIn(0L, 10_000_000_000L),
        "items" to trx.items.take(50).map { it.toMap() },
        "extraFees" to trx.extraFees.take(20).map { it.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
      )
      val savedId: String
      var previousCustomerId = ""
      var oldTrx: RentalTransaction? = null
      if (trx.id.isBlank()) {
        val ref = col.document()
        savedId = ref.id
        docPath = ref.path
        ref.set(
          mutableFields + mapOf(
            "userId" to uid,
            "receiptNumber" to trx.receiptNumber.ifBlank { "TRX/00001" }.take(60),
            "cashierName" to trx.cashierName.take(100),
            "deleted" to false,
            "deletedAtMillis" to 0L,
            "createdAt" to FieldValue.serverTimestamp()
          )
        ).await()
        if (trx.customerId.isNotBlank() && trx.transactionStatus != "Dibatalkan" && pointsAwarded > 0L) {
          val custRef = root.collection("customers").document(trx.customerId)
          val custSnap = custRef.get().await()
          if (custSnap.exists()) {
            val prevPts = custSnap.getLong("points") ?: 0L
            custRef.update(
              mapOf(
                "points" to (prevPts + pointsAwarded).coerceIn(0L, 100_000_000L),
                "updatedAt" to FieldValue.serverTimestamp()
              )
            ).await()
          }
        }
      } else {
        savedId = trx.id
        val ref = col.document(trx.id)
        docPath = ref.path
        oldTrx = ref.get().await().toObject(RentalTransaction::class.java)
        previousCustomerId = oldTrx?.customerId.orEmpty()
        val updatePayload = if (oldTrx?.cashierName.isNullOrBlank() && trx.cashierName.isNotBlank()) {
          mutableFields + mapOf("cashierName" to trx.cashierName.take(100))
        } else {
          mutableFields
        }
        ref.update(updatePayload).await()
      }

      applyStockDeltaForItems(
        uid = uid,
        wsId = wsId,
        oldItems = oldTrx?.items.orEmpty(),
        wasDeducted = oldTrx?.stockDeducted == true,
        newItems = trx.items,
        shouldDeduct = shouldDeductNow
      )

      if (oldTrx != null && oldTrx.rewardVoucherId.isNotBlank() &&
        (oldTrx.rewardVoucherId != trx.rewardVoucherId || !shouldDeductNow || oldTrx.customerId != trx.customerId)
      ) {
        updateCustomerRewardVoucherStatus(uid, wsId, oldTrx.customerId, oldTrx.rewardVoucherId, markUsed = false)
      }
      if (shouldDeductNow && trx.customerId.isNotBlank() && trx.rewardVoucherId.isNotBlank() && trx.rewardDiscountAmount > 0L) {
        updateCustomerRewardVoucherStatus(uid, wsId, trx.customerId, trx.rewardVoucherId, markUsed = true)
      }

      if (previousCustomerId.isNotBlank() && previousCustomerId != trx.customerId) {
        recalculateCustomerRewardAccumulation(uid, wsId, previousCustomerId)
      }
      if (trx.customerId.isNotBlank()) {
        recalculateCustomerRewardAccumulation(uid, wsId, trx.customerId)
      }
      Result.success(savedId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  @Suppress("UNCHECKED_CAST")
  suspend fun updateTransactionFields(id: String, fields: Map<String, Any>): Result<Unit> {
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/transactions/$id"
    return try {
      val uid = requireWorkspaceOwnerUid()
      require(id.isNotBlank()) { "ID transaksi tidak valid." }
      val root = workspaceRoot(uid, wsId)
      val ref = root.collection("transactions").document(id)
      docPath = ref.path
      val oldTrx = ref.get().await().toObject(RentalTransaction::class.java)
      val existingCustomerId = oldTrx?.customerId.orEmpty()

      val newStatus = (fields["transactionStatus"] as? String) ?: oldTrx?.transactionStatus.orEmpty()
      val shouldDeductNow = newStatus != "Dibatalkan"
      val newItems = (fields["items"] as? List<Map<String, Any>>)?.map { m ->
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
      } ?: oldTrx?.items.orEmpty()

      val payload = fields.toMutableMap().apply {
        if (oldTrx != null && (oldTrx.stockDeducted != shouldDeductNow || fields.containsKey("items"))) {
          this["stockDeducted"] = shouldDeductNow
        }
        this["updatedAt"] = FieldValue.serverTimestamp()
      }
      ref.update(payload).await()

      if (oldTrx != null && (oldTrx.stockDeducted != shouldDeductNow || fields.containsKey("items"))) {
        applyStockDeltaForItems(
          uid = uid,
          wsId = wsId,
          oldItems = oldTrx.items,
          wasDeducted = oldTrx.stockDeducted,
          newItems = newItems,
          shouldDeduct = shouldDeductNow
        )
      }
      if (oldTrx != null && oldTrx.transactionStatus != "Dibatalkan" && newStatus == "Dibatalkan" &&
        oldTrx.customerId.isNotBlank() && oldTrx.rewardVoucherId.isNotBlank()
      ) {
        updateCustomerRewardVoucherStatus(uid, wsId, oldTrx.customerId, oldTrx.rewardVoucherId, markUsed = false)
      }

      val newCustomerId = (fields["customerId"] as? String).orEmpty()
      if (existingCustomerId.isNotBlank() && existingCustomerId != newCustomerId) {
        recalculateCustomerRewardAccumulation(uid, wsId, existingCustomerId)
      }
      val targetCustomerId = newCustomerId.ifBlank { existingCustomerId }
      if (targetCustomerId.isNotBlank()) {
        recalculateCustomerRewardAccumulation(uid, wsId, targetCustomerId)
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteTransaction(id: String): Result<Unit> {
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/transactions/$id"
    return try {
      val uid = requireWorkspaceOwnerUid()
      require(id.isNotBlank()) { "ID dokumen tidak valid." }
      val ref = workspaceRoot(uid, wsId).collection("transactions").document(id)
      docPath = ref.path
      val oldTrx = ref.get().await().toObject(RentalTransaction::class.java)
      val existingCustomerId = oldTrx?.customerId.orEmpty()
      if (oldTrx != null && !oldTrx.deleted) {
        ref.update(
          mapOf(
            "deleted" to true,
            "deletedAtMillis" to System.currentTimeMillis(),
            "stockDeducted" to false,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
        if (oldTrx.stockDeducted) {
          applyStockDeltaForItems(
            uid = uid,
            wsId = wsId,
            oldItems = oldTrx.items,
            wasDeducted = true,
            newItems = emptyList(),
            shouldDeduct = false
          )
        }
        if (oldTrx.transactionStatus != "Dibatalkan" &&
          oldTrx.customerId.isNotBlank() && oldTrx.rewardVoucherId.isNotBlank()
        ) {
          updateCustomerRewardVoucherStatus(uid, wsId, oldTrx.customerId, oldTrx.rewardVoucherId, markUsed = false)
        }
        if (existingCustomerId.isNotBlank()) {
          recalculateCustomerRewardAccumulation(uid, wsId, existingCustomerId)
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  private suspend fun deleteSubdocument(collectionName: String, id: String): Result<Unit> {
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}/$collectionName/$id"
    return try {
      val uid = requireWorkspaceOwnerUid()
      require(id.isNotBlank()) { "ID dokumen tidak valid." }
      val ref = workspaceRoot(uid, wsId).collection(collectionName).document(id)
      docPath = ref.path
      ref.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun syncBackupSnapshotTimestamp(): Result<Unit> {
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireWorkspaceOwnerUid()
      val root = workspaceRoot(uid, wsId)
      docPath = root.path
      root.set(
        mapOf(
          "lastBackupAtMillis" to System.currentTimeMillis(),
          "updatedAt" to FieldValue.serverTimestamp()
        ),
        com.google.firebase.firestore.SetOptions.merge()
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun restoreWorkspaceBackup(state: com.example.ui.state.RentTapWorkspaceState): Result<Unit> {
    val wsId = _activeWorkspaceId.value
    var docPath = "users/${resolvedWorkspaceOwnerUid ?: auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireWorkspaceOwnerUid()
      val root = workspaceRoot(uid, wsId)
      docPath = root.path

      val validIdRegex = Regex("^[a-zA-Z0-9_\\-]+$")
      fun docRefFor(collection: String, rawId: String): DocumentReference {
        val col = root.collection(collection)
        return if (rawId.isNotBlank() && rawId.length <= 128 && validIdRegex.matches(rawId)) {
          col.document(rawId)
        } else {
          col.document()
        }
      }

      val ops = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()
      val profileMap = state.profile.toCreateMap(uid).toMutableMap().apply {
        remove("createdAt")
        if (!isWorkspaceOwner()) {
          remove("ownerAdminId")
          remove("ownerEmail")
        }
        put("seededDemoData", true)
        put("seededDefaultPackages", true)
        put("updatedAt", FieldValue.serverTimestamp())
      }
      ops.add(root to profileMap)

      state.categories.forEach { cat ->
        ops.add(
          docRefFor("categories", cat.id) to mapOf(
            "userId" to uid,
            "name" to cat.name.take(80),
            "imageKey" to cat.imageKey.take(200),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }

      state.products.forEach { p ->
        ops.add(
          docRefFor("products", p.id) to mapOf(
            "userId" to uid,
            "name" to p.name.take(120),
            "categoryId" to p.categoryId.take(128),
            "categoryName" to p.categoryName.take(80),
            "forRent" to p.forRent,
            "forSale" to p.forSale,
            "rentPrice" to p.rentPrice.coerceAtLeast(0L),
            "rentUnit" to safeRentUnit(p.rentUnit),
            "salePrice" to p.salePrice.coerceAtLeast(0L),
            "costPrice" to p.costPrice.coerceAtLeast(0L),
            "description" to p.description.take(500),
            "useStock" to p.useStock,
            "stock" to p.stock.coerceAtLeast(0L),
            "available" to p.available,
            "imageKey" to p.imageKey.take(150_000),
            "packagePrices" to p.packagePrices.map { it.toMap() },
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }

      state.packages.forEach { pk ->
        ops.add(
          docRefFor("packages", pk.id) to mapOf(
            "userId" to uid,
            "name" to pk.name.take(120),
            "description" to pk.description.take(400),
            "price" to pk.price.coerceAtLeast(0L),
            "duration" to pk.duration.coerceAtLeast(1L),
            "rentUnit" to safeRentUnit(pk.rentUnit),
            "itemNames" to pk.itemNames.take(50),
            "items" to pk.items.map { it.toMap() },
            "available" to pk.available,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }

      state.customers.forEach { cu ->
        ops.add(
          docRefFor("customers", cu.id) to mapOf(
            "userId" to uid,
            "name" to cu.name.take(100),
            "phone" to cu.phone.take(30),
            "address" to cu.address.take(300),
            "notes" to cu.notes.take(400),
            "points" to cu.points.coerceAtLeast(0L),
            "rewardAccumulation" to cu.rewardAccumulation.coerceAtLeast(0L),
            "rewardAccumulationBaseline" to cu.rewardAccumulationBaseline.coerceAtLeast(0L),
            "rewardCycle" to cu.rewardCycle.coerceAtLeast(0),
            "rewardResetAtMillis" to cu.rewardResetAtMillis.coerceAtLeast(0L),
            "isMember" to cu.isMember,
            "rewardVouchers" to cu.rewardVouchers.map { it.toMap() },
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }

      if (isWorkspaceOwner()) {
        state.employees.forEach { emp ->
          ops.add(
            docRefFor("employees", emp.id) to mapOf(
              "userId" to uid,
              "workspaceId" to wsId,
              "name" to emp.name.take(100),
              "phone" to normalizePhoneTo08(emp.phone).take(30),
              "email" to normalizeEmail(emp.email).take(150),
              "role" to emp.role.ifBlank { "Kasir" }.take(50),
              "permissions" to emp.permissions.distinct().take(120),
              "accessCodeHash" to emp.accessCodeHash.take(128),
              "active" to emp.active,
              "approved" to emp.approved,
              "updatedAt" to FieldValue.serverTimestamp()
            )
          )
        }
      }

      state.promos.forEach { pr ->
        val promoMap = mutableMapOf<String, Any>(
          "userId" to uid,
          "code" to pr.code.take(40),
          "name" to pr.name.take(100),
          "discountType" to pr.discountType.take(20),
          "discountValue" to pr.discountValue.coerceAtLeast(0L),
          "minTransaction" to pr.minTransaction.coerceAtLeast(0L),
          "transactionScope" to pr.transactionScope.take(40),
          "followerRequirement" to pr.followerRequirement.take(60),
          "appliesTo" to pr.appliesTo.take(40),
          "description" to pr.description.take(300),
          "active" to pr.active,
          "updatedAt" to FieldValue.serverTimestamp()
        )
        pr.applyToRent?.let { promoMap["applyToRent"] = it }
        pr.applyToSale?.let { promoMap["applyToSale"] = it }
        pr.applyToMember?.let { promoMap["applyToMember"] = it }
        pr.applyToNewCustomer?.let { promoMap["applyToNewCustomer"] = it }
        ops.add(docRefFor("promos", pr.id) to promoMap)
      }

      state.cashbooks.forEach { cb ->
        ops.add(
          docRefFor("cashbooks", cb.id) to mapOf(
            "userId" to uid,
            "name" to cb.name.take(100),
            "balance" to cb.balance,
            "notes" to cb.notes.take(300),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }

      state.cashEntries.forEach { ce ->
        ops.add(
          docRefFor("cashEntries", ce.id) to mapOf(
            "userId" to uid,
            "cashbookId" to ce.cashbookId.take(128),
            "cashbookName" to ce.cashbookName.take(100),
            "entryType" to ce.entryType.take(30),
            "title" to ce.title.take(120),
            "amount" to ce.amount.coerceAtLeast(0L),
            "category" to ce.category.take(80),
            "notes" to ce.notes.take(300),
            "occurredAtMillis" to ce.occurredAtMillis,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }

      (state.transactions + state.deletedTransactions).forEach { trx ->
        ops.add(
          docRefFor("transactions", trx.id) to mapOf(
            "userId" to uid,
            "receiptNumber" to trx.receiptNumber.take(60),
            "saleOnly" to trx.saleOnly,
            "customTimeEnabled" to trx.customTimeEnabled,
            "startMillis" to trx.startMillis,
            "endMillis" to trx.endMillis,
            "durationValue" to trx.durationValue.coerceAtLeast(1L),
            "rentUnit" to safeRentUnit(trx.rentUnit),
            "customerId" to trx.customerId.take(128),
            "customerName" to trx.customerName.take(100),
            "customerPhone" to trx.customerPhone.take(30),
            "cashierName" to trx.cashierName.take(100),
            "deliveryEnabled" to trx.deliveryEnabled,
            "paymentStatus" to safePaymentStatus(trx.paymentStatus),
            "transactionStatus" to safeTransactionStatus(trx.transactionStatus),
            "paymentMethod" to trx.paymentMethod.take(40),
            "paidAmount" to trx.paidAmount.coerceAtLeast(0L),
            "cashbookId" to trx.cashbookId.take(128),
            "cashbookName" to trx.cashbookName.take(100),
            "collateralUri" to trx.collateralUri.take(150_000),
            "collateralName" to trx.collateralName.take(100),
            "notes" to trx.notes.take(400),
            "promoCode" to trx.promoCode.take(40),
            "discountEnabled" to trx.discountEnabled,
            "discountType" to trx.discountType.take(20),
            "discountValue" to trx.discountValue.coerceAtLeast(0L),
            "subtotal" to trx.subtotal.coerceAtLeast(0L),
            "discountAmount" to trx.discountAmount.coerceAtLeast(0L),
            "rewardVoucherId" to trx.rewardVoucherId.take(128),
            "rewardLabel" to trx.rewardLabel.take(120),
            "rewardDiscountAmount" to trx.rewardDiscountAmount.coerceAtLeast(0L),
            "stockDeducted" to trx.stockDeducted,
            "totalAmount" to trx.totalAmount.coerceAtLeast(0L),
            "items" to trx.items.map { it.toMap() },
            "extraFees" to trx.extraFees.map { it.toMap() },
            "deleted" to trx.deleted,
            "deletedAtMillis" to trx.deletedAtMillis,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }

      ops.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { (ref, map) ->
          batch.set(ref, map, com.google.firebase.firestore.SetOptions.merge())
        }
        batch.commit().await()
      }

      if (isWorkspaceOwner()) {
        syncEmployeeDirectoryForOwner(uid)
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }
}
