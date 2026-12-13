package com.bmsoft.mandooblite

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.bmsoft.mandooblite.data.AppAppearanceState
import com.bmsoft.mandooblite.data.AppColorPalette
import com.bmsoft.mandooblite.data.AppDatabase
import com.bmsoft.mandooblite.data.AppFontChoice
import com.bmsoft.mandooblite.data.AppLanguage
import com.bmsoft.mandooblite.data.AppNotification
import com.bmsoft.mandooblite.data.AppPermission
import com.bmsoft.mandooblite.data.AppSettings
import com.bmsoft.mandooblite.data.AppThemeMode
import com.bmsoft.mandooblite.data.AuditLog
import com.bmsoft.mandooblite.data.BottomNavOption
import com.bmsoft.mandooblite.data.ChartOfAccount
import com.bmsoft.mandooblite.data.Customer
import com.bmsoft.mandooblite.data.CustomerAnalytics
import com.bmsoft.mandooblite.data.CustomerBehaviorClass
import com.bmsoft.mandooblite.data.CustomerRulesConfig
import com.bmsoft.mandooblite.data.Expense
import com.bmsoft.mandooblite.data.HomeTileId
import com.bmsoft.mandooblite.data.InventoryBatch
import com.bmsoft.mandooblite.data.InventoryLot
import com.bmsoft.mandooblite.data.InventoryValuationMethod
import com.bmsoft.mandooblite.data.Invoice
import com.bmsoft.mandooblite.data.InvoiceLine
import com.bmsoft.mandooblite.data.JournalEntry
import com.bmsoft.mandooblite.data.MandoobRepository
import com.bmsoft.mandooblite.data.Payment
import com.bmsoft.mandooblite.data.PdfReportTheme
import com.bmsoft.mandooblite.data.Product
import com.bmsoft.mandooblite.data.RepProfile
import com.bmsoft.mandooblite.data.ReportLanguage
import com.bmsoft.mandooblite.data.SalesGuardSettings
import com.bmsoft.mandooblite.data.Supplier
import com.bmsoft.mandooblite.data.Transaction
import com.bmsoft.mandooblite.data.TrialBalanceSummary
import com.bmsoft.mandooblite.data.User
import com.bmsoft.mandooblite.data.UserRole
import com.bmsoft.mandooblite.data.hasPermission
import com.bmsoft.mandooblite.data.isAdmin
import com.bmsoft.mandooblite.utils.BackupPreviewInfo
import com.bmsoft.mandooblite.utils.BackupWorker
import com.bmsoft.mandooblite.utils.ExcelXlsxManager
import com.bmsoft.mandooblite.utils.JsonBackupManager
import com.bmsoft.mandooblite.utils.SecurityHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class InvoiceLineRequest(
    val productId: Long,
    val quantity: Int,
    val unitPrice: BigDecimal? = null,
    val discount: BigDecimal = BigDecimal.ZERO
)

data class TargetProgressState(
    val targetType: String = "tons", // "tons", "quantity", "value"
    val achieved: BigDecimal = BigDecimal.ZERO,
    val target: BigDecimal = BigDecimal.ZERO,
    val progressFraction: Float = 0f
)

data class JournalTrialBalanceRow(
    val code: String,
    val name: String,
    val type: String,
    val debit: BigDecimal,
    val credit: BigDecimal,
    val netBalance: BigDecimal
)

data class JournalTrialBalanceReport(
    val rows: List<JournalTrialBalanceRow>,
    val totalDebit: BigDecimal,
    val totalCredit: BigDecimal,
    val isBalanced: Boolean
)

data class CustomerImportResult(
    val addedCount: Int,
    val skippedCount: Int
)

enum class ResetSection(val key: String, val labelAr: String, val labelEn: String) {
    CUSTOMERS("customers", "بيانات العملاء فقط", "Customers Only"),
    SUPPLIERS("suppliers", "بيانات الموردين فقط", "Suppliers Only"),
    PRODUCTS("products", "الأصناف والمخزون والدفعات", "Products & Stock Lots"),
    SALES("sales", "الفواتير والمبيعات والمرتجعات", "Invoices & Sales"),
    VOUCHERS("vouchers", "السندات والمصاريف", "Vouchers & Expenses"),
    ACCOUNTING("accounting", "القيود المحاسبية وسجل التدقيق", "Journal & Audit Log")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val dao = db.dao()
    private val repository = MandoobRepository(db)

    private val prefs = application.getSharedPreferences("mandoob_prefs", Context.MODE_PRIVATE)

    // ==================== أدوات الدقة العشرية (BigDecimal CPA) ====================

    private fun bd(value: String?): BigDecimal =
        value?.trim()?.toBigDecimalOrNull() ?: BigDecimal.ZERO

    private fun bd(value: Double): BigDecimal =
        if (value.isNaN() || value.isInfinite()) BigDecimal.ZERO else BigDecimal.valueOf(value)

    private fun bd(value: Int): BigDecimal = BigDecimal.valueOf(value.toLong())

    private fun money(value: BigDecimal): BigDecimal =
        value.setScale(2, RoundingMode.HALF_UP)

    private fun moneyStr(value: BigDecimal): String =
        money(value).toPlainString()

    private fun generateDocNumber(prefix: String, dateMillis: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyMMdd", Locale.US).format(Date(dateMillis))
        val suffix = (System.currentTimeMillis() % 10000).toString().padStart(4, '0')
        return "$prefix-$stamp-$suffix"
    }

    // ==================== الإعدادات والتفضيلات ====================

    private val _targetTons = MutableStateFlow(prefs.getFloat("target_tons", 4.0f).toDouble())
    val targetTons: StateFlow<Double> = _targetTons.asStateFlow()

    private val _targetProgress = MutableStateFlow(TargetProgressState())
    val targetProgress: StateFlow<TargetProgressState> = _targetProgress.asStateFlow()

    private val _lastAccountingError = MutableStateFlow<String?>(null)
    val lastAccountingError: StateFlow<String?> = _lastAccountingError.asStateFlow()

    private val _appearance = MutableStateFlow(
        AppAppearanceState(
            language = AppLanguage.fromCode(prefs.getString("app_language", "ar")),
            reportLanguage = ReportLanguage.fromCode(prefs.getString("report_language", "auto")),
            fontChoice = AppFontChoice.fromKey(prefs.getString("app_font", "cairo")),
            themeMode = AppThemeMode.fromKey(prefs.getString("app_theme_mode", "light")),
            colorPalette = AppColorPalette.fromKey(prefs.getString("app_palette", "navy")),
            pdfTheme = PdfReportTheme.fromKey(prefs.getString("pdf_theme", "navy"))
        )
    )
    val appearance: StateFlow<AppAppearanceState> = _appearance.asStateFlow()

    private val _hiddenHomeTiles = MutableStateFlow(
        HomeTileId.fromKeys(prefs.getString("hidden_home_tiles_v2", null))
    )
    val hiddenHomeTiles: StateFlow<Set<HomeTileId>> = _hiddenHomeTiles.asStateFlow()

    private val _bottomNavTabs = MutableStateFlow(
        BottomNavOption.fromStored(prefs.getString("bottom_nav_tabs_v2", null))
    )
    val bottomNavTabs: StateFlow<List<BottomNavOption>> = _bottomNavTabs.asStateFlow()

    private val _repProfile = MutableStateFlow(
        RepProfile(
            repName = prefs.getString("rep_name", "مندوب المبيعات") ?: "مندوب المبيعات",
            companyName = prefs.getString("company_name", "مندوب لايت للتجارة والتوزيع") ?: "مندوب لايت للتجارة والتوزيع",
            phone = prefs.getString("rep_phone", "") ?: "",
            address = prefs.getString("rep_address", "") ?: "",
            defaultCurrency = prefs.getString("default_currency", "ريال يمني") ?: "ريال يمني",
            footerNote = prefs.getString("footer_note", "شكراً لتعاملكم معنا - جميع الحقوق محفوظة") ?: "شكراً لتعاملكم معنا - جميع الحقوق محفوظة"
        )
    )
    val repProfile: StateFlow<RepProfile> = _repProfile.asStateFlow()

    private val _salesGuards = MutableStateFlow(
        SalesGuardSettings(
            warnBelowCost = prefs.getBoolean("warn_below_cost", true),
            warnInsufficientStock = prefs.getBoolean("warn_insufficient_stock", true),
            warnCreditLimit = prefs.getBoolean("warn_credit_limit", true),
            valuationMethod = InventoryValuationMethod.fromKey(prefs.getString("valuation_method", "wac")),
            enforceCatalogPricing = prefs.getBoolean("enforce_catalog_pricing", false)
        )
    )
    val salesGuards: StateFlow<SalesGuardSettings> = _salesGuards.asStateFlow()

    private val _customerRules = MutableStateFlow(
        CustomerRulesConfig(
            goldMinPurchases = prefs.getFloat("rule_gold_min_purchases", 0f).toDouble(),
            goldAutoMultiplier = prefs.getFloat("rule_gold_multiplier", 1.25f).toDouble(),
            goldRequiresBoth = prefs.getBoolean("rule_gold_requires_both", true),
            goldMinCompliancePercent = prefs.getInt("rule_gold_min_comp", 70),
            regularMinCompliancePercent = prefs.getInt("rule_regular_min_comp", 55),
            delinquentGraceDays = prefs.getInt("rule_delinq_grace_days", 0),
            delinquentMinCompliancePercent = prefs.getInt("rule_delinq_min_comp", 50),
            stoppedInactiveDays = prefs.getInt("rule_stopped_days", 30),
            dueReminderDaysBefore = prefs.getInt("rule_due_reminder_days", 3),
            complianceWeightPercent = prefs.getInt("rule_comp_weight", 70)
        )
    )
    val customerRules: StateFlow<CustomerRulesConfig> = _customerRules.asStateFlow()

    fun updateTargetTons(newTarget: Double) {
        val safeTarget = newTarget.coerceAtLeast(0.1)
        prefs.edit().putFloat("target_tons", safeTarget.toFloat()).apply()
        _targetTons.value = safeTarget
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getSettings().firstOrNull() ?: AppSettings()
            dao.saveSettings(
                current.copy(
                    targetType = "tons",
                    targetValue = bd(safeTarget).setScale(2, RoundingMode.HALF_UP).toPlainString()
                )
            )
            recalculateTargetProgress()
        }
    }

    fun updateAppSettings(settings: AppSettings) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_BACKUP_SETTINGS)) {
            _lastAccountingError.value = "ليس لديك صلاحية تعديل إعدادات النظام"
            return@launch
        }
        dao.saveSettings(settings)
        if (settings.targetType == "tons") {
            val tons = bd(settings.targetValue).toDouble().takeIf { it > 0.0 }
            if (tons != null) {
                prefs.edit().putFloat("target_tons", tons.toFloat()).apply()
                _targetTons.value = tons
            }
        }
        recalculateTargetProgress()
    }

    fun clearAccountingError() {
        _lastAccountingError.value = null
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString("app_language", language.code).apply()
        _appearance.value = _appearance.value.copy(language = language)
    }

    fun setReportLanguage(reportLanguage: ReportLanguage) {
        prefs.edit().putString("report_language", reportLanguage.code).apply()
        _appearance.value = _appearance.value.copy(reportLanguage = reportLanguage)
    }

    fun setFontChoice(fontChoice: AppFontChoice) {
        prefs.edit().putString("app_font", fontChoice.key).apply()
        _appearance.value = _appearance.value.copy(fontChoice = fontChoice)
    }

    fun setThemeMode(themeMode: AppThemeMode) {
        prefs.edit().putString("app_theme_mode", themeMode.key).apply()
        _appearance.value = _appearance.value.copy(themeMode = themeMode)
    }

    fun setColorPalette(palette: AppColorPalette) {
        prefs.edit().putString("app_palette", palette.key).apply()
        _appearance.value = _appearance.value.copy(colorPalette = palette)
    }

    fun setPdfTheme(pdfTheme: PdfReportTheme) {
        prefs.edit().putString("pdf_theme", pdfTheme.key).apply()
        _appearance.value = _appearance.value.copy(pdfTheme = pdfTheme)
    }

    fun toggleHomeTile(tile: HomeTileId) {
        val next = _hiddenHomeTiles.value.toMutableSet().apply {
            if (tile in this) remove(tile) else add(tile)
        }
        prefs.edit().putString("hidden_home_tiles_v2", next.joinToString(",") { it.key }).apply()
        _hiddenHomeTiles.value = next
    }

    fun resetHomeTilesToDefault() {
        prefs.edit().remove("hidden_home_tiles_v2").apply()
        _hiddenHomeTiles.value = HomeTileId.DEFAULT_HIDDEN_TILES
    }

    fun toggleBottomNavOption(option: BottomNavOption) {
        if (option.locked) return
        val current = _bottomNavTabs.value.toMutableList()
        if (option in current) {
            current.remove(option)
        } else if (current.size < 6) {
            val settingsIndex = current.indexOf(BottomNavOption.SETTINGS)
            if (settingsIndex >= 0) current.add(settingsIndex, option) else current.add(option)
        }
        prefs.edit().putString("bottom_nav_tabs_v2", current.joinToString(",") { it.key }).apply()
        _bottomNavTabs.value = current
    }

    fun updateRepProfile(profile: RepProfile) {
        prefs.edit()
            .putString("rep_name", profile.repName)
            .putString("company_name", profile.companyName)
            .putString("rep_phone", profile.phone)
            .putString("rep_address", profile.address)
            .putString("default_currency", profile.defaultCurrency)
            .putString("footer_note", profile.footerNote)
            .apply()
        _repProfile.value = profile
    }

    fun updateSalesGuards(settings: SalesGuardSettings) {
        prefs.edit()
            .putBoolean("warn_below_cost", settings.warnBelowCost)
            .putBoolean("warn_insufficient_stock", settings.warnInsufficientStock)
            .putBoolean("warn_credit_limit", settings.warnCreditLimit)
            .putString("valuation_method", settings.valuationMethod.key)
            .putBoolean("enforce_catalog_pricing", settings.enforceCatalogPricing)
            .apply()
        _salesGuards.value = settings
    }

    fun updateCustomerRules(rules: CustomerRulesConfig) {
        val clean = rules.copy(
            goldMinPurchases = rules.goldMinPurchases.coerceAtLeast(0.0),
            goldAutoMultiplier = rules.goldAutoMultiplier.coerceIn(0.5, 5.0),
            goldMinCompliancePercent = rules.goldMinCompliancePercent.coerceIn(10, 100),
            regularMinCompliancePercent = rules.regularMinCompliancePercent.coerceIn(0, 100),
            delinquentGraceDays = rules.delinquentGraceDays.coerceIn(0, 90),
            delinquentMinCompliancePercent = rules.delinquentMinCompliancePercent.coerceIn(0, 100),
            stoppedInactiveDays = rules.stoppedInactiveDays.coerceIn(1, 365),
            dueReminderDaysBefore = rules.dueReminderDaysBefore.coerceIn(1, 30),
            complianceWeightPercent = rules.complianceWeightPercent.coerceIn(0, 100)
        )
        prefs.edit()
            .putFloat("rule_gold_min_purchases", clean.goldMinPurchases.toFloat())
            .putFloat("rule_gold_multiplier", clean.goldAutoMultiplier.toFloat())
            .putBoolean("rule_gold_requires_both", clean.goldRequiresBoth)
            .putInt("rule_gold_min_comp", clean.goldMinCompliancePercent)
            .putInt("rule_regular_min_comp", clean.regularMinCompliancePercent)
            .putInt("rule_delinq_grace_days", clean.delinquentGraceDays)
            .putInt("rule_delinq_min_comp", clean.delinquentMinCompliancePercent)
            .putInt("rule_stopped_days", clean.stoppedInactiveDays)
            .putInt("rule_due_reminder_days", clean.dueReminderDaysBefore)
            .putInt("rule_comp_weight", clean.complianceWeightPercent)
            .apply()
        _customerRules.value = clean
    }

    fun reloadPreferencesFromStorage() {
        _targetTons.value = prefs.getFloat("target_tons", 4.0f).toDouble()
        _appearance.value = AppAppearanceState(
            language = AppLanguage.fromCode(prefs.getString("app_language", "ar")),
            reportLanguage = ReportLanguage.fromCode(prefs.getString("report_language", "auto")),
            fontChoice = AppFontChoice.fromKey(prefs.getString("app_font", "cairo")),
            themeMode = AppThemeMode.fromKey(prefs.getString("app_theme_mode", "light")),
            colorPalette = AppColorPalette.fromKey(prefs.getString("app_palette", "navy")),
            pdfTheme = PdfReportTheme.fromKey(prefs.getString("pdf_theme", "navy"))
        )
        _hiddenHomeTiles.value = HomeTileId.fromKeys(prefs.getString("hidden_home_tiles_v2", null))
        _bottomNavTabs.value = BottomNavOption.fromStored(prefs.getString("bottom_nav_tabs_v2", null))
        _repProfile.value = RepProfile(
            repName = prefs.getString("rep_name", "مندوب المبيعات") ?: "مندوب المبيعات",
            companyName = prefs.getString("company_name", "مندوب لايت للتجارة والتوزيع") ?: "مندوب لايت للتجارة والتوزيع",
            phone = prefs.getString("rep_phone", "") ?: "",
            address = prefs.getString("rep_address", "") ?: "",
            defaultCurrency = prefs.getString("default_currency", "ريال يمني") ?: "ريال يمني",
            footerNote = prefs.getString("footer_note", "شكراً لتعاملكم معنا - جميع الحقوق محفوظة") ?: "شكراً لتعاملكم معنا - جميع الحقوق محفوظة"
        )
        _salesGuards.value = SalesGuardSettings(
            warnBelowCost = prefs.getBoolean("warn_below_cost", true),
            warnInsufficientStock = prefs.getBoolean("warn_insufficient_stock", true),
            warnCreditLimit = prefs.getBoolean("warn_credit_limit", true),
            valuationMethod = InventoryValuationMethod.fromKey(prefs.getString("valuation_method", "wac")),
            enforceCatalogPricing = prefs.getBoolean("enforce_catalog_pricing", false)
        )
        _customerRules.value = CustomerRulesConfig(
            goldMinPurchases = prefs.getFloat("rule_gold_min_purchases", 0f).toDouble(),
            goldAutoMultiplier = prefs.getFloat("rule_gold_multiplier", 1.25f).toDouble(),
            goldRequiresBoth = prefs.getBoolean("rule_gold_requires_both", true),
            goldMinCompliancePercent = prefs.getInt("rule_gold_min_comp", 70),
            regularMinCompliancePercent = prefs.getInt("rule_regular_min_comp", 55),
            delinquentGraceDays = prefs.getInt("rule_delinq_grace_days", 0),
            delinquentMinCompliancePercent = prefs.getInt("rule_delinq_min_comp", 50),
            stoppedInactiveDays = prefs.getInt("rule_stopped_days", 30),
            dueReminderDaysBefore = prefs.getInt("rule_due_reminder_days", 3),
            complianceWeightPercent = prefs.getInt("rule_comp_weight", 70)
        )
    }

    suspend fun createBackupJsonString(): String =
        JsonBackupManager.createJsonSnapshot(getApplication())

    suspend fun exportBackupJsonFile(): File =
        JsonBackupManager.exportJsonToCacheFile(getApplication())

    suspend fun parseBackupPreview(rawJson: String): Result<BackupPreviewInfo> = withContext(Dispatchers.IO) {
        runCatching { JsonBackupManager.parseAndValidatePreview(rawJson) }
    }

    suspend fun restoreFromBackupJson(rawJson: String): Result<BackupPreviewInfo> = withContext(Dispatchers.IO) {
        runCatching {
            checkPermissionIfEnforced(AppPermission.MANAGE_BACKUP_SETTINGS)
            val info = JsonBackupManager.restoreFromJson(getApplication(), rawJson)
            reloadPreferencesFromStorage()
            recalculateTargetProgress()
            info
        }
    }

    suspend fun fetchLatestDriveBackupPreview(accessToken: String? = null): Result<BackupPreviewInfo> =
        BackupWorker.downloadLatestJsonFromDrive(getApplication(), accessToken)

    // ==================== 1. StateFlows للبيانات الأساسية ====================

    val customers: StateFlow<List<Customer>> = repository.allCustomers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suppliers: StateFlow<List<Supplier>> = repository.allSuppliers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventoryLots: StateFlow<List<InventoryLot>> = repository.allInventoryLots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vouchers: StateFlow<List<Transaction>> = repository.allVouchers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val invoices: StateFlow<List<Invoice>> = dao.getAllInvoices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appSettings: StateFlow<AppSettings> = dao.getSettings()
        .map { it ?: AppSettings() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val notifications: StateFlow<List<AppNotification>> = dao.getNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val journalEntries: StateFlow<List<JournalEntry>> = dao.getAllJournalEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chartOfAccounts: StateFlow<List<ChartOfAccount>> = dao.getAllAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLog>> = dao.getAuditLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==================== 1ب. الأمان والقفل البيومتري والصلاحيات ====================

    val users: StateFlow<List<User>> = dao.getAllUsers()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val hasAdminAccount: StateFlow<Boolean> = users
        .map { list -> list.any { it.isAdmin() && it.isActive } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val hasAdminCached: Boolean = prefs.getBoolean("has_admin_cached", false)

    private val _authInitialized = MutableStateFlow(!hasAdminCached)
    val authInitialized: StateFlow<Boolean> = _authInitialized.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _isBiometricLockEnabled = MutableStateFlow(
        prefs.getBoolean("biometric_lock_enabled", false)
    )
    val isBiometricLockEnabled: StateFlow<Boolean> = _isBiometricLockEnabled.asStateFlow()

    private val _isAppLockEnabled = MutableStateFlow(
        prefs.getBoolean("app_lock_enabled", true)
    )
    val isAppLockEnabled: StateFlow<Boolean> = _isAppLockEnabled.asStateFlow()

    private val _isAppUnlocked = MutableStateFlow(!hasAdminCached)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    fun isCurrentUserAdmin(): Boolean =
        _currentUser.value?.let { it.isAdmin() && it.isActive } == true

    fun hasPermission(permission: AppPermission): Boolean {
        if (!hasAdminAccount.value && _currentUser.value == null) return true
        val u = _currentUser.value ?: return false
        return u.hasPermission(permission)
    }

    private suspend fun isPermissionEnforcementRequired(): Boolean =
        _currentUser.value != null || dao.countAdmins() > 0

    private suspend fun checkPermissionIfEnforced(permission: AppPermission) {
        if (isPermissionEnforcementRequired()) checkPermissionOrThrow(permission)
    }

    private fun checkPermissionOrThrow(permission: AppPermission) {
        val u = _currentUser.value ?: error("يرجى تسجيل الدخول أولاً")
        require(u.hasPermission(permission)) {
            "ليس لديك صلاحية (${permission.labelAr})، يرجى مراجعة المدير"
        }
    }

    private fun checkAdminOrThrow() {
        val u = _currentUser.value ?: error("يرجى تسجيل الدخول بحساب المدير")
        require(u.isAdmin() && u.isActive) {
            "هذه العملية مخصصة لحساب المدير فقط"
        }
    }

    fun createFirstAdmin(
        username: String,
        displayName: String,
        password: String,
        enableBiometric: Boolean,
        enableLockOnLaunch: Boolean = true,
        onResult: (Boolean, String) -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        val cleanUser = username.trim()
        val cleanDisplay = displayName.trim().ifBlank { cleanUser }
        if (cleanUser.isBlank()) {
            withContext(Dispatchers.Main) { onResult(false, "يرجى إدخال اسم مستخدم للمدير") }
            return@launch
        }
        if (password.length < 4) {
            withContext(Dispatchers.Main) { onResult(false, "كلمة المرور يجب أن تكون 4 أحرف أو أرقام على الأقل") }
            return@launch
        }
        val res = runCatching {
            db.withTransaction {
                require(dao.countAdmins() == 0) { "يوجد حساب مدير مسجل بالفعل" }
                require(dao.getUserByUsername(cleanUser) == null) { "اسم المستخدم مستخدم مسبقاً" }
                val hashed = SecurityHelper.hashPassword(password)
                val now = System.currentTimeMillis()
                val newUser = User(
                    username = cleanUser,
                    pinHash = hashed.hashBase64,
                    role = UserRole.ADMIN.key,
                    displayName = cleanDisplay,
                    passwordSalt = hashed.saltBase64,
                    permissions = AppPermission.serializeSet(AppPermission.entries.toSet()),
                    isActive = true,
                    createdAt = now
                )
                val id = dao.insertUser(newUser)
                val saved = dao.getUserById(id) ?: newUser.copy(id = id)
                dao.insertAuditLog(AuditLog(action = "CREATE_ADMIN_USER", tableName = "users", recordId = id, timestamp = now))
                saved
            }
        }
        withContext(Dispatchers.Main) {
            res.onSuccess { admin ->
                val effectiveLaunchLock = enableLockOnLaunch || enableBiometric
                prefs.edit()
                    .putBoolean("has_admin_cached", true)
                    .putLong("active_user_id", admin.id)
                    .putBoolean("app_lock_enabled", effectiveLaunchLock)
                    .putBoolean("biometric_lock_enabled", enableBiometric)
                    .apply()
                _currentUser.value = admin
                _isAppLockEnabled.value = effectiveLaunchLock
                _isBiometricLockEnabled.value = enableBiometric
                _isAppUnlocked.value = true
                onResult(true, "تم إنشاء حساب المدير وتفعيل الحماية بنجاح")
            }.onFailure { err ->
                onResult(false, err.message ?: "تعذر إنشاء حساب المدير")
            }
        }
    }

    fun loginWithCredentials(
        username: String,
        password: String,
        onResult: (Boolean, String) -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        val cleanUser = username.trim()
        if (cleanUser.isBlank() || password.isEmpty()) {
            withContext(Dispatchers.Main) { onResult(false, "يرجى إدخال اسم المستخدم وكلمة المرور") }
            return@launch
        }
        val user = dao.getUserByUsername(cleanUser)
        if (user == null) {
            withContext(Dispatchers.Main) { onResult(false, "اسم المستخدم أو كلمة المرور غير صحيحة") }
            return@launch
        }
        if (!user.isActive) {
            withContext(Dispatchers.Main) { onResult(false, "هذا الحساب موقوف حالياً من قبل المدير") }
            return@launch
        }
        val valid = SecurityHelper.verifyPassword(password, user.passwordSalt, user.pinHash)
        if (!valid) {
            withContext(Dispatchers.Main) { onResult(false, "اسم المستخدم أو كلمة المرور غير صحيحة") }
            return@launch
        }
        prefs.edit().putLong("active_user_id", user.id).apply()
        dao.insertAuditLog(AuditLog(action = "USER_LOGIN_${user.username}", tableName = "users", recordId = user.id))
        withContext(Dispatchers.Main) {
            _currentUser.value = user
            _isAppUnlocked.value = true
            onResult(true, "مرحباً ${user.displayName.ifBlank { user.username }}")
        }
    }

    fun unlockWithBiometric(onResult: (Boolean, String) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val storedId = prefs.getLong("active_user_id", -1L)
        val candidate = _currentUser.value?.let { dao.getUserById(it.id) }
            ?: (if (storedId > 0L) dao.getUserById(storedId) else null)
        if (candidate == null || !candidate.isActive) {
            withContext(Dispatchers.Main) {
                onResult(false, "يرجى تسجيل الدخول باسم المستخدم وكلمة المرور أولاً")
            }
            return@launch
        }
        prefs.edit().putLong("active_user_id", candidate.id).apply()
        dao.insertAuditLog(AuditLog(action = "BIOMETRIC_UNLOCK_${candidate.username}", tableName = "users", recordId = candidate.id))
        withContext(Dispatchers.Main) {
            _currentUser.value = candidate
            _isAppUnlocked.value = true
            onResult(true, "تم فتح التطبيق بنجاح")
        }
    }

    fun lockApp() {
        if (!hasAdminAccount.value) return
        _isAppUnlocked.value = false
    }

    fun switchUserLogout() {
        if (!hasAdminAccount.value) return
        _isAppUnlocked.value = false
        _currentUser.value = null
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        if (enabled && !hasAdminAccount.value) return
        prefs.edit().putBoolean("biometric_lock_enabled", enabled).apply()
        _isBiometricLockEnabled.value = enabled
        if (enabled && !_isAppLockEnabled.value) {
            prefs.edit().putBoolean("app_lock_enabled", true).apply()
            _isAppLockEnabled.value = true
        }
    }

    fun setAppLockEnabled(enabled: Boolean, onResult: ((Boolean, String) -> Unit)? = null) {
        if (!hasAdminAccount.value) {
            onResult?.invoke(false, "أنشئ حساب المدير العام أولاً لتفعيل قفل التطبيق")
            return
        }
        if (!isCurrentUserAdmin()) {
            onResult?.invoke(false, "تعديل سياسة قفل التطبيق مخصص للمدير فقط")
            return
        }
        prefs.edit().putBoolean("app_lock_enabled", enabled).apply()
        _isAppLockEnabled.value = enabled
        if (!enabled && _isBiometricLockEnabled.value) {
            prefs.edit().putBoolean("biometric_lock_enabled", false).apply()
            _isBiometricLockEnabled.value = false
        }
        onResult?.invoke(true, if (enabled) "تم تفعيل قفل التطبيق عند الفتح" else "تم إيقاف القفل عند الفتح")
    }

    fun saveManagedUser(
        editingUserId: Long?,
        username: String,
        displayName: String,
        rawPassword: String?,
        role: UserRole,
        permissions: Set<AppPermission>,
        isActive: Boolean,
        onResult: (Boolean, String) -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        val res = runCatching {
            checkAdminOrThrow()
            val cleanUsername = username.trim()
            require(cleanUsername.isNotBlank()) { "يرجى إدخال اسم المستخدم" }
            val cleanDisplay = displayName.trim().ifBlank { cleanUsername }
            val now = System.currentTimeMillis()
            val finalPerms = if (role == UserRole.ADMIN) {
                AppPermission.serializeSet(AppPermission.entries.toSet())
            } else {
                AppPermission.serializeSet(permissions)
            }

            db.withTransaction {
                val duplicate = dao.getUserByUsername(cleanUsername)
                if (editingUserId == null || editingUserId <= 0L) {
                    require(duplicate == null) { "اسم المستخدم ($cleanUsername) مستخدم مسبقاً" }
                    val pass = rawPassword.orEmpty()
                    require(pass.length >= 4) { "كلمة المرور يجب أن تكون 4 أحرف أو أرقام على الأقل" }
                    val hashed = SecurityHelper.hashPassword(pass)
                    val newUser = User(
                        username = cleanUsername,
                        pinHash = hashed.hashBase64,
                        role = role.key,
                        displayName = cleanDisplay,
                        passwordSalt = hashed.saltBase64,
                        permissions = finalPerms,
                        isActive = isActive,
                        createdAt = now
                    )
                    val id = dao.insertUser(newUser)
                    dao.insertAuditLog(AuditLog(action = "CREATE_USER_$cleanUsername", tableName = "users", recordId = id, timestamp = now))
                    "تم إنشاء حساب ($cleanDisplay) بنجاح"
                } else {
                    val existing = dao.getUserById(editingUserId) ?: error("الحساب غير موجود")
                    require(duplicate == null || duplicate.id == existing.id) {
                        "اسم المستخدم ($cleanUsername) مستخدم لحساب آخر"
                    }
                    // منع تعطيل أو خفض صلاحية آخر مدير نشط
                    if (existing.isAdmin() && existing.isActive && (role != UserRole.ADMIN || !isActive)) {
                        require(dao.countAdmins() > 1) {
                            "لا يمكن إيقاف أو خفض صلاحية آخر حساب مدير في النظام"
                        }
                    }
                    val pass = rawPassword.orEmpty()
                    val (newHash, newSalt) = if (pass.isNotEmpty()) {
                        require(pass.length >= 4) { "كلمة المرور الجديدة يجب أن تكون 4 أحرف أو أرقام على الأقل" }
                        val hashed = SecurityHelper.hashPassword(pass)
                        hashed.hashBase64 to hashed.saltBase64
                    } else {
                        existing.pinHash to existing.passwordSalt
                    }
                    val updated = existing.copy(
                        username = cleanUsername,
                        displayName = cleanDisplay,
                        pinHash = newHash,
                        passwordSalt = newSalt,
                        role = role.key,
                        permissions = finalPerms,
                        isActive = isActive
                    )
                    dao.updateUser(updated)
                    if (_currentUser.value?.id == updated.id) {
                        _currentUser.value = updated
                    }
                    dao.insertAuditLog(AuditLog(action = "UPDATE_USER_$cleanUsername", tableName = "users", recordId = updated.id, timestamp = now))
                    "تم تحديث بيانات وصلاحيات ($cleanDisplay)"
                }
            }
        }
        withContext(Dispatchers.Main) {
            res.onSuccess { msg -> onResult(true, msg) }
                .onFailure { err -> onResult(false, err.message ?: "تعذر حفظ بيانات المستخدم") }
        }
    }

    fun deleteManagedUser(
        userId: Long,
        onResult: (Boolean, String) -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        val res = runCatching {
            checkAdminOrThrow()
            db.withTransaction {
                val target = dao.getUserById(userId) ?: error("المستخدم غير موجود")
                require(_currentUser.value?.id != target.id) {
                    "لا يمكنك حذف الحساب الذي تستخدمه حالياً"
                }
                if (target.isAdmin() && target.isActive) {
                    require(dao.countAdmins() > 1) {
                        "لا يمكن حذف آخر حساب مدير نشط في النظام"
                    }
                }
                dao.deleteUserById(userId)
                dao.insertAuditLog(AuditLog(action = "DELETE_USER_${target.username}", tableName = "users", recordId = userId))
                "تم حذف حساب (${target.displayName.ifBlank { target.username }}) بنجاح"
            }
        }
        withContext(Dispatchers.Main) {
            res.onSuccess { msg -> onResult(true, msg) }
                .onFailure { err -> onResult(false, err.message ?: "تعذر حذف المستخدم") }
        }
    }

    // ==================== 2. التنبيهات الذكية والتحليلات ====================

    val lowStockAlerts: StateFlow<List<Product>> = repository.lowStockProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expiringLots: StateFlow<List<InventoryLot>> = inventoryLots
        .map { list ->
            val horizon = System.currentTimeMillis() + (30L * 86_400_000L)
            list.filter { it.remainingQty > 0 && it.expiryDate != null && it.expiryDate <= horizon }
                .sortedBy { it.expiryDate }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expiringProducts: StateFlow<List<Product>> = combine(products, inventoryLots) { prods, lots ->
        val horizon = System.currentTimeMillis() + (30L * 86_400_000L)
        val prodIdsFromLots = lots
            .filter { it.remainingQty > 0 && it.expiryDate != null && it.expiryDate <= horizon }
            .map { it.productId }
            .toSet()
        prods.filter {
            (it.expiryDate != null && it.expiryDate <= horizon) || it.id in prodIdsFromLots
        }.sortedBy { it.expiryDate ?: Long.MAX_VALUE }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topDebtors: StateFlow<List<Customer>> = repository.topDebtors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalReceivables: StateFlow<Double> = customers
        .map { list ->
            list.filter { it.balance > 0 }
                .fold(BigDecimal.ZERO) { acc, c -> acc.add(bd(c.balance)) }
                .toDouble()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalPayablesToSuppliers: StateFlow<Double> = suppliers
        .map { list ->
            list.filter { it.balance > 0 }
                .fold(BigDecimal.ZERO) { acc, s -> acc.add(bd(s.balance)) }
                .toDouble()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val stoppedCustomers: StateFlow<List<Customer>> = combine(customers, customerRules) { custs, rules ->
        val horizon = System.currentTimeMillis() - (rules.stoppedInactiveDays.toLong() * 86_400_000L)
        custs.filter { it.lastPurchaseDate != null && it.lastPurchaseDate < horizon }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customerAnalytics: StateFlow<List<CustomerAnalytics>> = combine(
        customers, transactions, customerRules
    ) { custs, txs, rules ->
        MandoobRepository.computeCustomerAnalytics(custs, txs, rules)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val delinquentCustomers: StateFlow<List<CustomerAnalytics>> = customerAnalytics
        .map { list -> list.filter { it.behaviorClass == CustomerBehaviorClass.DELINQUENT } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingDueInvoices: StateFlow<List<Transaction>> = combine(
        customers, transactions, customerRules
    ) { custs, txs, rules ->
        val now = System.currentTimeMillis()
        val todayStart = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val horizonEnd = todayStart + ((rules.dueReminderDaysBefore.coerceIn(1, 30) + 1L) * 86_400_000L) - 1L
        val debtorIds = custs.filter { it.balance > 0.005 }.map { it.id }.toSet()
        txs.filter {
            it.type == "sale" &&
                (it.paymentMethod == "آجل" || it.paymentMethod == "Credit") &&
                it.partyId in debtorIds &&
                it.dueDate != null &&
                it.dueDate in todayStart..horizonEnd
        }.sortedBy { it.dueDate }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingSupplierDues: StateFlow<List<Transaction>> = combine(
        suppliers, transactions, customerRules
    ) { sups, txs, rules ->
        val horizon = System.currentTimeMillis() + (rules.dueReminderDaysBefore.coerceIn(1, 30).toLong() * 86_400_000L)
        val owedSupIds = sups.filter { it.balance > 0.005 }.map { it.id }.toSet()
        txs.filter {
            it.type == "purchase" &&
                (it.paymentMethod == "آجل" || it.paymentMethod == "Credit") &&
                it.partyId in owedSupIds &&
                it.dueDate != null &&
                it.dueDate <= horizon
        }.sortedBy { it.dueDate }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trialBalance: StateFlow<TrialBalanceSummary> = combine(
        customers, suppliers, products, inventoryLots, transactions
    ) { custs, sups, prods, lots, txs ->
        MandoobRepository.computeTrialBalance(custs, sups, prods, lots, txs)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TrialBalanceSummary(emptyList(), 0.0, 0.0, 0.0, 0.0)
    )

    // ==================== 3. حسابات لوحة المعلومات والهدف ====================

    val achievedTons: StateFlow<Double> = combine(transactions, products) { txs, prods ->
        val monthAgo = System.currentTimeMillis() - 2592000000L
        var totalTons = BigDecimal.ZERO
        txs.filter { it.type == "sale" && it.date >= monthAgo }.forEach { tx ->
            val product = prods.find { it.id == tx.productId }
            if (product != null) {
                totalTons = totalTons.add(bd(tx.quantity).multiply(bd(product.weightPerUnit)))
            }
        }
        txs.filter { it.type == "return" && it.date >= monthAgo }.forEach { tx ->
            val product = prods.find { it.id == tx.productId }
            if (product != null) {
                totalTons = totalTons.subtract(bd(tx.quantity).multiply(bd(product.weightPerUnit)))
            }
        }
        totalTons.max(BigDecimal.ZERO).toDouble()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val todayProfit: StateFlow<Double> = transactions
        .map { txs ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val todayStart = cal.timeInMillis
            val salesNet = txs.filter { it.type == "sale" && it.date >= todayStart }
                .fold(BigDecimal.ZERO) { acc, tx -> acc.add(bd(tx.profit).subtract(bd(tx.loss))) }
            val returnsNet = txs.filter { it.type == "return" && it.date >= todayStart }
                .fold(BigDecimal.ZERO) { acc, tx -> acc.add(bd(tx.profit).subtract(bd(tx.loss))) }
            val expenses = txs.filter { it.type == "disbursement" && it.partyId == 0L && it.date >= todayStart }
                .fold(BigDecimal.ZERO) { acc, tx -> acc.add(bd(tx.amount)) }
            salesNet.subtract(returnsNet).subtract(expenses).toDouble()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val cashBoxBalance: StateFlow<Double> = transactions
        .map { txs ->
            txs.fold(BigDecimal.ZERO) { acc, tx ->
                val isCredit = tx.paymentMethod == "آجل" || tx.paymentMethod.equals("Credit", ignoreCase = true)
                when (tx.type) {
                    "payment" -> acc.add(bd(tx.amount))
                    "sale", "supplier_return" -> if (!isCredit) acc.add(bd(tx.amount)) else acc
                    "supplier_payment", "disbursement" -> acc.subtract(bd(tx.amount))
                    "purchase", "return" -> if (!isCredit) acc.subtract(bd(tx.amount)) else acc
                    else -> acc
                }
            }.toDouble()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val allUsers = dao.getAllUsersSync()
            val hasAdmin = allUsers.any { it.isAdmin() && it.isActive }
            prefs.edit().putBoolean("has_admin_cached", hasAdmin).apply()
            val storedId = prefs.getLong("active_user_id", -1L)
            val matchedUser = if (hasAdmin) {
                allUsers.find { it.id == storedId && it.isActive }
                    ?: allUsers.find { it.isAdmin() && it.isActive }
            } else null
            _currentUser.value = matchedUser
            val lockNeeded = hasAdmin && (_isAppLockEnabled.value || _isBiometricLockEnabled.value || matchedUser == null)
            _isAppUnlocked.value = !lockNeeded
            _authInitialized.value = true
            recalculateTargetProgress()
        }
    }

    /**
     * تحديث شريط الهدف للمندوب (بالطن أو الكمية أو المبلغ) بناءً على app_settings والفواتير/العمليات
     */
    suspend fun recalculateTargetProgress() {
        val settings = dao.getSettings().firstOrNull() ?: AppSettings()
        val monthAgo = System.currentTimeMillis() - 2_592_000_000L
        val allProds = db.productDao().getAllProductsSync()
        val allInvoices = dao.getAllInvoices().firstOrNull().orEmpty()
        val allTxs = db.transactionDao().getAllTransactionsSync()

        val configuredTarget = bd(settings.targetValue).let {
            if (it > BigDecimal.ZERO) it
            else if (settings.targetType == "tons") bd(_targetTons.value)
            else BigDecimal.ZERO
        }

        val achieved = when (settings.targetType.lowercase(Locale.US)) {
            "value" -> {
                val invSum = allInvoices
                    .filter { it.type == "sale" && it.status != "reversed" && it.date >= monthAgo }
                    .fold(BigDecimal.ZERO) { acc, inv -> acc.add(bd(inv.total)) }
                if (invSum > BigDecimal.ZERO) {
                    invSum
                } else {
                    val salesVal = allTxs.filter { it.type == "sale" && it.date >= monthAgo }
                        .fold(BigDecimal.ZERO) { acc, tx -> acc.add(bd(tx.amount)) }
                    val returnVal = allTxs.filter { it.type == "return" && it.date >= monthAgo }
                        .fold(BigDecimal.ZERO) { acc, tx -> acc.add(bd(tx.amount)) }
                    salesVal.subtract(returnVal).max(BigDecimal.ZERO)
                }
            }
            "quantity" -> {
                var qtySum = BigDecimal.ZERO
                val completedSaleInvoices = allInvoices.filter {
                    it.type == "sale" && it.status != "reversed" && it.date >= monthAgo
                }
                if (completedSaleInvoices.isNotEmpty()) {
                    for (inv in completedSaleInvoices) {
                        val lines = dao.getInvoiceLines(inv.id)
                        lines.forEach { line -> qtySum = qtySum.add(bd(line.quantity)) }
                    }
                    qtySum
                } else {
                    val soldQty = allTxs.filter { it.type == "sale" && it.date >= monthAgo }
                        .fold(BigDecimal.ZERO) { acc, tx -> acc.add(bd(tx.quantity)) }
                    val retQty = allTxs.filter { it.type == "return" && it.date >= monthAgo }
                        .fold(BigDecimal.ZERO) { acc, tx -> acc.add(bd(tx.quantity)) }
                    soldQty.subtract(retQty).max(BigDecimal.ZERO)
                }
            }
            else -> { // "tons"
                val prodMap = allProds.associateBy { it.id }
                var tonsSum = BigDecimal.ZERO
                val completedSaleInvoices = allInvoices.filter {
                    it.type == "sale" && it.status != "reversed" && it.date >= monthAgo
                }
                if (completedSaleInvoices.isNotEmpty()) {
                    for (inv in completedSaleInvoices) {
                        val lines = dao.getInvoiceLines(inv.id)
                        lines.forEach { line ->
                            val weight = bd(prodMap[line.productId]?.weightPerUnit ?: 0.0)
                            tonsSum = tonsSum.add(bd(line.quantity).multiply(weight))
                        }
                    }
                    tonsSum
                } else {
                    allTxs.filter { it.type == "sale" && it.date >= monthAgo }.forEach { tx ->
                        val weight = bd(prodMap[tx.productId]?.weightPerUnit ?: 0.0)
                        tonsSum = tonsSum.add(bd(tx.quantity).multiply(weight))
                    }
                    allTxs.filter { it.type == "return" && it.date >= monthAgo }.forEach { tx ->
                        val weight = bd(prodMap[tx.productId]?.weightPerUnit ?: 0.0)
                        tonsSum = tonsSum.subtract(bd(tx.quantity).multiply(weight))
                    }
                    tonsSum.max(BigDecimal.ZERO)
                }
            }
        }

        val fraction = if (configuredTarget > BigDecimal.ZERO) {
            achieved.divide(configuredTarget, 4, RoundingMode.HALF_UP)
                .toFloat()
                .coerceIn(0f, 1f)
        } else {
            0f
        }

        _targetProgress.value = TargetProgressState(
            targetType = settings.targetType,
            achieved = money(achieved),
            target = money(configuredTarget),
            progressFraction = fraction
        )
    }

    // ==================== 4. إدارة العملاء والموردين والأصناف (مع القيود الافتتاحية) ====================

    private suspend fun insertCustomerWithOpeningEntry(clean: Customer): Long {
        val id = db.customerDao().insertCustomer(clean)
        val openingBalance = money(bd(clean.balance))
        if (openingBalance.compareTo(BigDecimal.ZERO) != 0) {
            val absAmount = moneyStr(openingBalance.abs())
            val debitCode = if (openingBalance > BigDecimal.ZERO) "1000" else "3000"
            val creditCode = if (openingBalance > BigDecimal.ZERO) "3000" else "1000"
            dao.insertJournalEntry(
                JournalEntry(
                    date = System.currentTimeMillis(),
                    description = "قيد رصيد افتتاحي للعميل: ${clean.name}",
                    referenceId = id,
                    referenceType = "customer_opening",
                    debitAccountCode = debitCode,
                    creditAccountCode = creditCode,
                    amount = absAmount,
                    partyId = id
                )
            )
        }
        dao.insertAuditLog(
            AuditLog(action = "CREATE_CUSTOMER", tableName = "customers", recordId = id)
        )
        return id
    }

    fun addCustomer(
        customer: Customer,
        onResult: ((Boolean, String) -> Unit)? = null
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_CUSTOMERS)) {
            val msg = "ليست لديك صلاحية إضافة العملاء"
            _lastAccountingError.value = msg
            withContext(Dispatchers.Main) { onResult?.invoke(false, msg) }
            return@launch
        }
        val clean = customer.copy(
            name = customer.name.trim(),
            phone = customer.phone.trim(),
            creditLimit = kotlin.math.abs(customer.creditLimit)
        )
        if (clean.name.isBlank()) {
            val msg = "يرجى إدخال اسم العميل"
            _lastAccountingError.value = msg
            withContext(Dispatchers.Main) { onResult?.invoke(false, msg) }
            return@launch
        }
        val existing = dao.findCustomer(clean.name, clean.phone)
        if (existing != null) {
            val msg = "تنبيه: العميل (${clean.name}) بنفس رقم الهاتف مسجل مسبقاً"
            _lastAccountingError.value = msg
            withContext(Dispatchers.Main) { onResult?.invoke(false, msg) }
            return@launch
        }
        db.withTransaction {
            insertCustomerWithOpeningEntry(clean)
        }
        val okMsg = "تمت إضافة العميل (${clean.name}) بنجاح"
        withContext(Dispatchers.Main) { onResult?.invoke(true, okMsg) }
    }

    fun importCustomers(
        customersToImport: List<Customer>,
        onResult: ((CustomerImportResult, String) -> Unit)? = null
    ) = viewModelScope.launch(Dispatchers.IO) {
        var added = 0
        var skipped = 0

        for (raw in customersToImport) {
            val wasAdded = AtomicBoolean(false)
            addCustomer(raw.copy(id = 0)) { success, _ ->
                wasAdded.set(success)
            }.join()
            if (wasAdded.get()) added++ else skipped++
        }

        val summary = CustomerImportResult(addedCount = added, skippedCount = skipped)
        val msg = "تم استيراد $added عميل جديد وتخطي $skipped عميل مكرر"
        withContext(Dispatchers.Main) { onResult?.invoke(summary, msg) }
    }

    fun repairOldBalances(
        onResult: ((String) -> Unit)? = null
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_BACKUP_SETTINGS)) {
            withContext(Dispatchers.Main) { onResult?.invoke("هذه العملية متاحة للمدير أو من لديه صلاحية الإعدادات") }
            return@launch
        }
        var repairedCustomers = 0
        var repairedSuppliers = 0

        db.withTransaction {
            val now = System.currentTimeMillis()
            val allCustomers = db.customerDao().getAllCustomersSync()
            for (customer in allCustomers) {
                val bal = money(bd(customer.balance))
                if (bal.compareTo(BigDecimal.ZERO) != 0) {
                    val existingOpening = dao.findOpeningEntry("customer_opening", customer.id)
                    if (existingOpening == null) {
                        val absAmount = moneyStr(bal.abs())
                        val debitCode = if (bal > BigDecimal.ZERO) "1000" else "3000"
                        val creditCode = if (bal > BigDecimal.ZERO) "3000" else "1000"
                        dao.insertJournalEntry(
                            JournalEntry(
                                date = now,
                                description = "قيد تسوية رصيد افتتاحي سابق للعميل: ${customer.name}",
                                referenceId = customer.id,
                                referenceType = "customer_opening",
                                debitAccountCode = debitCode,
                                creditAccountCode = creditCode,
                                amount = absAmount,
                                partyId = customer.id
                            )
                        )
                        repairedCustomers++
                    }
                }
            }

            val allSuppliers = db.supplierDao().getAllSuppliersSync()
            for (supplier in allSuppliers) {
                val bal = money(bd(supplier.balance))
                if (bal.compareTo(BigDecimal.ZERO) != 0) {
                    val existingOpening = dao.findOpeningEntry("supplier_opening", supplier.id)
                    if (existingOpening == null) {
                        val absAmount = moneyStr(bal.abs())
                        val debitCode = if (bal > BigDecimal.ZERO) "3000" else "2000"
                        val creditCode = if (bal > BigDecimal.ZERO) "2000" else "3000"
                        dao.insertJournalEntry(
                            JournalEntry(
                                date = now,
                                description = "قيد تسوية رصيد افتتاحي سابق للمورد: ${supplier.name}",
                                referenceId = supplier.id,
                                referenceType = "supplier_opening",
                                debitAccountCode = debitCode,
                                creditAccountCode = creditCode,
                                amount = absAmount,
                                partyId = supplier.id
                            )
                        )
                        repairedSuppliers++
                    }
                }
            }

            if (repairedCustomers > 0 || repairedSuppliers > 0) {
                dao.insertAuditLog(
                    AuditLog(
                        action = "REPAIR_OLD_BALANCES_C${repairedCustomers}_S$repairedSuppliers",
                        tableName = "journal_entries",
                        recordId = 0L,
                        timestamp = now
                    )
                )
            }
        }

        val msg = if (repairedCustomers == 0 && repairedSuppliers == 0) {
            "ميزان المراجعة سليم بالفعل: جميع أرصدة العملاء والموردين لها قيود افتتاحية"
        } else {
            "تم إصلاح ميزان المراجعة: إنشاء $repairedCustomers قيد للعملاء و $repairedSuppliers قيد للموردين"
        }
        withContext(Dispatchers.Main) { onResult?.invoke(msg) }
    }

    fun updateCustomer(
        customer: Customer,
        onResult: ((Boolean, String) -> Unit)? = null
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_CUSTOMERS)) {
            val msg = "ليست لديك صلاحية تعديل بيانات العملاء"
            _lastAccountingError.value = msg
            withContext(Dispatchers.Main) { onResult?.invoke(false, msg) }
            return@launch
        }
        val clean = customer.copy(
            name = customer.name.trim(),
            phone = customer.phone.trim(),
            creditLimit = kotlin.math.abs(customer.creditLimit)
        )
        if (clean.name.isBlank()) {
            val msg = "يرجى إدخال اسم العميل"
            _lastAccountingError.value = msg
            withContext(Dispatchers.Main) { onResult?.invoke(false, msg) }
            return@launch
        }
        val existing = dao.findCustomer(clean.name, clean.phone)
        if (existing != null && existing.id != clean.id) {
            val msg = "تنبيه: يوجد عميل آخر مسجل باسم (${clean.name}) ونفس رقم الهاتف"
            _lastAccountingError.value = msg
            withContext(Dispatchers.Main) { onResult?.invoke(false, msg) }
            return@launch
        }
        db.withTransaction {
            db.customerDao().updateCustomer(clean)
            dao.insertAuditLog(
                AuditLog(action = "UPDATE_CUSTOMER", tableName = "customers", recordId = clean.id)
            )
        }
        withContext(Dispatchers.Main) { onResult?.invoke(true, "تم تحديث بيانات العميل بنجاح") }
    }

    fun deleteCustomer(customer: Customer) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_CUSTOMERS)) {
            _lastAccountingError.value = "ليست لديك صلاحية حذف العملاء"
            return@launch
        }
        repository.deleteCustomer(customer)
        dao.insertAuditLog(
            AuditLog(action = "DELETE_CUSTOMER", tableName = "customers", recordId = customer.id)
        )
    }

    fun addSupplier(supplier: Supplier) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_SUPPLIERS)) {
            _lastAccountingError.value = "ليست لديك صلاحية إضافة الموردين"
            return@launch
        }
        db.withTransaction {
            val id = db.supplierDao().insertSupplier(supplier)
            val openingBalance = money(bd(supplier.balance))
            if (openingBalance.compareTo(BigDecimal.ZERO) != 0) {
                val absAmount = moneyStr(openingBalance.abs())
                val debitCode = if (openingBalance > BigDecimal.ZERO) "3000" else "2000"
                val creditCode = if (openingBalance > BigDecimal.ZERO) "2000" else "3000"
                dao.insertJournalEntry(
                    JournalEntry(
                        date = System.currentTimeMillis(),
                        description = "قيد رصيد افتتاحي للمورد: ${supplier.name}",
                        referenceId = id,
                        referenceType = "supplier_opening",
                        debitAccountCode = debitCode,
                        creditAccountCode = creditCode,
                        amount = absAmount,
                        partyId = id
                    )
                )
            }
            dao.insertAuditLog(
                AuditLog(action = "CREATE_SUPPLIER", tableName = "suppliers", recordId = id)
            )
        }
    }

    fun updateSupplier(supplier: Supplier) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_SUPPLIERS)) {
            _lastAccountingError.value = "ليست لديك صلاحية تعديل الموردين"
            return@launch
        }
        db.withTransaction {
            db.supplierDao().updateSupplier(supplier)
            dao.insertAuditLog(
                AuditLog(action = "UPDATE_SUPPLIER", tableName = "suppliers", recordId = supplier.id)
            )
        }
    }

    fun deleteSupplier(supplier: Supplier) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_SUPPLIERS)) {
            _lastAccountingError.value = "ليست لديك صلاحية حذف الموردين"
            return@launch
        }
        repository.deleteSupplier(supplier)
        dao.insertAuditLog(
            AuditLog(action = "DELETE_SUPPLIER", tableName = "suppliers", recordId = supplier.id)
        )
    }

    fun addProduct(product: Product) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_PRODUCTS)) {
            _lastAccountingError.value = "ليست لديك صلاحية إضافة الأصناف"
            return@launch
        }
        val clean = sanitizeProduct(product)
        db.withTransaction {
            val id = db.productDao().insertProduct(clean)
            val totalOpeningQty = clean.quantityCar + clean.quantityStore
            val costBd = bd(clean.costPrice)

            if (!clean.isService && totalOpeningQty > 0) {
                val now = System.currentTimeMillis()
                dao.insertBatch(
                    InventoryBatch(
                        productId = id,
                        supplierId = null,
                        quantity = totalOpeningQty,
                        remainingQuantity = totalOpeningQty,
                        costPrice = costBd.setScale(4, RoundingMode.HALF_UP).toPlainString(),
                        expiryDate = clean.expiryDate,
                        dateAdded = now
                    )
                )
                db.inventoryLotDao().insertLot(
                    InventoryLot(
                        productId = id,
                        productName = clean.name,
                        batchCode = "OPEN-$id",
                        initialQty = totalOpeningQty,
                        remainingQty = totalOpeningQty,
                        unitCost = clean.costPrice,
                        purchaseDate = now,
                        expiryDate = clean.expiryDate
                    )
                )

                val openingValue = money(costBd.multiply(bd(totalOpeningQty)))
                if (openingValue > BigDecimal.ZERO) {
                    dao.insertJournalEntry(
                        JournalEntry(
                            date = now,
                            description = "قيد بضاعة أول المدة للصنف: ${clean.name}",
                            referenceId = id,
                            referenceType = "product_opening",
                            debitAccountCode = "1100",
                            creditAccountCode = "3000",
                            amount = openingValue.toPlainString()
                        )
                    )
                }
            }
            dao.insertAuditLog(
                AuditLog(action = "CREATE_PRODUCT", tableName = "products", recordId = id)
            )
        }
    }

    fun updateProduct(product: Product) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_PRODUCTS)) {
            _lastAccountingError.value = "ليست لديك صلاحية تعديل الأصناف"
            return@launch
        }
        val clean = sanitizeProduct(product)
        db.withTransaction {
            db.productDao().updateProduct(clean)
            dao.insertAuditLog(
                AuditLog(action = "UPDATE_PRODUCT", tableName = "products", recordId = clean.id)
            )
        }
    }

    private fun sanitizeProduct(product: Product): Product = product.copy(
        costPrice = kotlin.math.abs(product.costPrice),
        priceRetail = kotlin.math.abs(product.priceRetail),
        priceWholesale = kotlin.math.abs(product.priceWholesale),
        priceSpecial = kotlin.math.abs(product.priceSpecial),
        quantityCar = product.quantityCar.coerceAtLeast(0),
        quantityStore = product.quantityStore.coerceAtLeast(0),
        conversionFactor = product.conversionFactor.coerceAtLeast(1),
        minQuantityCar = product.minQuantityCar.coerceAtLeast(0),
        weightPerUnit = kotlin.math.abs(product.weightPerUnit)
    )

    fun deleteProduct(product: Product) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_PRODUCTS)) {
            _lastAccountingError.value = "ليست لديك صلاحية حذف الأصناف"
            return@launch
        }
        repository.deleteProduct(product)
        dao.insertAuditLog(
            AuditLog(action = "DELETE_PRODUCT", tableName = "products", recordId = product.id)
        )
    }

    fun getPartyTransactions(partyId: Long): Flow<List<Transaction>> =
        repository.getPartyTransactions(partyId)

    fun getSupplierTransactions(supplierId: Long): Flow<List<Transaction>> =
        repository.getSupplierTransactions(supplierId)

    fun getSalesByProduct(productId: Long): Flow<List<Transaction>> =
        repository.getSalesByProduct(productId)

    // ==================== 5. المحرك المحاسبي: الفواتير (FIFO + COGS + قيد مزدوج + الهدف) ====================

    fun createInvoice(
        type: String = "sale",
        partyId: Long? = null,
        partyName: String? = null,
        lines: List<InvoiceLineRequest>,
        invoiceDiscount: BigDecimal = BigDecimal.ZERO,
        paymentMethod: String = "نقدي",
        paidAmount: BigDecimal? = null,
        dateMillis: Long = System.currentTimeMillis(),
        dueDate: Long? = null,
        gpsLat: Double? = null,
        gpsLng: Double? = null,
        originalInvoiceId: Long? = null,
        notes: String = "",
        allowNegativeStock: Boolean = false,
        allowCreditOverride: Boolean = false,
        taxRateOverridePercent: BigDecimal? = null,
        onResult: ((Result<Long>) -> Unit)? = null
    ) = viewModelScope.launch(Dispatchers.IO) {
        val result = runCatching {
            val requiredPerm = if (type == "purchase" || type == "purchase_return") {
                AppPermission.MANAGE_SUPPLIERS
            } else {
                AppPermission.CREATE_SALES
            }
            checkPermissionIfEnforced(requiredPerm)
            require(lines.isNotEmpty()) { "يجب إضافة صنف واحد على الأقل للفاتورة" }
            val now = dateMillis
            val invoiceId = db.withTransaction {
                val settings = dao.getSettings().firstOrNull() ?: AppSettings()
                val docPrefix = when (type) {
                    "purchase" -> "PUR"
                    "sale_return" -> "RET"
                    "purchase_return" -> "PRET"
                    else -> "INV"
                }
                val invoiceNumber = generateDocNumber(docPrefix, now)
                val taxRateFraction = when {
                    taxRateOverridePercent != null -> {
                        taxRateOverridePercent.max(BigDecimal.ZERO).divide(bd(100), 6, RoundingMode.HALF_UP)
                    }
                    settings.enableTax -> {
                        bd(settings.defaultTaxRate).max(BigDecimal.ZERO).divide(bd(100), 6, RoundingMode.HALF_UP)
                    }
                    else -> BigDecimal.ZERO
                }

                var subTotal = BigDecimal.ZERO
                var lineDiscountsSum = BigDecimal.ZERO
                var totalTax = BigDecimal.ZERO
                var totalCogs = BigDecimal.ZERO

                data class PreparedLine(
                    val product: Product,
                    val qty: Int,
                    val unitPrice: BigDecimal,
                    val unitCost: BigDecimal,
                    val lineDiscount: BigDecimal,
                    val lineTax: BigDecimal,
                    val lineTotal: BigDecimal,
                    val lineCogs: BigDecimal,
                    val batchId: Long?,
                    val expiryDate: Long?
                )

                val preparedLines = mutableListOf<PreparedLine>()

                for (req in lines) {
                    require(req.quantity > 0) { "الكمية يجب أن تكون أكبر من صفر" }
                    val product = db.productDao().getProductById(req.productId)
                        ?: error("الصنف غير موجود (رقم ${req.productId})")

                    val requestedUnitPrice = if (settings.forcePriceList && type == "sale") {
                        val allowedPrices = listOf(product.priceRetail, product.priceWholesale, product.priceSpecial)
                            .filter { it > 0.0 }
                            .map { money(bd(it)) }
                        val candidate = req.unitPrice?.let { money(it) }
                        if (candidate != null && allowedPrices.any { it.compareTo(candidate) == 0 }) {
                            candidate
                        } else if (product.priceRetail > 0.0) {
                            bd(product.priceRetail)
                        } else {
                            (req.unitPrice ?: BigDecimal.ZERO).max(BigDecimal.ZERO)
                        }
                    } else {
                        (req.unitPrice ?: bd(
                            if (type == "purchase" || type == "purchase_return") product.costPrice else product.priceRetail
                        )).max(BigDecimal.ZERO)
                    }

                    val lineSub = requestedUnitPrice.multiply(bd(req.quantity))
                    val lineDisc = req.discount.max(BigDecimal.ZERO).min(lineSub)
                    val lineNetBeforeTax = lineSub.subtract(lineDisc)
                    val lineTax = money(lineNetBeforeTax.multiply(taxRateFraction))
                    val lineTotal = money(lineNetBeforeTax.add(lineTax))

                    var lineCogs = BigDecimal.ZERO
                    var primaryBatchId: Long? = null
                    var primaryExpiry: Long? = product.expiryDate

                    when (type) {
                        "sale" -> {
                            if (!product.isService) {
                                if (!allowNegativeStock) {
                                    require(product.quantityCar >= req.quantity) {
                                        "الكمية في سيارة المندوب غير كافية للصنف (${product.name}): المتوفر ${product.quantityCar}"
                                    }
                                }

                                // خصم المخزون بنظام FIFO من inventory_batches
                                val batches = dao.getBatchesFIFO(product.id)
                                var remainingToConsume = req.quantity
                                for (batch in batches) {
                                    if (remainingToConsume <= 0) break
                                    val take = minOf(remainingToConsume, batch.remainingQuantity)
                                    if (take > 0) {
                                        if (primaryBatchId == null) {
                                            primaryBatchId = batch.id
                                            primaryExpiry = batch.expiryDate ?: primaryExpiry
                                        }
                                        val batchCost = bd(batch.costPrice)
                                        lineCogs = lineCogs.add(batchCost.multiply(bd(take)))
                                        dao.updateBatch(batch.copy(remainingQuantity = batch.remainingQuantity - take))
                                        remainingToConsume -= take
                                    }
                                }

                                // مزامنة دفعات inventory_lots للواجهة التشغيلية الحالية
                                val lots = db.inventoryLotDao().getActiveLotsFifo(product.id)
                                var remainingLots = req.quantity
                                var lotsCogsFallback = BigDecimal.ZERO
                                for (lot in lots) {
                                    if (remainingLots <= 0) break
                                    val take = minOf(remainingLots, lot.remainingQty)
                                    if (take > 0) {
                                        if (primaryExpiry == null) primaryExpiry = lot.expiryDate
                                        lotsCogsFallback = lotsCogsFallback.add(bd(lot.unitCost).multiply(bd(take)))
                                        db.inventoryLotDao().updateLot(lot.copy(remainingQty = lot.remainingQty - take))
                                        remainingLots -= take
                                    }
                                }

                                // إذا كان الصنف مضافاً قبل وجود دفعات في inventory_batches نكمل بتكلفة الصنف/الدفعة
                                if (remainingToConsume > 0) {
                                    if (batches.isEmpty() && lots.isNotEmpty() && remainingLots == 0) {
                                        lineCogs = lotsCogsFallback
                                    } else {
                                        lineCogs = lineCogs.add(bd(product.costPrice).multiply(bd(remainingToConsume)))
                                    }
                                }

                                val updatedCar = (product.quantityCar - req.quantity).coerceAtLeast(0)
                                db.productDao().updateProduct(product.copy(quantityCar = updatedCar))

                                if (updatedCar <= product.minQuantityCar) {
                                    dao.insertNotification(
                                        AppNotification(
                                            type = "LOW_STOCK",
                                            title = "تنبيه نقص مخزون السيارة",
                                            message = "الصنف (${product.name}) وصل إلى $updatedCar ${product.unit} في السيارة",
                                            date = now
                                        )
                                    )
                                }
                            }
                        }

                        "purchase" -> {
                            lineCogs = money(requestedUnitPrice.multiply(bd(req.quantity)))
                            if (!product.isService) {
                                val batchCostStr = requestedUnitPrice.setScale(4, RoundingMode.HALF_UP).toPlainString()
                                primaryBatchId = dao.insertBatch(
                                    InventoryBatch(
                                        productId = product.id,
                                        supplierId = partyId,
                                        quantity = req.quantity,
                                        remainingQuantity = req.quantity,
                                        costPrice = batchCostStr,
                                        expiryDate = product.expiryDate,
                                        dateAdded = now
                                    )
                                )
                                db.inventoryLotDao().insertLot(
                                    InventoryLot(
                                        productId = product.id,
                                        productName = product.name,
                                        supplierId = partyId ?: 0L,
                                        supplierName = partyName.orEmpty(),
                                        batchCode = invoiceNumber,
                                        initialQty = req.quantity,
                                        remainingQty = req.quantity,
                                        unitCost = requestedUnitPrice.toDouble(),
                                        purchaseDate = now,
                                        expiryDate = product.expiryDate
                                    )
                                )

                                // إعادة احتساب متوسط التكلفة المرجح وإضافة المشتريات للسيارة أو المخزن
                                val oldTotalQty = product.quantityCar + product.quantityStore
                                val newTotalQty = oldTotalQty + req.quantity
                                val newWac = if (newTotalQty > 0) {
                                    bd(product.costPrice).multiply(bd(oldTotalQty))
                                        .add(lineCogs)
                                        .divide(bd(newTotalQty), 4, RoundingMode.HALF_UP)
                                } else {
                                    requestedUnitPrice
                                }
                                db.productDao().updateProduct(
                                    product.copy(
                                        quantityStore = product.quantityStore + req.quantity,
                                        costPrice = newWac.toDouble()
                                    )
                                )
                            }
                        }

                        "sale_return" -> {
                            val unitCost = bd(product.costPrice)
                            lineCogs = money(unitCost.multiply(bd(req.quantity)))
                            if (!product.isService) {
                                primaryBatchId = dao.insertBatch(
                                    InventoryBatch(
                                        productId = product.id,
                                        supplierId = null,
                                        quantity = req.quantity,
                                        remainingQuantity = req.quantity,
                                        costPrice = unitCost.setScale(4, RoundingMode.HALF_UP).toPlainString(),
                                        expiryDate = product.expiryDate,
                                        dateAdded = now
                                    )
                                )
                                db.productDao().updateProduct(
                                    product.copy(quantityCar = product.quantityCar + req.quantity)
                                )
                            }
                        }

                        "purchase_return" -> {
                            lineCogs = money(requestedUnitPrice.multiply(bd(req.quantity)))
                            if (!product.isService) {
                                val batches = dao.getBatchesFIFO(product.id)
                                var remainingReturn = req.quantity
                                for (batch in batches) {
                                    if (remainingReturn <= 0) break
                                    val take = minOf(remainingReturn, batch.remainingQuantity)
                                    if (take > 0) {
                                        dao.updateBatch(batch.copy(remainingQuantity = batch.remainingQuantity - take))
                                        remainingReturn -= take
                                    }
                                }
                                val deductStore = minOf(product.quantityStore, req.quantity)
                                val deductCar = (req.quantity - deductStore).coerceAtLeast(0)
                                db.productDao().updateProduct(
                                    product.copy(
                                        quantityStore = (product.quantityStore - deductStore).coerceAtLeast(0),
                                        quantityCar = (product.quantityCar - deductCar).coerceAtLeast(0)
                                    )
                                )
                            }
                        }
                    }

                    val unitCostForLine = if (req.quantity > 0) {
                        lineCogs.divide(bd(req.quantity), 4, RoundingMode.HALF_UP)
                    } else {
                        BigDecimal.ZERO
                    }

                    subTotal = subTotal.add(lineNetBeforeTax)
                    lineDiscountsSum = lineDiscountsSum.add(lineDisc)
                    totalTax = totalTax.add(lineTax)
                    totalCogs = totalCogs.add(lineCogs)

                    preparedLines.add(
                        PreparedLine(
                            product = product,
                            qty = req.quantity,
                            unitPrice = requestedUnitPrice,
                            unitCost = unitCostForLine,
                            lineDiscount = lineDisc,
                            lineTax = lineTax,
                            lineTotal = lineTotal,
                            lineCogs = money(lineCogs),
                            batchId = primaryBatchId,
                            expiryDate = primaryExpiry
                        )
                    )
                }

                val safeInvoiceDisc = invoiceDiscount.max(BigDecimal.ZERO).min(subTotal)
                val taxableAfterInvDisc = subTotal.subtract(safeInvoiceDisc)
                val grandTotal = money(taxableAfterInvDisc.add(totalTax))
                val isCash = paymentMethod == "نقدي" || paymentMethod.equals("cash", ignoreCase = true)
                val effectivePaid = money(
                    (paidAmount ?: if (isCash) grandTotal else BigDecimal.ZERO)
                        .max(BigDecimal.ZERO)
                        .min(grandTotal)
                )
                val unpaidAmount = money(grandTotal.subtract(effectivePaid))

                // التحقق من سقف الائتمان وحظر الآجل عند البيع الآجل للعميل
                if (type == "sale" && unpaidAmount > BigDecimal.ZERO && partyId != null && partyId > 0L) {
                    val customer = db.customerDao().getCustomerById(partyId)
                    if (customer != null) {
                        require(!customer.isCreditBlocked) {
                            "العميل (${customer.name}) محظور من البيع الآجل حالياً"
                        }
                        if (!allowCreditOverride && customer.creditLimit > 0.0) {
                            val projected = bd(customer.balance).add(unpaidAmount)
                            require(projected <= bd(customer.creditLimit)) {
                                "تجاوز سقف الائتمان المسموح للعميل (${customer.name})"
                            }
                        }
                    }
                }

                val createdInvoiceId = dao.insertInvoice(
                    Invoice(
                        invoiceNumber = invoiceNumber,
                        type = type,
                        partyId = partyId,
                        partyName = partyName,
                        date = now,
                        dueDate = dueDate,
                        subTotal = moneyStr(subTotal),
                        discount = moneyStr(lineDiscountsSum.add(safeInvoiceDisc)),
                        tax = moneyStr(totalTax),
                        total = moneyStr(grandTotal),
                        paidAmount = moneyStr(effectivePaid),
                        paymentMethod = paymentMethod,
                        originalInvoiceId = originalInvoiceId,
                        status = "completed",
                        gpsLat = gpsLat,
                        gpsLng = gpsLng
                    )
                )

                val totalCogsRounded = money(totalCogs)

                for (pl in preparedLines) {
                    dao.insertInvoiceLine(
                        InvoiceLine(
                            invoiceId = createdInvoiceId,
                            productId = pl.product.id,
                            quantity = pl.qty,
                            unitPrice = moneyStr(pl.unitPrice),
                            costPrice = moneyStr(pl.unitCost),
                            discount = moneyStr(pl.lineDiscount),
                            tax = moneyStr(pl.lineTax),
                            total = moneyStr(pl.lineTotal),
                            batchId = pl.batchId
                        )
                    )

                    val txType = when (type) {
                        "purchase" -> "purchase"
                        "sale_return" -> "return"
                        "purchase_return" -> "supplier_return"
                        else -> "sale"
                    }
                    val lineProfit = if (type == "sale") {
                        pl.lineTotal.subtract(pl.lineTax).subtract(pl.lineCogs).max(BigDecimal.ZERO)
                    } else BigDecimal.ZERO
                    val lineLoss = if (type == "sale") {
                        pl.lineCogs.subtract(pl.lineTotal.subtract(pl.lineTax)).max(BigDecimal.ZERO)
                    } else BigDecimal.ZERO

                    db.transactionDao().insertTransaction(
                        Transaction(
                            type = txType,
                            partyId = partyId ?: 0L,
                            partyName = partyName ?: if (type == "purchase") "مورد نقدي" else "عميل نقدي",
                            productId = pl.product.id,
                            productName = pl.product.name,
                            quantity = pl.qty,
                            amount = pl.lineTotal.toDouble(),
                            profit = lineProfit.toDouble(),
                            loss = lineLoss.toDouble(),
                            date = now,
                            dueDate = dueDate,
                            currency = settings.baseCurrency,
                            paymentMethod = if (unpaidAmount > BigDecimal.ZERO) "آجل" else "نقدي",
                            notes = notes,
                            voucherNumber = invoiceNumber,
                            unitCost = pl.unitCost.toDouble(),
                            lotId = pl.batchId,
                            expiryDate = pl.expiryDate,
                            invoiceGroupId = invoiceNumber
                        )
                    )
                }

                // القيود المزدوجة (Double-Entry) + تحديث الأرصدة
                when (type) {
                    "sale" -> {
                        if (effectivePaid > BigDecimal.ZERO) {
                            dao.insertJournalEntry(
                                JournalEntry(
                                    date = now,
                                    description = "مبيعات نقدية فاتورة $invoiceNumber",
                                    referenceId = createdInvoiceId,
                                    referenceType = "invoice_sale",
                                    debitAccountCode = "1010", // الصندوق
                                    creditAccountCode = "4000", // المبيعات
                                    amount = moneyStr(effectivePaid),
                                    partyId = partyId
                                )
                            )
                        }
                        if (unpaidAmount > BigDecimal.ZERO) {
                            dao.insertJournalEntry(
                                JournalEntry(
                                    date = now,
                                    description = "مبيعات آجلة فاتورة $invoiceNumber",
                                    referenceId = createdInvoiceId,
                                    referenceType = "invoice_sale",
                                    debitAccountCode = "1000", // العملاء
                                    creditAccountCode = "4000", // المبيعات
                                    amount = moneyStr(unpaidAmount),
                                    partyId = partyId
                                )
                            )
                            if (partyId != null && partyId > 0L) {
                                db.customerDao().getCustomerById(partyId)?.let { cust ->
                                    val newBalance = bd(cust.balance).add(unpaidAmount).toDouble()
                                    db.customerDao().updateCustomer(
                                        cust.copy(balance = newBalance, lastPurchaseDate = now)
                                    )
                                }
                            }
                        } else if (partyId != null && partyId > 0L) {
                            db.customerDao().getCustomerById(partyId)?.let { cust ->
                                db.customerDao().updateCustomer(cust.copy(lastPurchaseDate = now))
                            }
                        }

                        // قيد تكلفة المبيعات (COGS)
                        if (totalCogsRounded > BigDecimal.ZERO) {
                            dao.insertJournalEntry(
                                JournalEntry(
                                    date = now,
                                    description = "إثبات تكلفة مبيعات فاتورة $invoiceNumber",
                                    referenceId = createdInvoiceId,
                                    referenceType = "invoice_cogs",
                                    debitAccountCode = "5010", // تكلفة المبيعات
                                    creditAccountCode = "1100", // المخزون
                                    amount = moneyStr(totalCogsRounded),
                                    partyId = partyId
                                )
                            )
                        }

                        // إثبات خسارة البيع بأقل من التكلفة إن وجدت
                        val netRevenue = grandTotal.subtract(totalTax)
                        if (totalCogsRounded > netRevenue) {
                            val lossAmt = money(totalCogsRounded.subtract(netRevenue))
                            dao.insertJournalEntry(
                                JournalEntry(
                                    date = now,
                                    description = "خسارة بيع أقل من التكلفة فاتورة $invoiceNumber",
                                    referenceId = createdInvoiceId,
                                    referenceType = "invoice_loss",
                                    debitAccountCode = "5020", // خسائر بيع
                                    creditAccountCode = "4000",
                                    amount = moneyStr(lossAmt),
                                    partyId = partyId
                                )
                            )
                            dao.insertNotification(
                                AppNotification(
                                    type = "BELOW_COST",
                                    title = "تنبيه بيع بأقل من التكلفة",
                                    message = "تم البيع في الفاتورة $invoiceNumber بخسارة قدرها ${moneyStr(lossAmt)}",
                                    date = now
                                )
                            )
                        }
                    }

                    "purchase" -> {
                        if (effectivePaid > BigDecimal.ZERO) {
                            dao.insertJournalEntry(
                                JournalEntry(
                                    date = now,
                                    description = "مشتريات نقدية فاتورة $invoiceNumber",
                                    referenceId = createdInvoiceId,
                                    referenceType = "invoice_purchase",
                                    debitAccountCode = "1100", // المخزون
                                    creditAccountCode = "1010", // الصندوق
                                    amount = moneyStr(effectivePaid),
                                    partyId = partyId
                                )
                            )
                        }
                        if (unpaidAmount > BigDecimal.ZERO) {
                            dao.insertJournalEntry(
                                JournalEntry(
                                    date = now,
                                    description = "مشتريات آجلة فاتورة $invoiceNumber",
                                    referenceId = createdInvoiceId,
                                    referenceType = "invoice_purchase",
                                    debitAccountCode = "1100", // المخزون
                                    creditAccountCode = "2000", // الموردين
                                    amount = moneyStr(unpaidAmount),
                                    partyId = partyId
                                )
                            )
                            if (partyId != null && partyId > 0L) {
                                db.supplierDao().getSupplierById(partyId)?.let { sup ->
                                    val newBalance = bd(sup.balance).add(unpaidAmount).toDouble()
                                    db.supplierDao().updateSupplier(
                                        sup.copy(balance = newBalance, lastSupplyDate = now)
                                    )
                                }
                            }
                        }
                    }

                    "sale_return" -> {
                        val creditCode = if (isCash) "1010" else "1000"
                        dao.insertJournalEntry(
                            JournalEntry(
                                date = now,
                                description = "مرتجع مبيعات فاتورة $invoiceNumber",
                                referenceId = createdInvoiceId,
                                referenceType = "invoice_sale_return",
                                debitAccountCode = "4000",
                                creditAccountCode = creditCode,
                                amount = moneyStr(grandTotal),
                                partyId = partyId
                            )
                        )
                        if (totalCogsRounded > BigDecimal.ZERO) {
                            dao.insertJournalEntry(
                                JournalEntry(
                                    date = now,
                                    description = "إرجاع تكلفة بضاعة للمخزون $invoiceNumber",
                                    referenceId = createdInvoiceId,
                                    referenceType = "invoice_sale_return_cogs",
                                    debitAccountCode = "1100",
                                    creditAccountCode = "5010",
                                    amount = moneyStr(totalCogsRounded),
                                    partyId = partyId
                                )
                            )
                        }
                        if (!isCash && partyId != null && partyId > 0L) {
                            db.customerDao().getCustomerById(partyId)?.let { cust ->
                                val newBalance = bd(cust.balance).subtract(grandTotal).toDouble()
                                db.customerDao().updateCustomer(cust.copy(balance = newBalance))
                            }
                        }
                    }

                    "purchase_return" -> {
                        val debitCode = if (isCash) "1010" else "2000"
                        dao.insertJournalEntry(
                            JournalEntry(
                                date = now,
                                description = "مرتجع مشتريات فاتورة $invoiceNumber",
                                referenceId = createdInvoiceId,
                                referenceType = "invoice_purchase_return",
                                debitAccountCode = debitCode,
                                creditAccountCode = "1100",
                                amount = moneyStr(grandTotal),
                                partyId = partyId
                            )
                        )
                        if (!isCash && partyId != null && partyId > 0L) {
                            db.supplierDao().getSupplierById(partyId)?.let { sup ->
                                val newBalance = bd(sup.balance).subtract(grandTotal).toDouble()
                                db.supplierDao().updateSupplier(sup.copy(balance = newBalance))
                            }
                        }
                    }
                }

                dao.insertAuditLog(
                    AuditLog(action = "CREATE_INVOICE_$type", tableName = "invoices", recordId = createdInvoiceId)
                )
                createdInvoiceId
            }

            // (هام): تحديث شريط الهدف للمندوب مباشرة بعد الفاتورة
            recalculateTargetProgress()
            invoiceId
        }

        result.onFailure { _lastAccountingError.value = it.message }
        onResult?.invoke(result)
    }

    // ==================== 6. السندات والمصروفات وعكس القيود ====================

    fun recordPayment(
        type: String = "receipt", // "receipt" (قبض من عميل) | "payment" (سداد لمورد)
        partyId: Long?,
        partyName: String?,
        amount: BigDecimal,
        paymentMethod: String = "نقدي",
        date: Long = System.currentTimeMillis(),
        notes: String = "",
        onResult: ((Result<Long>) -> Unit)? = null
    ) = viewModelScope.launch(Dispatchers.IO) {
        val result = runCatching {
            checkPermissionIfEnforced(AppPermission.MANAGE_VOUCHERS)
            val cleanAmt = money(amount.abs())
            require(cleanAmt > BigDecimal.ZERO) { "مبلغ السند يجب أن يكون أكبر من صفر" }

            db.withTransaction {
                val voucherNo = generateDocNumber(if (type == "payment") "PAY" else "RCV", date)
                val paymentId = dao.insertPayment(
                    Payment(
                        voucherNumber = voucherNo,
                        type = type,
                        partyId = partyId,
                        partyName = partyName,
                        amount = moneyStr(cleanAmt),
                        date = date,
                        paymentMethod = paymentMethod
                    )
                )

                if (type == "payment") {
                    // سند صرف لمورد: مدين 2000 (الموردين) / دائن 1010 (الصندوق)
                    dao.insertJournalEntry(
                        JournalEntry(
                            date = date,
                            description = "سند سداد لمورد: ${partyName.orEmpty()} ($voucherNo)",
                            referenceId = paymentId,
                            referenceType = "payment_supplier",
                            debitAccountCode = "2000",
                            creditAccountCode = "1010",
                            amount = moneyStr(cleanAmt),
                            partyId = partyId
                        )
                    )
                    if (partyId != null && partyId > 0L) {
                        db.supplierDao().getSupplierById(partyId)?.let { sup ->
                            db.supplierDao().updateSupplier(
                                sup.copy(balance = bd(sup.balance).subtract(cleanAmt).toDouble())
                            )
                        }
                    }
                    db.transactionDao().insertTransaction(
                        Transaction(
                            type = "supplier_payment",
                            partyId = partyId ?: 0L,
                            partyName = partyName ?: "مورد",
                            amount = cleanAmt.toDouble(),
                            date = date,
                            paymentMethod = paymentMethod,
                            notes = notes,
                            voucherNumber = voucherNo
                        )
                    )
                } else {
                    // سند قبض من عميل: مدين 1010 (الصندوق) / دائن 1000 (العملاء)
                    dao.insertJournalEntry(
                        JournalEntry(
                            date = date,
                            description = "سند قبض من عميل: ${partyName.orEmpty()} ($voucherNo)",
                            referenceId = paymentId,
                            referenceType = "payment_customer",
                            debitAccountCode = "1010",
                            creditAccountCode = "1000",
                            amount = moneyStr(cleanAmt),
                            partyId = partyId
                        )
                    )
                    if (partyId != null && partyId > 0L) {
                        db.customerDao().getCustomerById(partyId)?.let { cust ->
                            db.customerDao().updateCustomer(
                                cust.copy(balance = bd(cust.balance).subtract(cleanAmt).toDouble())
                            )
                        }
                    }
                    db.transactionDao().insertTransaction(
                        Transaction(
                            type = "payment",
                            partyId = partyId ?: 0L,
                            partyName = partyName ?: "عميل",
                            amount = cleanAmt.toDouble(),
                            date = date,
                            paymentMethod = paymentMethod,
                            notes = notes,
                            voucherNumber = voucherNo
                        )
                    )
                }

                dao.insertAuditLog(
                    AuditLog(action = "RECORD_PAYMENT_$type", tableName = "payments", recordId = paymentId)
                )
                paymentId
            }
        }
        result.onFailure { _lastAccountingError.value = it.message }
        onResult?.invoke(result)
    }

    fun recordExpense(
        name: String,
        amount: BigDecimal,
        accountCode: String = "6000",
        date: Long = System.currentTimeMillis(),
        notes: String = "",
        onResult: ((Result<Long>) -> Unit)? = null
    ) = viewModelScope.launch(Dispatchers.IO) {
        val result = runCatching {
            checkPermissionIfEnforced(AppPermission.MANAGE_VOUCHERS)
            val cleanAmt = money(amount.abs())
            require(cleanAmt > BigDecimal.ZERO) { "مبلغ المصروف يجب أن يكون أكبر من صفر" }

            db.withTransaction {
                val expenseId = dao.insertExpense(
                    Expense(
                        name = name,
                        amount = moneyStr(cleanAmt),
                        date = date,
                        accountCode = accountCode
                    )
                )

                // القيد المزدوج للمصروف: مدين 6000 (مصروفات) / دائن 1010 (الصندوق)
                dao.insertJournalEntry(
                    JournalEntry(
                        date = date,
                        description = "مصروف: $name",
                        referenceId = expenseId,
                        referenceType = "expense",
                        debitAccountCode = accountCode,
                        creditAccountCode = "1010",
                        amount = moneyStr(cleanAmt)
                    )
                )

                db.transactionDao().insertTransaction(
                    Transaction(
                        type = "disbursement",
                        partyId = 0L,
                        partyName = name.ifBlank { "مصروف عام" },
                        amount = cleanAmt.toDouble(),
                        date = date,
                        paymentMethod = "نقدي",
                        notes = notes.ifBlank { name },
                        voucherNumber = generateDocNumber("EXP", date)
                    )
                )

                dao.insertAuditLog(
                    AuditLog(action = "RECORD_EXPENSE", tableName = "expenses", recordId = expenseId)
                )
                expenseId
            }
        }
        result.onFailure { _lastAccountingError.value = it.message }
        onResult?.invoke(result)
    }

    fun reverseEntry(
        entryId: Long,
        reason: String = "عكس قيد محاسبي",
        onResult: ((Result<Long>) -> Unit)? = null
    ) = viewModelScope.launch(Dispatchers.IO) {
        val result = runCatching {
            checkPermissionIfEnforced(AppPermission.VIEW_LEDGER)
            db.withTransaction {
                val all = dao.getAllJournalEntries().firstOrNull().orEmpty()
                val target = all.find { it.id == entryId }
                    ?: error("القيد المحاسبي غير موجود (رقم $entryId)")
                require(!target.isReversed) { "القيد معكوس مسبقاً" }

                // تعليم القيد الأصلي كمعكوس وإثبات قيد عكسي في سجل التدقيق دون التلاعب بمجاميع ميزان المراجعة
                dao.updateJournalEntry(target.copy(isReversed = true))
                val reversalId = dao.insertJournalEntry(
                    JournalEntry(
                        date = System.currentTimeMillis(),
                        description = "قيد عكسي (${target.id}): ${target.description} - $reason",
                        referenceId = target.id,
                        referenceType = "reversal",
                        debitAccountCode = target.creditAccountCode,
                        creditAccountCode = target.debitAccountCode,
                        amount = target.amount,
                        partyId = target.partyId,
                        isReversed = true
                    )
                )
                dao.insertAuditLog(
                    AuditLog(action = "REVERSE_JOURNAL_ENTRY", tableName = "journal_entries", recordId = target.id)
                )
                reversalId
            }
        }
        result.onFailure { _lastAccountingError.value = it.message }
        onResult?.invoke(result)
    }

    // ==================== 7. ميزان المراجعة المحاسبي (BigDecimal) ====================

    suspend fun getTrialBalance(): JournalTrialBalanceReport = withContext(Dispatchers.IO) {
        val accounts = dao.getAllAccounts().firstOrNull().orEmpty()
        val entries = dao.getAllJournalEntries().firstOrNull().orEmpty().filter { !it.isReversed }

        val debitMap = mutableMapOf<String, BigDecimal>()
        val creditMap = mutableMapOf<String, BigDecimal>()

        for (entry in entries) {
            val amt = bd(entry.amount).abs()
            debitMap[entry.debitAccountCode] = (debitMap[entry.debitAccountCode] ?: BigDecimal.ZERO).add(amt)
            creditMap[entry.creditAccountCode] = (creditMap[entry.creditAccountCode] ?: BigDecimal.ZERO).add(amt)
        }

        val allCodes = (accounts.map { it.code } + debitMap.keys + creditMap.keys).distinct().sorted()
        val accountMap = accounts.associateBy { it.code }

        var grandDebit = BigDecimal.ZERO
        var grandCredit = BigDecimal.ZERO

        val rows = allCodes.mapNotNull { code ->
            val d = money(debitMap[code] ?: BigDecimal.ZERO)
            val c = money(creditMap[code] ?: BigDecimal.ZERO)
            if (d == BigDecimal.ZERO && c == BigDecimal.ZERO && accountMap[code] == null) {
                null
            } else {
                grandDebit = grandDebit.add(d)
                grandCredit = grandCredit.add(c)
                val meta = accountMap[code]
                JournalTrialBalanceRow(
                    code = code,
                    name = meta?.name ?: "حساب $code",
                    type = meta?.type ?: "Other",
                    debit = d,
                    credit = c,
                    netBalance = money(d.subtract(c))
                )
            }
        }

        JournalTrialBalanceReport(
            rows = rows,
            totalDebit = money(grandDebit),
            totalCredit = money(grandCredit),
            isBalanced = money(grandDebit).compareTo(money(grandCredit)) == 0
        )
    }

    // ==================== 8. نقل المخزون بين المستودع والسيارة ====================

    fun transferStock(
        productId: Long,
        quantity: Int,
        fromStoreToCar: Boolean = true,
        notes: String = "",
        onResult: ((Result<Unit>) -> Unit)? = null
    ) = viewModelScope.launch(Dispatchers.IO) {
        val result = runCatching {
            checkPermissionIfEnforced(AppPermission.MANAGE_PRODUCTS)
            require(quantity > 0) { "الكمية المنقولة يجب أن تكون أكبر من صفر" }
            val now = System.currentTimeMillis()
            db.withTransaction {
                val product = db.productDao().getProductById(productId)
                    ?: error("الصنف غير موجود")

                val updated = if (fromStoreToCar) {
                    require(product.quantityStore >= quantity) {
                        "رصيد المستودع غير كافٍ للنقل (${product.quantityStore} متاح فقط)"
                    }
                    product.copy(
                        quantityStore = product.quantityStore - quantity,
                        quantityCar = product.quantityCar + quantity
                    )
                } else {
                    require(product.quantityCar >= quantity) {
                        "رصيد السيارة غير كافٍ للإرجاع إلى المستودع (${product.quantityCar} متاح فقط)"
                    }
                    product.copy(
                        quantityCar = product.quantityCar - quantity,
                        quantityStore = product.quantityStore + quantity
                    )
                }

                db.productDao().updateProduct(updated)

                val directionLabel = if (fromStoreToCar) "من المستودع إلى السيارة" else "من السيارة إلى المستودع"
                val transferValue = money(bd(product.costPrice).multiply(bd(quantity)))

                dao.insertAuditLog(
                    AuditLog(
                        action = if (fromStoreToCar) "TRANSFER_STORE_TO_CAR_$quantity" else "TRANSFER_CAR_TO_STORE_$quantity",
                        tableName = "products",
                        recordId = productId,
                        timestamp = now
                    )
                )
                dao.insertNotification(
                    AppNotification(
                        type = "STOCK_TRANSFER",
                        title = "إشعار تحويل مخزني ($directionLabel)",
                        message = "تم نقل $quantity ${product.unit} من (${product.name}) بقيمة تكلفة ${moneyStr(transferValue)}" +
                            if (notes.isNotBlank()) " - $notes" else "",
                        date = now
                    )
                )
                Unit
            }
        }
        result.onFailure { _lastAccountingError.value = it.message }
        onResult?.invoke(result)
    }

    fun markNotificationRead(id: Long) = viewModelScope.launch(Dispatchers.IO) {
        dao.markNotificationRead(id)
    }

    // ==================== 9. الجرد الفعلي وإدارة Excel وإعادة الضبط المرنة ====================

    fun performStocktake(
        productId: Long,
        countedCarQty: Int,
        countedStoreQty: Int,
        notes: String = "",
        onResult: ((Result<Unit>) -> Unit)? = null
    ) = viewModelScope.launch(Dispatchers.IO) {
        val res = runCatching {
            checkPermissionIfEnforced(AppPermission.MANAGE_PRODUCTS)
            val cleanCar = countedCarQty.coerceAtLeast(0)
            val cleanStore = countedStoreQty.coerceAtLeast(0)
            val now = System.currentTimeMillis()
            db.withTransaction {
                val product = db.productDao().getProductById(productId)
                    ?: error("الصنف غير موجود")
                val oldTotal = product.quantityCar + product.quantityStore
                val newTotal = cleanCar + cleanStore
                val diff = newTotal - oldTotal

                db.productDao().updateProduct(
                    product.copy(quantityCar = cleanCar, quantityStore = cleanStore)
                )

                if (diff > 0) {
                    val costStr = bd(product.costPrice).setScale(4, RoundingMode.HALF_UP).toPlainString()
                    dao.insertBatch(
                        InventoryBatch(
                            productId = product.id,
                            supplierId = null,
                            quantity = diff,
                            remainingQuantity = diff,
                            costPrice = costStr,
                            expiryDate = product.expiryDate,
                            dateAdded = now
                        )
                    )
                    db.inventoryLotDao().insertLot(
                        InventoryLot(
                            productId = product.id,
                            productName = product.name,
                            batchCode = "ADJ-${product.id}-$now",
                            initialQty = diff,
                            remainingQty = diff,
                            unitCost = product.costPrice,
                            purchaseDate = now,
                            expiryDate = product.expiryDate
                        )
                    )
                } else if (diff < 0) {
                    var toConsume = -diff
                    val batches = dao.getBatchesFIFO(product.id)
                    for (b in batches) {
                        if (toConsume <= 0) break
                        val take = minOf(toConsume, b.remainingQuantity)
                        if (take > 0) {
                            dao.updateBatch(b.copy(remainingQuantity = b.remainingQuantity - take))
                            toConsume -= take
                        }
                    }
                    var lotsConsume = -diff
                    val lots = db.inventoryLotDao().getActiveLotsFifo(product.id)
                    for (l in lots) {
                        if (lotsConsume <= 0) break
                        val take = minOf(lotsConsume, l.remainingQty)
                        if (take > 0) {
                            db.inventoryLotDao().updateLot(l.copy(remainingQty = l.remainingQty - take))
                            lotsConsume -= take
                        }
                    }
                }

                if (diff != 0) {
                    val adjValue = money(bd(product.costPrice).multiply(bd(kotlin.math.abs(diff))))
                    if (adjValue > BigDecimal.ZERO) {
                        val (drCode, crCode) = if (diff > 0) "1100" to "3000" else "5020" to "1100"
                        dao.insertJournalEntry(
                            JournalEntry(
                                date = now,
                                description = "تسوية جرد فعلي (${product.name}): فرق ${if (diff > 0) "+$diff" else "$diff"} ${if (notes.isNotBlank()) "- $notes" else ""}",
                                referenceId = product.id,
                                referenceType = "stocktake_adjustment",
                                debitAccountCode = drCode,
                                creditAccountCode = crCode,
                                amount = moneyStr(adjValue)
                            )
                        )
                    }
                }

                dao.insertAuditLog(
                    AuditLog(
                        action = "STOCKTAKE_${product.id}_DIFF_$diff",
                        tableName = "products",
                        recordId = product.id,
                        timestamp = now
                    )
                )
                Unit
            }
        }
        res.onFailure { _lastAccountingError.value = it.message }
        withContext(Dispatchers.Main) { onResult?.invoke(res) }
    }

    suspend fun exportCustomersXlsxBytes(): ByteArray = withContext(Dispatchers.IO) {
        ExcelXlsxManager.exportCustomersXlsxBytes(db.customerDao().getAllCustomersSync())
    }

    suspend fun exportSuppliersXlsxBytes(): ByteArray = withContext(Dispatchers.IO) {
        ExcelXlsxManager.exportSuppliersXlsxBytes(db.supplierDao().getAllSuppliersSync())
    }

    suspend fun exportProductsXlsxBytes(): ByteArray = withContext(Dispatchers.IO) {
        ExcelXlsxManager.exportProductsXlsxBytes(db.productDao().getAllProductsSync())
    }

    suspend fun exportCustomersXlsxFile(): File = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        ExcelXlsxManager.exportToCacheFile(getApplication(), "mandoob_customers_$stamp.xlsx", exportCustomersXlsxBytes())
    }

    suspend fun exportSuppliersXlsxFile(): File = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        ExcelXlsxManager.exportToCacheFile(getApplication(), "mandoob_suppliers_$stamp.xlsx", exportSuppliersXlsxBytes())
    }

    suspend fun exportProductsXlsxFile(): File = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        ExcelXlsxManager.exportToCacheFile(getApplication(), "mandoob_products_$stamp.xlsx", exportProductsXlsxBytes())
    }

    fun importCustomersFromExcelBytes(
        rawBytes: ByteArray,
        onResult: (Boolean, String) -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        val res = runCatching {
            checkPermissionIfEnforced(AppPermission.MANAGE_CUSTOMERS)
            val rows = ExcelXlsxManager.readRowsFromBytes(rawBytes)
            val parsed = ExcelXlsxManager.parseCustomersFromRows(rows, _repProfile.value.defaultCurrency)
            require(parsed.isNotEmpty()) { "الملف لا يحتوي على عملاء صالحين للاستيراد" }
            var added = 0
            var skipped = 0
            db.withTransaction {
                for (raw in parsed) {
                    val clean = raw.copy(
                        id = 0L,
                        name = raw.name.trim(),
                        phone = raw.phone.trim(),
                        creditLimit = kotlin.math.abs(raw.creditLimit)
                    )
                    if (clean.name.isBlank() || dao.findCustomer(clean.name, clean.phone) != null) {
                        skipped++
                    } else {
                        insertCustomerWithOpeningEntry(clean)
                        added++
                    }
                }
            }
            "تم استيراد $added عميل عبر القيد الافتتاحي المزدوج وتخطي $skipped مكرر"
        }
        withContext(Dispatchers.Main) {
            res.onSuccess { msg -> onResult(true, msg) }
                .onFailure { err -> onResult(false, err.message ?: "فشل استيراد ملف العملاء") }
        }
    }

    fun importSuppliersFromExcelBytes(
        rawBytes: ByteArray,
        onResult: (Boolean, String) -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        val res = runCatching {
            checkPermissionIfEnforced(AppPermission.MANAGE_SUPPLIERS)
            val rows = ExcelXlsxManager.readRowsFromBytes(rawBytes)
            val parsed = ExcelXlsxManager.parseSuppliersFromRows(rows, _repProfile.value.defaultCurrency)
            require(parsed.isNotEmpty()) { "الملف لا يحتوي على موردين صالحين للاستيراد" }
            var added = 0
            var skipped = 0
            db.withTransaction {
                for (raw in parsed) {
                    val clean = raw.copy(id = 0L, name = raw.name.trim(), phone = raw.phone.trim())
                    if (clean.name.isBlank() || db.supplierDao().findSupplier(clean.name, clean.phone) != null) {
                        skipped++
                    } else {
                        val id = db.supplierDao().insertSupplier(clean)
                        val openingBalance = money(bd(clean.balance))
                        if (openingBalance.compareTo(BigDecimal.ZERO) != 0) {
                            val absAmount = moneyStr(openingBalance.abs())
                            val debitCode = if (openingBalance > BigDecimal.ZERO) "3000" else "2000"
                            val creditCode = if (openingBalance > BigDecimal.ZERO) "2000" else "3000"
                            dao.insertJournalEntry(
                                JournalEntry(
                                    date = System.currentTimeMillis(),
                                    description = "قيد رصيد افتتاحي للمورد (Excel): ${clean.name}",
                                    referenceId = id,
                                    referenceType = "supplier_opening",
                                    debitAccountCode = debitCode,
                                    creditAccountCode = creditCode,
                                    amount = absAmount,
                                    partyId = id
                                )
                            )
                        }
                        added++
                    }
                }
            }
            "تم استيراد $added مورد وتخطي $skipped مكرر"
        }
        withContext(Dispatchers.Main) {
            res.onSuccess { msg -> onResult(true, msg) }
                .onFailure { err -> onResult(false, err.message ?: "فشل استيراد ملف الموردين") }
        }
    }

    fun importProductsFromExcelBytes(
        rawBytes: ByteArray,
        onResult: (Boolean, String) -> Unit
    ) = viewModelScope.launch(Dispatchers.IO) {
        val res = runCatching {
            checkPermissionIfEnforced(AppPermission.MANAGE_PRODUCTS)
            val rows = ExcelXlsxManager.readRowsFromBytes(rawBytes)
            val parsed = ExcelXlsxManager.parseProductsFromRows(rows, _repProfile.value.defaultCurrency)
            require(parsed.isNotEmpty()) { "الملف لا يحتوي على أصناف صالحة للاستيراد" }
            var added = 0
            var skipped = 0
            val now = System.currentTimeMillis()
            db.withTransaction {
                for (raw in parsed) {
                    val clean = sanitizeProduct(raw.copy(id = 0L, name = raw.name.trim(), barcode = raw.barcode.trim()))
                    if (clean.name.isBlank() || db.productDao().findProductByNameOrBarcode(clean.name, clean.barcode) != null) {
                        skipped++
                    } else {
                        val id = db.productDao().insertProduct(clean)
                        val totalOpeningQty = clean.quantityCar + clean.quantityStore
                        val costBd = bd(clean.costPrice)
                        if (!clean.isService && totalOpeningQty > 0) {
                            dao.insertBatch(
                                InventoryBatch(
                                    productId = id,
                                    supplierId = null,
                                    quantity = totalOpeningQty,
                                    remainingQuantity = totalOpeningQty,
                                    costPrice = costBd.setScale(4, RoundingMode.HALF_UP).toPlainString(),
                                    expiryDate = clean.expiryDate,
                                    dateAdded = now
                                )
                            )
                            db.inventoryLotDao().insertLot(
                                InventoryLot(
                                    productId = id,
                                    productName = clean.name,
                                    batchCode = "XLS-$id",
                                    initialQty = totalOpeningQty,
                                    remainingQty = totalOpeningQty,
                                    unitCost = clean.costPrice,
                                    purchaseDate = now,
                                    expiryDate = clean.expiryDate
                                )
                            )
                            val openingValue = money(costBd.multiply(bd(totalOpeningQty)))
                            if (openingValue > BigDecimal.ZERO) {
                                dao.insertJournalEntry(
                                    JournalEntry(
                                        date = now,
                                        description = "قيد بضاعة أول المدة (Excel): ${clean.name}",
                                        referenceId = id,
                                        referenceType = "product_opening",
                                        debitAccountCode = "1100",
                                        creditAccountCode = "3000",
                                        amount = openingValue.toPlainString()
                                    )
                                )
                            }
                        }
                        added++
                    }
                }
            }
            "تم استيراد $added صنف مع قيود أول المدة وتخطي $skipped مكرر"
        }
        withContext(Dispatchers.Main) {
            res.onSuccess { msg -> onResult(true, msg) }
                .onFailure { err -> onResult(false, err.message ?: "فشل استيراد ملف الأصناف") }
        }
    }

    fun resetSettingsOnly(onResult: (Boolean, String) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val res = runCatching {
            checkPermissionIfEnforced(AppPermission.MANAGE_BACKUP_SETTINGS)
            val preserveAccepted = prefs.getBoolean("disclaimer_accepted", true)
            val preserveHasAdmin = prefs.getBoolean("has_admin_cached", false)
            val preserveUserId = prefs.getLong("active_user_id", -1L)
            val preserveLock = prefs.getBoolean("app_lock_enabled", true)
            val preserveBio = prefs.getBoolean("biometric_lock_enabled", false)

            prefs.edit().clear()
                .putBoolean("disclaimer_accepted", preserveAccepted)
                .putBoolean("has_admin_cached", preserveHasAdmin)
                .putLong("active_user_id", preserveUserId)
                .putBoolean("app_lock_enabled", preserveLock)
                .putBoolean("biometric_lock_enabled", preserveBio)
                .apply()

            db.withTransaction {
                dao.saveSettings(AppSettings())
                dao.insertAuditLog(AuditLog(action = "RESET_SETTINGS_ONLY", tableName = "app_settings", recordId = 1L))
            }
            reloadPreferencesFromStorage()
            recalculateTargetProgress()
            "تمت استعادة الإعدادات الافتراضية بنجاح مع الحفاظ الكامل على جميع البيانات"
        }
        withContext(Dispatchers.Main) {
            res.onSuccess { onResult(true, it) }.onFailure { onResult(false, it.message ?: "تعذر إعادة الضبط") }
        }
    }

    fun clearSectionData(section: ResetSection, onResult: (Boolean, String) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val res = runCatching {
            checkPermissionIfEnforced(AppPermission.MANAGE_BACKUP_SETTINGS)
            db.withTransaction {
                when (section) {
                    ResetSection.CUSTOMERS -> db.customerDao().deleteAll()
                    ResetSection.SUPPLIERS -> db.supplierDao().deleteAll()
                    ResetSection.PRODUCTS -> {
                        db.inventoryLotDao().deleteAll()
                        dao.clearBatches()
                        db.productDao().deleteAll()
                    }
                    ResetSection.SALES -> {
                        dao.clearInvoiceLines()
                        dao.clearInvoices()
                        db.transactionDao().deleteByTypes(listOf("sale", "return", "purchase", "supplier_return"))
                    }
                    ResetSection.VOUCHERS -> {
                        dao.clearPayments()
                        dao.clearExpenses()
                        db.transactionDao().deleteByTypes(listOf("payment", "disbursement", "supplier_payment"))
                    }
                    ResetSection.ACCOUNTING -> {
                        dao.clearJournalEntries()
                        dao.clearAuditLogs()
                        dao.clearNotifications()
                    }
                }
                dao.insertAuditLog(
                    AuditLog(action = "CLEAR_SECTION_${section.name}", tableName = section.key, recordId = 0L)
                )
            }
            recalculateTargetProgress()
            "تم مسح (${section.labelAr}) بنجاح"
        }
        withContext(Dispatchers.Main) {
            res.onSuccess { onResult(true, it) }.onFailure { onResult(false, it.message ?: "تعذر مسح القسم") }
        }
    }

    fun wipeAllDataCompletely(onResult: (Boolean, String) -> Unit) = viewModelScope.launch(Dispatchers.IO) {
        val res = runCatching {
            checkPermissionIfEnforced(AppPermission.MANAGE_BACKUP_SETTINGS)
            db.withTransaction {
                dao.clearInvoiceLines()
                dao.clearInvoices()
                dao.clearPayments()
                dao.clearExpenses()
                dao.clearJournalEntries()
                db.transactionDao().deleteAll()
                db.inventoryLotDao().deleteAll()
                dao.clearBatches()
                db.productDao().deleteAll()
                db.customerDao().deleteAll()
                db.supplierDao().deleteAll()
                dao.clearAuditLogs()
                dao.clearNotifications()
                dao.clearUsers()
                dao.clearAccounts()
                dao.clearSettings()

                val defaultAccounts = listOf(
                    ChartOfAccount(code = "1000", name = "العملاء", type = "Asset"),
                    ChartOfAccount(code = "1010", name = "الصندوق", type = "Asset"),
                    ChartOfAccount(code = "1100", name = "المخزون", type = "Asset"),
                    ChartOfAccount(code = "2000", name = "الموردين", type = "Liability"),
                    ChartOfAccount(code = "3000", name = "رأس المال", type = "Equity"),
                    ChartOfAccount(code = "4000", name = "المبيعات", type = "Revenue"),
                    ChartOfAccount(code = "5000", name = "المشتريات", type = "Expense"),
                    ChartOfAccount(code = "5010", name = "تكلفة المبيعات", type = "Expense"),
                    ChartOfAccount(code = "5020", name = "خسائر بيع", type = "Expense"),
                    ChartOfAccount(code = "6000", name = "مصروفات", type = "Expense")
                )
                defaultAccounts.forEach { dao.insertAccount(it) }
                dao.saveSettings(AppSettings())
            }
            prefs.edit().clear()
                .putBoolean("disclaimer_accepted", true)
                .putBoolean("has_admin_cached", false)
                .apply()
            _currentUser.value = null
            _isAppLockEnabled.value = true
            _isBiometricLockEnabled.value = false
            _isAppUnlocked.value = true
            _authInitialized.value = true
            reloadPreferencesFromStorage()
            recalculateTargetProgress()
            "تم مسح التطبيق بالكامل وإعادته لحالة المصنع بنجاح"
        }
        withContext(Dispatchers.Main) {
            res.onSuccess { onResult(true, it) }.onFailure { onResult(false, it.message ?: "تعذر مسح التطبيق") }
        }
    }

    // ==================== دوال التشغيل اليومي المتوافقة مع الشاشات ====================

    fun processSale(transaction: Transaction) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.CREATE_SALES)) {
            _lastAccountingError.value = "ليس لديك صلاحية إنشاء المبيعات"
            return@launch
        }
        repository.processSale(transaction, _salesGuards.value.valuationMethod)
        recalculateTargetProgress()
    }

    fun processSaleBatch(items: List<Transaction>) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.CREATE_SALES)) {
            _lastAccountingError.value = "ليس لديك صلاحية إنشاء المبيعات"
            return@launch
        }
        repository.processSaleBatch(items, _salesGuards.value.valuationMethod)
        recalculateTargetProgress()
    }

    fun processPurchase(transaction: Transaction) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_SUPPLIERS)) {
            _lastAccountingError.value = "ليس لديك صلاحية المشتريات والموردين"
            return@launch
        }
        repository.processPurchase(transaction)
    }

    fun processPurchaseBatch(items: List<Transaction>) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_SUPPLIERS)) {
            _lastAccountingError.value = "ليس لديك صلاحية المشتريات والموردين"
            return@launch
        }
        repository.processPurchaseBatch(items)
    }

    fun processSupplierPayment(
        supplierId: Long,
        supplierName: String,
        amount: Double,
        date: Long,
        currency: String = _repProfile.value.defaultCurrency,
        paymentMethod: String = "نقدي",
        notes: String = ""
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_SUPPLIERS)) {
            _lastAccountingError.value = "ليس لديك صلاحية الموردين"
            return@launch
        }
        repository.processSupplierPayment(supplierId, supplierName, amount, date, currency, paymentMethod, notes)
    }

    fun processSupplierReturn(transaction: Transaction) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_SUPPLIERS)) {
            _lastAccountingError.value = "ليس لديك صلاحية مرتجع الموردين"
            return@launch
        }
        repository.processSupplierReturn(transaction)
    }

    fun processPurchaseReturnLines(
        purchaseLines: List<Transaction>,
        returnQtyByTxId: Map<Long, Int>,
        notes: String = ""
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_SUPPLIERS)) {
            _lastAccountingError.value = "ليس لديك صلاحية مرتجع الموردين"
            return@launch
        }
        repository.processPurchaseReturnLines(purchaseLines, returnQtyByTxId, notes)
    }

    fun addLineToExistingInvoice(
        anchorTx: Transaction,
        product: Product,
        qty: Int,
        amount: Double,
        expiryDate: Long? = null,
        notes: String = ""
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.VIEW_LEDGER)) {
            _lastAccountingError.value = "ليس لديك صلاحية تعديل الفواتير"
            return@launch
        }
        repository.addLineToExistingInvoice(
            anchorTx = anchorTx,
            product = product,
            qty = qty,
            amount = amount,
            expiryDate = expiryDate,
            notes = notes,
            valuationMethod = _salesGuards.value.valuationMethod
        )
        recalculateTargetProgress()
    }

    fun processPayment(
        partyId: Long,
        partyName: String,
        amount: Double,
        date: Long,
        currency: String = _repProfile.value.defaultCurrency,
        paymentMethod: String = "نقدي",
        notes: String = ""
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() &&
            !hasPermission(AppPermission.MANAGE_VOUCHERS) &&
            !hasPermission(AppPermission.MANAGE_CUSTOMERS)
        ) {
            _lastAccountingError.value = "ليس لديك صلاحية تحصيل الدفعات"
            return@launch
        }
        repository.processPayment(partyId, partyName, amount, date, currency, paymentMethod, notes)
    }

    fun processDisbursement(
        partyId: Long,
        partyName: String,
        amount: Double,
        date: Long,
        currency: String = _repProfile.value.defaultCurrency,
        paymentMethod: String = "نقدي",
        notes: String = "",
        affectCustomerBalance: Boolean = false
    ) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.MANAGE_VOUCHERS)) {
            _lastAccountingError.value = "ليس لديك صلاحية الصرف والمصروفات"
            return@launch
        }
        repository.processDisbursement(
            partyId, partyName, amount, date, currency, paymentMethod, notes, affectCustomerBalance
        )
    }

    fun processReturn(transaction: Transaction) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.CREATE_SALES)) {
            _lastAccountingError.value = "ليس لديك صلاحية مرتجع المبيعات"
            return@launch
        }
        repository.processReturn(transaction)
        recalculateTargetProgress()
    }

    fun updateTransaction(oldTx: Transaction, newTx: Transaction) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.VIEW_LEDGER)) {
            _lastAccountingError.value = "ليس لديك صلاحية تعديل القيود"
            return@launch
        }
        repository.updateTransaction(oldTx, newTx)
        recalculateTargetProgress()
    }

    fun deleteTransaction(transaction: Transaction) = viewModelScope.launch(Dispatchers.IO) {
        if (isPermissionEnforcementRequired() && !hasPermission(AppPermission.VIEW_LEDGER)) {
            _lastAccountingError.value = "ليس لديك صلاحية حذف وعكس القيود"
            return@launch
        }
        repository.deleteTransaction(transaction)
        recalculateTargetProgress()
    }
}
