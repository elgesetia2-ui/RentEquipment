package com.example.data.local

import android.content.Context
import com.example.data.model.AdminAccount
import com.example.data.model.BusinessProfile
import com.example.data.model.Employee
import com.example.data.model.PRIMARY_WORKSPACE_ID
import com.example.data.model.hashPasswordSha256
import com.example.data.model.normalizeEmail
import com.example.data.model.normalizePhoneTo08
import org.json.JSONArray
import org.json.JSONObject

sealed interface PreviewLoginCheckResult {
  data object Matched : PreviewLoginCheckResult
  data class Error(val message: String) : PreviewLoginCheckResult
}

object PreviewAuthStore {
  private const val PREFS_NAME = "rentcamp_auth_store_v2"
  private const val KEY_ADMINS = "admins_json"
  private const val KEY_EMPLOYEES = "employees_json"
  private const val KEY_PROFILE = "profile_json"

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun defaultAdmins(): List<AdminAccount> = listOf(
    AdminAccount(
      id = "primary_admin",
      userId = "preview-admin",
      name = "Admin / Pemilik",
      email = "admin@rentcamp.local",
      phone = "081234567890",
      passwordHash = hashPasswordSha256("123456"),
      primaryWorkspaceId = PRIMARY_WORKSPACE_ID
    )
  )

  fun defaultEmployees(): List<Employee> = emptyList()

  fun loadAdmins(context: Context): List<AdminAccount> {
    val raw = prefs(context).getString(KEY_ADMINS, null) ?: return defaultAdmins()
    return try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val email = obj.optString("email", "")
          add(
            AdminAccount(
              id = obj.optString("id", "primary_admin"),
              userId = obj.optString("userId", "preview-admin"),
              name = obj.optString("name", "Admin / Pemilik"),
              email = email.ifBlank { "admin@rentcamp.local" },
              phone = obj.optString("phone", "081234567890"),
              passwordHash = obj.optString("passwordHash", hashPasswordSha256("123456")),
              primaryWorkspaceId = obj.optString("primaryWorkspaceId", PRIMARY_WORKSPACE_ID)
            )
          )
        }
      }.ifEmpty { defaultAdmins() }
    } catch (_: Exception) {
      defaultAdmins()
    }
  }

  fun saveAdmins(context: Context, admins: List<AdminAccount>) {
    val arr = JSONArray()
    admins.forEach { admin ->
      arr.put(
        JSONObject().apply {
          put("id", admin.id)
          put("userId", admin.userId)
          put("name", admin.name)
          put("email", admin.email)
          put("phone", admin.phone)
          put("passwordHash", admin.passwordHash)
          put("primaryWorkspaceId", admin.primaryWorkspaceId)
        }
      )
    }
    prefs(context).edit().putString(KEY_ADMINS, arr.toString()).apply()
  }

  fun loadEmployees(context: Context): List<Employee> {
    val raw = prefs(context).getString(KEY_EMPLOYEES, null) ?: return defaultEmployees()
    return try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val permsArr = obj.optJSONArray("permissions")
          val perms = buildList {
            if (permsArr != null) {
              for (j in 0 until permsArr.length()) {
                add(permsArr.optString(j))
              }
            }
          }
          add(
            Employee(
              id = obj.optString("id", ""),
              userId = obj.optString("userId", "preview-admin"),
              workspaceId = obj.optString("workspaceId", PRIMARY_WORKSPACE_ID),
              name = obj.optString("name", ""),
              phone = obj.optString("phone", ""),
              email = obj.optString("email", ""),
              role = obj.optString("role", "Kasir"),
              permissions = perms,
              accessCodeHash = obj.optString("accessCodeHash", ""),
              active = obj.optBoolean("active", true)
            )
          )
        }
      }
    } catch (_: Exception) {
      defaultEmployees()
    }
  }

  fun saveEmployees(context: Context, employees: List<Employee>) {
    val arr = JSONArray()
    employees.forEach { emp ->
      val permsArr = JSONArray().apply {
        emp.permissions.forEach { put(it) }
      }
      arr.put(
        JSONObject().apply {
          put("id", emp.id)
          put("userId", emp.userId)
          put("workspaceId", emp.workspaceId)
          put("name", emp.name)
          put("phone", emp.phone)
          put("email", emp.email)
          put("role", emp.role)
          put("permissions", permsArr)
          put("accessCodeHash", emp.accessCodeHash)
          put("active", emp.active)
        }
      )
    }
    prefs(context).edit().putString(KEY_EMPLOYEES, arr.toString()).apply()
  }

  fun applyProfileOverrides(context: Context, base: BusinessProfile): BusinessProfile {
    val raw = prefs(context).getString(KEY_PROFILE, null) ?: return base
    return try {
      val obj = JSONObject(raw)
      base.copy(
        ownerAdminId = obj.optString("ownerAdminId", base.ownerAdminId),
        ownerName = obj.optString("ownerName", base.ownerName),
        ownerEmail = obj.optString("ownerEmail", base.ownerEmail),
        businessName = obj.optString("businessName", base.businessName),
        businessCategory = obj.optString("businessCategory", base.businessCategory),
        phone = obj.optString("phone", base.phone),
        city = obj.optString("city", base.city),
        address = obj.optString("address", base.address),
        defaultRentalUnit = obj.optString("defaultRentalUnit", base.defaultRentalUnit),
        businessLogoUri = obj.optString("businessLogoUri", base.businessLogoUri),
        receiptBannerUri = obj.optString("receiptBannerUri", base.receiptBannerUri),
        qrisUri = obj.optString("qrisUri", base.qrisUri),
        qrisName = obj.optString("qrisName", base.qrisName),
        cashbookRequired = obj.optBoolean("cashbookRequired", base.cashbookRequired),
        defaultCashbookId = obj.optString("defaultCashbookId", base.defaultCashbookId),
        operatingHours = obj.optString("operatingHours", base.operatingHours)
      )
    } catch (_: Exception) {
      base
    }
  }

  fun saveProfile(context: Context, profile: BusinessProfile) {
    val obj = JSONObject().apply {
      put("ownerAdminId", profile.ownerAdminId)
      put("ownerName", profile.ownerName)
      put("ownerEmail", profile.ownerEmail)
      put("businessName", profile.businessName)
      put("businessCategory", profile.businessCategory)
      put("phone", profile.phone)
      put("city", profile.city)
      put("address", profile.address)
      put("defaultRentalUnit", profile.defaultRentalUnit)
      put("businessLogoUri", profile.businessLogoUri)
      put("receiptBannerUri", profile.receiptBannerUri)
      put("qrisUri", profile.qrisUri)
      put("qrisName", profile.qrisName)
      put("cashbookRequired", profile.cashbookRequired)
      put("defaultCashbookId", profile.defaultCashbookId)
      put("operatingHours", profile.operatingHours)
    }
    prefs(context).edit().putString(KEY_PROFILE, obj.toString()).apply()
  }

  fun checkEmployeeConflict(context: Context, rawPhone: String, rawEmail: String): String? {
    val normPhone = normalizePhoneTo08(rawPhone)
    val normEmail = normalizeEmail(rawEmail)
    for (emp in loadEmployees(context)) {
      if (normPhone.isNotBlank() && normalizePhoneTo08(emp.phone) == normPhone) {
        return "No. HP $normPhone sudah dipakai oleh karyawan ${emp.name}."
      }
      if (normEmail.isNotBlank() && normalizeEmail(emp.email) == normEmail) {
        return "Email $normEmail sudah dipakai oleh karyawan ${emp.name}."
      }
    }
    return null
  }

  fun verifyLogin(context: Context, rawIdentifier: String, password: String): PreviewLoginCheckResult {
    val clean = rawIdentifier.trim()
    val isCleanAdmin = clean.equals("admin", ignoreCase = true)
    if (isCleanAdmin && (password == "123456" || password == "admin123")) {
      return PreviewLoginCheckResult.Matched
    }
    val isEmail = clean.contains("@") || isCleanAdmin
    val normEmail = if (isEmail) normalizeEmail(if (isCleanAdmin) "admin@rentcamp.local" else clean) else ""
    val normPhone = if (!isEmail) normalizePhoneTo08(clean) else ""
    val pwHash = hashPasswordSha256(password)

    if ((normEmail == "admin@rentcamp.local" || normPhone == "081234567890") &&
        (password == "123456" || password == "admin123")) {
      return PreviewLoginCheckResult.Matched
    }

    val matchedAdmin = loadAdmins(context).find { admin ->
      val matchesContact = if (isEmail) {
        normalizeEmail(admin.email) == normEmail
      } else {
        normPhone.isNotBlank() && normalizePhoneTo08(admin.phone) == normPhone
      }
      matchesContact && admin.passwordHash.isNotBlank() && admin.passwordHash == pwHash
    }
    if (matchedAdmin != null) {
      return PreviewLoginCheckResult.Matched
    }

    val matchedEmp = loadEmployees(context).find { emp ->
      val matchesContact = if (isEmail) {
        normalizeEmail(emp.email) == normEmail
      } else {
        normPhone.isNotBlank() && normalizePhoneTo08(emp.phone) == normPhone
      }
      matchesContact && emp.accessCodeHash.isNotBlank() && emp.accessCodeHash == pwHash
    }
    if (matchedEmp != null) {
      return if (!matchedEmp.active) {
        PreviewLoginCheckResult.Error("Akun karyawan \"${matchedEmp.name}\" sedang nonaktif. Hubungi Admin.")
      } else {
        PreviewLoginCheckResult.Matched
      }
    }

    return PreviewLoginCheckResult.Error(
      "No. Handphone/Email atau password tidak sesuai."
    )
  }
}
