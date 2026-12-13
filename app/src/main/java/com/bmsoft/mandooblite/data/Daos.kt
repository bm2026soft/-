package com.bmsoft.mandooblite.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers WHERE isDeleted = 0 ORDER BY name ASC")
    fun getAllCustomers(): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE isDeleted = 0 AND balance > 0 ORDER BY balance DESC")
    fun getTopDebtors(): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): Customer?

    @Query("SELECT * FROM customers WHERE name = :name AND phone = :phone AND isDeleted = 0 LIMIT 1")
    suspend fun findCustomer(name: String, phone: String): Customer?

    @Query("SELECT * FROM customers WHERE isDeleted = 0 ORDER BY id ASC")
    suspend fun getAllCustomersSync(): List<Customer>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: Customer): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(customers: List<Customer>)

    @Update
    suspend fun updateCustomer(customer: Customer)

    @Delete
    suspend fun deleteCustomer(customer: Customer)

    @Query("DELETE FROM customers")
    suspend fun deleteAll()
}

@Dao
interface SupplierDao {
    @Query("SELECT * FROM suppliers WHERE isDeleted = 0 ORDER BY name ASC")
    fun getAllSuppliers(): Flow<List<Supplier>>

    @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
    suspend fun getSupplierById(id: Long): Supplier?

    @Query("SELECT * FROM suppliers WHERE isDeleted = 0 ORDER BY id ASC")
    suspend fun getAllSuppliersSync(): List<Supplier>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: Supplier): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(suppliers: List<Supplier>)

    @Update
    suspend fun updateSupplier(supplier: Supplier)

    @Delete
    suspend fun deleteSupplier(supplier: Supplier)

    @Query("SELECT * FROM suppliers WHERE name = :name AND phone = :phone AND isDeleted = 0 LIMIT 1")
    suspend fun findSupplier(name: String, phone: String): Supplier?

    @Query("DELETE FROM suppliers")
    suspend fun deleteAll()
}

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE isDeleted = 0 ORDER BY name ASC")
    fun getAllProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE isDeleted = 0 AND quantityCar <= minQuantityCar")
    fun getLowStockProducts(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): Product?

    @Query("SELECT * FROM products WHERE isDeleted = 0 ORDER BY id ASC")
    suspend fun getAllProductsSync(): List<Product>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<Product>)

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)

    @Query("SELECT * FROM products WHERE isDeleted = 0 AND (LOWER(name) = LOWER(:name) OR (:barcode != '' AND barcode = :barcode)) LIMIT 1")
    suspend fun findProductByNameOrBarcode(name: String, barcode: String): Product?

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}

@Dao
interface InventoryLotDao {
    @Query("SELECT * FROM inventory_lots ORDER BY purchaseDate DESC, id DESC")
    fun getAllLots(): Flow<List<InventoryLot>>

    @Query("SELECT * FROM inventory_lots WHERE productId = :productId AND remainingQty > 0 ORDER BY purchaseDate ASC, id ASC")
    suspend fun getActiveLotsFifo(productId: Long): List<InventoryLot>

    @Query("SELECT * FROM inventory_lots WHERE productId = :productId AND remainingQty > 0 ORDER BY CASE WHEN expiryDate IS NULL THEN 1 ELSE 0 END ASC, expiryDate ASC, purchaseDate ASC, id ASC")
    suspend fun getActiveLotsFefo(productId: Long): List<InventoryLot>

    @Query("SELECT * FROM inventory_lots WHERE productId = :productId ORDER BY purchaseDate DESC, id DESC")
    suspend fun getLotsByProductSync(productId: Long): List<InventoryLot>

    @Query("SELECT * FROM inventory_lots WHERE id = :id LIMIT 1")
    suspend fun getLotById(id: Long): InventoryLot?

    @Query("SELECT * FROM inventory_lots WHERE purchaseTxId = :txId LIMIT 1")
    suspend fun getLotByPurchaseTxId(txId: Long): InventoryLot?

    @Query("SELECT * FROM inventory_lots ORDER BY id ASC")
    suspend fun getAllLotsSync(): List<InventoryLot>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLot(lot: InventoryLot): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(lots: List<InventoryLot>)

    @Update
    suspend fun updateLot(lot: InventoryLot)

    @Delete
    suspend fun deleteLot(lot: InventoryLot)

    @Query("DELETE FROM inventory_lots")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): Transaction?

    @Query("SELECT * FROM transactions WHERE partyId = :partyId AND type IN ('sale', 'payment', 'disbursement', 'return') ORDER BY date DESC, id DESC")
    fun getTransactionsByParty(partyId: Long): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE partyId = :supplierId AND type IN ('purchase', 'supplier_payment', 'supplier_return') ORDER BY date DESC, id DESC")
    fun getTransactionsBySupplier(supplierId: Long): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE invoiceGroupId = :groupId OR voucherNumber = :groupId ORDER BY id ASC")
    suspend fun getTransactionsByInvoiceGroup(groupId: String): List<Transaction>

    @Query("SELECT * FROM transactions WHERE type = 'sale' AND productId = :productId ORDER BY date DESC")
    fun getSalesByProduct(productId: Long): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE type IN (:types) ORDER BY date DESC, id DESC")
    fun getTransactionsByTypes(types: List<String>): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions ORDER BY id ASC")
    suspend fun getAllTransactionsSync(): List<Transaction>

    @Insert
    suspend fun insertTransaction(transaction: Transaction): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<Transaction>)

    @Update
    suspend fun updateTransaction(transaction: Transaction)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("DELETE FROM transactions WHERE type IN (:types)")
    suspend fun deleteByTypes(types: List<String>)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface AppDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun getSettings(): Flow<AppSettings?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: AppSettings)

    @Query("SELECT * FROM chart_of_accounts ORDER BY code ASC")
    fun getAllAccounts(): Flow<List<ChartOfAccount>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: ChartOfAccount)

    @Query("SELECT * FROM customers WHERE isDeleted = 0 ORDER BY name ASC")
    fun getCustomers(): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE name = :name AND phone = :phone AND isDeleted = 0 LIMIT 1")
    suspend fun findCustomer(name: String, phone: String): Customer?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: Customer): Long

    @Update
    suspend fun updateCustomer(customer: Customer)

    @Query("SELECT * FROM suppliers WHERE isDeleted = 0 ORDER BY name ASC")
    fun getSuppliers(): Flow<List<Supplier>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: Supplier): Long

    @Update
    suspend fun updateSupplier(supplier: Supplier)

    @Query("SELECT * FROM products WHERE isDeleted = 0 ORDER BY name ASC")
    fun getProducts(): Flow<List<Product>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Update
    suspend fun updateProduct(product: Product)

    @Query("SELECT * FROM inventory_batches WHERE productId = :productId AND remainingQuantity > 0 ORDER BY dateAdded ASC")
    suspend fun getBatchesFIFO(productId: Long): List<InventoryBatch>

    @Query("SELECT * FROM inventory_batches WHERE productId = :productId AND remainingQuantity > 0 ORDER BY CASE WHEN expiryDate IS NULL THEN 1 ELSE 0 END ASC, expiryDate ASC, dateAdded ASC")
    suspend fun getBatchesFEFO(productId: Long): List<InventoryBatch>

    @Insert
    suspend fun insertBatch(batch: InventoryBatch): Long

    @Update
    suspend fun updateBatch(batch: InventoryBatch)

    @Insert
    suspend fun insertInvoice(invoice: Invoice): Long

    @Insert
    suspend fun insertInvoiceLine(line: InvoiceLine): Long

    @Query("SELECT * FROM invoices ORDER BY date DESC")
    fun getAllInvoices(): Flow<List<Invoice>>

    @Query("SELECT * FROM invoice_lines WHERE invoiceId = :invoiceId")
    suspend fun getInvoiceLines(invoiceId: Long): List<InvoiceLine>

    @Insert
    suspend fun insertPayment(payment: Payment): Long

    @Insert
    suspend fun insertExpense(expense: Expense): Long

    @Insert
    suspend fun insertJournalEntry(entry: JournalEntry): Long

    @Update
    suspend fun updateJournalEntry(entry: JournalEntry)

    @Query("SELECT * FROM journal_entries ORDER BY date DESC, id DESC")
    fun getAllJournalEntries(): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal_entries WHERE referenceType = :referenceType AND (partyId = :partyId OR referenceId = :partyId) AND isReversed = 0 LIMIT 1")
    suspend fun findOpeningEntry(referenceType: String, partyId: Long): JournalEntry?

    @Query("SELECT debitAccountCode as code, SUM(CAST(amount AS REAL)) as total FROM journal_entries WHERE isReversed = 0 GROUP BY debitAccountCode")
    suspend fun getTotalDebits(): List<AccountTotal>

    @Query("SELECT creditAccountCode as code, SUM(CAST(amount AS REAL)) as total FROM journal_entries WHERE isReversed = 0 GROUP BY creditAccountCode")
    suspend fun getTotalCredits(): List<AccountTotal>

    @Insert
    suspend fun insertAuditLog(log: AuditLog): Long

    @Query("SELECT * FROM audit_log ORDER BY timestamp DESC LIMIT 200")
    fun getAuditLogs(): Flow<List<AuditLog>>

    @Insert
    suspend fun insertNotification(notification: AppNotification): Long

    @Query("SELECT * FROM notifications ORDER BY date DESC")
    fun getNotifications(): Flow<List<AppNotification>>

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User): Long

    @Update
    suspend fun updateUser(user: User)

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): User?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): User?

    @Query("SELECT * FROM users ORDER BY id ASC")
    fun getAllUsers(): Flow<List<User>>

    @Query("SELECT * FROM users ORDER BY id ASC")
    suspend fun getAllUsersSync(): List<User>

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteUserById(id: Long)

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Query("SELECT COUNT(*) FROM users WHERE LOWER(role) = 'admin' AND isActive = 1")
    suspend fun countAdmins(): Int

    @Query("DELETE FROM invoices")
    suspend fun clearInvoices()

    @Query("DELETE FROM invoice_lines")
    suspend fun clearInvoiceLines()

    @Query("DELETE FROM payments")
    suspend fun clearPayments()

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()

    @Query("DELETE FROM journal_entries")
    suspend fun clearJournalEntries()

    @Query("DELETE FROM inventory_batches")
    suspend fun clearBatches()

    @Query("DELETE FROM audit_log")
    suspend fun clearAuditLogs()

    @Query("DELETE FROM notifications")
    suspend fun clearNotifications()

    @Query("DELETE FROM users")
    suspend fun clearUsers()

    @Query("DELETE FROM chart_of_accounts")
    suspend fun clearAccounts()

    @Query("DELETE FROM app_settings")
    suspend fun clearSettings()
}

data class AccountTotal(val code: String, val total: Double)
