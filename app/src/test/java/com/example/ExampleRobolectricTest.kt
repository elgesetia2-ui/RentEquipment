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
}
