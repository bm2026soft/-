package com.bmsoft.mandooblite.data

enum class AppLanguage(val code: String, val displayName: String) {
    ARABIC("ar", "العربية"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.find { it.code == code } ?: ARABIC
    }
}

enum class ReportLanguage(val code: String, val labelAr: String, val labelEn: String) {
    MATCH_APP("auto", "تطابق لغة التطبيق", "Match App Language"),
    ARABIC("ar", "العربية دائماً", "Always Arabic"),
    ENGLISH("en", "الإنجليزية دائماً (English)", "Always English");

    companion object {
        fun fromCode(code: String?): ReportLanguage =
            entries.find { it.code == code } ?: MATCH_APP
    }
}

enum class AppFontChoice(val key: String, val labelAr: String, val labelEn: String) {
    CAIRO("cairo", "خط القاهرة (Cairo)", "Cairo"),
    TAJAWAL("tajawal", "خط تجوال (Tajawal)", "Tajawal"),
    IBM_PLEX("ibm", "خط IBM العربي", "IBM Plex Sans Arabic"),
    SYSTEM("system", "خط النظام الافتراضي", "System Default");

    companion object {
        fun fromKey(key: String?): AppFontChoice =
            entries.find { it.key == key } ?: CAIRO
    }
}

enum class AppThemeMode(val key: String, val labelAr: String, val labelEn: String) {
    SYSTEM("system", "تلقائي (النظام)", "System Auto"),
    LIGHT("light", "الوضع الفاتح", "Light Mode"),
    DARK("dark", "الوضع الداكن", "Dark Mode");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.find { it.key == key } ?: LIGHT
    }
}

enum class AppColorPalette(val key: String, val labelAr: String, val labelEn: String, val previewHex: Long) {
    ROYAL_NAVY("navy", "الأزرق الملكي والذهبي", "Royal Navy & Gold", 0xFF0A3B8A),
    EMERALD("emerald", "الزمردي العصري", "Modern Emerald", 0xFF047857),
    INDIGO("indigo", "النيلي الاحترافي", "Deep Indigo", 0xFF3730A3),
    TEAL("teal", "التيل والعنبر", "Teal & Amber", 0xFF0F766E),
    CRIMSON("crimson", "العنابي الملكي", "Crimson Royal", 0xFF9F1239),
    VIOLET("violet", "البنفسجي الفاخر", "Luxury Violet", 0xFF6D28D9),
    OCEAN("ocean", "الأزرق السماوي الحديث", "Modern Ocean", 0xFF0369A1),
    SLATE("slate", "الرمادي التنفيذي", "Executive Slate", 0xFF334155);

    companion object {
        fun fromKey(key: String?): AppColorPalette =
            entries.find { it.key == key } ?: ROYAL_NAVY
    }
}

enum class PdfReportTheme(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val headerHex: String,
    val accentHex: String,
    val tintHex: String
) {
    CLASSIC_NAVY("navy", "أزرق ملكي كلاسيكي", "Classic Navy", "#0A3B8A", "#D4AF37", "#F1F5F9"),
    EMERALD_PRO("emerald", "زمردي احترافي", "Emerald Pro", "#047857", "#D4AF37", "#ECFDF5"),
    EXECUTIVE_DARK("slate", "تنفيذي داكن", "Executive Dark", "#1E293B", "#38BDF8", "#F8FAFC"),
    CRIMSON_GOLD("crimson", "عنابي وذهبي", "Crimson & Gold", "#881337", "#F59E0B", "#FFF1F2"),
    ROYAL_PURPLE("purple", "بنفسجي عصري", "Modern Violet", "#5B21B6", "#FBBF24", "#F5F3FF"),
    MINIMAL_BW("bw", "أبيض وأسود للطباعة", "Monochrome Print", "#111827", "#6B7280", "#F3F4F6");

    companion object {
        fun fromKey(key: String?): PdfReportTheme =
            entries.find { it.key == key } ?: CLASSIC_NAVY
    }
}

enum class HomeTileGroup(val labelAr: String, val labelEn: String) {
    QUICK_OPS("العمليات السريعة", "Quick Operations"),
    LEDGERS("السجلات والحسابات", "Ledgers & Accounts"),
    INVENTORY_REPORTS("المخزون والتقارير", "Stock & Reports")
}

enum class HomeTileId(
    val key: String,
    val titleAr: String,
    val titleEn: String,
    val group: HomeTileGroup
) {
    NEW_SALE("new_sale", "فاتورة بيع", "Sales Invoice", HomeTileGroup.QUICK_OPS),
    SALES_RETURN("sales_return", "مرتجع مبيعات", "Sales Return", HomeTileGroup.QUICK_OPS),
    PURCHASE_INVOICE("purchase_invoice", "فاتورة مشتريات", "Purchase Invoice", HomeTileGroup.QUICK_OPS),
    RECEIPT_VOUCHER("receipt_voucher", "تسديد / قبض", "Receipt Voucher", HomeTileGroup.QUICK_OPS),
    EXPENSE_VOUCHER("expense_voucher", "صرف / مصروف", "Payment / Expense", HomeTileGroup.QUICK_OPS),

    ALL_CUSTOMERS("all_customers", "العملاء والمحلات", "Customers", HomeTileGroup.LEDGERS),
    SUPPLIERS("suppliers", "الموردين والسداد", "Suppliers & Dues", HomeTileGroup.LEDGERS),
    DEBTORS_FOR_YOU("debtors_for_you", "ديون لك (عليه)", "Receivables (Owed)", HomeTileGroup.LEDGERS),
    CREDITORS_ON_YOU("creditors_on_you", "أرصدة عليك (له)", "Payables (Credit)", HomeTileGroup.LEDGERS),
    CUSTOMER_COMPLIANCE("customer_compliance", "التزام وتصنيف العملاء", "Client Compliance", HomeTileGroup.LEDGERS),
    CREDIT_SALES_LOG("credit_sales_log", "سجل المبيعات الآجلة", "Credit Sales Log", HomeTileGroup.LEDGERS),
    RECEIPTS_LOG("receipts_log", "سجل التسديدات", "Receipts Log", HomeTileGroup.LEDGERS),
    EXPENSES_LOG("expenses_log", "سجل المصاريف النقدية", "Cash Expenses Log", HomeTileGroup.LEDGERS),
    ALL_OPERATIONS("all_operations", "سجل العمليات الشامل", "All Operations", HomeTileGroup.LEDGERS),

    PRICES_STOCK("prices_stock", "الأسعار والمخزون", "Prices & Stock", HomeTileGroup.INVENTORY_REPORTS),
    PRODUCT_MOVEMENT("product_movement", "حركة الأصناف", "Product Movement", HomeTileGroup.INVENTORY_REPORTS),
    EXPIRY_ALERTS("expiry_alerts", "تنبيه وتقرير الصلاحية", "Expiry & Validity", HomeTileGroup.INVENTORY_REPORTS),
    CUSTOMER_DRAWINGS("customer_drawings", "مسحوبات العملاء", "Client Drawings", HomeTileGroup.INVENTORY_REPORTS),
    FINANCIAL_REPORTS("financial_reports", "التقارير والأرباح", "Reports & Profit", HomeTileGroup.INVENTORY_REPORTS),
    TRIAL_BALANCE("trial_balance", "ميزان المراجعة المحاسبي", "CPA Trial Balance", HomeTileGroup.INVENTORY_REPORTS),
    BULK_MESSAGES("bulk_messages", "الرسائل الجماعية", "Bulk WhatsApp", HomeTileGroup.INVENTORY_REPORTS);

    companion object {
        val DEFAULT_HIDDEN_TILES: Set<HomeTileId> = setOf(
            EXPENSE_VOUCHER,
            DEBTORS_FOR_YOU,
            CREDITORS_ON_YOU,
            CUSTOMER_COMPLIANCE,
            CREDIT_SALES_LOG,
            RECEIPTS_LOG,
            EXPENSES_LOG,
            PRODUCT_MOVEMENT,
            EXPIRY_ALERTS,
            CUSTOMER_DRAWINGS,
            TRIAL_BALANCE
        )

        fun fromKeys(raw: String?): Set<HomeTileId> {
            if (raw == null) return DEFAULT_HIDDEN_TILES
            if (raw.isBlank()) return emptySet()
            return raw.split(",").mapNotNull { k -> entries.find { it.key == k } }.toSet()
        }
    }
}

enum class BottomNavOption(
    val key: String,
    val route: String,
    val labelAr: String,
    val labelEn: String,
    val locked: Boolean = false
) {
    HOME("home", "dashboard", "الرئيسية", "Home", locked = true),
    INVOICE("invoice", "invoice?mode=sale", "فاتورة", "Invoice"),
    CUSTOMERS("customers", "customers?filter=all", "العملاء", "Clients"),
    SUPPLIERS("suppliers", "suppliers", "الموردين", "Suppliers"),
    PRODUCTS("products", "products", "المخزون", "Stock"),
    LEDGER("ledger", "ledger?filter=all", "العمليات", "Ledger"),
    VOUCHERS("vouchers", "vouchers?type=all", "السندات", "Vouchers"),
    REPORTS("reports", "reports?tab=0", "التقارير", "Reports"),
    SETTINGS("settings", "settings", "الإعدادات", "Settings", locked = true);

    companion object {
        val DEFAULT_TABS = listOf(HOME, INVOICE, CUSTOMERS, SETTINGS)
        fun fromStored(raw: String?): List<BottomNavOption> {
            if (raw.isNullOrBlank()) return DEFAULT_TABS
            val parsed = raw.split(",").mapNotNull { k -> entries.find { it.key == k } }
            val withHome = if (HOME in parsed) parsed else listOf(HOME) + parsed
            return if (SETTINGS in withHome) withHome else withHome + SETTINGS
        }
    }
}

data class AppAppearanceState(
    val language: AppLanguage = AppLanguage.ARABIC,
    val reportLanguage: ReportLanguage = ReportLanguage.MATCH_APP,
    val fontChoice: AppFontChoice = AppFontChoice.CAIRO,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val colorPalette: AppColorPalette = AppColorPalette.ROYAL_NAVY,
    val pdfTheme: PdfReportTheme = PdfReportTheme.CLASSIC_NAVY
)

data class RepProfile(
    val repName: String = "مندوب المبيعات",
    val companyName: String = "مندوب لايت للتجارة والتوزيع",
    val phone: String = "",
    val address: String = "",
    val defaultCurrency: String = "ريال يمني",
    val footerNote: String = "شكراً لتعاملكم معنا - جميع الحقوق محفوظة"
)

enum class InventoryValuationMethod(val key: String, val labelAr: String, val labelEn: String) {
    WEIGHTED_AVERAGE("wac", "المتوسط المرجح (WAC)", "Weighted Average (WAC)"),
    FIFO("fifo", "الوارد أولاً صادر أولاً (FIFO)", "First-In First-Out (FIFO)"),
    FEFO("fefo", "الأقرب انتهاءً صادر أولاً (FEFO)", "First-Expired First-Out (FEFO)");

    companion object {
        fun fromKey(key: String?): InventoryValuationMethod =
            entries.find { it.key == key } ?: WEIGHTED_AVERAGE
    }
}

data class SalesGuardSettings(
    val warnBelowCost: Boolean = true,
    val warnInsufficientStock: Boolean = true,
    val warnCreditLimit: Boolean = true,
    val valuationMethod: InventoryValuationMethod = InventoryValuationMethod.WEIGHTED_AVERAGE,
    val enforceCatalogPricing: Boolean = false
)

data class CustomerRulesConfig(
    val goldMinPurchases: Double = 0.0, // 0 = تلقائي (معامل × متوسط العملاء)
    val goldAutoMultiplier: Double = 1.25, // معامل المتوسط التلقائي للذهبي
    val goldRequiresBoth: Boolean = true, // true = يتطلب المسحوبات والالتزام معاً، false = يكفي أحدهما
    val goldMinCompliancePercent: Int = 70,
    val regularMinCompliancePercent: Int = 55,
    val delinquentGraceDays: Int = 0,
    val delinquentMinCompliancePercent: Int = 50,
    val stoppedInactiveDays: Int = 30,
    val dueReminderDaysBefore: Int = 3,
    val complianceWeightPercent: Int = 70 // وزن الالتزام % في معادلة النجوم والباقي للمشتريات
)

val SUPPORTED_CURRENCIES = listOf(
    "ريال يمني",
    "ريال سعودي",
    "دولار أمريكي",
    "درهم إماراتي",
    "جنيه مصري",
    "دينار أردني"
)
