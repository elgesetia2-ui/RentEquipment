package com.example.data.local

import android.content.Context
import com.example.data.model.BankAccount
import com.example.data.model.BusinessProfile
import com.example.data.model.CashEntry
import com.example.data.model.Cashbook
import com.example.data.model.Category
import com.example.data.model.Customer
import com.example.data.model.EWalletAccount
import com.example.data.model.Employee
import com.example.data.model.ExtraFee
import com.example.data.model.PackageComponentItem
import com.example.data.model.PackagePriceItem
import com.example.data.model.Product
import com.example.data.model.ProductPackage
import com.example.data.model.Promo
import com.example.data.model.RentalTransaction
import com.example.data.model.RewardTierItem
import com.example.data.model.RewardVoucher
import com.example.data.model.TransactionItem
import com.example.data.model.safePaymentStatus
import com.example.data.model.safeRentUnit
import com.example.data.model.safeTransactionStatus
import com.example.ui.state.RentTapWorkspaceState
import org.json.JSONArray
import org.json.JSONObject

data class BackupLocalPrefs(
  val autoBackupEnabled: Boolean = true,
  val frequency: String = "Setiap Hari",
  val lastCloudBackupMillis: Long = 0L,
  val lastLocalBackupMillis: Long = 0L
)

data class WorkspaceBackupSummary(
  val businessName: String,
  val exportedAtMillis: Long,
  val categoryCount: Int,
  val productCount: Int,
  val packageCount: Int,
  val customerCount: Int,
  val employeeCount: Int,
  val promoCount: Int,
  val cashbookCount: Int,
  val cashEntryCount: Int,
  val transactionCount: Int
)

data class ParsedWorkspaceBackup(
  val summary: WorkspaceBackupSummary,
  val workspace: RentTapWorkspaceState
)

object BackupLocalManager {
  private const val PREFS_NAME = "rentcamp_backup_prefs"
  private const val KEY_AUTO_ENABLED = "auto_backup_enabled"
  private const val KEY_FREQUENCY = "auto_backup_frequency"
  private const val KEY_LAST_CLOUD = "last_cloud_backup_millis"
  private const val KEY_LAST_LOCAL = "last_local_backup_millis"

  fun loadPrefs(context: Context): BackupLocalPrefs {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return BackupLocalPrefs(
      autoBackupEnabled = prefs.getBoolean(KEY_AUTO_ENABLED, true),
      frequency = prefs.getString(KEY_FREQUENCY, "Setiap Hari") ?: "Setiap Hari",
      lastCloudBackupMillis = prefs.getLong(KEY_LAST_CLOUD, 0L),
      lastLocalBackupMillis = prefs.getLong(KEY_LAST_LOCAL, 0L)
    )
  }

  fun savePrefs(context: Context, prefsData: BackupLocalPrefs) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
      .putBoolean(KEY_AUTO_ENABLED, prefsData.autoBackupEnabled)
      .putString(KEY_FREQUENCY, prefsData.frequency)
      .putLong(KEY_LAST_CLOUD, prefsData.lastCloudBackupMillis)
      .putLong(KEY_LAST_LOCAL, prefsData.lastLocalBackupMillis)
      .apply()
  }

  fun encodeWorkspaceToJson(workspace: RentTapWorkspaceState): String {
    val root = JSONObject()
    root.put("backupApp", "RentCamp")
    root.put("schemaVersion", 1)
    root.put("exportedAtMillis", System.currentTimeMillis())

    val p = workspace.profile
    root.put(
      "profile",
      JSONObject().apply {
        put("ownerAdminId", p.ownerAdminId)
        put("ownerEmail", p.ownerEmail)
        put("ownerName", p.ownerName)
        put("businessName", p.businessName)
        put("businessCategory", p.businessCategory)
        put("phone", p.phone)
        put("city", p.city)
        put("address", p.address)
        put("defaultRentalUnit", p.defaultRentalUnit)
        put("cashbookRequired", p.cashbookRequired)
        put("defaultCashbookId", p.defaultCashbookId)
        put("qrisUri", p.qrisUri)
        put("qrisName", p.qrisName)
        put("businessLogoUri", p.businessLogoUri)
        put("receiptBannerUri", p.receiptBannerUri)
        put("activePaymentMethods", JSONArray(p.activePaymentMethods))
        put(
          "bankAccounts",
          JSONArray().apply {
            p.bankAccounts.forEach { b ->
              put(
                JSONObject().apply {
                  put("id", b.id)
                  put("bankName", b.bankName)
                  put("accountNumber", b.accountNumber)
                  put("accountHolder", b.accountHolder)
                }
              )
            }
          }
        )
        put(
          "walletAccounts",
          JSONArray().apply {
            p.walletAccounts.forEach { w ->
              put(
                JSONObject().apply {
                  put("id", w.id)
                  put("walletName", w.walletName)
                  put("accountNumber", w.accountNumber)
                  put("accountHolder", w.accountHolder)
                }
              )
            }
          }
        )
        put(
          "rewardTiers",
          JSONArray().apply {
            p.rewardTiers.forEach { t ->
              put(
                JSONObject().apply {
                  put("tierLevel", t.tierLevel)
                  put("threshold", t.threshold)
                  put("bonusAmount", t.bonusAmount)
                  put("expiryDays", t.expiryDays)
                }
              )
            }
          }
        )
        put("receiptCustomPrefix", p.receiptCustomPrefix)
        put("receiptNote", p.receiptNote)
        put("receiptFooterMessage", p.receiptFooterMessage)
        put("receiptHideLogo", p.receiptHideLogo)
        put("receiptHideBusinessName", p.receiptHideBusinessName)
        put("receiptHideAddress", p.receiptHideAddress)
        put("receiptHideCashier", p.receiptHideCashier)
        put("receiptHideCustomerName", p.receiptHideCustomerName)
        put("receiptShowCustomerPhone", p.receiptShowCustomerPhone)
        put("receiptLanguage", p.receiptLanguage)
        put("receiptNumberFormat", p.receiptNumberFormat)
        put("printerName", p.printerName)
        put("printerPaperWidth", p.printerPaperWidth)
        put("pointsEnabled", p.pointsEnabled)
        put("pointsPerRupiah", p.pointsPerRupiah)
        put("pointsMinRedeem", p.pointsMinRedeem)
        put("pointsValidityDays", p.pointsValidityDays)
        put("operatingHours", p.operatingHours)
        put("reminderHoursBefore", p.reminderHoursBefore)
        put("reminderMessage", p.reminderMessage)
      }
    )

    root.put(
      "categories",
      JSONArray().apply {
        workspace.categories.forEach { c ->
          put(
            JSONObject().apply {
              put("id", c.id)
              put("name", c.name)
              put("imageKey", c.imageKey)
            }
          )
        }
      }
    )

    root.put(
      "products",
      JSONArray().apply {
        workspace.products.forEach { pr ->
          put(
            JSONObject().apply {
              put("id", pr.id)
              put("name", pr.name)
              put("categoryId", pr.categoryId)
              put("categoryName", pr.categoryName)
              put("forRent", pr.forRent)
              put("forSale", pr.forSale)
              put("rentPrice", pr.rentPrice)
              put("rentUnit", pr.rentUnit)
              put("salePrice", pr.salePrice)
              put("costPrice", pr.costPrice)
              put("description", pr.description)
              put("useStock", pr.useStock)
              put("stock", pr.stock)
              put("available", pr.available)
              put("imageKey", pr.imageKey)
              put(
                "packagePrices",
                JSONArray().apply {
                  pr.packagePrices.forEach { pp ->
                    put(
                      JSONObject().apply {
                        put("duration", pp.duration)
                        put("unit", pp.unit)
                        put("price", pp.price)
                      }
                    )
                  }
                }
              )
            }
          )
        }
      }
    )

    root.put(
      "packages",
      JSONArray().apply {
        workspace.packages.forEach { pk ->
          put(
            JSONObject().apply {
              put("id", pk.id)
              put("name", pk.name)
              put("description", pk.description)
              put("price", pk.price)
              put("duration", pk.duration)
              put("rentUnit", pk.rentUnit)
              put("itemNames", JSONArray(pk.itemNames))
              put(
                "items",
                JSONArray().apply {
                  pk.items.forEach { item ->
                    put(
                      JSONObject().apply {
                        put("productId", item.productId)
                        put("productName", item.productName)
                        put("quantity", item.quantity)
                      }
                    )
                  }
                }
              )
              put("available", pk.available)
            }
          )
        }
      }
    )

    root.put(
      "customers",
      JSONArray().apply {
        workspace.customers.forEach { cu ->
          put(
            JSONObject().apply {
              put("id", cu.id)
              put("name", cu.name)
              put("phone", cu.phone)
              put("address", cu.address)
              put("notes", cu.notes)
              put("points", cu.points)
              put("rewardAccumulation", cu.rewardAccumulation)
              put("rewardAccumulationBaseline", cu.rewardAccumulationBaseline)
              put("rewardCycle", cu.rewardCycle)
              put("rewardResetAtMillis", cu.rewardResetAtMillis)
              put("isMember", cu.isMember)
              put(
                "rewardVouchers",
                JSONArray().apply {
                  cu.rewardVouchers.forEach { v ->
                    put(
                      JSONObject().apply {
                        put("id", v.id)
                        put("customerId", v.customerId)
                        put("tierName", v.tierName)
                        put("bonusAmount", v.bonusAmount)
                        put("createdAtMillis", v.createdAtMillis)
                        put("expiresAtMillis", v.expiresAtMillis)
                        put("usedAtMillis", v.usedAtMillis)
                        put("status", v.status)
                        put("cycle", v.cycle)
                      }
                    )
                  }
                }
              )
            }
          )
        }
      }
    )

    root.put(
      "employees",
      JSONArray().apply {
        workspace.employees.forEach { emp ->
          put(
            JSONObject().apply {
              put("id", emp.id)
              put("name", emp.name)
              put("phone", emp.phone)
              put("email", emp.email)
              put("role", emp.role)
              put("permissions", JSONArray(emp.permissions))
              put("accessCodeHash", emp.accessCodeHash)
              put("active", emp.active)
              put("approved", emp.approved)
            }
          )
        }
      }
    )

    root.put(
      "promos",
      JSONArray().apply {
        workspace.promos.forEach { pr ->
          put(
            JSONObject().apply {
              put("id", pr.id)
              put("code", pr.code)
              put("name", pr.name)
              put("discountType", pr.discountType)
              put("discountValue", pr.discountValue)
              put("minTransaction", pr.minTransaction)
              put("transactionScope", pr.transactionScope)
              pr.applyToRent?.let { put("applyToRent", it) }
              pr.applyToSale?.let { put("applyToSale", it) }
              pr.applyToMember?.let { put("applyToMember", it) }
              pr.applyToNewCustomer?.let { put("applyToNewCustomer", it) }
              put("followerRequirement", pr.followerRequirement)
              put("appliesTo", pr.appliesTo)
              put("description", pr.description)
              put("active", pr.active)
            }
          )
        }
      }
    )

    root.put(
      "cashbooks",
      JSONArray().apply {
        workspace.cashbooks.forEach { cb ->
          put(
            JSONObject().apply {
              put("id", cb.id)
              put("name", cb.name)
              put("balance", cb.balance)
              put("notes", cb.notes)
            }
          )
        }
      }
    )

    root.put(
      "cashEntries",
      JSONArray().apply {
        workspace.cashEntries.forEach { ce ->
          put(
            JSONObject().apply {
              put("id", ce.id)
              put("cashbookId", ce.cashbookId)
              put("cashbookName", ce.cashbookName)
              put("entryType", ce.entryType)
              put("title", ce.title)
              put("amount", ce.amount)
              put("category", ce.category)
              put("notes", ce.notes)
              put("occurredAtMillis", ce.occurredAtMillis)
            }
          )
        }
      }
    )

    val allTrx = workspace.transactions + workspace.deletedTransactions
    root.put(
      "transactions",
      JSONArray().apply {
        allTrx.forEach { t ->
          put(
            JSONObject().apply {
              put("id", t.id)
              put("receiptNumber", t.receiptNumber)
              put("saleOnly", t.saleOnly)
              put("customTimeEnabled", t.customTimeEnabled)
              put("startMillis", t.startMillis)
              put("endMillis", t.endMillis)
              put("durationValue", t.durationValue)
              put("rentUnit", t.rentUnit)
              put("customerId", t.customerId)
              put("customerName", t.customerName)
              put("customerPhone", t.customerPhone)
              put("cashierName", t.cashierName)
              put("deliveryEnabled", t.deliveryEnabled)
              put("paymentStatus", t.paymentStatus)
              put("transactionStatus", t.transactionStatus)
              put("paymentMethod", t.paymentMethod)
              put("paidAmount", t.paidAmount)
              put("cashbookId", t.cashbookId)
              put("cashbookName", t.cashbookName)
              put("collateralUri", t.collateralUri)
              put("collateralName", t.collateralName)
              put("notes", t.notes)
              put("promoCode", t.promoCode)
              put("discountEnabled", t.discountEnabled)
              put("discountType", t.discountType)
              put("discountValue", t.discountValue)
              put("subtotal", t.subtotal)
              put("discountAmount", t.discountAmount)
              put("rewardVoucherId", t.rewardVoucherId)
              put("rewardLabel", t.rewardLabel)
              put("rewardDiscountAmount", t.rewardDiscountAmount)
              put("stockDeducted", t.stockDeducted)
              put("totalAmount", t.totalAmount)
              put("deleted", t.deleted)
              put("deletedAtMillis", t.deletedAtMillis)
              put(
                "items",
                JSONArray().apply {
                  t.items.forEach { item ->
                    put(
                      JSONObject().apply {
                        put("productId", item.productId)
                        put("productName", item.productName)
                        put("unitPrice", item.unitPrice)
                        put("quantity", item.quantity)
                        put("durationValue", item.durationValue)
                        put("rentUnit", item.rentUnit)
                        put("discountAmount", item.discountAmount)
                        put("notes", item.notes)
                        put("lineTotal", item.lineTotal)
                        put("imageKey", item.imageKey)
                        put("isSale", item.isSale)
                        put(
                          "componentItems",
                          JSONArray().apply {
                            item.componentItems.forEach { c ->
                              put(
                                JSONObject().apply {
                                  put("productId", c.productId)
                                  put("productName", c.productName)
                                  put("quantity", c.quantity)
                                }
                              )
                            }
                          }
                        )
                      }
                    )
                  }
                }
              )
              put(
                "extraFees",
                JSONArray().apply {
                  t.extraFees.forEach { fee ->
                    put(
                      JSONObject().apply {
                        put("name", fee.name)
                        put("amount", fee.amount)
                      }
                    )
                  }
                }
              )
            }
          )
        }
      }
    )

    return root.toString(2)
  }

  fun decodeWorkspaceFromJson(jsonText: String): Result<ParsedWorkspaceBackup> = runCatching {
    val root = JSONObject(jsonText)
    require(root.optString("backupApp") == "RentCamp" || root.has("profile")) {
      "File tidak dikenali sebagai file backup RentCamp yang valid."
    }
    val exportedAtMillis = root.optLong("exportedAtMillis", 0L)
    val pObj = root.optJSONObject("profile") ?: JSONObject()

    val paymentMethods = mutableListOf<String>()
    pObj.optJSONArray("activePaymentMethods")?.let { arr ->
      for (i in 0 until arr.length()) {
        val v = arr.optString(i).trim()
        if (v.isNotBlank()) paymentMethods.add(v)
      }
    }
    val bankList = mutableListOf<BankAccount>()
    pObj.optJSONArray("bankAccounts")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        bankList.add(
          BankAccount(
            id = o.optString("id"),
            bankName = o.optString("bankName"),
            accountNumber = o.optString("accountNumber"),
            accountHolder = o.optString("accountHolder")
          )
        )
      }
    }
    val walletList = mutableListOf<EWalletAccount>()
    pObj.optJSONArray("walletAccounts")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        walletList.add(
          EWalletAccount(
            id = o.optString("id"),
            walletName = o.optString("walletName"),
            accountNumber = o.optString("accountNumber"),
            accountHolder = o.optString("accountHolder")
          )
        )
      }
    }
    val rewardTierList = mutableListOf<RewardTierItem>()
    pObj.optJSONArray("rewardTiers")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        rewardTierList.add(
          RewardTierItem(
            tierLevel = o.optInt("tierLevel", i + 1),
            threshold = o.optLong("threshold", 0L),
            bonusAmount = o.optLong("bonusAmount", 0L),
            expiryDays = o.optLong("expiryDays", 90L)
          )
        )
      }
    }

    val profile = BusinessProfile(
      ownerAdminId = pObj.optString("ownerAdminId"),
      ownerEmail = pObj.optString("ownerEmail"),
      ownerName = pObj.optString("ownerName"),
      businessName = pObj.optString("businessName"),
      businessCategory = pObj.optString("businessCategory"),
      phone = pObj.optString("phone"),
      city = pObj.optString("city"),
      address = pObj.optString("address"),
      defaultRentalUnit = safeRentUnit(pObj.optString("defaultRentalUnit", "Hari")),
      cashbookRequired = pObj.optBoolean("cashbookRequired", false),
      defaultCashbookId = pObj.optString("defaultCashbookId"),
      qrisUri = pObj.optString("qrisUri"),
      qrisName = pObj.optString("qrisName"),
      businessLogoUri = pObj.optString("businessLogoUri"),
      receiptBannerUri = pObj.optString("receiptBannerUri"),
      activePaymentMethods = paymentMethods.ifEmpty { listOf("Tunai", "QRIS", "Transfer") },
      bankAccounts = bankList,
      walletAccounts = walletList,
      rewardTiers = rewardTierList,
      receiptCustomPrefix = pObj.optString("receiptCustomPrefix", "TRX"),
      receiptNote = pObj.optString("receiptNote"),
      receiptFooterMessage = pObj.optString("receiptFooterMessage", "Terima Kasih Telah Menjadi Bagian Kami :)"),
      receiptHideLogo = pObj.optBoolean("receiptHideLogo", false),
      receiptHideBusinessName = pObj.optBoolean("receiptHideBusinessName", false),
      receiptHideAddress = pObj.optBoolean("receiptHideAddress", false),
      receiptHideCashier = pObj.optBoolean("receiptHideCashier", false),
      receiptHideCustomerName = pObj.optBoolean("receiptHideCustomerName", false),
      receiptShowCustomerPhone = pObj.optBoolean("receiptShowCustomerPhone", true),
      receiptLanguage = pObj.optString("receiptLanguage", "Bahasa Indonesia"),
      receiptNumberFormat = pObj.optString("receiptNumberFormat", "Default"),
      printerName = pObj.optString("printerName"),
      printerPaperWidth = pObj.optString("printerPaperWidth", "58mm"),
      pointsEnabled = pObj.optBoolean("pointsEnabled", false),
      pointsPerRupiah = pObj.optLong("pointsPerRupiah", 10000L),
      pointsMinRedeem = pObj.optLong("pointsMinRedeem", 100L),
      pointsValidityDays = pObj.optLong("pointsValidityDays", 90L),
      operatingHours = pObj.optString("operatingHours", "08:00 - 21:00 WIB"),
      reminderHoursBefore = pObj.optLong("reminderHoursBefore", 3L),
      reminderMessage = pObj.optString("reminderMessage", "Halo Kak {nama}, pengingat masa sewa perlengkapan di {usaha} akan segera berakhir.")
    )

    val categories = mutableListOf<Category>()
    root.optJSONArray("categories")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        categories.add(
          Category(
            id = o.optString("id"),
            name = o.optString("name"),
            imageKey = o.optString("imageKey")
          )
        )
      }
    }

    val products = mutableListOf<Product>()
    root.optJSONArray("products")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val pkgPrices = mutableListOf<PackagePriceItem>()
        o.optJSONArray("packagePrices")?.let { ppArr ->
          for (j in 0 until ppArr.length()) {
            val po = ppArr.optJSONObject(j) ?: continue
            pkgPrices.add(
              PackagePriceItem(
                duration = po.optLong("duration", 2L),
                unit = safeRentUnit(po.optString("unit", "Hari")),
                price = po.optLong("price", 0L)
              )
            )
          }
        }
        products.add(
          Product(
            id = o.optString("id"),
            name = o.optString("name"),
            categoryId = o.optString("categoryId"),
            categoryName = o.optString("categoryName"),
            forRent = o.optBoolean("forRent", true),
            forSale = o.optBoolean("forSale", false),
            rentPrice = o.optLong("rentPrice", 0L),
            rentUnit = safeRentUnit(o.optString("rentUnit", "Hari")),
            salePrice = o.optLong("salePrice", 0L),
            costPrice = o.optLong("costPrice", 0L),
            description = o.optString("description"),
            useStock = o.optBoolean("useStock", true),
            stock = o.optLong("stock", 1L),
            available = o.optBoolean("available", true),
            imageKey = o.optString("imageKey"),
            packagePrices = pkgPrices
          )
        )
      }
    }

    val packages = mutableListOf<ProductPackage>()
    root.optJSONArray("packages")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val itemNames = mutableListOf<String>()
        o.optJSONArray("itemNames")?.let { nArr ->
          for (j in 0 until nArr.length()) {
            itemNames.add(nArr.optString(j))
          }
        }
        val items = mutableListOf<PackageComponentItem>()
        o.optJSONArray("items")?.let { iArr ->
          for (j in 0 until iArr.length()) {
            val io = iArr.optJSONObject(j) ?: continue
            items.add(
              PackageComponentItem(
                productId = io.optString("productId"),
                productName = io.optString("productName"),
                quantity = io.optLong("quantity", 1L)
              )
            )
          }
        }
        packages.add(
          ProductPackage(
            id = o.optString("id"),
            name = o.optString("name"),
            description = o.optString("description"),
            price = o.optLong("price", 0L),
            duration = o.optLong("duration", 1L),
            rentUnit = safeRentUnit(o.optString("rentUnit", "Hari")),
            itemNames = itemNames,
            items = items,
            available = o.optBoolean("available", true)
          )
        )
      }
    }

    val customers = mutableListOf<Customer>()
    root.optJSONArray("customers")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val vouchers = mutableListOf<RewardVoucher>()
        o.optJSONArray("rewardVouchers")?.let { vArr ->
          for (j in 0 until vArr.length()) {
            val vo = vArr.optJSONObject(j) ?: continue
            vouchers.add(
              RewardVoucher(
                id = vo.optString("id"),
                customerId = vo.optString("customerId"),
                tierName = vo.optString("tierName"),
                bonusAmount = vo.optLong("bonusAmount", 0L),
                createdAtMillis = vo.optLong("createdAtMillis", 0L),
                expiresAtMillis = vo.optLong("expiresAtMillis", 0L),
                usedAtMillis = vo.optLong("usedAtMillis", 0L),
                status = vo.optString("status", "Tersedia"),
                cycle = vo.optInt("cycle", 0)
              )
            )
          }
        }
        customers.add(
          Customer(
            id = o.optString("id"),
            name = o.optString("name"),
            phone = o.optString("phone"),
            address = o.optString("address"),
            notes = o.optString("notes"),
            points = o.optLong("points", 0L),
            rewardAccumulation = o.optLong("rewardAccumulation", 0L),
            rewardAccumulationBaseline = o.optLong("rewardAccumulationBaseline", 0L),
            rewardCycle = o.optInt("rewardCycle", 0),
            rewardResetAtMillis = o.optLong("rewardResetAtMillis", 0L),
            isMember = o.optBoolean("isMember", false),
            rewardVouchers = vouchers
          )
        )
      }
    }

    val employees = mutableListOf<Employee>()
    root.optJSONArray("employees")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val perms = mutableListOf<String>()
        o.optJSONArray("permissions")?.let { pArr ->
          for (j in 0 until pArr.length()) {
            perms.add(pArr.optString(j))
          }
        }
        employees.add(
          Employee(
            id = o.optString("id"),
            name = o.optString("name"),
            phone = o.optString("phone"),
            email = o.optString("email"),
            role = o.optString("role", "Kasir"),
            permissions = perms,
            accessCodeHash = o.optString("accessCodeHash"),
            active = o.optBoolean("active", true),
            approved = o.optBoolean("approved", true)
          )
        )
      }
    }

    val promos = mutableListOf<Promo>()
    root.optJSONArray("promos")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        promos.add(
          Promo(
            id = o.optString("id"),
            code = o.optString("code"),
            name = o.optString("name"),
            discountType = o.optString("discountType", "Nominal"),
            discountValue = o.optLong("discountValue", 0L),
            minTransaction = o.optLong("minTransaction", 0L),
            transactionScope = o.optString("transactionScope"),
            applyToRent = if (o.has("applyToRent")) o.optBoolean("applyToRent") else null,
            applyToSale = if (o.has("applyToSale")) o.optBoolean("applyToSale") else null,
            applyToMember = if (o.has("applyToMember")) o.optBoolean("applyToMember") else null,
            applyToNewCustomer = if (o.has("applyToNewCustomer")) o.optBoolean("applyToNewCustomer") else null,
            followerRequirement = o.optString("followerRequirement"),
            appliesTo = o.optString("appliesTo", "Semua"),
            description = o.optString("description"),
            active = o.optBoolean("active", true)
          )
        )
      }
    }

    val cashbooks = mutableListOf<Cashbook>()
    root.optJSONArray("cashbooks")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        cashbooks.add(
          Cashbook(
            id = o.optString("id"),
            name = o.optString("name"),
            balance = o.optLong("balance", 0L),
            notes = o.optString("notes")
          )
        )
      }
    }

    val cashEntries = mutableListOf<CashEntry>()
    root.optJSONArray("cashEntries")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        cashEntries.add(
          CashEntry(
            id = o.optString("id"),
            cashbookId = o.optString("cashbookId"),
            cashbookName = o.optString("cashbookName"),
            entryType = o.optString("entryType", "Pemasukan"),
            title = o.optString("title"),
            amount = o.optLong("amount", 0L),
            category = o.optString("category"),
            notes = o.optString("notes"),
            occurredAtMillis = o.optLong("occurredAtMillis", 0L)
          )
        )
      }
    }

    val allTransactions = mutableListOf<RentalTransaction>()
    root.optJSONArray("transactions")?.let { arr ->
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val items = mutableListOf<TransactionItem>()
        o.optJSONArray("items")?.let { iArr ->
          for (j in 0 until iArr.length()) {
            val io = iArr.optJSONObject(j) ?: continue
            val comps = mutableListOf<PackageComponentItem>()
            io.optJSONArray("componentItems")?.let { cArr ->
              for (k in 0 until cArr.length()) {
                val co = cArr.optJSONObject(k) ?: continue
                comps.add(
                  PackageComponentItem(
                    productId = co.optString("productId"),
                    productName = co.optString("productName"),
                    quantity = co.optLong("quantity", 1L)
                  )
                )
              }
            }
            items.add(
              TransactionItem(
                productId = io.optString("productId"),
                productName = io.optString("productName"),
                unitPrice = io.optLong("unitPrice", 0L),
                quantity = io.optLong("quantity", 1L),
                durationValue = io.optLong("durationValue", 1L),
                rentUnit = safeRentUnit(io.optString("rentUnit", "Hari")),
                discountAmount = io.optLong("discountAmount", 0L),
                notes = io.optString("notes"),
                lineTotal = io.optLong("lineTotal", 0L),
                imageKey = io.optString("imageKey"),
                isSale = io.optBoolean("isSale", false),
                componentItems = comps
              )
            )
          }
        }
        val extraFees = mutableListOf<ExtraFee>()
        o.optJSONArray("extraFees")?.let { fArr ->
          for (j in 0 until fArr.length()) {
            val fo = fArr.optJSONObject(j) ?: continue
            extraFees.add(
              ExtraFee(
                name = fo.optString("name"),
                amount = fo.optLong("amount", 0L)
              )
            )
          }
        }
        allTransactions.add(
          RentalTransaction(
            id = o.optString("id"),
            receiptNumber = o.optString("receiptNumber"),
            saleOnly = o.optBoolean("saleOnly", false),
            customTimeEnabled = o.optBoolean("customTimeEnabled", false),
            startMillis = o.optLong("startMillis", 0L),
            endMillis = o.optLong("endMillis", 0L),
            durationValue = o.optLong("durationValue", 1L),
            rentUnit = safeRentUnit(o.optString("rentUnit", "Hari")),
            customerId = o.optString("customerId"),
            customerName = o.optString("customerName"),
            customerPhone = o.optString("customerPhone"),
            cashierName = o.optString("cashierName"),
            deliveryEnabled = o.optBoolean("deliveryEnabled", false),
            paymentStatus = safePaymentStatus(o.optString("paymentStatus", "Terhutang")),
            transactionStatus = safeTransactionStatus(o.optString("transactionStatus", "Aktif")),
            paymentMethod = o.optString("paymentMethod", "Tunai"),
            paidAmount = o.optLong("paidAmount", 0L),
            cashbookId = o.optString("cashbookId"),
            cashbookName = o.optString("cashbookName"),
            collateralUri = o.optString("collateralUri"),
            collateralName = o.optString("collateralName"),
            notes = o.optString("notes"),
            promoCode = o.optString("promoCode"),
            discountEnabled = o.optBoolean("discountEnabled", false),
            discountType = o.optString("discountType", "Nominal"),
            discountValue = o.optLong("discountValue", 0L),
            subtotal = o.optLong("subtotal", 0L),
            discountAmount = o.optLong("discountAmount", 0L),
            rewardVoucherId = o.optString("rewardVoucherId"),
            rewardLabel = o.optString("rewardLabel"),
            rewardDiscountAmount = o.optLong("rewardDiscountAmount", 0L),
            stockDeducted = o.optBoolean("stockDeducted", false),
            totalAmount = o.optLong("totalAmount", 0L),
            items = items,
            extraFees = extraFees,
            deleted = o.optBoolean("deleted", false),
            deletedAtMillis = o.optLong("deletedAtMillis", 0L)
          )
        )
      }
    }

    val state = RentTapWorkspaceState(
      profile = profile,
      categories = categories,
      products = products,
      packages = packages,
      customers = customers,
      employees = employees,
      promos = promos,
      cashbooks = cashbooks,
      cashEntries = cashEntries,
      transactions = allTransactions.filter { !it.deleted },
      deletedTransactions = allTransactions.filter { it.deleted }
    )
    val summary = WorkspaceBackupSummary(
      businessName = profile.businessName.ifBlank { "Usaha" },
      exportedAtMillis = exportedAtMillis,
      categoryCount = categories.size,
      productCount = products.size,
      packageCount = packages.size,
      customerCount = customers.size,
      employeeCount = employees.size,
      promoCount = promos.size,
      cashbookCount = cashbooks.size,
      cashEntryCount = cashEntries.size,
      transactionCount = allTransactions.size
    )
    ParsedWorkspaceBackup(summary = summary, workspace = state)
  }
}
