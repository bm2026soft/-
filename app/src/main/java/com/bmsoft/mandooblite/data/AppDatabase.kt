package com.bmsoft.mandooblite.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        User::class,
        AppSettings::class,
        ChartOfAccount::class,
        Customer::class,
        Supplier::class,
        Product::class,
        InventoryLot::class,
        InventoryBatch::class,
        Transaction::class,
        Invoice::class,
        InvoiceLine::class,
        Payment::class,
        Expense::class,
        JournalEntry::class,
        AuditLog::class,
        AppNotification::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao
    abstract fun customerDao(): CustomerDao
    abstract fun supplierDao(): SupplierDao
    abstract fun productDao(): ProductDao
    abstract fun inventoryLotDao(): InventoryLotDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE customers ADD COLUMN currency TEXT NOT NULL DEFAULT 'ريال يمني'")
                db.execSQL("ALTER TABLE customers ADD COLUMN address TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE customers ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN currency TEXT NOT NULL DEFAULT 'ريال يمني'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN currency TEXT NOT NULL DEFAULT 'ريال يمني'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN paymentMethod TEXT NOT NULL DEFAULT 'آجل'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transactions ADD COLUMN voucherNumber TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE customers ADD COLUMN creditLimit REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN loss REAL NOT NULL DEFAULT 0.0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS suppliers (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        phone TEXT NOT NULL DEFAULT '',
                        balance REAL NOT NULL DEFAULT 0.0,
                        lastSupplyDate INTEGER,
                        currency TEXT NOT NULL DEFAULT 'ريال يمني',
                        address TEXT NOT NULL DEFAULT '',
                        notes TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS inventory_lots (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        productId INTEGER NOT NULL,
                        productName TEXT NOT NULL,
                        purchaseTxId INTEGER,
                        supplierId INTEGER NOT NULL DEFAULT 0,
                        supplierName TEXT NOT NULL DEFAULT '',
                        batchCode TEXT NOT NULL DEFAULT '',
                        initialQty INTEGER NOT NULL,
                        remainingQty INTEGER NOT NULL,
                        unitCost REAL NOT NULL,
                        purchaseDate INTEGER NOT NULL,
                        expiryDate INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE transactions ADD COLUMN unitCost REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN lotId INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN expiryDate INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN invoiceGroupId TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE customers ADD COLUMN manualRatingStars INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE customers ADD COLUMN code TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE customers ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_customers_name_phone ON customers (name, phone)")

                db.execSQL("ALTER TABLE suppliers ADD COLUMN code TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE suppliers ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_suppliers_name_phone ON suppliers (name, phone)")

                db.execSQL("ALTER TABLE products ADD COLUMN conversionFactor INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE products ADD COLUMN isService INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE products ADD COLUMN quantityStore INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE products ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        username TEXT NOT NULL,
                        pinHash TEXT NOT NULL,
                        role TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS app_settings (
                        id INTEGER NOT NULL PRIMARY KEY,
                        storeName TEXT NOT NULL,
                        appThemeColor TEXT NOT NULL,
                        isDarkTheme INTEGER NOT NULL,
                        reportLanguage TEXT NOT NULL,
                        backupEmail TEXT NOT NULL,
                        autoBackupDrive INTEGER NOT NULL,
                        lastBackupDate INTEGER NOT NULL,
                        valuationMethod TEXT NOT NULL,
                        forcePriceList INTEGER NOT NULL,
                        enableTax INTEGER NOT NULL,
                        defaultTaxRate TEXT NOT NULL,
                        goldTierAvg TEXT NOT NULL,
                        lateDaysLimit INTEGER NOT NULL,
                        baseCurrency TEXT NOT NULL,
                        targetType TEXT NOT NULL,
                        targetValue TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS chart_of_accounts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        code TEXT NOT NULL,
                        name TEXT NOT NULL,
                        type TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS inventory_batches (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        productId INTEGER NOT NULL,
                        supplierId INTEGER,
                        quantity INTEGER NOT NULL,
                        remainingQuantity INTEGER NOT NULL,
                        costPrice TEXT NOT NULL,
                        expiryDate INTEGER,
                        dateAdded INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS invoices (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        invoiceNumber TEXT NOT NULL,
                        type TEXT NOT NULL,
                        partyId INTEGER,
                        partyName TEXT,
                        date INTEGER NOT NULL,
                        dueDate INTEGER,
                        subTotal TEXT NOT NULL,
                        discount TEXT NOT NULL,
                        tax TEXT NOT NULL,
                        total TEXT NOT NULL,
                        paidAmount TEXT NOT NULL,
                        paymentMethod TEXT NOT NULL,
                        originalInvoiceId INTEGER,
                        status TEXT NOT NULL,
                        gpsLat REAL,
                        gpsLng REAL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS invoice_lines (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        invoiceId INTEGER NOT NULL,
                        productId INTEGER NOT NULL,
                        quantity INTEGER NOT NULL,
                        unitPrice TEXT NOT NULL,
                        costPrice TEXT NOT NULL,
                        discount TEXT NOT NULL,
                        tax TEXT NOT NULL,
                        total TEXT NOT NULL,
                        batchId INTEGER,
                        originalLineId INTEGER
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS payments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        voucherNumber TEXT NOT NULL,
                        type TEXT NOT NULL,
                        partyId INTEGER,
                        partyName TEXT,
                        amount TEXT NOT NULL,
                        date INTEGER NOT NULL,
                        paymentMethod TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS expenses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        amount TEXT NOT NULL,
                        date INTEGER NOT NULL,
                        accountCode TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS journal_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        date INTEGER NOT NULL,
                        description TEXT NOT NULL,
                        referenceId INTEGER,
                        referenceType TEXT,
                        debitAccountCode TEXT NOT NULL,
                        creditAccountCode TEXT NOT NULL,
                        amount TEXT NOT NULL,
                        partyId INTEGER,
                        isReversed INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS audit_log (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        action TEXT NOT NULL,
                        tableName TEXT NOT NULL,
                        recordId INTEGER NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS notifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        type TEXT NOT NULL,
                        title TEXT NOT NULL,
                        message TEXT NOT NULL,
                        date INTEGER NOT NULL,
                        isRead INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                seedDefaultCpaChartAndSettingsSql(db)
            }
        }

        private fun seedDefaultCpaChartAndSettingsSql(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                INSERT OR IGNORE INTO app_settings (
                    id, storeName, appThemeColor, isDarkTheme, reportLanguage,
                    backupEmail, autoBackupDrive, lastBackupDate, valuationMethod,
                    forcePriceList, enableTax, defaultTaxRate, goldTierAvg,
                    lateDaysLimit, baseCurrency, targetType, targetValue
                ) VALUES (
                    1, '', '#0A3B8A', 0, 'ar',
                    '', 0, 0, 'WAC',
                    1, 0, '0.0', '5000.0',
                    30, 'YER', 'tons', '0.0'
                )
                """.trimIndent()
            )
            val accounts = listOf(
                Triple("1000", "العملاء", "Asset"),
                Triple("1010", "الصندوق", "Asset"),
                Triple("1100", "المخزون", "Asset"),
                Triple("2000", "الموردين", "Liability"),
                Triple("3000", "رأس المال", "Equity"),
                Triple("4000", "المبيعات", "Revenue"),
                Triple("5000", "المشتريات", "Expense"),
                Triple("5010", "تكلفة المبيعات", "Expense"),
                Triple("5020", "خسائر بيع", "Expense"),
                Triple("6000", "مصروفات", "Expense")
            )
            accounts.forEach { (code, name, type) ->
                db.execSQL(
                    "INSERT INTO chart_of_accounts (code, name, type) SELECT ?, ?, ? WHERE NOT EXISTS (SELECT 1 FROM chart_of_accounts WHERE code = ?)",
                    arrayOf(code, name, type, code)
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN displayName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN passwordSalt TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN permissions TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE users ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mandoob_lite_database"
                )
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = getDatabase(context).dao()
                                val accounts = listOf(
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
                                accounts.forEach { dao.insertAccount(it) }
                                dao.saveSettings(AppSettings())
                            }
                        }
                    })
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8
                    )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
