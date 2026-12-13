package com.bmsoft.mandooblite.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.bmsoft.mandooblite.data.MandoobRepository
import com.bmsoft.mandooblite.data.Product
import com.bmsoft.mandooblite.data.SUPPORTED_CURRENCIES
import com.bmsoft.mandooblite.data.Supplier
import com.bmsoft.mandooblite.data.Transaction
import com.bmsoft.mandooblite.data.hasPermission
import com.bmsoft.mandooblite.ui.components.AdvancedFilterState
import com.bmsoft.mandooblite.ui.components.CompactSearchFilterBar
import com.bmsoft.mandooblite.ui.components.FilterPeriod
import com.bmsoft.mandooblite.ui.components.PdfPreviewDialog
import com.bmsoft.mandooblite.ui.components.StatementTableHeader
import com.bmsoft.mandooblite.ui.components.isDateInFilter
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.theme.BrandBlue
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.utils.PdfHelper
import com.bmsoft.mandooblite.utils.ShareHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DraftPurchaseLine(
    val product: Product,
    val quantity: Int,
    val totalAmount: Double,
    val expiryDate: Long?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuppliersScreen(
    vm: MainViewModel,
    openPurchaseOnLaunch: Boolean = false,
    onNavigateBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val upcomingDues by vm.upcomingSupplierDues.collectAsStateWithLifecycle()
    val repProfile by vm.repProfile.collectAsStateWithLifecycle()
    val appearance by vm.appearance.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val hasAdminAccount by vm.hasAdminAccount.collectAsStateWithLifecycle()
    val canManageSuppliers = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.MANAGE_SUPPLIERS) == true)

    BackHandler(enabled = onNavigateBack != null) {
        onNavigateBack?.invoke()
    }

    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var filterState by remember(repProfile.defaultCurrency) {
        mutableStateOf(AdvancedFilterState(selectedCurrency = repProfile.defaultCurrency))
    }

    var showAddSupplierDialog by remember { mutableStateOf(false) }
    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var deletingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var selectedSupplierId by remember { mutableStateOf<Long?>(null) }
    var purchaseSupplier by remember { mutableStateOf<Supplier?>(null) }
    var showGlobalPurchaseDialog by remember { mutableStateOf(openPurchaseOnLaunch) }
    var showReturnPurchaseDialog by remember { mutableStateOf(false) }
    var returnTargetPurchaseGroup by remember { mutableStateOf<List<Transaction>?>(null) }
    var addLineTargetPurchase by remember { mutableStateOf<Transaction?>(null) }
    var paySupplier by remember { mutableStateOf<Supplier?>(null) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    LaunchedEffect(openPurchaseOnLaunch) {
        if (openPurchaseOnLaunch) showGlobalPurchaseDialog = true
    }

    val selectedSupplier = remember(suppliers, selectedSupplierId) {
        suppliers.find { it.id == selectedSupplierId }
    }

    val allPurchaseInvoices = remember(transactions) {
        transactions.filter { it.type == "purchase" }
            .groupBy { it.invoiceGroupId.ifBlank { it.voucherNumber.ifBlank { "#${it.id}" } } }
    }

    val filteredSuppliers = remember(suppliers, searchQuery, filterState) {
        val q = searchQuery.trim()
        suppliers.filter { sup ->
            val matchesQuery = q.isEmpty() ||
                sup.name.contains(q, ignoreCase = true) ||
                sup.phone.contains(q, ignoreCase = true)
            val matchesDate = filterState.period == FilterPeriod.ALL ||
                isDateInFilter(sup.lastSupplyDate, filterState)
            matchesQuery && matchesDate
        }.sortedByDescending { kotlin.math.abs(it.balance) }
    }

    val totalOwed = filteredSuppliers.filter { it.balance > 0.005 }.sumOf { it.balance }
    val dateFormat = remember { SimpleDateFormat("yy/MM/dd", Locale.US) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("الموردين والمشتريات والسداد", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("suppliers_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.close, tint = Color.White)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showSearch = !showSearch }, modifier = Modifier.testTag("suppliers_search_toggle")) {
                        Icon(Icons.Filled.Search, contentDescription = "بحث", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            val file = PdfHelper.generateSuppliersSummaryPdf(
                                context, filteredSuppliers, repProfile, appearance.pdfTheme
                            )
                            previewFile = file to "تقرير الموردين والسداد"
                        },
                        modifier = Modifier.testTag("suppliers_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.exportPdf, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        },
        floatingActionButton = {
            if (canManageSuppliers) {
                FloatingActionButton(
                    onClick = { showAddSupplierDialog = true },
                    containerColor = BrandGold,
                    modifier = Modifier.testTag("add_supplier_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "إضافة مورد", tint = Color.White)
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
                    searchPlaceholder = "ابحث باسم المورد أو رقم الهاتف...",
                    filterState = filterState,
                    onFilterStateChange = { filterState = it }
                )

                if (canManageSuppliers) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Button(
                                onClick = { showGlobalPurchaseDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("open_purchase_invoice_button")
                            ) {
                                Text("فاتورة مشتريات")
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { showReturnPurchaseDialog = true },
                                enabled = allPurchaseInvoices.isNotEmpty(),
                                modifier = Modifier.testTag("open_purchase_return_button")
                            ) {
                                Text("مرتجع مشتريات")
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    val firstSup = suppliers.firstOrNull()
                                    if (firstSup != null) paySupplier = firstSup else showAddSupplierDialog = true
                                }
                            ) {
                                Text(if (suppliers.isNotEmpty()) "سند سداد لمورد" else "إضافة مورد")
                            }
                        }
                    }
                }

                if (upcomingDues.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = BrandRed.copy(alpha = 0.10f))
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "تذكير استحقاقات الموردين (${upcomingDues.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = BrandRed
                            )
                            upcomingDues.take(2).forEach { dueTx ->
                                Text(
                                    text = "• ${dueTx.partyName}: ${String.format(Locale.US, "%.2f", dueTx.amount)} ${dueTx.currency} (${dueTx.dueDate?.let { dateFormat.format(Date(it)) } ?: ""})",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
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
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("عدد الموردين: ${filteredSuppliers.size}", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "المستحق للموردين: ${String.format(Locale.US, "%.2f", totalOwed)} ${repProfile.defaultCurrency}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrandRed
                        )
                    }
                }

                StatementTableHeader("آخر توريد", "المورد والهاتف", "العملة", "الرصيد")

                if (filteredSuppliers.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "لا يوجد موردون مسجلون بعد. اضغط + لإضافة مورد، أو افتح فاتورة مشتريات نقدية مباشرة.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        items(filteredSuppliers, key = { it.id }) { supplier ->
                            var menuExpanded by remember { mutableStateOf(false) }
                            val balTag = when {
                                supplier.balance > 0.005 -> "له (مستحق)"
                                supplier.balance < -0.005 -> "لنا (مقدم)"
                                else -> "متزن"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedSupplierId = supplier.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("supplier_row_${supplier.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = supplier.lastSupplyDate?.let { dateFormat.format(Date(it)) } ?: "-",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(0.22f)
                                )
                                Text(
                                    text = "${supplier.name}${if (supplier.phone.isNotBlank()) "\n${supplier.phone}" else ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(0.36f)
                                )
                                Text(
                                    text = supplier.currency,
                                    style = MaterialTheme.typography.labelMedium,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.19f)
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", kotlin.math.abs(supplier.balance))}\n$balTag",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (supplier.balance > 0.005) BrandRed else BrandGreen,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(0.23f)
                                )
                                Box {
                                    IconButton(
                                        onClick = { menuExpanded = true },
                                        modifier = Modifier.width(42.dp).testTag("supplier_row_menu_${supplier.id}")
                                    ) {
                                        Icon(Icons.Filled.MoreVert, contentDescription = "خيارات المورد", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                        DropdownMenuItem(
                                            text = { Text("كشف حساب المورد") },
                                            onClick = { menuExpanded = false; selectedSupplierId = supplier.id }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("فاتورة شراء من المورد") },
                                            onClick = { menuExpanded = false; purchaseSupplier = supplier }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("سند سداد للمورد") },
                                            onClick = { menuExpanded = false; paySupplier = supplier }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("تعديل بيانات المورد") },
                                            onClick = { menuExpanded = false; editingSupplier = supplier }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("إرسال إشعار / تذكير واتساب") },
                                            onClick = {
                                                menuExpanded = false
                                                val msg = "مرحباً ${supplier.name}، بخصوص حسابكم لدينا (${String.format(Locale.US, "%.2f", kotlin.math.abs(supplier.balance))} ${supplier.currency})، مع تحيات ${repProfile.companyName}."
                                                ShareHelper.sendWhatsAppMessage(context, supplier.phone, msg)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("حذف المورد", color = BrandRed) },
                                            onClick = { menuExpanded = false; deletingSupplier = supplier }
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

    if (showAddSupplierDialog) {
        SupplierEditorDialog(
            initialSupplier = null,
            defaultCurrency = repProfile.defaultCurrency,
            onDismiss = { showAddSupplierDialog = false },
            onSave = { sup -> vm.addSupplier(sup); showAddSupplierDialog = false }
        )
    }

    editingSupplier?.let { target ->
        SupplierEditorDialog(
            initialSupplier = target,
            defaultCurrency = target.currency,
            onDismiss = { editingSupplier = null },
            onSave = { sup -> vm.updateSupplier(sup); editingSupplier = null }
        )
    }

    deletingSupplier?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingSupplier = null },
            title = { Text("حذف المورد") },
            text = { Text("هل أنت متأكد من حذف المورد (${target.name})؟") },
            dismissButton = { TextButton(onClick = { deletingSupplier = null }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = { vm.deleteSupplier(target); deletingSupplier = null },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text("حذف") }
            }
        )
    }

    if (showGlobalPurchaseDialog || purchaseSupplier != null) {
        PurchaseInvoiceDialog(
            suppliers = suppliers,
            products = products,
            initialSupplier = purchaseSupplier,
            defaultCurrency = repProfile.defaultCurrency,
            onDismiss = { showGlobalPurchaseDialog = false; purchaseSupplier = null },
            onSaveBatch = { batch ->
                vm.processPurchaseBatch(batch)
                Toast.makeText(context, "تم حفظ فاتورة المشتريات وتحديث المخزون والدفعات", Toast.LENGTH_SHORT).show()
                showGlobalPurchaseDialog = false
                purchaseSupplier = null
            }
        )
    }

    if (showReturnPurchaseDialog || returnTargetPurchaseGroup != null) {
        PurchaseReturnDialog(
            allPurchaseGroups = allPurchaseInvoices,
            initialGroup = returnTargetPurchaseGroup,
            onDismiss = { showReturnPurchaseDialog = false; returnTargetPurchaseGroup = null },
            onConfirmReturn = { lines, qtyMap, notes ->
                vm.processPurchaseReturnLines(lines, qtyMap, notes)
                Toast.makeText(context, "تم تسجيل مرتجع المشتريات وتحديث الحساب والمخزون", Toast.LENGTH_SHORT).show()
                showReturnPurchaseDialog = false
                returnTargetPurchaseGroup = null
            }
        )
    }

    addLineTargetPurchase?.let { anchorTx ->
        AddPurchaseLineToInvoiceDialog(
            anchorTx = anchorTx,
            products = products,
            onDismiss = { addLineTargetPurchase = null },
            onAdd = { prod, qty, amt, exp, nts ->
                vm.addLineToExistingInvoice(anchorTx, prod, qty, amt, exp, nts)
                Toast.makeText(context, "تمت إضافة الصنف للفاتورة وتحديث الدفعات", Toast.LENGTH_SHORT).show()
                addLineTargetPurchase = null
            }
        )
    }

    paySupplier?.let { target ->
        var amountStr by remember { mutableStateOf("") }
        var method by remember { mutableStateOf("نقدي") }
        var notes by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(System.currentTimeMillis()) }
        var pickDate by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { paySupplier = null },
            title = { Text("سند سداد لمورد: ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("المبلغ المسدد (${target.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("supplier_pay_amount_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("نقدي", "تحويل بنكي").forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("البيان / ملاحظات") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("${strings.dateLabel}: ${dateFormat.format(Date(date))}")
                    }
                }
            },
            dismissButton = { TextButton(onClick = { paySupplier = null }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            vm.processSupplierPayment(target.id, target.name, amt, date, target.currency, method, notes.trim())
                            paySupplier = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen)
                ) { Text(strings.save) }
            }
        )

        if (pickDate) {
            val state = rememberDatePickerState(initialSelectedDateMillis = date)
            DatePickerDialog(
                onDismissRequest = { pickDate = false },
                confirmButton = {
                    TextButton(onClick = { state.selectedDateMillis?.let { date = it }; pickDate = false }) { Text(strings.ok) }
                },
                dismissButton = { TextButton(onClick = { pickDate = false }) { Text(strings.cancel) } }
            ) { DatePicker(state = state) }
        }
    }

    selectedSupplier?.let { sup ->
        val txs by vm.getSupplierTransactions(sup.id).collectAsStateWithLifecycle(initialValue = emptyList())
        val rows = remember(txs) { MandoobRepository.calculateSupplierRunningBalances(txs).reversed() }
        var txToDelete by remember { mutableStateOf<Transaction?>(null) }

        AlertDialog(
            onDismissRequest = { selectedSupplierId = null },
            title = { Text("كشف حساب المورد: ${sup.name}") },
            text = {
                Column(modifier = Modifier.height(340.dp)) {
                    Text(
                        text = "المستحق للمورد: ${String.format(Locale.US, "%.2f", kotlin.math.abs(sup.balance))} ${sup.currency}",
                        fontWeight = FontWeight.Bold,
                        color = if (sup.balance > 0.005) BrandRed else BrandGreen
                    )
                    Spacer(Modifier.height(6.dp))
                    StatementTableHeader("التاريخ", "البيان", "الحركة", "الرصيد")
                    if (rows.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("لا توجد حركات مسجلة لهذا المورد بعد.")
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(rows, key = { it.first.id }) { (tx, bal) ->
                                var rMenu by remember { mutableStateOf(false) }
                                val title = when (tx.type) {
                                    "purchase" -> "شراء (${tx.paymentMethod}): ${tx.productName ?: ""} ×${tx.quantity}"
                                    "supplier_payment" -> "سند سداد (${tx.paymentMethod})"
                                    else -> "مرتجع لمورد: ${tx.productName ?: ""} ×${tx.quantity}"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(dateFormat.format(Date(tx.date)), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.22f))
                                    Text(title, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.36f))
                                    Text(
                                        text = String.format(Locale.US, "%.2f", tx.amount),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (tx.type == "purchase") BrandRed else BrandGreen,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.19f)
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.2f", kotlin.math.abs(bal)),
                                        style = MaterialTheme.typography.labelSmall,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.23f)
                                    )
                                    Box {
                                        IconButton(onClick = { rMenu = true }, modifier = Modifier.width(28.dp)) {
                                            Icon(Icons.Filled.MoreVert, contentDescription = "خيارات", modifier = Modifier.size(16.dp))
                                        }
                                        DropdownMenu(expanded = rMenu, onDismissRequest = { rMenu = false }) {
                                            if (tx.type == "purchase") {
                                                DropdownMenuItem(
                                                    text = { Text("إضافة صنف لهذه الفاتورة") },
                                                    onClick = {
                                                        rMenu = false
                                                        addLineTargetPurchase = tx
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("مرتجع كامل / جزئي للفاتورة") },
                                                    onClick = {
                                                        rMenu = false
                                                        val groupKey = tx.invoiceGroupId.ifBlank { tx.voucherNumber.ifBlank { "#${tx.id}" } }
                                                        returnTargetPurchaseGroup = allPurchaseInvoices[groupKey] ?: listOf(tx)
                                                    }
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = { Text("حذف وعكس القيد", color = BrandRed) },
                                                onClick = { rMenu = false; txToDelete = tx }
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { selectedSupplierId = null }) { Text(strings.close) } },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            val file = PdfHelper.generateSupplierStatementPdf(context, sup, txs, repProfile, appearance.pdfTheme)
                            previewFile = file to "كشف حساب المورد: ${sup.name}"
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                    ) { Text(strings.previewPdf) }
                    Button(
                        onClick = { paySupplier = sup },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen)
                    ) { Text("سداد") }
                }
            }
        )

        txToDelete?.let { t ->
            AlertDialog(
                onDismissRequest = { txToDelete = null },
                title = { Text("تأكيد حذف وعكس القيد") },
                text = { Text("سيتم حذف هذه الحركة وعكس أثرها على حساب المورد والمخزون والدفعات. متابعة؟") },
                dismissButton = { TextButton(onClick = { txToDelete = null }) { Text(strings.cancel) } },
                confirmButton = {
                    Button(
                        onClick = { vm.deleteTransaction(t); txToDelete = null },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                    ) { Text("حذف وعكس") }
                }
            )
        }
    }

    previewFile?.let { (file, title) ->
        PdfPreviewDialog(file = file, title = title, onDismiss = { previewFile = null })
    }
}

@Composable
private fun SupplierEditorDialog(
    initialSupplier: Supplier?,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (Supplier) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initialSupplier?.name ?: "") }
    var phone by remember { mutableStateOf(initialSupplier?.phone ?: "") }
    var address by remember { mutableStateOf(initialSupplier?.address ?: "") }
    var currency by remember { mutableStateOf(initialSupplier?.currency ?: defaultCurrency) }
    var showCurrMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialSupplier == null) "إضافة مورد جديد" else "تعديل بيانات المورد") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المورد / الشركة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(strings.addressLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Box {
                    OutlinedButton(onClick = { showCurrMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("${strings.currencyLabel}: $currency")
                    }
                    DropdownMenu(expanded = showCurrMenu, onDismissRequest = { showCurrMenu = false }) {
                        SUPPORTED_CURRENCIES.forEach { curr ->
                            DropdownMenuItem(text = { Text(curr) }, onClick = { currency = curr; showCurrMenu = false })
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val base = initialSupplier ?: Supplier(name = name.trim())
                        onSave(base.copy(name = name.trim(), phone = phone.trim(), address = address.trim(), currency = currency))
                    }
                }
            ) { Text(strings.save) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PurchaseInvoiceDialog(
    suppliers: List<Supplier>,
    products: List<Product>,
    initialSupplier: Supplier?,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSaveBatch: (List<Transaction>) -> Unit
) {
    val strings = LocalAppStrings.current
    var method by remember { mutableStateOf(if (initialSupplier == null && suppliers.isEmpty()) "نقدي" else "آجل") }
    var selectedSupplier by remember { mutableStateOf(initialSupplier ?: suppliers.firstOrNull()) }
    var useWalkInSupplier by remember { mutableStateOf(initialSupplier == null && suppliers.isEmpty()) }
    var walkInSupplierName by remember { mutableStateOf("مورد نقدي مباشر") }

    var selectedProduct by remember { mutableStateOf(products.firstOrNull()) }
    var qtyStr by remember { mutableStateOf("1") }
    var totalStr by remember { mutableStateOf("") }
    var batchExpiry by remember { mutableStateOf<Long?>(null) }
    var pickBatchExpiry by remember { mutableStateOf(false) }

    val draftLines = remember { mutableStateListOf<DraftPurchaseLine>() }

    var notes by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf<Long?>(null) }
    var pickDue by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }

    LaunchedEffect(method) {
        if (method == "آجل") useWalkInSupplier = false
    }

    val effectiveSupplierId = if (useWalkInSupplier && method != "آجل") 0L else (selectedSupplier?.id ?: -1L)
    val effectiveSupplierName = if (useWalkInSupplier) {
        walkInSupplierName.trim().ifBlank { "مورد نقدي مباشر" }
    } else {
        selectedSupplier?.name ?: ""
    }
    val effectiveCurrency = selectedSupplier?.currency ?: defaultCurrency
    val validSupplier = effectiveSupplierId >= 0L && effectiveSupplierName.isNotBlank()

    val currentQty = (qtyStr.toIntOrNull() ?: 1).coerceAtLeast(1)
    val currentAmt = totalStr.toDoubleOrNull() ?: 0.0

    val activeLines = remember(draftLines.toList(), selectedProduct, currentQty, currentAmt, batchExpiry) {
        if (draftLines.isNotEmpty()) draftLines.toList()
        else if (selectedProduct != null && currentAmt > 0.0) {
            listOf(DraftPurchaseLine(selectedProduct!!, currentQty, currentAmt, batchExpiry))
        } else emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("فاتورة مشتريات (متعددة الأصناف والدفعات)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("آجل", "نقدي", "تحويل بنكي").forEach { m ->
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                    }
                }

                Text("المورد:", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (method != "آجل") {
                        item {
                            FilterChip(
                                selected = useWalkInSupplier,
                                onClick = { useWalkInSupplier = true; selectedSupplier = null },
                                label = { Text("مورد نقدي (بدون تسجيل)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandGreen,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    items(suppliers, key = { it.id }) { sup ->
                        FilterChip(
                            selected = !useWalkInSupplier && selectedSupplier?.id == sup.id,
                            onClick = { useWalkInSupplier = false; selectedSupplier = sup },
                            label = { Text(sup.name) }
                        )
                    }
                }

                if (useWalkInSupplier) {
                    OutlinedTextField(
                        value = walkInSupplierName,
                        onValueChange = { walkInSupplierName = it },
                        label = { Text("اسم المورد النقدي (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (suppliers.isEmpty()) {
                    Text("المشتريات الآجلة تتطلب اختيار مورد مسجل، أو اختر الدفع النقدي.", color = BrandRed, style = MaterialTheme.typography.bodySmall)
                }

                Text("إضافة صنف (مع تاريخ الصلاحية للدفعة):", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(products, key = { it.id }) { prod ->
                        FilterChip(selected = selectedProduct?.id == prod.id, onClick = { selectedProduct = prod }, label = { Text(prod.name) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyStr,
                        onValueChange = { qtyStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.quantity) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                    OutlinedTextField(
                        value = totalStr,
                        onValueChange = { totalStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("إجمالي التكلفة") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { pickBatchExpiry = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(batchExpiry?.let { "صلاحية: ${dateFormat.format(Date(it))}" } ?: "تاريخ صلاحية الدفعة")
                    }
                    if (selectedProduct != null && currentAmt > 0.0) {
                        OutlinedButton(
                            onClick = {
                                draftLines.add(DraftPurchaseLine(selectedProduct!!, currentQty, currentAmt, batchExpiry))
                                qtyStr = "1"
                                totalStr = ""
                                batchExpiry = null
                            }
                        ) {
                            Text("+ إضافة")
                        }
                    }
                }

                if (draftLines.isNotEmpty()) {
                    HorizontalDivider()
                    Text("أصناف الفاتورة (${draftLines.size}):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    draftLines.forEachIndexed { idx, line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${line.product.name} ×${line.quantity} = ${String.format(Locale.US, "%.2f", line.totalAmount)}${line.expiryDate?.let { " (${dateFormat.format(Date(it))})" } ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { draftLines.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = BrandRed, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                if (method == "آجل") {
                    OutlinedButton(onClick = { pickDue = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(dueDate?.let { "تاريخ الاستحقاق: ${dateFormat.format(Date(it))}" } ?: "تاريخ استحقاق السداد (اختياري)")
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات الفاتورة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
        confirmButton = {
            Button(
                enabled = validSupplier && activeLines.isNotEmpty(),
                onClick = {
                    val now = System.currentTimeMillis()
                    val txs = activeLines.map { line ->
                        Transaction(
                            type = "purchase",
                            partyId = effectiveSupplierId,
                            partyName = effectiveSupplierName,
                            productId = line.product.id,
                            productName = line.product.name,
                            quantity = line.quantity,
                            amount = line.totalAmount,
                            expiryDate = line.expiryDate,
                            date = now,
                            dueDate = if (method == "آجل") dueDate else null,
                            currency = effectiveCurrency,
                            paymentMethod = method,
                            notes = notes.trim()
                        )
                    }
                    onSaveBatch(txs)
                }
            ) { Text(strings.save) }
        }
    )

    if (pickBatchExpiry) {
        val state = rememberDatePickerState(initialSelectedDateMillis = batchExpiry ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { pickBatchExpiry = false },
            confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { batchExpiry = it }; pickBatchExpiry = false }) { Text(strings.ok) } },
            dismissButton = { TextButton(onClick = { pickBatchExpiry = false }) { Text(strings.cancel) } }
        ) { DatePicker(state = state) }
    }

    if (pickDue) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueDate ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { pickDue = false },
            confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { dueDate = it }; pickDue = false }) { Text(strings.ok) } },
            dismissButton = { TextButton(onClick = { pickDue = false }) { Text(strings.cancel) } }
        ) { DatePicker(state = state) }
    }
}

@Composable
fun PurchaseReturnDialog(
    allPurchaseGroups: Map<String, List<Transaction>>,
    initialGroup: List<Transaction>? = null,
    onDismiss: () -> Unit,
    onConfirmReturn: (List<Transaction>, Map<Long, Int>, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val groupKeys = remember(allPurchaseGroups) { allPurchaseGroups.keys.toList() }
    var selectedGroupKey by remember {
        mutableStateOf(
            initialGroup?.firstOrNull()?.let { it.invoiceGroupId.ifBlank { it.voucherNumber.ifBlank { "#${it.id}" } } }
                ?: groupKeys.firstOrNull()
        )
    }
    val activeGroup = remember(selectedGroupKey, allPurchaseGroups, initialGroup) {
        allPurchaseGroups[selectedGroupKey] ?: initialGroup.orEmpty()
    }
    val returnQtyMap = remember(selectedGroupKey) { mutableStateMapOf<Long, Int>() }
    var notes by remember { mutableStateOf("") }
    val dateFormat = remember { SimpleDateFormat("yy/MM/dd", Locale.US) }

    val totalReturnVal = activeGroup.sumOf { line ->
        val rq = returnQtyMap[line.id] ?: 0
        val unitCost = if (line.unitCost > 0.0) line.unitCost else (line.amount / line.quantity.coerceAtLeast(1))
        unitCost * rq
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مرتجع مشتريات (كامل أو جزئي)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (initialGroup == null && groupKeys.isNotEmpty()) {
                    Text("اختر فاتورة المشتريات:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(groupKeys) { key ->
                            val first = allPurchaseGroups[key]?.firstOrNull()
                            FilterChip(
                                selected = selectedGroupKey == key,
                                onClick = { selectedGroupKey = key },
                                label = { Text("${key} (${first?.partyName ?: ""})") }
                            )
                        }
                    }
                }

                activeGroup.firstOrNull()?.let { head ->
                    Text(
                        text = "المورد: ${head.partyName} • التاريخ: ${dateFormat.format(Date(head.date))}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = { activeGroup.forEach { returnQtyMap[it.id] = it.quantity } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("تحديد مرتجع كامل الفاتورة")
                }

                activeGroup.forEach { line ->
                    val rq = returnQtyMap[line.id] ?: 0
                    val unitCost = if (line.unitCost > 0.0) line.unitCost else (line.amount / line.quantity.coerceAtLeast(1))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(line.productName ?: "بضاعة", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "المشتراة: ${line.quantity} • التكلفة: ${String.format(Locale.US, "%.2f", unitCost)}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { returnQtyMap[line.id] = (rq - 1).coerceAtLeast(0) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "إنقاص")
                            }
                            Text("$rq / ${line.quantity}", fontWeight = FontWeight.Bold)
                            IconButton(
                                onClick = { returnQtyMap[line.id] = (rq + 1).coerceAtMost(line.quantity) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "زيادة")
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                }

                Text(
                    text = "إجمالي قيمة المرتجع: ${String.format(Locale.US, "%.2f", totalReturnVal)}",
                    fontWeight = FontWeight.Bold,
                    color = BrandRed,
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("سبب المرتجع (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
        confirmButton = {
            Button(
                enabled = totalReturnVal > 0.0,
                onClick = { onConfirmReturn(activeGroup, returnQtyMap.toMap(), notes.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
            ) {
                Text("تأكيد المرتجع")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPurchaseLineToInvoiceDialog(
    anchorTx: Transaction,
    products: List<Product>,
    onDismiss: () -> Unit,
    onAdd: (Product, Int, Double, Long?, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedProduct by remember { mutableStateOf(products.firstOrNull()) }
    var qtyStr by remember { mutableStateOf("1") }
    var amountStr by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf<Long?>(null) }
    var pickExp by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }

    LaunchedEffect(selectedProduct?.id, anchorTx.type) {
        if (anchorTx.type == "sale" && selectedProduct != null) {
            val q = qtyStr.toIntOrNull() ?: 1
            amountStr = String.format(Locale.US, "%.2f", selectedProduct!!.priceRetail * q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة صنف لفاتورة ${anchorTx.voucherNumber.ifBlank { "#${anchorTx.id}" }}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(products, key = { it.id }) { prod ->
                        FilterChip(selected = selectedProduct?.id == prod.id, onClick = { selectedProduct = prod }, label = { Text(prod.name) })
                    }
                }
                OutlinedTextField(
                    value = qtyStr,
                    onValueChange = { qtyStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.quantity) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("إجمالي السطر (${anchorTx.currency})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (anchorTx.type == "purchase") {
                    OutlinedButton(onClick = { pickExp = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(expiryDate?.let { "صلاحية الدفعة: ${dateFormat.format(Date(it))}" } ?: "تاريخ صلاحية الدفعة (اختياري)")
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
        confirmButton = {
            Button(
                enabled = selectedProduct != null && (amountStr.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = {
                    val prod = selectedProduct ?: return@Button
                    val qty = (qtyStr.toIntOrNull() ?: 1).coerceAtLeast(1)
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    onAdd(prod, qty, amt, expiryDate, notes.trim())
                }
            ) { Text(strings.save) }
        }
    )

    if (pickExp) {
        val state = rememberDatePickerState(initialSelectedDateMillis = expiryDate ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { pickExp = false },
            confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { expiryDate = it }; pickExp = false }) { Text(strings.ok) } },
            dismissButton = { TextButton(onClick = { pickExp = false }) { Text(strings.cancel) } }
        ) { DatePicker(state = state) }
    }
}
