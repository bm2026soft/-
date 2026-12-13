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
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import com.bmsoft.mandooblite.data.AppPermission
import com.bmsoft.mandooblite.data.Customer
import com.bmsoft.mandooblite.data.MandoobRepository
import com.bmsoft.mandooblite.data.SUPPORTED_CURRENCIES
import com.bmsoft.mandooblite.data.Transaction
import com.bmsoft.mandooblite.data.hasPermission
import com.bmsoft.mandooblite.ui.components.AdvancedFilterState
import com.bmsoft.mandooblite.ui.components.CompactSearchFilterBar
import com.bmsoft.mandooblite.ui.components.PdfPreviewDialog
import com.bmsoft.mandooblite.ui.components.StatementTableHeader
import com.bmsoft.mandooblite.ui.components.isDateInFilter
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.theme.BrandAmber
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.utils.PdfHelper
import com.bmsoft.mandooblite.utils.ShareHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VouchersScreen(
    vm: MainViewModel,
    initialType: String = "all",
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val vouchers by vm.vouchers.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val repProfile by vm.repProfile.collectAsStateWithLifecycle()
    val appearance by vm.appearance.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val hasAdminAccount by vm.hasAdminAccount.collectAsStateWithLifecycle()
    val canManageVouchers = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.MANAGE_VOUCHERS) == true)

    BackHandler {
        onNavigateBack()
    }

    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var filterState by remember(repProfile.defaultCurrency) {
        mutableStateOf(AdvancedFilterState(selectedCurrency = repProfile.defaultCurrency))
    }
    var typeFilter by remember {
        mutableStateOf(if (initialType in listOf("payment", "disbursement")) initialType else "all")
    }
    LaunchedEffect(initialType) {
        typeFilter = if (initialType in listOf("payment", "disbursement")) initialType else "all"
    }

    var showIssueDialog by remember { mutableStateOf(false) }
    var voucherToEdit by remember { mutableStateOf<Transaction?>(null) }
    var voucherToDelete by remember { mutableStateOf<Transaction?>(null) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val filteredRows = remember(vouchers, searchQuery, filterState, typeFilter) {
        val q = searchQuery.trim()
        val list = vouchers.filter { tx ->
            val matchesType = typeFilter == "all" || tx.type == typeFilter
            val matchesQuery = q.isEmpty() ||
                tx.partyName.contains(q, ignoreCase = true) ||
                tx.notes.contains(q, ignoreCase = true) ||
                tx.voucherNumber.contains(q, ignoreCase = true)
            val matchesDate = isDateInFilter(tx.date, filterState)
            matchesType && matchesQuery && matchesDate
        }
        MandoobRepository.calculateCashRunningBalances(list).reversed()
    }

    val totalReceipts = filteredRows.filter { it.first.type == "payment" }.sumOf { it.first.amount }
    val totalDisbursements = filteredRows.filter { it.first.type == "disbursement" }.sumOf { it.first.amount }
    val dateFormat = remember { SimpleDateFormat("yy/MM/dd", Locale.US) }

    val screenTitle = when (typeFilter) {
        "payment" -> "سجل التسديدات (القبض)"
        "disbursement" -> "سجل المصاريف والصرف"
        else -> strings.vouchersTitle
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(screenTitle, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("vouchers_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.close, tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { showSearch = !showSearch }, modifier = Modifier.testTag("vouchers_search_toggle")) {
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
                        modifier = Modifier.testTag("vouchers_print_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.exportPdf, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        },
        floatingActionButton = {
            if (canManageVouchers) {
                FloatingActionButton(
                    onClick = { showIssueDialog = true },
                    containerColor = BrandGold,
                    modifier = Modifier.testTag("issue_voucher_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.issueVoucher, tint = Color.White)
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
            Column(
                modifier = Modifier
                    .widthIn(max = 800.dp)
                    .fillMaxSize()
            ) {
                CompactSearchFilterBar(
                    visible = showSearch,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    searchPlaceholder = "ابحث برقم السند أو اسم الطرف أو البيان...",
                    filterState = filterState,
                    onFilterStateChange = { filterState = it }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = typeFilter == "all",
                        onClick = { typeFilter = "all" },
                        label = { Text(strings.filterAll, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = typeFilter == "payment",
                        onClick = { typeFilter = "payment" },
                        label = { Text(strings.receiptVoucher, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = typeFilter == "disbursement",
                        onClick = { typeFilter = "disbursement" },
                        label = { Text(strings.paymentVoucher, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = BrandGreen.copy(alpha = 0.12f))
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(strings.receiptVoucher, style = MaterialTheme.typography.labelMedium, color = BrandGreen)
                            Text(
                                text = String.format(Locale.US, "%.2f", totalReceipts),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = BrandGreen
                            )
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = BrandAmber.copy(alpha = 0.14f))
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(strings.paymentVoucher, style = MaterialTheme.typography.labelMedium, color = Color(0xFFB45309))
                            Text(
                                text = String.format(Locale.US, "%.2f", totalDisbursements),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309)
                            )
                        }
                    }
                }

                StatementTableHeader("التاريخ", "البيان", "الحركة", "الرصيد")

                if (filteredRows.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "لا توجد سندات مسجلة في هذا النطاق",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(filteredRows, key = { it.first.id }) { (tx, runningCash) ->
                            var menuExpanded by remember { mutableStateOf(false) }
                            val isReceipt = tx.type == "payment"
                            val color = if (isReceipt) BrandGreen else BrandRed
                            val desc = buildString {
                                append(if (isReceipt) strings.receiptVoucher else strings.paymentVoucher)
                                append(" • ${tx.partyName}")
                                append(" (${tx.paymentMethod})")
                                if (tx.voucherNumber.isNotBlank()) append(" [${tx.voucherNumber}]")
                                if (tx.notes.isNotBlank()) append("\n${tx.notes}")
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { menuExpanded = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("voucher_row_${tx.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dateFormat.format(Date(tx.date)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(0.22f)
                                )
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(0.36f)
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2f", tx.amount),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = color,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.19f)
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2f", runningCash),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.23f)
                                )
                                Box {
                                    IconButton(
                                        onClick = { menuExpanded = true },
                                        modifier = Modifier.width(42.dp).testTag("voucher_row_menu_${tx.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MoreVert,
                                            contentDescription = "خيارات السند",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("معاينة / طباعة السند PDF") },
                                            onClick = {
                                                menuExpanded = false
                                                val file = PdfHelper.generateVoucherPdf(context, tx, repProfile, appearance.pdfTheme)
                                                previewFile = file to "${if (isReceipt) strings.receiptVoucher else strings.paymentVoucher} • ${tx.partyName}"
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("تعديل السند") },
                                            onClick = {
                                                menuExpanded = false
                                                voucherToEdit = tx
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("مشاركة واتساب") },
                                            onClick = {
                                                menuExpanded = false
                                                val file = PdfHelper.generateVoucherPdf(context, tx, repProfile, appearance.pdfTheme)
                                                ShareHelper.sharePdfToWhatsApp(context, file, tx.voucherNumber)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("حذف وعكس السند", color = BrandRed) },
                                            onClick = {
                                                menuExpanded = false
                                                voucherToDelete = tx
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

    if (showIssueDialog) {
        IssueVoucherDialog(
            customers = customers,
            defaultCurrency = repProfile.defaultCurrency,
            defaultIsReceipt = typeFilter != "disbursement",
            onDismiss = { showIssueDialog = false },
            onSaveReceipt = { partyId, partyName, amount, date, currency, method, notes ->
                vm.processPayment(partyId, partyName, amount, date, currency, method, notes)
                showIssueDialog = false
            },
            onSaveDisbursement = { partyId, partyName, amount, date, currency, method, notes, affectCustomer ->
                vm.processDisbursement(partyId, partyName, amount, date, currency, method, notes, affectCustomer)
                showIssueDialog = false
            }
        )
    }

    voucherToEdit?.let { target ->
        EditTransactionDialog(
            tx = target,
            onDismiss = { voucherToEdit = null },
            onSave = { updated ->
                vm.updateTransaction(target, updated)
                voucherToEdit = null
            }
        )
    }

    voucherToDelete?.let { targetVoucher ->
        AlertDialog(
            onDismissRequest = { voucherToDelete = null },
            title = { Text("تأكيد حذف وعكس السند") },
            text = { Text("سيتم حذف هذا السند وعكس أثره المحاسبي بالكامل على حساب العميل والتقارير. هل تريد المتابعة؟") },
            dismissButton = {
                TextButton(onClick = { voucherToDelete = null }) { Text(strings.cancel) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteTransaction(targetVoucher)
                        voucherToDelete = null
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
private fun IssueVoucherDialog(
    customers: List<Customer>,
    defaultCurrency: String,
    defaultIsReceipt: Boolean = true,
    onDismiss: () -> Unit,
    onSaveReceipt: (Long, String, Double, Long, String, String, String) -> Unit,
    onSaveDisbursement: (Long, String, Double, Long, String, String, String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var isReceipt by remember { mutableStateOf(defaultIsReceipt) }
    var isGeneralExpense by remember { mutableStateOf(!defaultIsReceipt) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(customers.firstOrNull()) }
    var customPartyName by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("نقدي") }
    var currency by remember { mutableStateOf(defaultCurrency) }
    var showCurrencyMenu by remember { mutableStateOf(false) }
    var date by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.issueVoucher) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isReceipt,
                        onClick = { isReceipt = true; isGeneralExpense = false },
                        label = { Text(strings.receiptVoucher) }
                    )
                    FilterChip(
                        selected = !isReceipt,
                        onClick = { isReceipt = false },
                        label = { Text(strings.paymentVoucher) }
                    )
                }

                if (!isReceipt) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("مصروف تشغيلي عام (وقود/صيانة...)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isGeneralExpense, onCheckedChange = { isGeneralExpense = it })
                    }
                }

                if (isGeneralExpense || customers.isEmpty()) {
                    OutlinedTextField(
                        value = customPartyName,
                        onValueChange = { customPartyName = it },
                        label = { Text(if (isGeneralExpense) "بند المصروف / المستفيد" else "اسم الطرف") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(strings.customerLabel, style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(customers, key = { it.id }) { cust ->
                            FilterChip(
                                selected = selectedCustomer?.id == cust.id,
                                onClick = {
                                    selectedCustomer = cust
                                    currency = cust.currency
                                },
                                label = { Text(cust.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("المبلغ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("voucher_amount_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("نقدي", "تحويل بنكي").forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method) }
                        )
                    }
                }

                Box {
                    OutlinedButton(
                        onClick = { showCurrencyMenu = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${strings.currencyLabel}: $currency")
                    }
                    DropdownMenu(expanded = showCurrencyMenu, onDismissRequest = { showCurrencyMenu = false }) {
                        SUPPORTED_CURRENCIES.forEach { curr ->
                            DropdownMenuItem(
                                text = { Text(curr) },
                                onClick = { currency = curr; showCurrencyMenu = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("البيان / ملاحظات") },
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
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    if (amt <= 0.0) return@Button
                    val partyId = if (isGeneralExpense || customers.isEmpty()) 0L else (selectedCustomer?.id ?: 0L)
                    val partyName = if (isGeneralExpense || customers.isEmpty()) {
                        customPartyName.ifBlank { "مصروف عام" }
                    } else {
                        selectedCustomer?.name ?: "عميل"
                    }
                    if (isReceipt) {
                        onSaveReceipt(partyId, partyName, amt, date, currency, paymentMethod, notes.trim())
                    } else {
                        onSaveDisbursement(partyId, partyName, amt, date, currency, paymentMethod, notes.trim(), !isGeneralExpense && partyId > 0L)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("save_voucher_button")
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
