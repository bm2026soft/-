package com.bmsoft.mandooblite.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.mandooblite.InvoiceLineRequest
import com.bmsoft.mandooblite.MainViewModel
import com.bmsoft.mandooblite.data.AppLanguage
import com.bmsoft.mandooblite.data.AppPermission
import com.bmsoft.mandooblite.data.Customer
import com.bmsoft.mandooblite.data.InventoryLot
import com.bmsoft.mandooblite.data.InventoryValuationMethod
import com.bmsoft.mandooblite.data.Product
import com.bmsoft.mandooblite.data.hasPermission
import com.bmsoft.mandooblite.ui.components.PdfPreviewDialog
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.theme.BrandAmber
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.utils.OfficialInvoicePdfLine
import com.bmsoft.mandooblite.utils.PdfHelper
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import java.io.File
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SavedInvoicePdfSnapshot(
    val invoiceNumber: String,
    val invoiceType: String,
    val partyName: String,
    val partyPhone: String,
    val partyAddress: String,
    val paymentMethod: String,
    val dateMillis: Long,
    val dueDateMillis: Long?,
    val currency: String,
    val notes: String,
    val lines: List<OfficialInvoicePdfLine>,
    val subTotal: Double,
    val totalDiscount: Double,
    val totalTax: Double,
    val grandTotal: Double,
    val paidAmount: Double,
    val totalProfit: Double
)

private data class PosCartLine(
    val product: Product,
    val quantity: Int,
    val priceTier: String,
    val unitPrice: Double,
    val estimatedCost: Double
) {
    val lineTotal: Double get() = unitPrice * quantity
    val lineRawProfit: Double get() = lineTotal - estimatedCost
}

private fun estimateCostByMethod(
    product: Product,
    qty: Int,
    lots: List<InventoryLot>,
    method: InventoryValuationMethod
): Double {
    if (method == InventoryValuationMethod.WEIGHTED_AVERAGE) {
        return product.costPrice * qty
    }
    val prodLots = lots.filter { it.productId == product.id && it.remainingQty > 0 }
    val ordered = if (method == InventoryValuationMethod.FEFO) {
        prodLots.sortedWith(
            compareBy<InventoryLot> { it.expiryDate == null }
                .thenBy { it.expiryDate ?: Long.MAX_VALUE }
                .thenBy { it.purchaseDate }
        )
    } else {
        prodLots.sortedWith(compareBy<InventoryLot> { it.purchaseDate }.thenBy { it.id })
    }
    var rem = qty
    var sum = 0.0
    for (lot in ordered) {
        if (rem <= 0) break
        val take = minOf(rem, lot.remainingQty)
        sum += take * lot.unitCost
        rem -= take
    }
    if (rem > 0) sum += rem * product.costPrice
    return sum
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceScreen(
    vm: MainViewModel,
    initialMode: String = "sale",
    onNavigateBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val customers by vm.customers.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val lots by vm.inventoryLots.collectAsStateWithLifecycle()
    val repProfile by vm.repProfile.collectAsStateWithLifecycle()
    val salesGuards by vm.salesGuards.collectAsStateWithLifecycle()
    val appSettings by vm.appSettings.collectAsStateWithLifecycle()
    val appearance by vm.appearance.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val hasAdminAccount by vm.hasAdminAccount.collectAsStateWithLifecycle()

    val isEnglish = appearance.language == AppLanguage.ENGLISH
    val canCreateSales = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.CREATE_SALES) == true)

    BackHandler(enabled = onNavigateBack != null) {
        onNavigateBack?.invoke()
    }

    var transactionType by remember { mutableStateOf(if (initialMode == "return") "return" else "sale") }
    LaunchedEffect(initialMode) {
        transactionType = if (initialMode == "return") "return" else "sale"
    }

    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var useWalkInCustomer by remember { mutableStateOf(true) }
    var walkInCustomerName by remember { mutableStateOf("عميل نقدي مباشر") }
    var paymentMethod by remember { mutableStateOf("نقدي") }
    var currency by remember(repProfile.defaultCurrency) { mutableStateOf(repProfile.defaultCurrency) }

    // Smart AutoComplete Search & Price Tier
    var productSearchQuery by remember { mutableStateOf("") }
    var defaultPriceTier by remember { mutableStateOf("تجزئة") }
    val cartLines = remember { mutableStateListOf<PosCartLine>() }

    // BottomSheet Advanced Options
    var showAdvancedSheet by remember { mutableStateOf(false) }
    var invoiceDiscountStr by remember { mutableStateOf("") }
    var taxRateStr by remember(appSettings.enableTax, appSettings.defaultTaxRate) {
        mutableStateOf(if (appSettings.enableTax) appSettings.defaultTaxRate else "0")
    }
    var notes by remember { mutableStateOf("") }
    var invoiceDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var dueDate by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }

    var pendingWarnings by remember { mutableStateOf<List<String>>(emptyList()) }
    var showWarningDialog by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var lastSavedSnapshot by remember { mutableStateOf<SavedInvoicePdfSnapshot?>(null) }
    var previewInvoiceFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }

    LaunchedEffect(paymentMethod, transactionType) {
        if (transactionType == "sale" && paymentMethod == "آجل") {
            useWalkInCustomer = false
        }
    }

    fun priceForTier(product: Product, tier: String): Double = when (tier) {
        "جملة" -> product.priceWholesale.takeIf { it > 0 } ?: product.priceRetail
        "خاص" -> product.priceSpecial.takeIf { it > 0 } ?: product.priceRetail
        else -> product.priceRetail
    }

    fun addOrIncrementProduct(product: Product, tier: String = defaultPriceTier) {
        val idx = cartLines.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val existing = cartLines[idx]
            val newQty = existing.quantity + 1
            val newCost = estimateCostByMethod(product, newQty, lots, salesGuards.valuationMethod)
            cartLines[idx] = existing.copy(quantity = newQty, estimatedCost = newCost)
        } else {
            val unitPrice = priceForTier(product, tier)
            val estCost = estimateCostByMethod(product, 1, lots, salesGuards.valuationMethod)
            cartLines.add(
                PosCartLine(
                    product = product,
                    quantity = 1,
                    priceTier = tier,
                    unitPrice = unitPrice,
                    estimatedCost = estCost
                )
            )
        }
        productSearchQuery = ""
    }

    fun updateLineQuantity(index: Int, newQty: Int) {
        if (index !in cartLines.indices) return
        if (newQty <= 0) {
            cartLines.removeAt(index)
            return
        }
        val line = cartLines[index]
        val newCost = estimateCostByMethod(line.product, newQty, lots, salesGuards.valuationMethod)
        cartLines[index] = line.copy(quantity = newQty, estimatedCost = newCost)
    }

    val searchSuggestions = remember(products, productSearchQuery) {
        val q = productSearchQuery.trim()
        if (q.isEmpty()) emptyList()
        else products.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.barcode.contains(q, ignoreCase = true)
        }.take(6)
    }

    val subTotal = cartLines.sumOf { it.lineTotal }
    val invoiceDiscount = (invoiceDiscountStr.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subTotal)
    val netBeforeTax = (subTotal - invoiceDiscount).coerceAtLeast(0.0)
    val taxPercent = (taxRateStr.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0)
    val totalTax = (netBeforeTax * taxPercent) / 100.0
    val grandTotal = (netBeforeTax + totalTax).coerceAtLeast(0.0)
    val totalEstCost = cartLines.sumOf { it.estimatedCost }
    val rawProfit = netBeforeTax - totalEstCost
    val totalProfit = rawProfit.coerceAtLeast(0.0)

    val effectivePartyId = if (useWalkInCustomer && (transactionType == "return" || paymentMethod != "آجل")) {
        0L
    } else {
        selectedCustomer?.id ?: -1L
    }
    val effectivePartyName = if (useWalkInCustomer) {
        walkInCustomerName.trim().ifBlank { "عميل نقدي مباشر" }
    } else {
        selectedCustomer?.name.orEmpty()
    }
    val hasValidParty = effectivePartyId >= 0L && effectivePartyName.isNotBlank()
    val isBlockedForCredit = transactionType == "sale" && paymentMethod == "آجل" && selectedCustomer?.isCreditBlocked == true
    val exceedsCarStock = transactionType == "sale" && cartLines.any {
        !it.product.isService && (it.product.quantityCar <= 0 || it.quantity > it.product.quantityCar)
    }
    val isBelowCost = transactionType == "sale" && cartLines.any { line ->
        val uc = if (line.quantity > 0) line.estimatedCost / line.quantity else line.product.costPrice
        uc > 0.0 && line.unitPrice < uc
    }
    val exceedsCreditLimit = transactionType == "sale" && paymentMethod == "آجل" &&
        selectedCustomer != null && selectedCustomer!!.creditLimit > 0.0 &&
        (selectedCustomer!!.balance + grandTotal) > selectedCustomer!!.creditLimit
    val lockedByStrictPricing = salesGuards.enforceCatalogPricing && transactionType == "sale" && isBelowCost

    fun resetInvoiceForm() {
        cartLines.clear()
        invoiceDiscountStr = ""
        notes = ""
        dueDate = null
        productSearchQuery = ""
    }

    fun buildSnapshot(docIdLabel: String): SavedInvoicePdfSnapshot {
        val isCashPaid = transactionType == "sale" && paymentMethod != "آجل" && paymentMethod != "Credit"
        return SavedInvoicePdfSnapshot(
            invoiceNumber = docIdLabel,
            invoiceType = if (transactionType == "sale") "sale" else "sale_return",
            partyName = effectivePartyName,
            partyPhone = selectedCustomer?.phone ?: "",
            partyAddress = selectedCustomer?.address ?: "",
            paymentMethod = if (transactionType == "sale") paymentMethod else "مرتجع",
            dateMillis = invoiceDate,
            dueDateMillis = if (transactionType == "sale" && paymentMethod == "آجل") dueDate else null,
            currency = currency,
            notes = notes.trim(),
            lines = cartLines.map { line ->
                val lineTax = (line.lineTotal * taxPercent) / 100.0
                OfficialInvoicePdfLine(
                    name = line.product.name,
                    unit = line.product.unit,
                    quantity = line.quantity,
                    unitPrice = line.unitPrice,
                    tax = lineTax,
                    lineTotal = line.lineTotal + lineTax
                )
            },
            subTotal = subTotal,
            totalDiscount = invoiceDiscount,
            totalTax = totalTax,
            grandTotal = grandTotal,
            paidAmount = if (isCashPaid) grandTotal else 0.0,
            totalProfit = totalProfit
        )
    }

    fun finalizeInvoice(allowNegativeStock: Boolean = false, allowCreditOverride: Boolean = false) {
        val pendingSnapshot = buildSnapshot(
            if (transactionType == "sale") "INV-${System.currentTimeMillis() % 100000}" else "RET-${System.currentTimeMillis() % 100000}"
        )
        val requests = cartLines.map { line ->
            InvoiceLineRequest(
                productId = line.product.id,
                quantity = line.quantity,
                unitPrice = BigDecimal.valueOf(line.unitPrice)
            )
        }
        vm.createInvoice(
            type = if (transactionType == "sale") "sale" else "sale_return",
            partyId = effectivePartyId.takeIf { it > 0L },
            partyName = effectivePartyName,
            lines = requests,
            invoiceDiscount = BigDecimal.valueOf(invoiceDiscount),
            paymentMethod = if (transactionType == "sale") paymentMethod else "مرتجع",
            dateMillis = invoiceDate,
            dueDate = if (transactionType == "sale" && paymentMethod == "آجل") dueDate else null,
            notes = notes.trim(),
            allowNegativeStock = allowNegativeStock,
            allowCreditOverride = allowCreditOverride,
            taxRateOverridePercent = BigDecimal.valueOf(taxPercent)
        ) { res ->
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                res.onSuccess { createdId ->
                    val prefix = if (transactionType == "sale") "INV" else "RET"
                    lastSavedSnapshot = pendingSnapshot.copy(invoiceNumber = "$prefix-$createdId")
                    successMessage = if (transactionType == "sale") {
                        "تم حفظ الفاتورة وتحديث المخزون والأرباح والهدف بنجاح."
                    } else {
                        "تم حفظ المرتجع وإرجاع الكمية للمخزون بنجاح."
                    }
                    resetInvoiceForm()
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "تعذر حفظ الفاتورة", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (transactionType == "sale") strings.salesInvoice else strings.salesReturn,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("invoice_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.close)
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showAdvancedSheet = true },
                        modifier = Modifier.testTag("pos_open_options_button")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = "خيارات الفاتورة")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            if (canCreateSales) {
                Surface(
                    shadowElevation = 10.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (transactionType == "sale") strings.totalInvoice else strings.totalReturn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", grandTotal)} $currency",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (cartLines.isNotEmpty() && transactionType == "sale") {
                                    Text(
                                        text = if (rawProfit >= 0.0) {
                                            "الربح المتوقع: ${String.format(Locale.US, "%.2f", totalProfit)} $currency"
                                        } else {
                                            "تنبيه: السعر أقل من التكلفة"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rawProfit >= 0.0) BrandGreen else BrandRed,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { showAdvancedSheet = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(52.dp).testTag("pos_options_chip")
                                ) {
                                    Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Button(
                                    onClick = {
                                        if (!hasValidParty || cartLines.isEmpty() || isBlockedForCredit || lockedByStrictPricing) return@Button
                                        if (transactionType == "sale") {
                                            val warnings = buildList {
                                                if (salesGuards.warnBelowCost && isBelowCost) {
                                                    add("توجد أصناف سعر بيعها أقل من التكلفة المعتمدة.")
                                                }
                                                if (salesGuards.warnInsufficientStock && exceedsCarStock) {
                                                    add("الكمية المطلوبة أكبر من الرصيد المتوفر في السيارة.")
                                                }
                                                if (salesGuards.warnCreditLimit && exceedsCreditLimit) {
                                                    add("الفاتورة الآجلة تتجاوز السقف الائتماني المسموح للعميل.")
                                                }
                                            }
                                            if (warnings.isNotEmpty()) {
                                                pendingWarnings = warnings
                                                showWarningDialog = true
                                                return@Button
                                            }
                                        }
                                        finalizeInvoice()
                                    },
                                    enabled = hasValidParty && cartLines.isNotEmpty() && !isBlockedForCredit && !lockedByStrictPricing,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (transactionType == "sale") BrandGreen else BrandAmber
                                    ),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("save_invoice_button")
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (transactionType == "sale") "حفظ الفاتورة" else "حفظ المرتجع",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!canCreateSales) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "ليست لديك صلاحية إنشاء فواتير المبيعات.",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandRed
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Mode & Payment Method Pills
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = transactionType == "sale",
                                        onClick = { transactionType = "sale"; cartLines.clear() },
                                        label = { Text(strings.salesInvoice, fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("mode_sale_chip")
                                    )
                                    FilterChip(
                                        selected = transactionType == "return",
                                        onClick = { transactionType = "return"; cartLines.clear() },
                                        label = { Text(strings.salesReturn, fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandAmber,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("mode_return_chip")
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf("تجزئة", "جملة", "خاص").forEach { tier ->
                                        FilterChip(
                                            selected = defaultPriceTier == tier,
                                            onClick = { defaultPriceTier = tier },
                                            label = { Text(tier, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }

                            if (transactionType == "sale") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        "نقدي" to strings.cash,
                                        "آجل" to strings.credit,
                                        "تحويل بنكي" to strings.transfer
                                    ).forEach { (key, label) ->
                                        FilterChip(
                                            selected = paymentMethod == key,
                                            onClick = { paymentMethod = key },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Clean Customer Selector Bar
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isEnglish) "Customer" else "العميل: ${if (useWalkInCustomer) walkInCustomerName else selectedCustomer?.name ?: "اختر العميل"}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (transactionType == "return" || paymentMethod != "آجل") {
                                        item {
                                            FilterChip(
                                                selected = useWalkInCustomer,
                                                onClick = { useWalkInCustomer = true; selectedCustomer = null },
                                                label = { Text("عميل نقدي مباشر") },
                                                modifier = Modifier.testTag("walkin_customer_chip")
                                            )
                                        }
                                    }
                                    items(customers, key = { it.id }) { cust ->
                                        FilterChip(
                                            selected = !useWalkInCustomer && selectedCustomer?.id == cust.id,
                                            onClick = {
                                                useWalkInCustomer = false
                                                selectedCustomer = cust
                                                currency = cust.currency
                                            },
                                            label = { Text(cust.name) },
                                            leadingIcon = if (cust.isCreditBlocked) {
                                                { Icon(Icons.Filled.Block, contentDescription = null, tint = BrandRed, modifier = Modifier.size(16.dp)) }
                                            } else null
                                        )
                                    }
                                }
                                if (useWalkInCustomer) {
                                    OutlinedTextField(
                                        value = walkInCustomerName,
                                        onValueChange = { walkInCustomerName = it },
                                        label = { Text("اسم العميل النقدي (اختياري)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (isBlockedForCredit) {
                                    Text(
                                        text = "هذا العميل موقوف عن البيع بالآجل حالياً.",
                                        color = BrandRed,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // 3. Smart AutoComplete Search Field + Barcode Scanner
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = productSearchQuery,
                                onValueChange = { productSearchQuery = it },
                                placeholder = { Text("ابحث باسم الصنف أو امسح الباركود للإضافة...") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (productSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { productSearchQuery = "" }) {
                                                Icon(Icons.Filled.Close, contentDescription = strings.clear)
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                val options = GmsBarcodeScannerOptions.Builder().build()
                                                GmsBarcodeScanning.getClient(context, options).startScan()
                                                    .addOnSuccessListener { barcode ->
                                                        val matched = products.find { it.barcode == barcode.rawValue }
                                                        if (matched != null) {
                                                            addOrIncrementProduct(matched)
                                                        } else {
                                                            Toast.makeText(context, "الصنف غير مسجل", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                    .addOnFailureListener {
                                                        Toast.makeText(context, "تعذر تشغيل الماسح", Toast.LENGTH_SHORT).show()
                                                    }
                                            },
                                            modifier = Modifier.testTag("invoice_barcode_scan_button")
                                        ) {
                                            Icon(Icons.Filled.QrCodeScanner, contentDescription = "مسح الباركود", tint = BrandGold)
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pos_product_autocomplete_input")
                            )

                            // AutoComplete Dropdown Results
                            if (searchSuggestions.isNotEmpty()) {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    elevation = CardDefaults.cardElevation(4.dp)
                                ) {
                                    Column {
                                        searchSuggestions.forEachIndexed { idx, prod ->
                                            val pPrice = priceForTier(prod, defaultPriceTier)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { addOrIncrementProduct(prod) }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(prod.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(
                                                        text = "متوفر بالسيارة: ${prod.quantityCar} ${prod.unit}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (prod.quantityCar <= prod.minQuantityCar) BrandRed else BrandGreen
                                                    )
                                                }
                                                Text(
                                                    text = "${String.format(Locale.US, "%.2f", pPrice)} $currency",
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            if (idx < searchSuggestions.lastIndex) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                            }
                                        }
                                    }
                                }
                            } else if (productSearchQuery.isBlank() && products.isNotEmpty()) {
                                // Fast one-tap shelf for top products
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(products.take(15), key = { it.id }) { prod ->
                                        FilterChip(
                                            selected = cartLines.any { it.product.id == prod.id },
                                            onClick = { addOrIncrementProduct(prod) },
                                            label = { Text("${prod.name} (${prod.quantityCar})") }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Clean Cart List with Swipe-to-Delete
                    if (cartLines.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "السلة فارغة حالياً",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "ابحث عن أي صنف بالأعلى أو امسح الباركود لإضافته فوراً، واسحب أي سطر للحذف.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = cartLines,
                            key = { _, item -> item.product.id }
                        ) { index, line ->
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                                        cartLines.remove(line)
                                        true
                                    } else false
                                }
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                backgroundContent = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(BrandRed.copy(alpha = 0.88f))
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف الصنف", tint = Color.White)
                                    }
                                }
                            ) {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = line.product.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${String.format(Locale.US, "%.2f", line.unitPrice)} × ${line.quantity} = ${String.format(Locale.US, "%.2f", line.lineTotal)} $currency",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (line.quantity > line.product.quantityCar && transactionType == "sale" && !line.product.isService) {
                                                Text(
                                                    text = "يتجاوز رصيد السيارة (${line.product.quantityCar})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = BrandRed
                                                )
                                            }
                                        }

                                        // Qty +/- Stepper
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { updateLineQuantity(index, line.quantity - 1) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(Icons.Filled.Remove, contentDescription = "إنقاص")
                                            }
                                            Text(
                                                text = "${line.quantity}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp)
                                            )
                                            IconButton(
                                                onClick = { updateLineQuantity(index, line.quantity + 1) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = "زيادة")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active Options Summary Chip if Discount/Tax/DueDate set
                    if (invoiceDiscount > 0.0 || taxPercent > 0.0 || dueDate != null || notes.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showAdvancedSheet = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = buildString {
                                            if (invoiceDiscount > 0.0) append("الخصم: ${String.format(Locale.US, "%.2f", invoiceDiscount)}  ")
                                            if (taxPercent > 0.0) append("الضريبة: $taxPercent%  ")
                                            if (dueDate != null) append("الاستحقاق: ${dateFormat.format(Date(dueDate!!))}")
                                        }.ifBlank { notes },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text("تعديل", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Advanced Options ModalBottomSheet (Discount, Tax, Dates, Notes)
    if (showAdvancedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAdvancedSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "خيارات الفاتورة المتقدمة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = invoiceDiscountStr,
                        onValueChange = { invoiceDiscountStr = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("الخصم ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("pos_discount_input")
                    )
                    OutlinedTextField(
                        value = taxRateStr,
                        onValueChange = { taxRateStr = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("الضريبة (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("pos_tax_input")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("التاريخ: ${dateFormat.format(Date(invoiceDate))}", maxLines = 1)
                    }
                    if (transactionType == "sale" && paymentMethod == "آجل") {
                        OutlinedButton(
                            onClick = { showDueDatePicker = true },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = dueDate?.let { "الاستحقاق: ${dateFormat.format(Date(it))}" } ?: "تاريخ الاستحقاق",
                                maxLines = 1
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات الفاتورة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { showAdvancedSheet = false },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("تطبيق وإغلاق", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = invoiceDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { invoiceDate = it }
                    showDatePicker = false
                }) { Text(strings.ok) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            }
        ) { DatePicker(state = state) }
    }

    if (showDueDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueDate ?: invoiceDate)
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dueDate = it }
                    showDueDatePicker = false
                }) { Text(strings.ok) }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) { Text(strings.cancel) }
            }
        ) { DatePicker(state = state) }
    }

    if (showWarningDialog) {
        AlertDialog(
            onDismissRequest = { showWarningDialog = false },
            title = { Text("تنبيه قبل الحفظ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pendingWarnings.forEach { w -> Text("• $w", color = BrandRed) }
                    Spacer(Modifier.height(4.dp))
                    Text("هل تريد المتابعة وحفظ الفاتورة؟", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWarningDialog = false }) { Text(strings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWarningDialog = false
                        finalizeInvoice(allowNegativeStock = true, allowCreditOverride = true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGold),
                    modifier = Modifier.testTag("confirm_sale_override_button")
                ) { Text("حفظ على أي حال", color = Color.Black, fontWeight = FontWeight.Bold) }
            }
        )
    }

    // Post-Save Choice: Customer Copy PDF vs Management Copy PDF
    successMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { successMessage = null },
            title = { Text("تم الحفظ بنجاح") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(msg)
                    lastSavedSnapshot?.let { snap ->
                        OutlinedButton(
                            onClick = {
                                val file = PdfHelper.generateOfficialInvoicePdf(
                                    context = context,
                                    invoiceNumber = snap.invoiceNumber,
                                    invoiceType = snap.invoiceType,
                                    partyName = snap.partyName,
                                    partyPhone = snap.partyPhone,
                                    partyAddress = snap.partyAddress,
                                    paymentMethod = snap.paymentMethod,
                                    dateMillis = snap.dateMillis,
                                    dueDateMillis = snap.dueDateMillis,
                                    currency = snap.currency,
                                    notes = snap.notes,
                                    lines = snap.lines,
                                    subTotal = snap.subTotal,
                                    totalDiscount = snap.totalDiscount,
                                    totalTax = snap.totalTax,
                                    paidAmount = snap.paidAmount,
                                    grandTotal = snap.grandTotal,
                                    valuationMethod = salesGuards.valuationMethod,
                                    repProfile = repProfile,
                                    pdfTheme = appearance.pdfTheme,
                                    isManagementCopy = false
                                )
                                successMessage = null
                                previewInvoiceFile = file to "نسخة العميل (${snap.invoiceNumber})"
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("preview_customer_invoice_pdf")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("معاينة نسخة العميل (بدون تكلفة)")
                        }
                        OutlinedButton(
                            onClick = {
                                val file = PdfHelper.generateOfficialInvoicePdf(
                                    context = context,
                                    invoiceNumber = snap.invoiceNumber,
                                    invoiceType = snap.invoiceType,
                                    partyName = snap.partyName,
                                    partyPhone = snap.partyPhone,
                                    partyAddress = snap.partyAddress,
                                    paymentMethod = snap.paymentMethod,
                                    dateMillis = snap.dateMillis,
                                    dueDateMillis = snap.dueDateMillis,
                                    currency = snap.currency,
                                    notes = snap.notes,
                                    lines = snap.lines,
                                    subTotal = snap.subTotal,
                                    totalDiscount = snap.totalDiscount,
                                    totalTax = snap.totalTax,
                                    paidAmount = snap.paidAmount,
                                    grandTotal = snap.grandTotal,
                                    valuationMethod = salesGuards.valuationMethod,
                                    repProfile = repProfile,
                                    pdfTheme = appearance.pdfTheme,
                                    isManagementCopy = true,
                                    managementProfit = snap.totalProfit
                                )
                                successMessage = null
                                previewInvoiceFile = file to "نسخة الإدارة (${snap.invoiceNumber})"
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("preview_management_invoice_pdf")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = BrandGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("معاينة نسخة الإدارة (مع الربح والقيد)")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { successMessage = null }) { Text("إغلاق") }
            }
        )
    }

    previewInvoiceFile?.let { (file, title) ->
        PdfPreviewDialog(
            file = file,
            title = title,
            onDismiss = { previewInvoiceFile = null }
        )
    }
}
