package com.bmsoft.mandooblite.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class CustomerBehaviorClass(val labelAr: String, val labelEn: String) {
    GOLD_COMMITTED("ذهبي ملتزم", "Gold Committed"),
    REGULAR_COMMITTED("عادي ملتزم", "Regular Committed"),
    DELINQUENT("مماطل / متأخر", "Delinquent"),
    STOPPED("متوقف عن الشراء", "Inactive / Stopped")
}

data class CustomerAnalytics(
    val customer: Customer,
    val behaviorClass: CustomerBehaviorClass,
    val ratingStars: Int,
    val ratingScore: Int,
    val isManualRating: Boolean,
    val isManualTier: Boolean,
    val totalPurchased: Double,
    val totalPaid: Double,
    val compliancePercent: Int,
    val overdueCount: Int,
    val upcomingDueCount: Int,
    val nearestDueDate: Long?,
    val nearestDueAmount: Double,
    val maxOverdueDays: Int = 0
)

data class ProductMovementSummary(
    val product: Product,
    val purchasedQty: Int,
    val soldQty: Int,
    val returnedQty: Int,
    val supplierReturnQty: Int,
    val salesAmount: Double,
    val cogsAmount: Double,
    val stockValuation: Double,
    val netProfit: Double
)

data class CustomerProductDrawing(
    val productName: String,
    val soldQty: Int,
    val returnedQty: Int,
    val netQty: Int,
    val netAmount: Double
)

data class TrialBalanceRow(
    val accountCode: String,
    val accountNameAr: String,
    val accountNameEn: String,
    val debit: Double,
    val credit: Double
)

data class TrialBalanceSummary(
    val rows: List<TrialBalanceRow>,
    val totalDebit: Double,
    val totalCredit: Double,
    val netIncome: Double,
    val inventoryValuation: Double
)

class MandoobRepository(private val db: AppDatabase) {
    private val customerDao = db.customerDao()
    private val supplierDao = db.supplierDao()
    private val productDao = db.productDao()
    private val inventoryLotDao = db.inventoryLotDao()
    private val transactionDao = db.transactionDao()

    val allCustomers: Flow<List<Customer>> = customerDao.getAllCustomers()
    val topDebtors: Flow<List<Customer>> = customerDao.getTopDebtors()
    val allSuppliers: Flow<List<Supplier>> = supplierDao.getAllSuppliers()
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val lowStockProducts: Flow<List<Product>> = productDao.getLowStockProducts()
    val allInventoryLots: Flow<List<InventoryLot>> = inventoryLotDao.getAllLots()
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    val allVouchers: Flow<List<Transaction>> =
        transactionDao.getTransactionsByTypes(listOf("payment", "disbursement"))

    fun getPartyTransactions(partyId: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsByParty(partyId)

    fun getSupplierTransactions(supplierId: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsBySupplier(supplierId)

    fun getSalesByProduct(productId: Long): Flow<List<Transaction>> =
        transactionDao.getSalesByProduct(productId)

    suspend fun getTransactionsByInvoiceGroup(groupId: String): List<Transaction> =
        transactionDao.getTransactionsByInvoiceGroup(groupId)

    suspend fun insertCustomer(customer: Customer): Long =
        customerDao.insertCustomer(customer)

    suspend fun updateCustomer(customer: Customer) =
        customerDao.updateCustomer(customer)

    suspend fun deleteCustomer(customer: Customer) =
        customerDao.deleteCustomer(customer)

    suspend fun insertSupplier(supplier: Supplier): Long =
        supplierDao.insertSupplier(supplier)

    suspend fun updateSupplier(supplier: Supplier) =
        supplierDao.updateSupplier(supplier)

    suspend fun deleteSupplier(supplier: Supplier) =
        supplierDao.deleteSupplier(supplier)

    suspend fun insertProduct(product: Product): Long = db.withTransaction {
        val id = productDao.insertProduct(product)
        if (product.quantityCar > 0) {
            inventoryLotDao.insertLot(
                InventoryLot(
                    productId = id,
                    productName = product.name,
                    batchCode = "OPEN-$id",
                    initialQty = product.quantityCar,
                    remainingQty = product.quantityCar,
                    unitCost = product.costPrice,
                    purchaseDate = System.currentTimeMillis(),
                    expiryDate = product.expiryDate
                )
            )
        }
        id
    }

    suspend fun updateProduct(product: Product) =
        productDao.updateProduct(product)

    suspend fun deleteProduct(product: Product) =
        productDao.deleteProduct(product)

    private fun generateVoucherNumber(prefix: String, date: Long): String {
        val stamp = SimpleDateFormat("yyMMdd", Locale.US).format(Date(date))
        val suffix = (System.currentTimeMillis() % 10000).toString().padStart(4, '0')
        return "$prefix-$stamp-$suffix"
    }

    private suspend fun syncProductExpiryAndCostFromLots(productId: Long) {
        val product = productDao.getProductById(productId) ?: return
        val lots = inventoryLotDao.getLotsByProductSync(productId)
        val activeLots = lots.filter { it.remainingQty > 0 }
        val earliestExpiry = activeLots.mapNotNull { it.expiryDate }.minOrNull()
        val wacCost = if (activeLots.isNotEmpty()) {
            val totalQty = activeLots.sumOf { it.remainingQty }
            val totalVal = activeLots.sumOf { it.remainingQty * it.unitCost }
            if (totalQty > 0) totalVal / totalQty else product.costPrice
        } else {
            product.costPrice
        }
        productDao.updateProduct(
            product.copy(
                expiryDate = earliestExpiry ?: product.expiryDate,
                costPrice = if (wacCost > 0.0) wacCost else product.costPrice
            )
        )
    }

    private suspend fun consumeLotsForSale(
        product: Product,
        qty: Int,
        method: InventoryValuationMethod
    ): Triple<Double, Long?, Long?> {
        val lots = if (method == InventoryValuationMethod.FEFO) {
            inventoryLotDao.getActiveLotsFefo(product.id)
        } else {
            inventoryLotDao.getActiveLotsFifo(product.id)
        }

        var remainingToConsume = qty
        var fifoFefoCost = 0.0
        var primaryLotId: Long? = null
        var primaryExpiry: Long? = null

        for (lot in lots) {
            if (remainingToConsume <= 0) break
            val take = minOf(remainingToConsume, lot.remainingQty)
            if (take > 0) {
                if (primaryLotId == null) {
                    primaryLotId = lot.id
                    primaryExpiry = lot.expiryDate
                }
                fifoFefoCost += take * lot.unitCost
                inventoryLotDao.updateLot(lot.copy(remainingQty = lot.remainingQty - take))
                remainingToConsume -= take
            }
        }

        if (remainingToConsume > 0) {
            fifoFefoCost += remainingToConsume * product.costPrice
        }

        val totalCogs = if (method == InventoryValuationMethod.WEIGHTED_AVERAGE) {
            product.costPrice * qty
        } else {
            fifoFefoCost
        }

        return Triple(totalCogs, primaryLotId, primaryExpiry ?: product.expiryDate)
    }

    suspend fun processSale(
        transaction: Transaction,
        method: InventoryValuationMethod = InventoryValuationMethod.WEIGHTED_AVERAGE
    ) {
        processSaleBatch(listOf(transaction), method)
    }

    suspend fun processSaleBatch(
        items: List<Transaction>,
        method: InventoryValuationMethod = InventoryValuationMethod.WEIGHTED_AVERAGE
    ) {
        if (items.isEmpty()) return
        db.withTransaction {
            val sharedDate = items.first().date.takeIf { it > 0L } ?: System.currentTimeMillis()
            val groupNumber = items.first().invoiceGroupId.ifBlank {
                items.first().voucherNumber.ifBlank { generateVoucherNumber("INV", sharedDate) }
            }
            var totalCreditDelta = 0.0
            var registeredPartyId = 0L

            items.forEach { transaction ->
                val safeAmount = kotlin.math.abs(transaction.amount)
                val safeQty = transaction.quantity.coerceAtLeast(1)
                if (safeAmount <= 0.0) return@forEach
                val safeDate = if (transaction.date > 0L) transaction.date else sharedDate

                var computedUnitCost = transaction.unitCost
                var lotId: Long? = transaction.lotId
                var lotExpiry: Long? = transaction.expiryDate
                var profit = kotlin.math.abs(transaction.profit)
                var loss = kotlin.math.abs(transaction.loss)

                transaction.productId?.let { prodId ->
                    productDao.getProductById(prodId)?.let { product ->
                        val (totalCogs, pickedLotId, pickedExp) = consumeLotsForSale(product, safeQty, method)
                        computedUnitCost = if (safeQty > 0) totalCogs / safeQty else product.costPrice
                        lotId = pickedLotId
                        lotExpiry = pickedExp
                        val rawProfit = safeAmount - totalCogs
                        profit = rawProfit.coerceAtLeast(0.0)
                        loss = (-rawProfit).coerceAtLeast(0.0)

                        val updatedQty = (product.quantityCar - safeQty).coerceAtLeast(0)
                        productDao.updateProduct(product.copy(quantityCar = updatedQty))
                        syncProductExpiryAndCostFromLots(prodId)
                    }
                }

                val cleanTx = transaction.copy(
                    type = "sale",
                    amount = safeAmount,
                    quantity = safeQty,
                    profit = profit,
                    loss = loss,
                    unitCost = computedUnitCost,
                    lotId = lotId,
                    expiryDate = lotExpiry,
                    date = safeDate,
                    voucherNumber = transaction.voucherNumber.ifBlank { groupNumber },
                    invoiceGroupId = transaction.invoiceGroupId.ifBlank { groupNumber }
                )
                transactionDao.insertTransaction(cleanTx)

                if (cleanTx.partyId > 0L) {
                    registeredPartyId = cleanTx.partyId
                    if (cleanTx.paymentMethod == "آجل" || cleanTx.paymentMethod == "Credit") {
                        totalCreditDelta += cleanTx.amount
                    }
                }
            }

            if (registeredPartyId > 0L) {
                customerDao.getCustomerById(registeredPartyId)?.let { customer ->
                    customerDao.updateCustomer(
                        customer.copy(
                            balance = customer.balance + totalCreditDelta,
                            lastPurchaseDate = sharedDate
                        )
                    )
                }
            }
        }
    }

    suspend fun processPurchase(transaction: Transaction) {
        processPurchaseBatch(listOf(transaction))
    }

    suspend fun processPurchaseBatch(items: List<Transaction>) {
        if (items.isEmpty()) return
        db.withTransaction {
            val sharedDate = items.first().date.takeIf { it > 0L } ?: System.currentTimeMillis()
            val groupNumber = items.first().invoiceGroupId.ifBlank {
                items.first().voucherNumber.ifBlank { generateVoucherNumber("PUR", sharedDate) }
            }
            var totalCreditDelta = 0.0
            var registeredSupplierId = 0L

            items.forEach { transaction ->
                val safeAmount = kotlin.math.abs(transaction.amount)
                val safeQty = transaction.quantity.coerceAtLeast(1)
                if (safeAmount <= 0.0) return@forEach
                val safeDate = if (transaction.date > 0L) transaction.date else sharedDate
                val unitCost = safeAmount / safeQty

                val cleanTx = transaction.copy(
                    type = "purchase",
                    amount = safeAmount,
                    quantity = safeQty,
                    profit = 0.0,
                    loss = 0.0,
                    unitCost = unitCost,
                    date = safeDate,
                    voucherNumber = transaction.voucherNumber.ifBlank { groupNumber },
                    invoiceGroupId = transaction.invoiceGroupId.ifBlank { groupNumber }
                )
                val txId = transactionDao.insertTransaction(cleanTx)

                cleanTx.productId?.let { prodId ->
                    productDao.getProductById(prodId)?.let { product ->
                        val lotId = inventoryLotDao.insertLot(
                            InventoryLot(
                                productId = prodId,
                                productName = product.name,
                                purchaseTxId = txId,
                                supplierId = cleanTx.partyId,
                                supplierName = cleanTx.partyName,
                                batchCode = cleanTx.voucherNumber,
                                initialQty = safeQty,
                                remainingQty = safeQty,
                                unitCost = unitCost,
                                purchaseDate = safeDate,
                                expiryDate = cleanTx.expiryDate
                            )
                        )
                        transactionDao.updateTransaction(cleanTx.copy(id = txId, lotId = lotId))

                        val prevQty = product.quantityCar.coerceAtLeast(0)
                        val totalStockVal = (prevQty * product.costPrice) + safeAmount
                        val nextQty = prevQty + safeQty
                        val wac = if (nextQty > 0) totalStockVal / nextQty else unitCost

                        productDao.updateProduct(
                            product.copy(
                                quantityCar = nextQty,
                                costPrice = if (wac > 0.0) wac else product.costPrice
                            )
                        )
                        syncProductExpiryAndCostFromLots(prodId)
                    }
                }

                if (cleanTx.partyId > 0L) {
                    registeredSupplierId = cleanTx.partyId
                    if (cleanTx.paymentMethod == "آجل" || cleanTx.paymentMethod == "Credit") {
                        totalCreditDelta += cleanTx.amount
                    }
                }
            }

            if (registeredSupplierId > 0L) {
                supplierDao.getSupplierById(registeredSupplierId)?.let { supplier ->
                    supplierDao.updateSupplier(
                        supplier.copy(
                            balance = supplier.balance + totalCreditDelta,
                            lastSupplyDate = sharedDate
                        )
                    )
                }
            }
        }
    }

    suspend fun processSupplierPayment(
        supplierId: Long,
        supplierName: String,
        amount: Double,
        date: Long,
        currency: String = "ريال يمني",
        paymentMethod: String = "نقدي",
        notes: String = ""
    ) {
        val safeAmount = kotlin.math.abs(amount)
        if (safeAmount <= 0.0) return
        val safeDate = if (date > 0L) date else System.currentTimeMillis()

        db.withTransaction {
            val tx = Transaction(
                type = "supplier_payment",
                partyId = supplierId,
                partyName = supplierName,
                amount = safeAmount,
                date = safeDate,
                currency = currency,
                paymentMethod = paymentMethod,
                notes = notes,
                voucherNumber = generateVoucherNumber("SPV", safeDate)
            )
            transactionDao.insertTransaction(tx)
            if (supplierId > 0L) {
                supplierDao.getSupplierById(supplierId)?.let { supplier ->
                    supplierDao.updateSupplier(supplier.copy(balance = supplier.balance - safeAmount))
                }
            }
        }
    }

    suspend fun processSupplierReturn(transaction: Transaction) {
        val safeAmount = kotlin.math.abs(transaction.amount)
        val safeQty = transaction.quantity.coerceAtLeast(1)
        if (safeAmount <= 0.0) return
        val safeDate = if (transaction.date > 0L) transaction.date else System.currentTimeMillis()

        db.withTransaction {
            val vNo = transaction.voucherNumber.ifBlank { generateVoucherNumber("SRET", safeDate) }
            val cleanTx = transaction.copy(
                type = "supplier_return",
                amount = safeAmount,
                quantity = safeQty,
                profit = 0.0,
                loss = 0.0,
                unitCost = safeAmount / safeQty,
                date = safeDate,
                voucherNumber = vNo,
                invoiceGroupId = transaction.invoiceGroupId.ifBlank { vNo }
            )
            transactionDao.insertTransaction(cleanTx)
            cleanTx.productId?.let { prodId ->
                cleanTx.lotId?.let { lId ->
                    inventoryLotDao.getLotById(lId)?.let { lot ->
                        inventoryLotDao.updateLot(lot.copy(remainingQty = (lot.remainingQty - safeQty).coerceAtLeast(0)))
                    }
                }
                productDao.getProductById(prodId)?.let { product ->
                    productDao.updateProduct(
                        product.copy(quantityCar = (product.quantityCar - safeQty).coerceAtLeast(0))
                    )
                    syncProductExpiryAndCostFromLots(prodId)
                }
            }
            if (cleanTx.partyId > 0L) {
                supplierDao.getSupplierById(cleanTx.partyId)?.let { supplier ->
                    supplierDao.updateSupplier(supplier.copy(balance = supplier.balance - safeAmount))
                }
            }
        }
    }

    suspend fun processPurchaseReturnLines(
        purchaseLines: List<Transaction>,
        returnQtyByTxId: Map<Long, Int>,
        notes: String = ""
    ) {
        if (purchaseLines.isEmpty()) return
        val now = System.currentTimeMillis()
        val retVoucher = generateVoucherNumber("SRET", now)
        db.withTransaction {
            purchaseLines.forEach { pTx ->
                val retQty = returnQtyByTxId[pTx.id] ?: 0
                if (retQty <= 0) return@forEach
                val clampedQty = retQty.coerceAtMost(pTx.quantity)
                val unitCost = if (pTx.unitCost > 0.0) pTx.unitCost else (pTx.amount / pTx.quantity.coerceAtLeast(1))
                val retAmt = unitCost * clampedQty

                val retTx = Transaction(
                    type = "supplier_return",
                    partyId = pTx.partyId,
                    partyName = pTx.partyName,
                    productId = pTx.productId,
                    productName = pTx.productName,
                    quantity = clampedQty,
                    amount = retAmt,
                    unitCost = unitCost,
                    lotId = pTx.lotId,
                    expiryDate = pTx.expiryDate,
                    date = now,
                    currency = pTx.currency,
                    paymentMethod = pTx.paymentMethod,
                    notes = notes.ifBlank { "مرتجع على فاتورة ${pTx.voucherNumber}" },
                    voucherNumber = retVoucher,
                    invoiceGroupId = pTx.invoiceGroupId.ifBlank { pTx.voucherNumber }
                )
                transactionDao.insertTransaction(retTx)

                pTx.productId?.let { prodId ->
                    val linkedLot = pTx.lotId?.let { inventoryLotDao.getLotById(it) }
                        ?: inventoryLotDao.getLotByPurchaseTxId(pTx.id)
                    linkedLot?.let { lot ->
                        inventoryLotDao.updateLot(
                            lot.copy(remainingQty = (lot.remainingQty - clampedQty).coerceAtLeast(0))
                        )
                    }
                    productDao.getProductById(prodId)?.let { product ->
                        productDao.updateProduct(
                            product.copy(quantityCar = (product.quantityCar - clampedQty).coerceAtLeast(0))
                        )
                        syncProductExpiryAndCostFromLots(prodId)
                    }
                }

                if (pTx.partyId > 0L) {
                    supplierDao.getSupplierById(pTx.partyId)?.let { supplier ->
                        supplierDao.updateSupplier(supplier.copy(balance = supplier.balance - retAmt))
                    }
                }
            }
        }
    }

    suspend fun processPayment(
        partyId: Long,
        partyName: String,
        amount: Double,
        date: Long,
        currency: String = "ريال يمني",
        paymentMethod: String = "نقدي",
        notes: String = ""
    ) {
        val safeAmount = kotlin.math.abs(amount)
        if (safeAmount <= 0.0) return
        val safeDate = if (date > 0L) date else System.currentTimeMillis()

        db.withTransaction {
            val tx = Transaction(
                type = "payment",
                partyId = partyId,
                partyName = partyName,
                amount = safeAmount,
                date = safeDate,
                currency = currency,
                paymentMethod = paymentMethod,
                notes = notes,
                voucherNumber = generateVoucherNumber("RV", safeDate)
            )
            transactionDao.insertTransaction(tx)
            if (partyId > 0L) {
                customerDao.getCustomerById(partyId)?.let { customer ->
                    customerDao.updateCustomer(customer.copy(balance = customer.balance - safeAmount))
                }
            }
        }
    }

    suspend fun processDisbursement(
        partyId: Long,
        partyName: String,
        amount: Double,
        date: Long,
        currency: String = "ريال يمني",
        paymentMethod: String = "نقدي",
        notes: String = "",
        affectCustomerBalance: Boolean = false
    ) {
        val safeAmount = kotlin.math.abs(amount)
        if (safeAmount <= 0.0) return
        val safeDate = if (date > 0L) date else System.currentTimeMillis()
        val effectivePartyId = if (partyId > 0L && affectCustomerBalance) partyId else 0L

        db.withTransaction {
            val tx = Transaction(
                type = "disbursement",
                partyId = effectivePartyId,
                partyName = partyName,
                amount = safeAmount,
                date = safeDate,
                currency = currency,
                paymentMethod = paymentMethod,
                notes = notes,
                voucherNumber = generateVoucherNumber("PV", safeDate)
            )
            transactionDao.insertTransaction(tx)
            if (effectivePartyId > 0L) {
                customerDao.getCustomerById(effectivePartyId)?.let { customer ->
                    customerDao.updateCustomer(customer.copy(balance = customer.balance + safeAmount))
                }
            }
        }
    }

    suspend fun processReturn(transaction: Transaction) {
        val safeAmount = kotlin.math.abs(transaction.amount)
        val safeQty = transaction.quantity.coerceAtLeast(1)
        if (safeAmount <= 0.0) return
        val safeDate = if (transaction.date > 0L) transaction.date else System.currentTimeMillis()
        val safeProfit = kotlin.math.abs(transaction.profit)
        val safeLoss = kotlin.math.abs(transaction.loss)

        db.withTransaction {
            val number = transaction.voucherNumber.ifBlank {
                generateVoucherNumber("RET", safeDate)
            }
            var unitCost = transaction.unitCost
            transaction.productId?.let { prodId ->
                productDao.getProductById(prodId)?.let { product ->
                    if (unitCost <= 0.0) unitCost = product.costPrice
                    productDao.updateProduct(
                        product.copy(quantityCar = product.quantityCar + safeQty)
                    )
                    inventoryLotDao.insertLot(
                        InventoryLot(
                            productId = prodId,
                            productName = product.name,
                            batchCode = number,
                            initialQty = safeQty,
                            remainingQty = safeQty,
                            unitCost = unitCost,
                            purchaseDate = safeDate,
                            expiryDate = transaction.expiryDate ?: product.expiryDate
                        )
                    )
                    syncProductExpiryAndCostFromLots(prodId)
                }
            }
            val cleanTx = transaction.copy(
                amount = safeAmount,
                quantity = safeQty,
                profit = safeProfit,
                loss = safeLoss,
                unitCost = unitCost,
                date = safeDate,
                voucherNumber = number,
                invoiceGroupId = transaction.invoiceGroupId.ifBlank { number }
            )
            transactionDao.insertTransaction(cleanTx)
            if (cleanTx.partyId > 0L) {
                customerDao.getCustomerById(cleanTx.partyId)?.let { customer ->
                    customerDao.updateCustomer(
                        customer.copy(balance = customer.balance - cleanTx.amount)
                    )
                }
            }
        }
    }

    suspend fun addLineToExistingInvoice(
        anchorTx: Transaction,
        product: Product,
        qty: Int,
        amount: Double,
        expiryDate: Long? = null,
        notes: String = "",
        valuationMethod: InventoryValuationMethod = InventoryValuationMethod.WEIGHTED_AVERAGE
    ) {
        val group = anchorTx.invoiceGroupId.ifBlank { anchorTx.voucherNumber }
        if (anchorTx.type == "purchase") {
            processPurchase(
                Transaction(
                    type = "purchase",
                    partyId = anchorTx.partyId,
                    partyName = anchorTx.partyName,
                    productId = product.id,
                    productName = product.name,
                    quantity = qty,
                    amount = amount,
                    date = anchorTx.date,
                    dueDate = anchorTx.dueDate,
                    currency = anchorTx.currency,
                    paymentMethod = anchorTx.paymentMethod,
                    notes = notes,
                    voucherNumber = anchorTx.voucherNumber,
                    invoiceGroupId = group,
                    expiryDate = expiryDate
                )
            )
        } else if (anchorTx.type == "sale") {
            processSale(
                Transaction(
                    type = "sale",
                    partyId = anchorTx.partyId,
                    partyName = anchorTx.partyName,
                    productId = product.id,
                    productName = product.name,
                    quantity = qty,
                    amount = amount,
                    date = anchorTx.date,
                    dueDate = anchorTx.dueDate,
                    currency = anchorTx.currency,
                    paymentMethod = anchorTx.paymentMethod,
                    notes = notes,
                    voucherNumber = anchorTx.voucherNumber,
                    invoiceGroupId = group
                ),
                method = valuationMethod
            )
        }
    }

    suspend fun updateTransaction(oldTx: Transaction, newTx: Transaction) {
        val safeAmount = kotlin.math.abs(newTx.amount)
        val safeQty = newTx.quantity.coerceAtLeast(1)
        if (safeAmount <= 0.0) return
        val safeDate = if (newTx.date > 0L) newTx.date else System.currentTimeMillis()
        val cleanNew = newTx.copy(
            id = oldTx.id,
            amount = safeAmount,
            quantity = safeQty,
            profit = kotlin.math.abs(newTx.profit),
            loss = kotlin.math.abs(newTx.loss),
            date = safeDate
        )

        db.withTransaction {
            applyTransactionSideEffects(oldTx, reverse = true)
            transactionDao.updateTransaction(cleanNew)
            applyTransactionSideEffects(cleanNew, reverse = false)
        }
    }

    private suspend fun applyTransactionSideEffects(transaction: Transaction, reverse: Boolean) {
        val sign = if (reverse) -1 else 1
        when (transaction.type) {
            "sale" -> {
                transaction.productId?.let { prodId ->
                    productDao.getProductById(prodId)?.let { product ->
                        val updatedQty = (product.quantityCar - (sign * transaction.quantity)).coerceAtLeast(0)
                        productDao.updateProduct(product.copy(quantityCar = updatedQty))
                        transaction.lotId?.let { lId ->
                            inventoryLotDao.getLotById(lId)?.let { lot ->
                                inventoryLotDao.updateLot(
                                    lot.copy(remainingQty = (lot.remainingQty - (sign * transaction.quantity)).coerceIn(0, lot.initialQty))
                                )
                            }
                        }
                        syncProductExpiryAndCostFromLots(prodId)
                    }
                }
                if (transaction.partyId > 0L && (transaction.paymentMethod == "آجل" || transaction.paymentMethod == "Credit")) {
                    customerDao.getCustomerById(transaction.partyId)?.let { customer ->
                        customerDao.updateCustomer(
                            customer.copy(balance = customer.balance + (sign * transaction.amount))
                        )
                    }
                }
            }
            "return" -> {
                transaction.productId?.let { prodId ->
                    productDao.getProductById(prodId)?.let { product ->
                        val updatedQty = (product.quantityCar + (sign * transaction.quantity)).coerceAtLeast(0)
                        productDao.updateProduct(product.copy(quantityCar = updatedQty))
                        syncProductExpiryAndCostFromLots(prodId)
                    }
                }
                if (transaction.partyId > 0L) {
                    customerDao.getCustomerById(transaction.partyId)?.let { customer ->
                        customerDao.updateCustomer(
                            customer.copy(balance = customer.balance - (sign * transaction.amount))
                        )
                    }
                }
            }
            "payment" -> {
                if (transaction.partyId > 0L) {
                    customerDao.getCustomerById(transaction.partyId)?.let { customer ->
                        customerDao.updateCustomer(
                            customer.copy(balance = customer.balance - (sign * transaction.amount))
                        )
                    }
                }
            }
            "disbursement" -> {
                if (transaction.partyId > 0L) {
                    customerDao.getCustomerById(transaction.partyId)?.let { customer ->
                        customerDao.updateCustomer(
                            customer.copy(balance = customer.balance + (sign * transaction.amount))
                        )
                    }
                }
            }
            "purchase" -> {
                transaction.productId?.let { prodId ->
                    productDao.getProductById(prodId)?.let { product ->
                        val updatedQty = (product.quantityCar + (sign * transaction.quantity)).coerceAtLeast(0)
                        productDao.updateProduct(product.copy(quantityCar = updatedQty))
                        val linkedLot = transaction.lotId?.let { inventoryLotDao.getLotById(it) }
                            ?: inventoryLotDao.getLotByPurchaseTxId(transaction.id)
                        if (reverse && linkedLot != null) {
                            inventoryLotDao.deleteLot(linkedLot)
                        } else if (!reverse) {
                            val unitCost = transaction.amount / transaction.quantity.coerceAtLeast(1)
                            inventoryLotDao.insertLot(
                                InventoryLot(
                                    productId = prodId,
                                    productName = product.name,
                                    purchaseTxId = transaction.id,
                                    supplierId = transaction.partyId,
                                    supplierName = transaction.partyName,
                                    batchCode = transaction.voucherNumber,
                                    initialQty = transaction.quantity,
                                    remainingQty = transaction.quantity,
                                    unitCost = unitCost,
                                    purchaseDate = transaction.date,
                                    expiryDate = transaction.expiryDate
                                )
                            )
                        }
                        syncProductExpiryAndCostFromLots(prodId)
                    }
                }
                if (transaction.partyId > 0L && (transaction.paymentMethod == "آجل" || transaction.paymentMethod == "Credit")) {
                    supplierDao.getSupplierById(transaction.partyId)?.let { supplier ->
                        supplierDao.updateSupplier(
                            supplier.copy(balance = supplier.balance + (sign * transaction.amount))
                        )
                    }
                }
            }
            "supplier_payment", "supplier_return" -> {
                if (transaction.type == "supplier_return") {
                    transaction.productId?.let { prodId ->
                        productDao.getProductById(prodId)?.let { product ->
                            val updatedQty = (product.quantityCar - (sign * transaction.quantity)).coerceAtLeast(0)
                            productDao.updateProduct(product.copy(quantityCar = updatedQty))
                            transaction.lotId?.let { lId ->
                                inventoryLotDao.getLotById(lId)?.let { lot ->
                                    inventoryLotDao.updateLot(
                                        lot.copy(remainingQty = (lot.remainingQty - (sign * transaction.quantity)).coerceIn(0, lot.initialQty))
                                    )
                                }
                            }
                            syncProductExpiryAndCostFromLots(prodId)
                        }
                    }
                }
                if (transaction.partyId > 0L) {
                    supplierDao.getSupplierById(transaction.partyId)?.let { supplier ->
                        supplierDao.updateSupplier(
                            supplier.copy(balance = supplier.balance - (sign * transaction.amount))
                        )
                    }
                }
            }
        }
    }

    suspend fun deleteTransaction(transaction: Transaction) {
        db.withTransaction {
            applyTransactionSideEffects(transaction, reverse = true)
            transactionDao.deleteTransaction(transaction)
        }
    }

    companion object {
        fun calculateRunningBalances(transactions: List<Transaction>): List<Pair<Transaction, Double>> {
            val chronological = transactions.sortedWith(compareBy<Transaction> { it.date }.thenBy { it.id })
            var running = 0.0
            return chronological.map { tx ->
                val delta = when (tx.type) {
                    "sale" -> if (tx.partyId > 0L && (tx.paymentMethod == "آجل" || tx.paymentMethod == "Credit")) tx.amount else 0.0
                    "disbursement" -> if (tx.partyId > 0L) tx.amount else 0.0
                    "payment", "return" -> if (tx.partyId > 0L) -tx.amount else 0.0
                    else -> 0.0
                }
                running += delta
                tx to running
            }
        }

        fun calculateSupplierRunningBalances(transactions: List<Transaction>): List<Pair<Transaction, Double>> {
            val chronological = transactions.sortedWith(compareBy<Transaction> { it.date }.thenBy { it.id })
            var running = 0.0
            return chronological.map { tx ->
                val delta = when (tx.type) {
                    "purchase" -> if (tx.partyId > 0L && (tx.paymentMethod == "آجل" || tx.paymentMethod == "Credit")) tx.amount else 0.0
                    "supplier_payment", "supplier_return" -> if (tx.partyId > 0L) -tx.amount else 0.0
                    else -> 0.0
                }
                running += delta
                tx to running
            }
        }

        fun calculateCashRunningBalances(transactions: List<Transaction>): List<Pair<Transaction, Double>> {
            val chronological = transactions.sortedWith(compareBy<Transaction> { it.date }.thenBy { it.id })
            var running = 0.0
            return chronological.map { tx ->
                val delta = when (tx.type) {
                    "sale", "payment", "supplier_return" -> tx.amount
                    "disbursement", "return", "purchase", "supplier_payment" -> -tx.amount
                    else -> 0.0
                }
                running += delta
                tx to running
            }
        }

        fun computeCustomerAnalytics(
            customers: List<Customer>,
            transactions: List<Transaction>,
            rules: CustomerRulesConfig = CustomerRulesConfig(),
            nowMillis: Long = System.currentTimeMillis()
        ): List<CustomerAnalytics> {
            val todayStart = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val graceDeadline = todayStart - (rules.delinquentGraceDays.coerceAtLeast(0).toLong() * 86_400_000L)
            val reminderHorizon = todayStart + ((rules.dueReminderDaysBefore.coerceIn(1, 30) + 1L) * 86_400_000L) - 1L
            val inactiveHorizon = nowMillis - (rules.stoppedInactiveDays.coerceAtLeast(1).toLong() * 86_400_000L)

            val salesByCustomer = transactions.filter { it.type == "sale" }.groupBy { it.partyId }
            val avgPurchased = if (customers.isEmpty()) 0.0 else {
                customers.map { c -> salesByCustomer[c.id].orEmpty().sumOf { it.amount } }.average()
            }
            val multiplier = rules.goldAutoMultiplier.coerceIn(0.5, 5.0)
            val goldThreshold = if (rules.goldMinPurchases > 0.0) {
                rules.goldMinPurchases
            } else {
                maxOf(avgPurchased * multiplier, 1.0)
            }
            val compWeight = rules.complianceWeightPercent.coerceIn(0, 100) / 100.0
            val purchWeight = 1.0 - compWeight

            return customers.map { cust ->
                val custTxs = transactions.filter {
                    it.partyId == cust.id && it.type in listOf("sale", "payment", "disbursement", "return")
                }
                val totalPurchased = custTxs.filter { it.type == "sale" }.sumOf { it.amount }
                val totalCredit = custTxs.filter {
                    it.type == "sale" && (it.paymentMethod == "آجل" || it.paymentMethod == "Credit")
                }.sumOf { it.amount }
                val totalPaid = custTxs.filter { it.type == "payment" || it.type == "return" }.sumOf { it.amount }

                val dueInvoices = custTxs.filter {
                    it.type == "sale" &&
                        (it.paymentMethod == "آجل" || it.paymentMethod == "Credit") &&
                        it.dueDate != null
                }

                val overdueList = if (cust.balance > 0.005) {
                    dueInvoices.filter { (it.dueDate ?: Long.MAX_VALUE) < graceDeadline }
                } else emptyList()

                val upcomingList = if (cust.balance > 0.005) {
                    dueInvoices.filter { (it.dueDate ?: 0L) in todayStart..reminderHorizon }
                } else emptyList()

                val nearestDue = (overdueList + upcomingList).minByOrNull { it.dueDate ?: Long.MAX_VALUE }
                val maxOverdueDays = if (cust.balance > 0.005 && overdueList.isNotEmpty()) {
                    val oldestDue = overdueList.minOf { it.dueDate ?: todayStart }
                    ((todayStart - oldestDue) / 86_400_000L).toInt().coerceAtLeast(1)
                } else 0

                val compliancePercent = when {
                    cust.balance <= 0.005 -> 100
                    totalCredit <= 0.005 -> 100
                    else -> ((totalPaid / totalCredit) * 100.0).toInt().coerceIn(0, 100)
                }

                val isStopped = cust.lastPurchaseDate != null && cust.lastPurchaseDate < inactiveHorizon
                val isZeroOrPrepaid = cust.balance <= 0.005
                val isLowComplianceDelinquent = !isZeroOrPrepaid && compliancePercent < rules.delinquentMinCompliancePercent
                val meetsGoldPurchases = totalPurchased >= goldThreshold
                val meetsGoldCompliance = compliancePercent >= rules.goldMinCompliancePercent
                val isGoldFormula = if (rules.goldRequiresBoth) {
                    meetsGoldPurchases && meetsGoldCompliance
                } else {
                    meetsGoldPurchases || meetsGoldCompliance
                }

                val autoBehavior = when {
                    cust.isCreditBlocked -> CustomerBehaviorClass.DELINQUENT
                    !isZeroOrPrepaid && (overdueList.isNotEmpty() || isLowComplianceDelinquent) -> CustomerBehaviorClass.DELINQUENT
                    isZeroOrPrepaid && isGoldFormula -> CustomerBehaviorClass.GOLD_COMMITTED
                    isZeroOrPrepaid -> CustomerBehaviorClass.REGULAR_COMMITTED
                    isStopped -> CustomerBehaviorClass.STOPPED
                    isGoldFormula -> CustomerBehaviorClass.GOLD_COMMITTED
                    else -> CustomerBehaviorClass.REGULAR_COMMITTED
                }

                val isManualTier = cust.tier in listOf("ذهبي", "ملتزم", "مماطل", "متوقف", "محظور آجل")
                val behaviorClass = when (cust.tier) {
                    "محظور آجل", "مماطل" -> CustomerBehaviorClass.DELINQUENT
                    "متوقف" -> CustomerBehaviorClass.STOPPED
                    "ذهبي" -> if (cust.isCreditBlocked) CustomerBehaviorClass.DELINQUENT else CustomerBehaviorClass.GOLD_COMMITTED
                    "ملتزم" -> if (cust.isCreditBlocked) CustomerBehaviorClass.DELINQUENT else CustomerBehaviorClass.REGULAR_COMMITTED
                    else -> autoBehavior
                }

                val purchaseRatioPercent = if (goldThreshold > 0.0) {
                    ((totalPurchased / goldThreshold) * 100.0).coerceIn(0.0, 100.0)
                } else 0.0
                var rawScore = (compliancePercent * compWeight) + (purchaseRatioPercent * purchWeight)
                if (!isZeroOrPrepaid && overdueList.isNotEmpty()) rawScore -= (overdueList.size * 12).coerceAtMost(35)
                if (cust.isCreditBlocked) rawScore -= 25
                if (behaviorClass == CustomerBehaviorClass.STOPPED) rawScore -= 15
                if (behaviorClass == CustomerBehaviorClass.REGULAR_COMMITTED && compliancePercent < rules.regularMinCompliancePercent) {
                    rawScore -= 10
                }
                val ratingScore = if (isZeroOrPrepaid && !cust.isCreditBlocked && behaviorClass != CustomerBehaviorClass.DELINQUENT) {
                    100
                } else {
                    rawScore.toInt().coerceIn(0, 100)
                }
                val autoStars = when {
                    cust.isCreditBlocked -> 1
                    isZeroOrPrepaid && (behaviorClass == CustomerBehaviorClass.REGULAR_COMMITTED || behaviorClass == CustomerBehaviorClass.GOLD_COMMITTED) -> 5
                    ratingScore >= 85 && behaviorClass == CustomerBehaviorClass.GOLD_COMMITTED -> 5
                    ratingScore >= 78 -> 4
                    ratingScore >= 58 -> 3
                    ratingScore >= 38 -> 2
                    else -> 1
                }
                val isManualRating = cust.manualRatingStars in 1..5
                val ratingStars = if (isManualRating) cust.manualRatingStars else autoStars

                CustomerAnalytics(
                    customer = cust,
                    behaviorClass = behaviorClass,
                    ratingStars = ratingStars,
                    ratingScore = ratingScore,
                    isManualRating = isManualRating,
                    isManualTier = isManualTier,
                    totalPurchased = totalPurchased,
                    totalPaid = totalPaid,
                    compliancePercent = compliancePercent,
                    overdueCount = overdueList.size,
                    upcomingDueCount = upcomingList.size,
                    nearestDueDate = nearestDue?.dueDate,
                    nearestDueAmount = nearestDue?.amount ?: 0.0,
                    maxOverdueDays = maxOverdueDays
                )
            }
        }

        fun computeProductMovements(
            products: List<Product>,
            transactions: List<Transaction>,
            lots: List<InventoryLot> = emptyList()
        ): List<ProductMovementSummary> {
            return products.map { prod ->
                val prodTxs = transactions.filter { it.productId == prod.id }
                val purchased = prodTxs.filter { it.type == "purchase" }.sumOf { it.quantity }
                val sold = prodTxs.filter { it.type == "sale" }.sumOf { it.quantity }
                val returned = prodTxs.filter { it.type == "return" }.sumOf { it.quantity }
                val supRet = prodTxs.filter { it.type == "supplier_return" }.sumOf { it.quantity }
                val salesAmt = prodTxs.filter { it.type == "sale" }.sumOf { it.amount }
                val retAmt = prodTxs.filter { it.type == "return" }.sumOf { it.amount }
                val cogsAmt = prodTxs.filter { it.type == "sale" }.sumOf {
                    if (it.unitCost > 0.0) it.unitCost * it.quantity else (it.amount - it.profit + it.loss)
                } - prodTxs.filter { it.type == "return" }.sumOf {
                    if (it.unitCost > 0.0) it.unitCost * it.quantity else (it.amount - it.profit + it.loss)
                }
                val prodActiveLots = lots.filter { it.productId == prod.id && it.remainingQty > 0 }
                val stockVal = if (prodActiveLots.isNotEmpty()) {
                    prodActiveLots.sumOf { it.remainingQty * it.unitCost }
                } else {
                    prod.quantityCar * prod.costPrice
                }
                val netProfit = prodTxs.filter { it.type == "sale" }.sumOf { it.profit - it.loss } -
                    prodTxs.filter { it.type == "return" }.sumOf { it.profit - it.loss }
                ProductMovementSummary(
                    product = prod,
                    purchasedQty = purchased,
                    soldQty = sold,
                    returnedQty = returned,
                    supplierReturnQty = supRet,
                    salesAmount = (salesAmt - retAmt).coerceAtLeast(0.0),
                    cogsAmount = cogsAmt.coerceAtLeast(0.0),
                    stockValuation = stockVal.coerceAtLeast(0.0),
                    netProfit = netProfit
                )
            }
        }

        fun computeCustomerProductDrawings(
            customerId: Long,
            transactions: List<Transaction>
        ): List<CustomerProductDrawing> {
            val custTxs = transactions.filter {
                it.partyId == customerId && (it.type == "sale" || it.type == "return")
            }
            return custTxs
                .groupBy { it.productName ?: "صنف" }
                .map { (prodName, list) ->
                    val soldQty = list.filter { it.type == "sale" }.sumOf { it.quantity }
                    val retQty = list.filter { it.type == "return" }.sumOf { it.quantity }
                    val soldAmt = list.filter { it.type == "sale" }.sumOf { it.amount }
                    val retAmt = list.filter { it.type == "return" }.sumOf { it.amount }
                    CustomerProductDrawing(
                        productName = prodName,
                        soldQty = soldQty,
                        returnedQty = retQty,
                        netQty = soldQty - retQty,
                        netAmount = soldAmt - retAmt
                    )
                }
                .sortedByDescending { it.netAmount }
        }

        fun computeTrialBalance(
            customers: List<Customer>,
            suppliers: List<Supplier>,
            products: List<Product>,
            lots: List<InventoryLot>,
            transactions: List<Transaction>
        ): TrialBalanceSummary {
            val cashSales = transactions.filter {
                it.type == "sale" && it.paymentMethod != "آجل" && it.paymentMethod != "Credit"
            }.sumOf { it.amount }
            val receipts = transactions.filter { it.type == "payment" }.sumOf { it.amount }
            val cashSupReturn = transactions.filter {
                it.type == "supplier_return" && it.partyId == 0L
            }.sumOf { it.amount }
            val cashPurchases = transactions.filter {
                it.type == "purchase" && it.paymentMethod != "آجل" && it.paymentMethod != "Credit"
            }.sumOf { it.amount }
            val supplierPayments = transactions.filter { it.type == "supplier_payment" }.sumOf { it.amount }
            val cashReturns = transactions.filter {
                it.type == "return" && it.partyId == 0L
            }.sumOf { it.amount }
            val disbursements = transactions.filter { it.type == "disbursement" }.sumOf { it.amount }

            val netCash = (cashSales + receipts + cashSupReturn) - (cashPurchases + supplierPayments + cashReturns + disbursements)
            val receivables = customers.filter { it.balance > 0.005 }.sumOf { it.balance }
            val customerAdvances = customers.filter { it.balance < -0.005 }.sumOf { kotlin.math.abs(it.balance) }
            val payables = suppliers.filter { it.balance > 0.005 }.sumOf { it.balance }
            val supplierAdvances = suppliers.filter { it.balance < -0.005 }.sumOf { kotlin.math.abs(it.balance) }

            val inventoryVal = products.sumOf { prod ->
                val prodLots = lots.filter { it.productId == prod.id && it.remainingQty > 0 }
                if (prodLots.isNotEmpty()) prodLots.sumOf { it.remainingQty * it.unitCost }
                else (prod.quantityCar * prod.costPrice)
            }

            val totalSales = transactions.filter { it.type == "sale" }.sumOf { it.amount }
            val totalReturns = transactions.filter { it.type == "return" }.sumOf { it.amount }
            val netSales = (totalSales - totalReturns).coerceAtLeast(0.0)

            val saleCogs = transactions.filter { it.type == "sale" }.sumOf {
                if (it.unitCost > 0.0) it.unitCost * it.quantity else (it.amount - it.profit + it.loss)
            }
            val returnCogs = transactions.filter { it.type == "return" }.sumOf {
                if (it.unitCost > 0.0) it.unitCost * it.quantity else (it.amount - it.profit + it.loss)
            }
            val netCogs = (saleCogs - returnCogs).coerceAtLeast(0.0)
            val operatingExpenses = transactions.filter { it.type == "disbursement" && it.partyId == 0L }.sumOf { it.amount }

            val rows = mutableListOf<TrialBalanceRow>()
            if (netCash >= 0.0) {
                rows += TrialBalanceRow("1101", "الصندوق والنقدية بالبنك", "Cash & Bank Treasury", netCash, 0.0)
            } else {
                rows += TrialBalanceRow("1101", "سحب على المكشوف / عجز صندوق", "Bank Overdraft / Cash Deficit", 0.0, kotlin.math.abs(netCash))
            }
            rows += TrialBalanceRow("1102", "الذمم المدينة (العملاء)", "Accounts Receivable (Customers)", receivables + supplierAdvances, 0.0)
            rows += TrialBalanceRow("1201", "المخزون السلعي (IAS 2)", "Merchandise Inventory (IAS 2)", inventoryVal, 0.0)
            rows += TrialBalanceRow("2101", "الذمم الدائنة (الموردون)", "Accounts Payable (Suppliers)", 0.0, payables + customerAdvances)
            rows += TrialBalanceRow("4101", "صافي إيرادات المبيعات", "Net Sales Revenue", 0.0, netSales)
            rows += TrialBalanceRow("5101", "تكلفة البضاعة المباعة (COGS)", "Cost of Goods Sold (COGS)", netCogs, 0.0)
            rows += TrialBalanceRow("5201", "المصروفات التشغيلية والإدارية", "Operating Expenses", operatingExpenses, 0.0)

            val rawDebitSum = rows.sumOf { it.debit }
            val rawCreditSum = rows.sumOf { it.credit }
            val equityDiff = rawDebitSum - rawCreditSum
            if (equityDiff >= 0.0) {
                rows += TrialBalanceRow("3101", "رأس المال والأرباح المحتجزة (الافتتاحي)", "Opening Capital & Retained Equity", 0.0, equityDiff)
            } else {
                rows += TrialBalanceRow("3101", "تسوية رأس المال / مسحوبات", "Capital Adjustment / Drawings", kotlin.math.abs(equityDiff), 0.0)
            }

            val finalDebit = rows.sumOf { it.debit }
            val finalCredit = rows.sumOf { it.credit }
            val netIncome = (netSales - netCogs) - operatingExpenses

            return TrialBalanceSummary(
                rows = rows,
                totalDebit = finalDebit,
                totalCredit = finalCredit,
                netIncome = netIncome,
                inventoryValuation = inventoryVal
            )
        }
    }
}
