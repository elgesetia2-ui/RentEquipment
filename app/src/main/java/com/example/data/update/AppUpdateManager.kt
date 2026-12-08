package com.example.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.ui.theme.BurgundyPrimary
import com.example.ui.theme.CardBorderLight
import com.example.ui.theme.DestructiveRed
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

const val DEFAULT_RAW_VERSION_URL = "https://raw.githubusercontent.com/elgesetia2-ui/RentEquipment/main/version.json"

data class AppUpdateInfo(
  val appName: String = "RentCamp",
  val packageName: String = "",
  val versionName: String = "1.0.0",
  val versionCode: Long = 1L,
  val minSupportedVersionCode: Long = 1L,
  val releaseDate: String = "",
  val forceUpdate: Boolean = false,
  val downloadUrl: String = "",
  val releaseNotesId: List<String> = emptyList()
) {
  fun isUpdateAvailable(currentCode: Long = BuildConfig.VERSION_CODE.toLong()): Boolean =
    versionCode > currentCode

  fun isForceUpdate(currentCode: Long = BuildConfig.VERSION_CODE.toLong()): Boolean =
    forceUpdate || currentCode < minSupportedVersionCode
}

val CANDIDATE_VERSION_URLS = listOf(
  "https://raw.githubusercontent.com/elgesetia2-ui/RentEquipment/main/version.json",
  "https://raw.githubusercontent.com/elgesetia2-ui/RentEquipment/main/app/src/main/assets/version.json",
  "https://raw.githubusercontent.com/elgesetia2-ui/RentEquipment/master/version.json",
  "https://raw.githubusercontent.com/elgesetia2-ui/sewaoutdoor/main/version.json",
  "https://raw.githubusercontent.com/elgesetia2-ui/sewaoutdoor/main/app/src/main/assets/version.json",
  "https://raw.githubusercontent.com/elgesetia2-ui/sewaoutdoor/master/version.json"
)

suspend fun fetchAppUpdateInfo(
  context: Context? = null,
  rawUrl: String? = null
): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
  val targetUrls = if (!rawUrl.isNullOrBlank()) listOf(rawUrl) else CANDIDATE_VERSION_URLS
  for (candidate in targetUrls) {
    try {
      var currentUrl = candidate
      var connection: HttpURLConnection
      var responseCode: Int
      var redirectCount = 0

      while (true) {
        connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
          connectTimeout = 4000
          readTimeout = 4000
          requestMethod = "GET"
          instanceFollowRedirects = true
          setRequestProperty("Accept", "application/json")
          setRequestProperty("User-Agent", "RentCamp-App")
        }
        responseCode = connection.responseCode
        if ((responseCode == HttpURLConnection.HTTP_MOVED_TEMP ||
             responseCode == HttpURLConnection.HTTP_MOVED_PERM ||
             responseCode == HttpURLConnection.HTTP_SEE_OTHER) && redirectCount < 3) {
          val redirectUrl = connection.getHeaderField("Location")
          if (redirectUrl != null) {
            currentUrl = redirectUrl
            redirectCount++
            continue
          }
        }
        break
      }

      if (responseCode == HttpURLConnection.HTTP_OK) {
        val responseText = connection.inputStream.bufferedReader().use { it.readText() }
        val json = JSONObject(responseText)
        return@withContext Result.success(parseUpdateJson(json))
      }
    } catch (_: Exception) {}
  }

  Result.failure(IOException("Gagal mengambil info pembaruan dari GitHub (HTTP 404 / koneksi terputus)."))
}

private fun parseUpdateJson(json: JSONObject): AppUpdateInfo {
  val idNotes = mutableListOf<String>()
  val releaseNotesObj = json.optJSONObject("release_notes")
  val idNotesArray = releaseNotesObj?.optJSONArray("id")
  if (idNotesArray != null) {
    for (i in 0 until idNotesArray.length()) {
      idNotes.add(idNotesArray.optString(i))
    }
  }

  return AppUpdateInfo(
    appName = json.optString("app_name", "RentCamp"),
    packageName = json.optString("package_name", ""),
    versionName = json.optString("version_name", "1.0.0"),
    versionCode = json.optLong("version_code", 1L),
    minSupportedVersionCode = json.optLong("min_supported_version_code", 1L),
    releaseDate = json.optString("release_date", ""),
    forceUpdate = json.optBoolean("force_update", false),
    downloadUrl = json.optString("download_url", ""),
    releaseNotesId = idNotes
  )
}

@Composable
fun AppUpdateDialog(
  updateInfo: AppUpdateInfo,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val currentVersionCode = BuildConfig.VERSION_CODE.toLong()
  val isForced = updateInfo.isForceUpdate(currentVersionCode)

  if (isForced) {
    BackHandler(enabled = true) {
      // Mencegah menutup dialog saat force update
    }
  }

  AlertDialog(
    onDismissRequest = {
      if (!isForced) {
        onDismiss()
      }
    },
    properties = DialogProperties(
      dismissOnBackPress = !isForced,
      dismissOnClickOutside = !isForced
    ),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(
          imageVector = Icons.Outlined.SystemUpdate,
          contentDescription = null,
          tint = BurgundyPrimary,
          modifier = Modifier.size(28.dp)
        )
        Text(
          text = if (isForced) "Pembaruan Wajib Tersedia" else "Pembaruan Aplikasi",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = TextPrimary
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = BurgundyPrimary.copy(alpha = 0.08f),
          border = BorderStroke(1.dp, BurgundyPrimary.copy(alpha = 0.2f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Versi Terbaru: ${updateInfo.versionName}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = BurgundyPrimary
            )
            Text(
              text = "Versi Terpasang: ${BuildConfig.VERSION_NAME}",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary
            )
          }
        }

        if (isForced) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = DestructiveRed.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, DestructiveRed.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "Pembaruan ini wajib diunduh untuk dapat terus menggunakan aplikasi RentCamp.",
              style = MaterialTheme.typography.bodySmall,
              color = DestructiveRed,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.padding(10.dp)
            )
          }
        }

        if (updateInfo.releaseNotesId.isNotEmpty()) {
          Text(
            text = "Catatan Rilis (Pembaruan):",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
          )
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            updateInfo.releaseNotesId.forEach { note ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
              ) {
                Text("•", color = BurgundyPrimary, fontWeight = FontWeight.Bold)
                Text(
                  text = note,
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary,
                  modifier = Modifier.weight(1f)
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (updateInfo.downloadUrl.isNotBlank()) {
            try {
              val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.downloadUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
              context.startActivity(intent)
            } catch (_: Exception) {}
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = BurgundyPrimary),
        modifier = Modifier.testTag("btn_update_now")
      ) {
        Text("Update Sekarang", color = Color.White, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      if (!isForced) {
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("btn_update_later")
        ) {
          Text("Nanti Saja", color = TextSecondary)
        }
      }
    }
  )
}
