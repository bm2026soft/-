package com.bmsoft.mandooblite.utils

import android.content.Context
import androidx.room.withTransaction
import com.bmsoft.mandooblite.data.AppDatabase
import com.bmsoft.mandooblite.data.Customer
import com.bmsoft.mandooblite.data.InventoryLot
import com.bmsoft.mandooblite.data.Product
import com.bmsoft.mandooblite.data.Supplier
import com.bmsoft.mandooblite.data.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupPreviewInfo(
    val appName: String,
    val format: String,
    val schemaVersion: Int,
    val exportedAt: Long,
    val customersCount: Int,
    val suppliersCount: Int,
    val productsCount: Int,
    val lotsCount: Int,
    val transactionsCount: Int,
    val rawJson: String
)

object JsonBackupManager {
    private const val PREFS_NAME = "mandoob_prefs"
    private const val BACKUP_SCHEMA_VERSION = 6

    suspend fun createJsonSnapshot(context: Context): String = withContext(Dispatchers.IO) {
        val db = AppDatabase.getDatabase(context)
        val customers = db.customerDao().getAllCustomersSync()
        val suppliers = db.supplierDao().getAllSuppliersSync()
        val products = db.productDao().getAllProductsSync()
        val lots = db.inventoryLotDao().getAllLotsSync()
        val transactions = db.transactionDao().getAllTransactionsSync()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val root = JSONObject()
        val meta = JSONObject().apply {
            put("app", "Mandoob Lite")
            put("developer", "BM-SOFT")
            put("format", "json")
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
        }
        root.put("metadata", meta)

        root.put("customers", JSONArray().apply {
            customers.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("balance", c.balance)
                    put("tier", c.tier)
                    put("lastPurchaseDate", c.lastPurchaseDate ?: JSONObject.NULL)
                    put("isCreditBlocked", c.isCreditBlocked)
                    put("creditLimit", c.creditLimit)
                    put("manualRatingStars", c.manualRatingStars)
                    put("currency", c.currency)
                    put("address", c.address)
                    put("notes", c.notes)
                })
            }
        })

        root.put("suppliers", JSONArray().apply {
            suppliers.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("phone", s.phone)
                    put("balance", s.balance)
                    put("lastSupplyDate", s.lastSupplyDate ?: JSONObject.NULL)
                    put("currency", s.currency)
                    put("address", s.address)
                    put("notes", s.notes)
                })
            }
        })

        root.put("products", JSONArray().apply {
            products.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("barcode", p.barcode)
                    put("unit", p.unit)
                    put("costPrice", p.costPrice)
                    put("priceRetail", p.priceRetail)
                    put("priceWholesale", p.priceWholesale)
                    put("priceSpecial", p.priceSpecial)
                    put("quantityCar", p.quantityCar)
                    put("minQuantityCar", p.minQuantityCar)
                    put("weightPerUnit", p.weightPerUnit)
                    put("expiryDate", p.expiryDate ?: JSONObject.NULL)
                    put("currency", p.currency)
                })
            }
        })

        root.put("inventoryLots", JSONArray().apply {
            lots.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("productId", l.productId)
                    put("productName", l.productName)
                    put("purchaseTxId", l.purchaseTxId ?: JSONObject.NULL)
                    put("supplierId", l.supplierId)
                    put("supplierName", l.supplierName)
                    put("batchCode", l.batchCode)
                    put("initialQty", l.initialQty)
                    put("remainingQty", l.remainingQty)
                    put("unitCost", l.unitCost)
                    put("purchaseDate", l.purchaseDate)
                    put("expiryDate", l.expiryDate ?: JSONObject.NULL)
                })
            }
        })

        root.put("transactions", JSONArray().apply {
            transactions.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("type", t.type)
                    put("partyId", t.partyId)
                    put("partyName", t.partyName)
                    put("productId", t.productId ?: JSONObject.NULL)
                    put("productName", t.productName ?: JSONObject.NULL)
                    put("quantity", t.quantity)
                    put("amount", t.amount)
                    put("profit", t.profit)
                    put("loss", t.loss)
                    put("date", t.date)
                    put("dueDate", t.dueDate ?: JSONObject.NULL)
                    put("currency", t.currency)
                    put("paymentMethod", t.paymentMethod)
                    put("notes", t.notes)
                    put("voucherNumber", t.voucherNumber)
                    put("unitCost", t.unitCost)
                    put("lotId", t.lotId ?: JSONObject.NULL)
                    put("expiryDate", t.expiryDate ?: JSONObject.NULL)
                    put("invoiceGroupId", t.invoiceGroupId)
                })
            }
        })

        val prefObj = JSONObject().apply {
            put("target_tons", prefs.getFloat("target_tons", 4.0f).toDouble())
            put("rep_name", prefs.getString("rep_name", "مندوب المبيعات") ?: "مندوب المبيعات")
            put("company_name", prefs.getString("company_name", "مندوب لايت للتجارة والتوزيع") ?: "مندوب لايت للتجارة والتوزيع")
            put("rep_phone", prefs.getString("rep_phone", "") ?: "")
            put("rep_address", prefs.getString("rep_address", "") ?: "")
            put("default_currency", prefs.getString("default_currency", "ريال يمني") ?: "ريال يمني")
            put("footer_note", prefs.getString("footer_note", "") ?: "")
            put("warn_below_cost", prefs.getBoolean("warn_below_cost", true))
            put("warn_insufficient_stock", prefs.getBoolean("warn_insufficient_stock", true))
            put("warn_credit_limit", prefs.getBoolean("warn_credit_limit", true))
            put("valuation_method", prefs.getString("valuation_method", "wac") ?: "wac")
            put("enforce_catalog_pricing", prefs.getBoolean("enforce_catalog_pricing", false))
            put("rule_gold_min_purchases", prefs.getFloat("rule_gold_min_purchases", 0f).toDouble())
            put("rule_gold_multiplier", prefs.getFloat("rule_gold_multiplier", 1.25f).toDouble())
            put("rule_gold_requires_both", prefs.getBoolean("rule_gold_requires_both", true))
            put("rule_gold_min_comp", prefs.getInt("rule_gold_min_comp", 70))
            put("rule_regular_min_comp", prefs.getInt("rule_regular_min_comp", 55))
            put("rule_delinq_grace_days", prefs.getInt("rule_delinq_grace_days", 0))
            put("rule_delinq_min_comp", prefs.getInt("rule_delinq_min_comp", 50))
            put("rule_stopped_days", prefs.getInt("rule_stopped_days", 30))
            put("rule_due_reminder_days", prefs.getInt("rule_due_reminder_days", 3))
            put("rule_comp_weight", prefs.getInt("rule_comp_weight", 70))
            put("app_language", prefs.getString("app_language", "ar") ?: "ar")
            put("report_language", prefs.getString("report_language", "auto") ?: "auto")
            put("app_font", prefs.getString("app_font", "cairo") ?: "cairo")
            put("app_theme_mode", prefs.getString("app_theme_mode", "light") ?: "light")
            put("app_palette", prefs.getString("app_palette", "navy") ?: "navy")
            put("pdf_theme", prefs.getString("pdf_theme", "navy") ?: "navy")
            put("hidden_home_tiles", prefs.getString("hidden_home_tiles", "") ?: "")
            put("bottom_nav_tabs", prefs.getString("bottom_nav_tabs", "") ?: "")
        }
        root.put("preferences", prefObj)

        root.toString(2)
    }

    suspend fun exportJsonToCacheFile(context: Context): File = withContext(Dispatchers.IO) {
        val json = createJsonSnapshot(context)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(context.cacheDir, "mandoob_backup_$stamp.json")
        file.writeText(json, Charsets.UTF_8)
        file
    }

    fun parseAndValidatePreview(rawJson: String): BackupPreviewInfo {
        val root = JSONObject(rawJson)
        val meta = root.optJSONObject("metadata")
            ?: throw IllegalArgumentException("ملف النسخة الاحتياطية لا يحتوي على بيانات تعريف صالحة")
        val customers = root.optJSONArray("customers")
            ?: throw IllegalArgumentException("بيانات العملاء مفقودة في ملف JSON")
        val suppliers = root.optJSONArray("suppliers") ?: JSONArray()
        val products = root.optJSONArray("products")
            ?: throw IllegalArgumentException("بيانات الأصناف مفقودة في ملف JSON")
        val lots = root.optJSONArray("inventoryLots") ?: JSONArray()
        val transactions = root.optJSONArray("transactions")
            ?: throw IllegalArgumentException("بيانات العمليات المالية مفقودة في ملف JSON")

        return BackupPreviewInfo(
            appName = meta.optString("app", "Mandoob Lite"),
            format = meta.optString("format", "json"),
            schemaVersion = meta.optInt("schemaVersion", 1),
            exportedAt = meta.optLong("exportedAt", System.currentTimeMillis()),
            customersCount = customers.length(),
            suppliersCount = suppliers.length(),
            productsCount = products.length(),
            lotsCount = lots.length(),
            transactionsCount = transactions.length(),
            rawJson = rawJson
        )
    }

    suspend fun restoreFromJson(context: Context, rawJson: String): BackupPreviewInfo = withContext(Dispatchers.IO) {
        val preview = parseAndValidatePreview(rawJson)
        val root = JSONObject(rawJson)
        val now = System.currentTimeMillis()

        val customersArr = root.getJSONArray("customers")
        val suppliersArr = root.optJSONArray("suppliers") ?: JSONArray()
        val productsArr = root.getJSONArray("products")
        val lotsArr = root.optJSONArray("inventoryLots") ?: JSONArray()
        val txArr = root.getJSONArray("transactions")

        val customers = List(customersArr.length()) { i ->
            val o = customersArr.getJSONObject(i)
            Customer(
                id = o.getLong("id"),
                name = o.getString("name"),
                phone = o.optString("phone", ""),
                balance = o.optDouble("balance", 0.0),
                tier = o.optString("tier", "تلقائي"),
                lastPurchaseDate = o.optNullableLong("lastPurchaseDate"),
                isCreditBlocked = o.optBoolean("isCreditBlocked", false),
                creditLimit = kotlin.math.abs(o.optDouble("creditLimit", 0.0)),
                manualRatingStars = o.optInt("manualRatingStars", 0).coerceIn(0, 5),
                currency = o.optString("currency", "ريال يمني"),
                address = o.optString("address", ""),
                notes = o.optString("notes", "")
            )
        }

        val suppliers = List(suppliersArr.length()) { i ->
            val o = suppliersArr.getJSONObject(i)
            Supplier(
                id = o.getLong("id"),
                name = o.getString("name"),
                phone = o.optString("phone", ""),
                balance = o.optDouble("balance", 0.0),
                lastSupplyDate = o.optNullableLong("lastSupplyDate"),
                currency = o.optString("currency", "ريال يمني"),
                address = o.optString("address", ""),
                notes = o.optString("notes", "")
            )
        }

        val products = List(productsArr.length()) { i ->
            val o = productsArr.getJSONObject(i)
            Product(
                id = o.getLong("id"),
                name = o.getString("name"),
                barcode = o.optString("barcode", ""),
                unit = o.optString("unit", "حبة"),
                costPrice = kotlin.math.abs(o.optDouble("costPrice", 0.0)),
                priceRetail = kotlin.math.abs(o.optDouble("priceRetail", 0.0)),
                priceWholesale = kotlin.math.abs(o.optDouble("priceWholesale", 0.0)),
                priceSpecial = kotlin.math.abs(o.optDouble("priceSpecial", 0.0)),
                quantityCar = o.optInt("quantityCar", 0).coerceAtLeast(0),
                minQuantityCar = o.optInt("minQuantityCar", 5).coerceAtLeast(0),
                weightPerUnit = kotlin.math.abs(o.optDouble("weightPerUnit", 0.0)),
                expiryDate = o.optNullableLong("expiryDate"),
                currency = o.optString("currency", "ريال يمني")
            )
        }

        val lots = List(lotsArr.length()) { i ->
            val o = lotsArr.getJSONObject(i)
            InventoryLot(
                id = o.getLong("id"),
                productId = o.getLong("productId"),
                productName = o.optString("productName", ""),
                purchaseTxId = o.optNullableLong("purchaseTxId"),
                supplierId = o.optLong("supplierId", 0L),
                supplierName = o.optString("supplierName", ""),
                batchCode = o.optString("batchCode", ""),
                initialQty = o.optInt("initialQty", 0).coerceAtLeast(0),
                remainingQty = o.optInt("remainingQty", 0).coerceAtLeast(0),
                unitCost = kotlin.math.abs(o.optDouble("unitCost", 0.0)),
                purchaseDate = o.optLong("purchaseDate", now).let { if (it > 0L) it else now },
                expiryDate = o.optNullableLong("expiryDate")
            )
        }

        val transactions = List(txArr.length()) { i ->
            val o = txArr.getJSONObject(i)
            val txDate = o.optLong("date", now)
            Transaction(
                id = o.getLong("id"),
                type = o.getString("type"),
                partyId = o.optLong("partyId", 0L),
                partyName = o.optString("partyName", ""),
                productId = o.optNullableLong("productId"),
                productName = o.optNullableString("productName"),
                quantity = o.optInt("quantity", 1).coerceAtLeast(1),
                amount = kotlin.math.abs(o.optDouble("amount", 0.0)),
                profit = kotlin.math.abs(o.optDouble("profit", 0.0)),
                loss = kotlin.math.abs(o.optDouble("loss", 0.0)),
                date = if (txDate > 0L) txDate else now,
                dueDate = o.optNullableLong("dueDate"),
                currency = o.optString("currency", "ريال يمني"),
                paymentMethod = o.optString("paymentMethod", "آجل"),
                notes = o.optString("notes", ""),
                voucherNumber = o.optString("voucherNumber", ""),
                unitCost = kotlin.math.abs(o.optDouble("unitCost", 0.0)),
                lotId = o.optNullableLong("lotId"),
                expiryDate = o.optNullableLong("expiryDate"),
                invoiceGroupId = o.optString("invoiceGroupId", "")
            )
        }

        val db = AppDatabase.getDatabase(context)
        db.withTransaction {
            db.transactionDao().deleteAll()
            db.inventoryLotDao().deleteAll()
            db.productDao().deleteAll()
            db.supplierDao().deleteAll()
            db.customerDao().deleteAll()

            if (customers.isNotEmpty()) db.customerDao().insertAll(customers)
            if (suppliers.isNotEmpty()) db.supplierDao().insertAll(suppliers)
            if (products.isNotEmpty()) db.productDao().insertAll(products)
            if (lots.isNotEmpty()) db.inventoryLotDao().insertAll(lots)
            if (transactions.isNotEmpty()) db.transactionDao().insertAll(transactions)
        }

        root.optJSONObject("preferences")?.let { p ->
            val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            if (p.has("target_tons")) editor.putFloat("target_tons", p.optDouble("target_tons", 4.0).toFloat())
            if (p.has("rep_name")) editor.putString("rep_name", p.optString("rep_name"))
            if (p.has("company_name")) editor.putString("company_name", p.optString("company_name"))
            if (p.has("rep_phone")) editor.putString("rep_phone", p.optString("rep_phone"))
            if (p.has("rep_address")) editor.putString("rep_address", p.optString("rep_address"))
            if (p.has("default_currency")) editor.putString("default_currency", p.optString("default_currency"))
            if (p.has("footer_note")) editor.putString("footer_note", p.optString("footer_note"))
            if (p.has("warn_below_cost")) editor.putBoolean("warn_below_cost", p.optBoolean("warn_below_cost", true))
            if (p.has("warn_insufficient_stock")) editor.putBoolean("warn_insufficient_stock", p.optBoolean("warn_insufficient_stock", true))
            if (p.has("warn_credit_limit")) editor.putBoolean("warn_credit_limit", p.optBoolean("warn_credit_limit", true))
            if (p.has("valuation_method")) editor.putString("valuation_method", p.optString("valuation_method", "wac"))
            if (p.has("enforce_catalog_pricing")) editor.putBoolean("enforce_catalog_pricing", p.optBoolean("enforce_catalog_pricing", false))
            if (p.has("rule_gold_min_purchases")) editor.putFloat("rule_gold_min_purchases", p.optDouble("rule_gold_min_purchases", 0.0).toFloat())
            if (p.has("rule_gold_multiplier")) editor.putFloat("rule_gold_multiplier", p.optDouble("rule_gold_multiplier", 1.25).toFloat())
            if (p.has("rule_gold_requires_both")) editor.putBoolean("rule_gold_requires_both", p.optBoolean("rule_gold_requires_both", true))
            if (p.has("rule_gold_min_comp")) editor.putInt("rule_gold_min_comp", p.optInt("rule_gold_min_comp", 70))
            if (p.has("rule_regular_min_comp")) editor.putInt("rule_regular_min_comp", p.optInt("rule_regular_min_comp", 55))
            if (p.has("rule_delinq_grace_days")) editor.putInt("rule_delinq_grace_days", p.optInt("rule_delinq_grace_days", 0))
            if (p.has("rule_delinq_min_comp")) editor.putInt("rule_delinq_min_comp", p.optInt("rule_delinq_min_comp", 50))
            if (p.has("rule_stopped_days")) editor.putInt("rule_stopped_days", p.optInt("rule_stopped_days", 30))
            if (p.has("rule_due_reminder_days")) editor.putInt("rule_due_reminder_days", p.optInt("rule_due_reminder_days", 3))
            if (p.has("rule_comp_weight")) editor.putInt("rule_comp_weight", p.optInt("rule_comp_weight", 70))
            if (p.has("app_language")) editor.putString("app_language", p.optString("app_language", "ar"))
            if (p.has("report_language")) editor.putString("report_language", p.optString("report_language", "auto"))
            if (p.has("app_font")) editor.putString("app_font", p.optString("app_font", "cairo"))
            if (p.has("app_theme_mode")) editor.putString("app_theme_mode", p.optString("app_theme_mode", "light"))
            if (p.has("app_palette")) editor.putString("app_palette", p.optString("app_palette", "navy"))
            if (p.has("pdf_theme")) editor.putString("pdf_theme", p.optString("pdf_theme", "navy"))
            if (p.has("hidden_home_tiles")) editor.putString("hidden_home_tiles", p.optString("hidden_home_tiles", ""))
            if (p.has("bottom_nav_tabs") && p.optString("bottom_nav_tabs").isNotBlank()) {
                editor.putString("bottom_nav_tabs", p.optString("bottom_nav_tabs"))
            }
            editor.apply()
        }

        preview
    }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key)

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key)
}
