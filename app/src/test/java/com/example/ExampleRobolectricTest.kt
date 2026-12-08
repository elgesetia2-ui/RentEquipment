package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Customer
import com.example.data.model.TransactionItem
import com.example.util.ImageCompressionUtils
import com.google.firebase.firestore.PropertyName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("RentCamp", appName)
  }

  @Test
  fun `firestore boolean is-prefixed fields preserve exact PropertyName`() {
    val customerGetterAnn = Customer::class.java.getMethod("isMember").getAnnotation(PropertyName::class.java)
    assertEquals("isMember", customerGetterAnn?.value)

    val itemGetterAnn = TransactionItem::class.java.getMethod("isSale").getAnnotation(PropertyName::class.java)
    assertEquals("isSale", itemGetterAnn?.value)
  }

  @Test
  fun `product model retains costPrice correctly`() {
    val prod = com.example.data.model.Product(name = "Tenda", costPrice = 75000L, salePrice = 150000L)
    assertEquals(75000L, prod.costPrice)
    assertEquals(150000L, prod.salePrice)
  }

  @Test
  fun `compressToDataUri and resolveImageModel roundtrip logo bitmap`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val srcBitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.RED)
    }
    val tempFile = File(context.cacheDir, "test_logo.png")
    FileOutputStream(tempFile).use { fos ->
      srcBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
    }
    srcBitmap.recycle()

    val dataUri = ImageCompressionUtils.compressToDataUri(context, Uri.fromFile(tempFile))
    assertTrue(dataUri.startsWith("data:image/"))

    val model = ImageCompressionUtils.resolveImageModel(dataUri)
    assertTrue(model is ByteArray)

    val decoded = ImageCompressionUtils.decodeBitmapFromUriOrData(context, dataUri)
    assertNotNull(decoded)
    decoded?.recycle()
    tempFile.delete()
  }

  @Test
  fun `launch MainActivity with robolectric`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
      val options = com.google.firebase.FirebaseOptions.Builder()
        .setApplicationId("com.aistudio.rentcamp.vqzmxk")
        .setApiKey("fake-api-key-robolectric")
        .setProjectId("ai-studio-android-renttap-7fe00fb9-12bc-4a15-98f6-6edc9d91a0d6")
        .build()
      com.google.firebase.FirebaseApp.initializeApp(context, options)
    }
    try {
      val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java)
      controller.setup()
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
    } catch (e: Throwable) {
      e.printStackTrace()
      throw e
    }
  }

  @Test
  fun `nodpi raster drawables decode within safe memory bounds`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val ids = listOf(
      R.drawable.ic_custom_app_icon,
      R.drawable.ic_user_app_icon,
      R.drawable.rentcamp_logo_brand,
      R.drawable.rentcamp_login_logo,
      R.drawable.img_store_logo_1795803774595,
      R.drawable.img_gear_headlamp_1795803775670,
      R.drawable.img_gear_sleeping_bag_1795803774935,
      R.drawable.img_gear_trekking_pole_1795803775154
    )
    ids.forEach { resId ->
      val bmp = android.graphics.BitmapFactory.decodeResource(context.resources, resId)
      assertNotNull(bmp)
      assertTrue(bmp.width <= 512 && bmp.height <= 512)
      bmp.recycle()
    }
  }

  @Test
  fun `receipt generator renders with default store logo without crash`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val profile = com.example.data.model.BusinessProfile(
      businessName = "RentCamp Test",
      receiptHideLogo = false
    )
    val trx = com.example.data.model.RentalTransaction(
      id = "trx-1",
      receiptNumber = "RC-001",
      customerName = "Budi",
      totalAmount = 50000L
    )
    val generated = com.example.data.printer.ReceiptImageGenerator.generateReceiptBitmapAndUri(
      context = context,
      trx = trx,
      profile = profile
    )
    assertTrue(generated.bitmap.width > 0 && generated.bitmap.height > 0)
    assertNotNull(generated.uri)
    generated.bitmap.recycle()
  }

  @Test
  fun `sharePlainText safely handles non-activity context without crashing`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.ui.components.sharePlainText(context, "Tes", "Isi pesan")
  }

  @Test
  fun `app version is 1_0_1 with versionCode 2`() {
    assertEquals(2, BuildConfig.VERSION_CODE)
    assertEquals("1.0.1", BuildConfig.VERSION_NAME)
  }

  @Test
  fun `renaming category propagates new name to linked products`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vm = com.example.ui.state.RentTapViewModel(
      repository = null,
      currentUserId = "test-cat-uid",
      isPreviewMode = true,
      appContext = context
    )
    vm.saveCategory(id = null, name = "Treking Pole")
    org.robolectric.shadows.ShadowLooper.idleMainLooper()
    val stateAfterCat = vm.workspaceState.value as com.example.ui.state.UiState.Success
    val cat = stateAfterCat.data.categories.first { it.name == "Treking Pole" }

    vm.saveProduct(
      com.example.data.model.Product(
        name = "Arei Trek",
        categoryId = cat.id,
        categoryName = "Treking Pole",
        rentPrice = 15000L
      )
    )
    vm.saveProduct(
      com.example.data.model.Product(
        name = "Legacy Pole",
        categoryId = "",
        categoryName = "Treking Pole",
        rentPrice = 12000L
      )
    )
    org.robolectric.shadows.ShadowLooper.idleMainLooper()

    vm.saveCategory(id = cat.id, name = "Treeking pole")
    org.robolectric.shadows.ShadowLooper.idleMainLooper()

    val updatedWs = (vm.workspaceState.value as com.example.ui.state.UiState.Success).data
    val updatedArei = updatedWs.products.first { it.name == "Arei Trek" }
    val updatedLegacy = updatedWs.products.first { it.name == "Legacy Pole" }
    assertEquals("Treeking pole", updatedArei.categoryName)
    assertEquals(cat.id, updatedArei.categoryId)
    assertEquals("Treeking pole", updatedLegacy.categoryName)
    assertEquals(cat.id, updatedLegacy.categoryId)
  }
}
