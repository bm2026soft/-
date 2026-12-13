package com.bmsoft.mandooblite.data

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Locale

// 1. المستخدمين
@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val pinHash: String,
    val role: String = "rep",
    val displayName: String = "",
    val passwordSalt: String = "",
    val permissions: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = 0L
)

// 2. الإعدادات (مع الأهداف الثلاثية)
@Entity(tableName = "app_settings")
data class AppSettings(
    @PrimaryKey val id: Int = 1,
    val storeName: String = "",
    val appThemeColor: String = "#0A3B8A",
    val isDarkTheme: Boolean = false,
    val reportLanguage: String = "ar",
    val backupEmail: String = "",
    val autoBackupDrive: Boolean = false,
    val lastBackupDate: Long = 0,
    val valuationMethod: String = "WAC",
    val forcePriceList: Boolean = true,
    val enableTax: Boolean = false,
    val defaultTaxRate: String = "0.0",
    val goldTierAvg: String = "5000.0",
    val lateDaysLimit: Int = 30,
    val baseCurrency: String = "YER",
    val targetType: String = "tons", // tons, quantity, value
    val targetValue: String = "0.0"
)

// 3. دليل الحسابات
@Entity(tableName = "chart_of_accounts")
data class ChartOfAccount(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val type: String
)

// 4. العملاء
@Entity(
    tableName = "customers",
    indices = [Index(value = ["name", "phone"])]
)
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val balance: Double = 0.0,
    val tier: String = "تلقائي", // تصنيف العميل: (تلقائي، ذهبي، ملتزم، عادي، مماطل، متوقف، محظور آجل)
    val lastPurchaseDate: Long? = null, // لمعرفة العملاء الذين توقفوا عن الشراء
    val isCreditBlocked: Boolean = false, // وقف البيع بالآجل لهذا العميل
    val creditLimit: Double = 0.0, // السقف التأميني (حد الائتمان للعميل، 0 = بدون سقف)
    val manualRatingStars: Int = 0, // 0 = تلقائي بالمعادلة، 1..5 = تقييم يدوي بالنجوم
    val currency: String = "ريال يمني",
    val address: String = "",
    val notes: String = "",
    val code: String = "",
    val isDeleted: Boolean = false
) {
    @get:Ignore
    val balanceAsString: String
        get() = String.format(Locale.US, "%.2f", balance)
}

// 5. الموردين
@Entity(
    tableName = "suppliers",
    indices = [Index(value = ["name", "phone"])]
)
data class Supplier(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val balance: Double = 0.0, // موجب = مستحق للمورد (دائن/له)، سالب = دفعة مقدمة لنا عند المورد (مدين/عليه)
    val lastSupplyDate: Long? = null,
    val currency: String = "ريال يمني",
    val address: String = "",
    val notes: String = "",
    val code: String = "",
    val isDeleted: Boolean = false
) {
    @get:Ignore
    val balanceAsString: String
        get() = String.format(Locale.US, "%.2f", balance)
}

// 6. الأصناف (مع كمية المخزن والسيارة والوزن ومعامل التحويل)
@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val barcode: String = "",
    val unit: String = "حبة", // (حبة، كرتون، كجم)
    val costPrice: Double = 0.0,
    val priceRetail: Double = 0.0, // سعر التجزئة
    val priceWholesale: Double = 0.0, // سعر الجملة
    val priceSpecial: Double = 0.0, // سعر خاص
    val quantityCar: Int = 0, // الكمية في سيارة المندوب
    val minQuantityCar: Int = 5, // حد التنبيه لنقص المخزون
    val weightPerUnit: Double = 0.0, // الوزن بالطن
    val expiryDate: Long? = null, // أقرب تاريخ صلاحية من دفعات الشراء
    val currency: String = "ريال يمني",
    val conversionFactor: Int = 1,
    val isService: Boolean = false,
    val quantityStore: Int = 0,
    val isDeleted: Boolean = false
)

// دفعات المخزون التشغيلية الحالية (مربوطة بالعمليات)
@Entity(tableName = "inventory_lots")
data class InventoryLot(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val productName: String,
    val purchaseTxId: Long? = null,
    val supplierId: Long = 0L,
    val supplierName: String = "",
    val batchCode: String = "",
    val initialQty: Int,
    val remainingQty: Int,
    val unitCost: Double,
    val purchaseDate: Long = System.currentTimeMillis(),
    val expiryDate: Long? = null
)

// 7. الدفعات المحاسبية (وفق معيار IAS 2 بالقيم النصية الدقيقة)
@Entity(tableName = "inventory_batches")
data class InventoryBatch(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val supplierId: Long? = null,
    val quantity: Int,
    val remainingQuantity: Int,
    val costPrice: String,
    val expiryDate: Long? = null,
    val dateAdded: Long = System.currentTimeMillis()
)

// سجل العمليات اليومي الحالي
@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "sale", "payment", "disbursement", "return", "purchase", "supplier_payment", "supplier_return"
    val partyId: Long, // 0L للمصروفات العامة أو عميل/مورد نقدي مباشر بدون تسجيل
    val partyName: String,
    val productId: Long? = null,
    val productName: String? = null,
    val quantity: Int = 1,
    val amount: Double,
    val profit: Double = 0.0,
    val loss: Double = 0.0,
    val date: Long = System.currentTimeMillis(),
    val dueDate: Long? = null, // تاريخ استحقاق الدين (للفواتير الآجلة / المشتريات الآجلة)
    val currency: String = "ريال يمني",
    val paymentMethod: String = "آجل", // "نقدي"، "آجل"، "تحويل بنكي"
    val notes: String = "",
    val voucherNumber: String = "",
    val unitCost: Double = 0.0, // تكلفة الوحدة المحاسبية حسب FIFO/FEFO/WAC وقت الحركة
    val lotId: Long? = null, // معرف الدفعة المرتبطة بالحركة
    val expiryDate: Long? = null, // تاريخ الصلاحية المرتبط بالدفعة/الفاتورة
    val invoiceGroupId: String = "" // رقم الفاتورة المجمعة لربط الأصناف المتعددة والتعديل لاحقاً
)

// 8. الفواتير (مع GPS للمندوب والمبالغ النصية الدقيقة)
@Entity(tableName = "invoices")
data class Invoice(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val type: String,
    val partyId: Long? = null,
    val partyName: String? = null,
    val date: Long = System.currentTimeMillis(),
    val dueDate: Long? = null,
    val subTotal: String = "0.0",
    val discount: String = "0.0",
    val tax: String = "0.0",
    val total: String = "0.0",
    val paidAmount: String = "0.0",
    val paymentMethod: String = "cash",
    val originalInvoiceId: Long? = null,
    val status: String = "completed",
    val gpsLat: Double? = null,
    val gpsLng: Double? = null
)

@Entity(tableName = "invoice_lines")
data class InvoiceLine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val productId: Long,
    val quantity: Int,
    val unitPrice: String,
    val costPrice: String,
    val discount: String = "0.0",
    val tax: String = "0.0",
    val total: String,
    val batchId: Long? = null,
    val originalLineId: Long? = null
)

// 9. السندات والمصاريف
@Entity(tableName = "payments")
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val voucherNumber: String,
    val type: String,
    val partyId: Long? = null,
    val partyName: String? = null,
    val amount: String,
    val date: Long = System.currentTimeMillis(),
    val paymentMethod: String
)

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amount: String,
    val date: Long = System.currentTimeMillis(),
    val accountCode: String = "6000"
)

// 10. القيود المزدوجة
@Entity(tableName = "journal_entries")
data class JournalEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long = System.currentTimeMillis(),
    val description: String,
    val referenceId: Long? = null,
    val referenceType: String? = null,
    val debitAccountCode: String,
    val creditAccountCode: String,
    val amount: String,
    val partyId: Long? = null,
    val isReversed: Boolean = false
)

// 11. سجل التدقيق والتنبيهات
@Entity(tableName = "audit_log")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String,
    val tableName: String,
    val recordId: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class AppNotification(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val title: String,
    val message: String,
    val date: Long,
    val isRead: Boolean = false
)
