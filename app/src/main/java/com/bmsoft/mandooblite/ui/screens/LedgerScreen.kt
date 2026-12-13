package com.bmsoft.mandooblite.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.mandooblite.MainViewModel
import com.bmsoft.mandooblite.data.MandoobRepository
import com.bmsoft.mandooblite.data.Transaction
import com.bmsoft.mandooblite.ui.components.AdvancedFilterState
import com.bmsoft.mandooblite.ui.components.CompactSearchFilterBar
import com.bmsoft.mandooblite.ui.components.PdfPreviewDialog
import com.bmsoft.mandooblite.ui.components.StatementTableHeader
import com.bmsoft.mandooblite.ui.components.isDateInFilter
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.theme.BrandAmber
import com.bmsoft.mandooblite.ui.theme.BrandBlue
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.utils.OfficialInvoicePdfLine
import com.bmsoft.mandooblite.utils.PdfHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    vm: MainViewModel,
    initialFilter: String = "all",
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val salesGuards by vm.salesGuards.collectAsStateWithLifecycle()
    val repProfile by vm.repProfile.collectAsStateWithLifecycle()
    val appearance by vm.appearance.collectAsStateWithLifecycle()

    BackHandler {
        onNavigateBack()
    }

    var filterMode by remember { mutableStateOf(initialFilter) }
    LaunchedEffect(initialFilter) {
        filterMode = initialFilter
    }

    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var filterState by remember(repProfile.defaultCurrency) {
        mutableStateOf(AdvancedFilterState(selectedCurrency = repProfile.defaultCurrency))
    }

    var txToEdit by remember { mutableStateOf<Transaction?>(null) }
    var txToDelete by remember { mutableStateOf<Transaction?>(null) }
    var addLineTargetTx by remember { mutableStateOf<Transaction?>(null) }
    var returnPurchaseGroup by remember { mutableStateOf<List<Transaction>?>(null) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val allPurchaseGroups = remember(transactions) {
        transactions.filter { it.type == "purchase" }
            .groupBy { it.invoiceGroupId.ifBlank { it.voucherNumber.ifBlank { "#${it.id}" } } }
    }

    val screenTitle = when (filterMode) {
        "credit_sales" -> "سجل المبيعات الآجلة"
        "cash_sales" -> "سجل المبيعات النقدية"
        "purchases" -> "سجل فواتير المشتريات"
        "returns" -> "سجل المرتجعات"
        "payment" -> "سجل التسديدات (القبض)"
        "disbursement" -> "سجل الصرف والمصاريف"
        else -> "سجل العمليات الشامل"
    }

    val filteredRows = remember(transactions, filterMode, searchQuery, filterState) {
        val q = searchQuery.trim()
        val matched = transactions.filter { tx ->
            val matchesMode = when (filterMode) {
                "credit_sales" -> tx.type == "sale" && (tx.paymentMethod == "آجل" || tx.paymentMethod == "Credit")
                "cash_sales" -> tx.type == "sale" && tx.paymentMethod != "آجل" && tx.paymentMethod != "Credit"
                "purchases" -> tx.type == "purchase"
                "returns" -> tx.type == "return" || tx.type == "supplier_return"
                "payment" -> tx.type == "payment"
                "disbursement" -> tx.type == "disbursement"
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                tx.partyName.contains(q, ignoreCase = true) ||
                (tx.productName?.contains(q, ignoreCase = true) == true) ||
                tx.notes.contains(q, ignoreCase = true) ||
                tx.voucherNumber.contains(q, ignoreCase = true)
            val matchesDate = isDateInFilter(tx.date, filterState)
            matchesMode && matchesQuery && matchesDate
        }
        // Compute chronological running balance
        val chrono = matched.sortedWith(compareBy<Transaction> { it.date }.thenBy { it.id })
        var running = 0.0
        val withBalance = chrono.map { tx ->
            when (tx.type) {
                "sale", "payment", "supplier_return" -> running += tx.amount
                "disbursement", "return", "purchase", "supplier_payment" -> running -= tx.amount
            }
            tx to running
        }
        withBalance.reversed()
    }

    val totalAmount = filteredRows.sumOf { it.first.amount }
    val dateFormat = remember { SimpleDateFormat("yy/MM/dd", Locale.US) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(screenTitle, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("ledger_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.close, tint = Color.White)
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showSearch = !showSearch },
                        modifier = Modifier.testTag("ledger_search_toggle")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "بحث", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            val file = PdfHelper.generateLedgerReportPdf(
                                context = context,
                                reportTitle = screenTitle,
                                rows = filteredRows,
                                repProfile = repProfile,
                                pdfTheme = appearance.pdfTheme
                            )
                            previewFile = file to screenTitle
                        },
                        modifier = Modifier.testTag("ledger_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.exportPdf, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxSize()
            ) {
                CompactSearchFilterBar(
                    visible = showSearch,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    searchPlaceholder = "ابحث بالعميل أو الصنف أو رقم السند...",
                    filterState = filterState,
                    onFilterStateChange = { filterState = it }
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf(
                        "all" to strings.filterAll,
                        "credit_sales" to "المبيعات الآجلة",
                        "cash_sales" to "المبيعات النقدية",
                        "purchases" to "المشتريات",
                        "returns" to "المرتجعات",
                        "payment" to strings.receiptVoucher,
                        "disbursement" to strings.paymentVoucher
                    )
                    items(tabs) { (key, label) ->
                        FilterChip(
                            selected = filterMode == key,
                            onClick = { filterMode = key },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "عدد الحركات: ${filteredRows.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "الإجمالي: ${String.format(Locale.US, "%.2f", totalAmount)} ${repProfile.defaultCurrency}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                StatementTableHeader(
                    col1 = "التاريخ",
                    col2 = "البيان",
                    col3 = "الحركة",
                    col4 = "الرصيد"
                )

                if (filteredRows.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "لا توجد حركات مطابقة في هذا النطاق",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredRows, key = { it.first.id }) { (tx, runningBal) ->
                            var menuExpanded by remember { mutableStateOf(false) }
                            val typeLabel = when (tx.type) {
                                "sale" -> "بيع (${tx.paymentMethod})"
                                "payment" -> "سند قبض"
                                "disbursement" -> "سند صرف"
                                "return" -> "مرتجع مبيعات"
                                "purchase" -> "شراء (${tx.paymentMethod})"
                                "supplier_payment" -> "سداد لمورد"
                                "supplier_return" -> "مرتجع مشتريات"
                                else -> tx.type
                            }
                            val moveColor = when (tx.type) {
                                "sale" -> if (tx.paymentMethod == "آجل" || tx.paymentMethod == "Credit") BrandBlue else BrandGreen
                                "payment", "supplier_return" -> BrandGreen
                                "disbursement", "return", "purchase", "supplier_payment" -> BrandRed
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            val detailText = buildString {
                                append("$typeLabel • ${tx.partyName}")
                                if (!tx.productName.isNullOrBlank()) append(" (${tx.productName} ×${tx.quantity})")
                                if (tx.voucherNumber.isNotBlank()) append(" [${tx.voucherNumber}]")
                                if (tx.notes.isNotBlank()) append(" - ${tx.notes}")
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { menuExpanded = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("ledger_row_${tx.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dateFormat.format(Date(tx.date)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(0.22f)
                                )
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(0.36f)
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2f", tx.amount),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = moveColor,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.19f)
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2f", runningBal),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (runningBal >= 0) MaterialTheme.colorScheme.primary else BrandAmber,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.23f)
                                )
                                Box {
                                    IconButton(
                                        onClick = { menuExpanded = true },
                                        modifier = Modifier.width(42.dp).testTag("ledger_row_menu_${tx.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MoreVert,
                                            contentDescription = "خيارات",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("معاينة / طباعة PDF") },
                                            onClick = {
                                                menuExpanded = false
                                                val file = when (tx.type) {
                                                    "payment", "disbursement", "supplier_payment" -> {
                                                        PdfHelper.generateVoucherPdf(context, tx, repProfile, appearance.pdfTheme)
                                                    }
                                                    "sale", "return", "purchase" -> {
                                                        val groupLines = when {
                                                            tx.invoiceGroupId.isNotBlank() -> transactions.filter { it.invoiceGroupId == tx.invoiceGroupId }
                                                            tx.voucherNumber.isNotBlank() -> transactions.filter { it.voucherNumber == tx.voucherNumber && it.type == tx.type }
                                                            else -> listOf(tx)
                                                        }.ifEmpty { listOf(tx) }
                                                        val cust = if (tx.type != "purchase") customers.find { it.id == tx.partyId } else null
                                                        val sup = if (tx.type == "purchase") suppliers.find { it.id == tx.partyId } else null
                                                        val totalAmt = groupLines.sumOf { kotlin.math.abs(it.amount) }
                                                        val isCash = tx.paymentMethod != "آجل" && tx.paymentMethod != "Credit"
                                                        val pdfType = when (tx.type) {
                                                            "return" -> "sale_return"
                                                            "purchase" -> "purchase"
                                                            else -> "sale"
                                                        }
                                                        val invRef = tx.voucherNumber.ifBlank { tx.invoiceGroupId.ifBlank { "DOC-${tx.id}" } }
                                                        PdfHelper.generateOfficialInvoicePdf(
                                                            context = context,
                                                            invoiceNumber = invRef,
                                                            invoiceType = pdfType,
                                                            partyName = tx.partyName,
                                                            partyPhone = cust?.phone ?: sup?.phone ?: "",
                                                            partyAddress = cust?.address ?: "",
                                                            paymentMethod = tx.paymentMethod,
                                                            dateMillis = tx.date,
                                                            dueDateMillis = tx.dueDate,
                                                            currency = tx.currency,
                                                            notes = tx.notes,
                                                            lines = groupLines.map { line ->
                                                                val q = line.quantity.coerceAtLeast(1)
                                                                val pUnit = products.find { it.id == line.productId }?.unit ?: ""
                                                                OfficialInvoicePdfLine(
                                                                    name = line.productName ?: "صنف",
                                                                    unit = pUnit,
                                                                    quantity = q,
                                                                    unitPrice = kotlin.math.abs(line.amount) / q,
                                                                    lineTotal = kotlin.math.abs(line.amount)
                                                                )
                                                            },
                                                            subTotal = totalAmt,
                                                            paidAmount = if (isCash) totalAmt else 0.0,
                                                            grandTotal = totalAmt,
                                                            valuationMethod = salesGuards.valuationMethod,
                                                            repProfile = repProfile,
                                                            pdfTheme = appearance.pdfTheme
                                                        )
                                                    }
                                                    else -> {
                                                        PdfHelper.generateLedgerReportPdf(
                                                            context,
                                                            "$typeLabel - ${tx.partyName}",
                                                            listOf(tx to runningBal),
                                                            repProfile,
                                                            appearance.pdfTheme
                                                        )
                                                    }
                                                }
                                                previewFile = file to "$typeLabel • ${tx.partyName}"
                                            }
                                        )
                                        if (tx.type == "sale" || tx.type == "purchase") {
                                            DropdownMenuItem(
                                                text = { Text("إضافة صنف لهذه الفاتورة") },
                                                onClick = {
                                                    menuExpanded = false
                                                    addLineTargetTx = tx
                                                }
                                            )
                                        }
                                        if (tx.type == "purchase") {
                                            DropdownMenuItem(
                                                text = { Text("مرتجع كامل / جزئي للفاتورة") },
                                                onClick = {
                                                    menuExpanded = false
                                                    val key = tx.invoiceGroupId.ifBlank { tx.voucherNumber.ifBlank { "#${tx.id}" } }
                                                    returnPurchaseGroup = allPurchaseGroups[key] ?: listOf(tx)
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("تعديل القيد") },
                                            onClick = {
                                                menuExpanded = false
                                                txToEdit = tx
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("حذف وعكس القيد", color = BrandRed) },
                                            onClick = {
                                                menuExpanded = false
                                                txToDelete = tx
                                            }
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }

    addLineTargetTx?.let { anchor ->
        AddPurchaseLineToInvoiceDialog(
            anchorTx = anchor,
            products = products,
            onDismiss = { addLineTargetTx = null },
            onAdd = { prod, qty, amt, exp, nts ->
                vm.addLineToExistingInvoice(anchor, prod, qty, amt, exp, nts)
                addLineTargetTx = null
            }
        )
    }

    returnPurchaseGroup?.let { group ->
        PurchaseReturnDialog(
            allPurchaseGroups = allPurchaseGroups,
            initialGroup = group,
            onDismiss = { returnPurchaseGroup = null },
            onConfirmReturn = { lines, qtyMap, notes ->
                vm.processPurchaseReturnLines(lines, qtyMap, notes)
                returnPurchaseGroup = null
            }
        )
    }

    txToEdit?.let { target ->
        EditTransactionDialog(
            tx = target,
            onDismiss = { txToEdit = null },
            onSave = { updated ->
                vm.updateTransaction(target, updated)
                txToEdit = null
            }
        )
    }

    txToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { txToDelete = null },
            title = { Text("تأكيد حذف وعكس القيد") },
            text = { Text("سيتم حذف هذه الحركة وعكس أثرها بالكامل على العميل والمخزون والتقارير. هل تريد المتابعة؟") },
            dismissButton = {
                TextButton(onClick = { txToDelete = null }) { Text(strings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteTransaction(target)
                        txToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) {
                    Text("حذف وعكس")
                }
            }
        )
    }

    previewFile?.let { (file, title) ->
        PdfPreviewDialog(
            file = file,
            title = title,
            onDismiss = { previewFile = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionDialog(
    tx: Transaction,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit
) {
    val strings = LocalAppStrings.current
    var amountStr by remember(tx.id) { mutableStateOf(tx.amount.toString()) }
    var qtyStr by remember(tx.id) { mutableStateOf(tx.quantity.toString()) }
    var paymentMethod by remember(tx.id) { mutableStateOf(tx.paymentMethod) }
    var notes by remember(tx.id) { mutableStateOf(tx.notes) }
    var date by remember(tx.id) { mutableStateOf(tx.date) }
    var showDatePicker by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل القيد: ${tx.partyName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("المبلغ (${tx.currency})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_tx_amount_input")
                )
                if (tx.type == "sale" || tx.type == "return" || tx.type == "purchase" || tx.type == "supplier_return") {
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.quantity) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (tx.type == "sale" || tx.type == "payment" || tx.type == "disbursement" || tx.type == "purchase" || tx.type == "supplier_payment") {
                    val methods = if (tx.type == "sale" || tx.type == "purchase") listOf("آجل", "نقدي", "تحويل بنكي") else listOf("نقدي", "تحويل بنكي")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        methods.forEach { method ->
                            FilterChip(
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                label = { Text(method) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("البيان / الملاحظات") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("${strings.dateLabel}: ${dateFormat.format(Date(date))}")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        },
        confirmButton = {
            Button(
                onClick = {
                    val newAmt = amountStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: tx.amount
                    val newQty = qtyStr.toIntOrNull()?.coerceAtLeast(1) ?: tx.quantity
                    val ratio = if (tx.amount > 0.0) newAmt / tx.amount else 1.0
                    onSave(
                        tx.copy(
                            amount = newAmt,
                            quantity = newQty,
                            paymentMethod = paymentMethod,
                            notes = notes.trim(),
                            date = date,
                            profit = (tx.profit * ratio).coerceAtLeast(0.0),
                            loss = (tx.loss * ratio).coerceAtLeast(0.0)
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("save_edited_tx_button")
            ) {
                Text(strings.save)
            }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = date)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { date = it }
                    showDatePicker = false
                }) { Text(strings.ok) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            }
        ) { DatePicker(state = pickerState) }
    }
}
