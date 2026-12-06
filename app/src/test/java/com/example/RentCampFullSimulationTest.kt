package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Customer
import com.example.data.model.PackageComponentItem
import com.example.data.model.Product
import com.example.data.model.ProductPackage
import com.example.data.model.RentalTransaction
import com.example.data.model.TransactionItem
import com.example.data.model.computeRecordedLatePenalty
import com.example.data.model.computeTotalLatePenalty
import com.example.data.model.effectiveRemainingAmount
import com.example.data.model.isTransactionOverdue
import com.example.ui.state.RentTapViewModel
import com.example.ui.state.RentTapWorkspaceState
import com.example.ui.state.UiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RentCampFullSimulationTest {

  private fun getSuccessWorkspace(viewModel: RentTapViewModel): RentTapWorkspaceState {
    org.robolectric.shadows.ShadowLooper.idleMainLooper()
    val state = viewModel.workspaceState.value
    assertTrue("Workspace state must be Success", state is UiState.Success)
    return (state as UiState.Success).data
  }

  @Test
  fun `simulate full lifecycle login category member product package and transaction`() {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // 1. Inisialisasi ViewModel
    val viewModel = RentTapViewModel(
      repository = null,
      currentUserId = "test-admin-uid",
      isPreviewMode = true,
      appContext = context
    )

    // 2. Simulasi Login Operator
    var loginSuccess = false
    var loginMessage = ""
    viewModel.loginOperator("admin", "123456") { success, msg ->
      loginSuccess = success
      loginMessage = msg
    }
    assertTrue("Login admin harus berhasil", loginSuccess)
    assertTrue("Pesan login harus valid", loginMessage.contains("Admin"))

    // Update profil usaha
    viewModel.updateProfile(
      mapOf(
        "businessName" to "RentCamp Outdoor Bandung",
        "city" to "Kota Bandung",
        "phone" to "081234567890",
        "address" to "Jl. Ir. H. Juanda No. 120"
      ),
      "Profil usaha berhasil diperbarui"
    )
    var ws = getSuccessWorkspace(viewModel)
    println("DEBUG ws.profile.businessName = '${ws.profile.businessName}'")
    println("DEBUG ws.profile.city = '${ws.profile.city}'")
    assertEquals("RentCamp Outdoor Bandung", ws.profile.businessName)
    assertEquals("Kota Bandung", ws.profile.city)

    // 3. Masukkan Kategori
    viewModel.saveCategory(id = null, name = "Tenda & Shelter")
    viewModel.saveCategory(id = null, name = "Alat Masak & Dapur")
    viewModel.saveCategory(id = null, name = "Carrier & Tas")
    ws = getSuccessWorkspace(viewModel)
    assertEquals(3, ws.categories.size)
    val catTenda = ws.categories.first { it.name == "Tenda & Shelter" }
    val catMasak = ws.categories.first { it.name == "Alat Masak & Dapur" }
    assertNotNull(catTenda)
    assertNotNull(catMasak)

    // 4. Masukkan Member / Pelanggan
    val memberBudi = Customer(
      name = "Budi Santoso",
      phone = "081298765432",
      address = "Jl. Cihampelas No. 45",
      isMember = true,
      points = 100L
    )
    viewModel.saveCustomer(memberBudi) { saved ->
      assertEquals("6281298765432", saved.phone)
      assertTrue(saved.isMember)
    }
    ws = getSuccessWorkspace(viewModel)
    assertEquals(1, ws.customers.size)
    val savedCustomer = ws.customers.first()
    assertEquals("Budi Santoso", savedCustomer.name)
    assertEquals("6281298765432", savedCustomer.phone)
    assertTrue(savedCustomer.isMember)

    // 5. Masukkan Produk Satuan
    val tendaProduk = Product(
      name = "Tenda Dome Kapasitas 4 Orang",
      categoryId = catTenda.id,
      categoryName = catTenda.name,
      forRent = true,
      rentPrice = 50_000L,
      rentUnit = "Hari",
      useStock = true,
      stock = 5L,
      available = true
    )
    viewModel.saveProduct(tendaProduk)

    val komporProduk = Product(
      name = "Kompor Portable Camping",
      categoryId = catMasak.id,
      categoryName = catMasak.name,
      forRent = true,
      rentPrice = 15_000L,
      rentUnit = "Hari",
      useStock = true,
      stock = 10L,
      available = true
    )
    viewModel.saveProduct(komporProduk)

    ws = getSuccessWorkspace(viewModel)
    assertEquals(2, ws.products.size)
    val savedTenda = ws.products.first { it.name.contains("Tenda") }
    val savedKompor = ws.products.first { it.name.contains("Kompor") }
    assertEquals(5L, savedTenda.stock)
    assertEquals(10L, savedKompor.stock)

    // 6. Masukkan Paket Produk
    val paketHiking = ProductPackage(
      name = "Paket Camping Ceria 2 Hari",
      description = "Termasuk Tenda 4P dan Kompor Portable",
      price = 110_000L,
      duration = 2L,
      rentUnit = "Hari",
      itemNames = listOf(savedTenda.name, savedKompor.name),
      items = listOf(
        PackageComponentItem(productId = savedTenda.id, productName = savedTenda.name, quantity = 1L),
        PackageComponentItem(productId = savedKompor.id, productName = savedKompor.name, quantity = 1L)
      ),
      available = true
    )
    viewModel.savePackage(paketHiking)

    ws = getSuccessWorkspace(viewModel)
    assertEquals(1, ws.packages.size)
    val savedPaket = ws.packages.first()
    assertEquals(2, savedPaket.items.size)

    // 7. Buat Transaksi Rental Baru (1x Tenda Satuan + 1x Paket Camping)
    val receiptNumber = viewModel.generateNextReceiptNumber(
      existingTransactions = ws.transactions,
      format = "Default",
      prefix = "TRX",
      city = ws.profile.city
    )
    assertTrue("Nomor resi harus terformat rapi", receiptNumber.startsWith("TRX/"))

    val now = System.currentTimeMillis()
    val endMillis = now + 2 * 86_400_000L

    val itemTenda = TransactionItem(
      productId = savedTenda.id,
      productName = savedTenda.name,
      unitPrice = 50_000L,
      quantity = 1L,
      durationValue = 2L,
      rentUnit = "Hari",
      lineTotal = 100_000L
    )

    val itemPaket = TransactionItem(
      productId = "pkg_${savedPaket.id}",
      productName = savedPaket.name,
      unitPrice = 110_000L,
      quantity = 1L,
      durationValue = 2L,
      rentUnit = "Hari",
      lineTotal = 110_000L,
      componentItems = savedPaket.items
    )

    val grandTotal = itemTenda.lineTotal + itemPaket.lineTotal // 210.000

    val transaksiBaru = RentalTransaction(
      receiptNumber = receiptNumber,
      startMillis = now,
      endMillis = endMillis,
      durationValue = 2L,
      rentUnit = "Hari",
      customerId = savedCustomer.id,
      customerName = savedCustomer.name,
      customerPhone = savedCustomer.phone,
      paymentStatus = "Lunas",
      transactionStatus = "Aktif",
      paymentMethod = "Tunai",
      subtotal = grandTotal,
      paidAmount = grandTotal,
      totalAmount = grandTotal,
      items = listOf(itemTenda, itemPaket),
      stockDeducted = false
    )

    var savedTrxId = ""
    viewModel.saveTransaction(transaksiBaru) { id ->
      savedTrxId = id
    }
    assertTrue("ID transaksi harus terbuat", savedTrxId.isNotBlank())

    // 8. Verifikasi Dampak Transaksi
    ws = getSuccessWorkspace(viewModel)
    assertEquals(1, ws.transactions.size)
    val recordedTrx = ws.transactions.first()
    assertEquals(savedTrxId, recordedTrx.id)
    assertEquals(grandTotal, recordedTrx.paidAmount)

    // Cek Pemotongan Stok Otomatis:
    // Tenda: 5 - 1 (satuan) - 1 (di dalam paket) = 3
    // Kompor: 10 - 1 (di dalam paket) = 9
    val currentTenda = ws.products.first { it.id == savedTenda.id }
    val currentKompor = ws.products.first { it.id == savedKompor.id }
    assertEquals(3L, currentTenda.stock)
    assertEquals(9L, currentKompor.stock)

    // Saat status masih "Aktif", akumulasi reward member belum dihitung (menunggu sewa dikembalikan)
    var currentCustomer = ws.customers.first { it.id == savedCustomer.id }
    assertEquals(0L, currentCustomer.rewardAccumulation)

    // Selesaikan transaksi rental (barang dikembalikan dan lunas)
    viewModel.updateTransactionFields(
      id = recordedTrx.id,
      fields = mapOf("transactionStatus" to "Selesai"),
      successMsg = "Transaksi selesai"
    )
    ws = getSuccessWorkspace(viewModel)

    // Cek Akumulasi Reward Member setelah transaksi "Selesai"
    currentCustomer = ws.customers.first { it.id == savedCustomer.id }
    assertEquals("Akumulasi reward member bertambah setelah sewa selesai dikembalikan", grandTotal, currentCustomer.rewardAccumulation)

    // 9. Uji Logika Denda Keterlambatan (Late Penalty Logic)
    val pastEndMillis = now - (2 * 86_400_000L) // 2 hari lalu
    val overdueTrx = recordedTrx.copy(endMillis = pastEndMillis)
    assertTrue("Harus terdeteksi terlambat", isTransactionOverdue(overdueTrx, now))
    val latePenalty = computeTotalLatePenalty(overdueTrx, now)
    assertTrue("Denda keterlambatan harus dihitung positif", latePenalty > 0L)
  }
}
