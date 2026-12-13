package com.bmsoft.mandooblite.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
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
import androidx.compose.material3.Surface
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
import com.bmsoft.mandooblite.data.CustomerAnalytics
import com.bmsoft.mandooblite.data.CustomerBehaviorClass
import com.bmsoft.mandooblite.data.MandoobRepository
import com.bmsoft.mandooblite.data.SUPPORTED_CURRENCIES
import com.bmsoft.mandooblite.data.Transaction
import com.bmsoft.mandooblite.data.hasPermission
import com.bmsoft.mandooblite.ui.components.AdvancedFilterState
import com.bmsoft.mandooblite.ui.components.CustomerEvaluationDialog
import com.bmsoft.mandooblite.ui.components.CustomerStarsRow
import com.bmsoft.mandooblite.ui.components.FilterPeriod
import com.bmsoft.mandooblite.ui.components.PdfPreviewDialog
import com.bmsoft.mandooblite.ui.components.StatementTableHeader
import com.bmsoft.mandooblite.ui.components.isDateInFilter
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.theme.BrandAmber
import com.bmsoft.mandooblite.ui.theme.BrandBlue
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.utils.PdfHelper
import com.bmsoft.mandooblite.utils.ShareHelper
import java.io.File
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    vm: MainViewModel,
    initialFilter: String = "all",
    onNavigateBack: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val customers by vm.customers.collectAsStateWithLifecycle()
    val analytics by vm.customerAnalytics.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val repProfile by vm.repProfile.collectAsStateWithLifecycle()
    val appearance by vm.appearance.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val hasAdminAccount by vm.hasAdminAccount.collectAsStateWithLifecycle()
    val canManageCustomers = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.MANAGE_CUSTOMERS) == true)
    val context = LocalContext.current

    BackHandler(enabled = onNavigateBack != null) {
        onNavigateBack?.invoke()
    }

    var balanceFilter by remember { mutableStateOf(initialFilter) }
    LaunchedEffect(initialFilter) {
        balanceFilter = initialFilter
    }

    var searchQuery by remember { mutableStateOf("") }
    val filterState = remember(repProfile.defaultCurrency) {
        AdvancedFilterState(selectedCurrency = repProfile.defaultCurrency)
    }

    var showAddDialog by remember { mutableStateOf(false) }
    var addDialogError by remember { mutableStateOf<String?>(null) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var editDialogError by remember { mutableStateOf<String?>(null) }
    var evaluatingCustomer by remember { mutableStateOf<CustomerAnalytics?>(null) }
    var customerToDelete by remember { mutableStateOf<Customer?>(null) }
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var drawingsCustomer by remember { mutableStateOf<Customer?>(null) }
    var voucherCustomer by remember { mutableStateOf<Pair<Customer, Boolean>?>(null) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val selectedCustomer = remember(customers, selectedCustomerId) {
        customers.find { it.id == selectedCustomerId }
    }

    val filteredAnalytics = remember(analytics, searchQuery, filterState, balanceFilter) {
        val q = searchQuery.trim()
        analytics.filter { item ->
            val customer = item.customer
            val matchesFilter = when (balanceFilter) {
                "debtors" -> customer.balance > 0.005
                "creditors" -> customer.balance < -0.005
                "gold" -> item.behaviorClass == CustomerBehaviorClass.GOLD_COMMITTED
                "regular" -> item.behaviorClass == CustomerBehaviorClass.REGULAR_COMMITTED
                "delinquent" -> item.behaviorClass == CustomerBehaviorClass.DELINQUENT
                "stopped" -> item.behaviorClass == CustomerBehaviorClass.STOPPED
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                customer.name.contains(q, ignoreCase = true) ||
                customer.phone.contains(q, ignoreCase = true) ||
                customer.address.contains(q, ignoreCase = true)
            val matchesDate = filterState.period == FilterPeriod.ALL ||
                isDateInFilter(customer.lastPurchaseDate, filterState)
            matchesFilter && matchesQuery && matchesDate
        }.sortedByDescending { kotlin.math.abs(it.customer.balance) }
    }

    val screenTitle = when (balanceFilter) {
        "debtors" -> "ذمم العملاء (عليه لك)"
        "creditors" -> "أرصدة محفوظة (له عليك)"
        "gold" -> "العملاء الذهبيون الملتزمون"
        "delinquent" -> "العملاء المتأخرون عن السداد"
        "stopped" -> "العملاء الراقدون (متوقفون)"
        else -> strings.customersAndCollection
    }

    val totalDebtors = filteredAnalytics.filter { it.customer.balance > 0.005 }.sumOf { it.customer.balance }
    val totalCreditors = filteredAnalytics.filter { it.customer.balance < -0.005 }.sumOf { kotlin.math.abs(it.customer.balance) }

    fun sendReminderWhatsApp(item: CustomerAnalytics) {
        val customer = item.customer
        val isLate = item.overdueCount > 0 || item.behaviorClass == CustomerBehaviorClass.DELINQUENT
        val balStr = "${String.format(Locale.US, "%.2f", kotlin.math.abs(customer.balance))} ${customer.currency}"
        val company = repProfile.companyName.ifBlank { "مندوب لايت" }
        val msg = when {
            isLate -> "تحذير ودي - $company: الأخ ${customer.name}، نود إشعاركم بتأخر سداد الرصيد المستحق ($balStr). نرجو التكرم بالسداد لتفادي إيقاف التسهيلات الآجلة."
            item.upcomingDueCount > 0 -> "تذكير قبل الاستحقاق - $company: مرحباً ${customer.name}، نذكركم بقرب موعد استحقاق الرصيد الحالي ($balStr). نشكركم على التزامكم الدائم."
            else -> "مرحباً ${customer.name} ($company)، نذكركم بالرصيد الحالي ($balStr). مع أطيب التحيات."
        }
        ShareHelper.sendWhatsAppMessage(context, customer.phone, msg)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(screenTitle, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("customers_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.close, tint = Color.White)
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val file = PdfHelper.generateCustomerBehaviorPdf(
                                context, filteredAnalytics, repProfile, appearance.pdfTheme
                            )
                            previewFile = file to screenTitle
                        },
                        modifier = Modifier.testTag("customers_print_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.exportPdf, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        },
        floatingActionButton = {
            if (canManageCustomers) {
                FloatingActionButton(
                    onClick = {
                        addDialogError = null
                        showAddDialog = true
                    },
                    containerColor = BrandGold,
                    contentColor = Color.Black,
                    modifier = Modifier.testTag("add_customer_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "إضافة عميل")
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
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
            ) {
                // شريط بحث بسيط وعصري
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchCustomersHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = strings.clear)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("customers_search_input")
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val filters = listOf(
                        "all" to strings.filterAll,
                        "debtors" to "عليه لك",
                        "creditors" to "له عليك",
                        "gold" to "ذهبي ملتزم",
                        "regular" to "عادي ملتزم",
                        "delinquent" to "متأخر / مماطل",
                        "stopped" to "العملاء الراقدين (30+ يوم)"
                    )
                    items(filters) { (key, label) ->
                        FilterChip(
                            selected = balanceFilter == key,
                            onClick = { balanceFilter = key },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (key == "delinquent") BrandRed else MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // ملخص الأرصدة بدون مصطلحات محاسبية معقدة
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مستحق لك (عليه): ${String.format(Locale.US, "%.2f", totalDebtors)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrandRed,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "رصيد له: ${String.format(Locale.US, "%.2f", totalCreditors)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrandGreen,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (filteredAnalytics.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                Icons.Filled.People,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (customers.isEmpty()) "لا يوجد عملاء مسجلون بعد" else strings.noMatchingResults,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredAnalytics, key = { it.customer.id }) { item ->
                            val customer = item.customer
                            var menuExpanded by remember { mutableStateOf(false) }
                            val balNature = when {
                                customer.balance > 0.005 -> "عليه لك"
                                customer.balance < -0.005 -> "له عليك"
                                else -> "متزن"
                            }
                            val balColor = when {
                                customer.balance > 0.005 -> BrandRed
                                customer.balance < -0.005 -> BrandGreen
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val classColor = when (item.behaviorClass) {
                                CustomerBehaviorClass.GOLD_COMMITTED -> Color(0xFFB45309)
                                CustomerBehaviorClass.REGULAR_COMMITTED -> BrandGreen
                                CustomerBehaviorClass.DELINQUENT -> BrandRed
                                CustomerBehaviorClass.STOPPED -> BrandAmber
                            }

                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    1.dp,
                                    if (item.behaviorClass == CustomerBehaviorClass.DELINQUENT) {
                                        BrandRed.copy(alpha = 0.35f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    }
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedCustomerId = customer.id }
                                    .testTag("customer_card_${customer.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = customer.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                CustomerStarsRow(stars = item.ratingStars, starSize = 13.dp)
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = classColor.copy(alpha = 0.12f)
                                                ) {
                                                    Text(
                                                        text = item.behaviorClass.labelAr,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = classColor,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                if (item.maxOverdueDays > 0 && customer.balance > 0.005) {
                                                    Text(
                                                        text = "تأخر ${item.maxOverdueDays} يوم",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = BrandRed,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${String.format(Locale.US, "%.2f", kotlin.math.abs(customer.balance))} ${customer.currency}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = balColor,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = balColor.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = balNature,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = balColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = listOfNotNull(
                                                customer.phone.ifBlank { null },
                                                "التزام ${item.compliancePercent}%",
                                                if (customer.isCreditBlocked) "موقوف آجل" else null,
                                                if (item.upcomingDueCount > 0) "استحقاق قريب" else null
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { voucherCustomer = customer to true },
                                                modifier = Modifier.size(38.dp).testTag("customer_collect_quick_${customer.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Payments,
                                                    contentDescription = "تحصيل دفعة",
                                                    tint = BrandBlue,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { sendReminderWhatsApp(item) },
                                                modifier = Modifier.size(38.dp).testTag("customer_whatsapp_button_${customer.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Message,
                                                    contentDescription = "تذكير واتساب",
                                                    tint = BrandGreen,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Box {
                                                IconButton(
                                                    onClick = { menuExpanded = true },
                                                    modifier = Modifier.size(38.dp).testTag("customer_row_menu_${customer.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.MoreVert,
                                                        contentDescription = "خيارات العميل",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = menuExpanded,
                                                    onDismissRequest = { menuExpanded = false }
                                                ) {
                                                    DropdownMenuItem(
                                                        text = { Text(strings.accountStatement) },
                                                        onClick = { menuExpanded = false; selectedCustomerId = customer.id }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("مسحوبات العميل والأصناف") },
                                                        onClick = { menuExpanded = false; drawingsCustomer = customer }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(strings.receiptVoucher) },
                                                        onClick = { menuExpanded = false; voucherCustomer = customer to true }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(strings.paymentVoucher) },
                                                        onClick = { menuExpanded = false; voucherCustomer = customer to false }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("تذكير قبل الاستحقاق / تحذير سداد") },
                                                        onClick = {
                                                            menuExpanded = false
                                                            sendReminderWhatsApp(item)
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("تعديل التقييم والنجوم والتصنيف") },
                                                        onClick = { menuExpanded = false; evaluatingCustomer = item }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("تعديل بيانات العميل") },
                                                        onClick = { menuExpanded = false; editingCustomer = customer }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(if (customer.isCreditBlocked) "تفعيل البيع بالآجل" else "إيقاف البيع بالآجل") },
                                                        onClick = {
                                                            menuExpanded = false
                                                            val blocked = !customer.isCreditBlocked
                                                            vm.updateCustomer(
                                                                customer.copy(
                                                                    isCreditBlocked = blocked,
                                                                    tier = if (blocked) "محظور آجل" else "تلقائي"
                                                                )
                                                            )
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("حذف العميل", color = BrandRed) },
                                                        onClick = { menuExpanded = false; customerToDelete = customer }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CustomerEditorDialog(
            initialCustomer = null,
            defaultCurrency = repProfile.defaultCurrency,
            errorMessage = addDialogError,
            onDismiss = {
                addDialogError = null
                showAddDialog = false
            },
            onSave = { created ->
                vm.addCustomer(created) { success, message ->
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    if (success) {
                        addDialogError = null
                        showAddDialog = false
                    } else {
                        addDialogError = message
                    }
                }
            }
        )
    }

    editingCustomer?.let { target ->
        CustomerEditorDialog(
            initialCustomer = target,
            defaultCurrency = target.currency,
            errorMessage = editDialogError,
            onDismiss = {
                editDialogError = null
                editingCustomer = null
            },
            onSave = { updated ->
                vm.updateCustomer(updated) { success, message ->
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    if (success) {
                        editDialogError = null
                        editingCustomer = null
                    } else {
                        editDialogError = message
                    }
                }
            }
        )
    }

    evaluatingCustomer?.let { targetAnalytics ->
        CustomerEvaluationDialog(
            customer = targetAnalytics.customer,
            analytics = targetAnalytics,
            onDismiss = { evaluatingCustomer = null },
            onSave = { nextTier, nextStars, blocked ->
                vm.updateCustomer(
                    targetAnalytics.customer.copy(
                        tier = nextTier,
                        manualRatingStars = nextStars,
                        isCreditBlocked = blocked
                    )
                )
                evaluatingCustomer = null
            }
        )
    }

    customerToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { customerToDelete = null },
            title = { Text("حذف العميل") },
            text = { Text("هل أنت متأكد من حذف العميل (${target.name})؟") },
            dismissButton = { TextButton(onClick = { customerToDelete = null }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = { vm.deleteCustomer(target); customerToDelete = null },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text("حذف") }
            }
        )
    }

    drawingsCustomer?.let { cust ->
        val drawings = remember(transactions, cust.id) {
            MandoobRepository.computeCustomerProductDrawings(cust.id, transactions)
        }
        val totalPaid = remember(transactions, cust.id) {
            transactions.filter { it.partyId == cust.id && it.type == "payment" }.sumOf { it.amount }
        }
        AlertDialog(
            onDismissRequest = { drawingsCustomer = null },
            title = { Text("مسحوبات العميل: ${cust.name}") },
            text = {
                Column(modifier = Modifier.height(330.dp)) {
                    Text(
                        text = "السداد: ${String.format(Locale.US, "%.2f", totalPaid)}  •  المتبقي: ${String.format(Locale.US, "%.2f", kotlin.math.abs(cust.balance))} ${cust.currency}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (cust.balance > 0.005) BrandRed else BrandGreen
                    )
                    Spacer(Modifier.height(6.dp))
                    StatementTableHeader("الصنف", "مسحوب", "مرتجع", "صافي القيمة")
                    if (drawings.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("لا توجد مسحوبات أصناف مسجلة لهذا العميل.")
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(drawings, key = { it.productName }) { d ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(d.productName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.28f))
                                    Text("${d.soldQty}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.24f))
                                    Text("${d.returnedQty}", style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End, modifier = Modifier.weight(0.20f))
                                    Text(String.format(Locale.US, "%.2f", d.netAmount), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandBlue, textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.weight(0.28f))
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { drawingsCustomer = null }) { Text(strings.close) } },
            confirmButton = {
                Button(
                    onClick = {
                        val file = PdfHelper.generateCustomerProductDrawingsPdf(
                            context, cust, drawings, totalPaid, repProfile, appearance.pdfTheme
                        )
                        previewFile = file to "مسحوبات ${cust.name}"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) { Text(strings.previewPdf) }
            }
        )
    }

    selectedCustomer?.let { customer ->
        val txs by vm.getPartyTransactions(customer.id).collectAsStateWithLifecycle(initialValue = emptyList())
        val runningRows = remember(txs) { MandoobRepository.calculateRunningBalances(txs).reversed() }
        val custAnalytics = analytics.find { it.customer.id == customer.id }
        var txToEdit by remember { mutableStateOf<Transaction?>(null) }
        var txToDelete by remember { mutableStateOf<Transaction?>(null) }
        var showEditLimitDialog by remember { mutableStateOf(false) }
        val stmtDateFormat = remember { SimpleDateFormat("yy/MM/dd", Locale.US) }
        val custBalNature = when {
            customer.balance > 0.005 -> "عليه لك"
            customer.balance < -0.005 -> "له عليك"
            else -> "متزن"
        }

        AlertDialog(
            onDismissRequest = { selectedCustomerId = null },
            title = { Text("${strings.accountStatement}: ${customer.name}") },
            text = {
                Column(modifier = Modifier.height(390.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${String.format(Locale.US, "%.2f", kotlin.math.abs(customer.balance))} ${customer.currency} ($custBalNature)",
                                fontWeight = FontWeight.Bold,
                                color = if (customer.balance > 0.005) BrandRed else BrandGreen,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (customer.creditLimit > 0.0) {
                                        "السقف: ${String.format(Locale.US, "%.0f", customer.creditLimit)}"
                                    } else {
                                        "السقف: غير محدد"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (customer.creditLimit > 0.0 && customer.balance > customer.creditLimit) BrandRed else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                IconButton(
                                    onClick = { showEditLimitDialog = true },
                                    modifier = Modifier.size(28.dp).testTag("edit_credit_limit_button")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "تعديل السقف التأميني", tint = BrandBlue, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("حظر آجل", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.width(4.dp))
                            Switch(
                                checked = customer.isCreditBlocked,
                                onCheckedChange = { blocked ->
                                    vm.updateCustomer(
                                        customer.copy(
                                            isCreditBlocked = blocked,
                                            tier = if (blocked) "محظور آجل" else "عادي"
                                        )
                                    )
                                }
                            )
                        }
                    }

                    // أزرار سريعة داخل كشف الحساب (واتساب + PDF + تحصيل)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (custAnalytics != null) {
                                    sendReminderWhatsApp(custAnalytics)
                                } else {
                                    val balStr = "${String.format(Locale.US, "%.2f", kotlin.math.abs(customer.balance))} ${customer.currency}"
                                    ShareHelper.sendWhatsAppMessage(context, customer.phone, "مرحباً ${customer.name}، الرصيد الحالي: $balStr")
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.weight(1f).height(38.dp).testTag("statement_whatsapp_reminder_button")
                        ) {
                            Icon(Icons.Filled.Message, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تذكير واتساب", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val file = PdfHelper.generateStatementPdf(
                                    context, customer.name, customer.balance, txs, customer.currency, repProfile, appearance.pdfTheme
                                )
                                previewFile = file to "${strings.accountStatement} ${customer.name}"
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.weight(1f).height(38.dp).testTag("export_pdf_button")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.previewPdf, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }

                    StatementTableHeader("التاريخ", "البيان", "الحركة", "الرصيد")

                    if (runningRows.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("لا توجد حركات مسجلة لهذا العميل بعد.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(runningRows, key = { it.first.id }) { (tx, runningBal) ->
                                var rowMenu by remember { mutableStateOf(false) }
                                val label = when (tx.type) {
                                    "sale" -> "بيع (${tx.paymentMethod}): ${tx.productName ?: ""} ×${tx.quantity}"
                                    "payment" -> "${strings.receiptVoucher} (${tx.paymentMethod})"
                                    "disbursement" -> "${strings.paymentVoucher} (${tx.paymentMethod})"
                                    else -> "مرتجع: ${tx.productName ?: ""}"
                                }
                                val runTag = when {
                                    runningBal > 0.005 -> "عليه"
                                    runningBal < -0.005 -> "له"
                                    else -> "متزن"
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { rowMenu = true }.padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(stmtDateFormat.format(Date(tx.date)), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.22f))
                                    Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.36f))
                                    Text(
                                        text = String.format(Locale.US, "%.2f", tx.amount),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if ((tx.type == "sale" && (tx.paymentMethod == "آجل" || tx.paymentMethod == "Credit")) || tx.type == "disbursement") BrandRed else BrandGreen,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.weight(0.19f)
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.2f", kotlin.math.abs(runningBal))}\n$runTag",
                                        style = MaterialTheme.typography.labelSmall,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.23f)
                                    )
                                    Box {
                                        IconButton(onClick = { rowMenu = true }, modifier = Modifier.width(28.dp)) {
                                            Icon(Icons.Filled.MoreVert, contentDescription = "خيارات", modifier = Modifier.size(16.dp))
                                        }
                                        DropdownMenu(expanded = rowMenu, onDismissRequest = { rowMenu = false }) {
                                            DropdownMenuItem(text = { Text("تعديل الحركة") }, onClick = { rowMenu = false; txToEdit = tx })
                                            DropdownMenuItem(text = { Text("حذف وعكس الحركة", color = BrandRed) }, onClick = { rowMenu = false; txToDelete = tx })
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { selectedCustomerId = null }) { Text(strings.close) } },
            confirmButton = {
                Button(
                    onClick = { voucherCustomer = customer to true },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGold, contentColor = Color.Black),
                    modifier = Modifier.testTag("open_payment_button")
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تحصيل دفعة", fontWeight = FontWeight.Bold)
                }
            }
        )

        txToEdit?.let { targetTx ->
            EditTransactionDialog(
                tx = targetTx,
                onDismiss = { txToEdit = null },
                onSave = { updated -> vm.updateTransaction(targetTx, updated); txToEdit = null }
            )
        }

        txToDelete?.let { targetTx ->
            AlertDialog(
                onDismissRequest = { txToDelete = null },
                title = { Text("تأكيد حذف وعكس الحركة") },
                text = { Text("سيتم حذف هذه الحركة وعكس أثرها بالكامل على رصيد العميل ومخزون السيارة. هل تريد المتابعة؟") },
                dismissButton = { TextButton(onClick = { txToDelete = null }) { Text(strings.cancel) } },
                confirmButton = {
                    Button(
                        onClick = { vm.deleteTransaction(targetTx); txToDelete = null },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                    ) { Text("حذف وعكس") }
                }
            )
        }

        if (showEditLimitDialog) {
            var limitInput by remember(customer.creditLimit) {
                mutableStateOf(if (customer.creditLimit > 0.0) customer.creditLimit.toString() else "")
            }
            AlertDialog(
                onDismissRequest = { showEditLimitDialog = false },
                title = { Text(strings.creditLimitLabel) },
                text = {
                    OutlinedTextField(
                        value = limitInput,
                        onValueChange = { limitInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("${strings.creditLimitLabel} (${customer.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_limit_input")
                    )
                },
                dismissButton = { TextButton(onClick = { showEditLimitDialog = false }) { Text(strings.cancel) } },
                confirmButton = {
                    Button(
                        onClick = {
                            val newLimit = limitInput.toDoubleOrNull() ?: 0.0
                            vm.updateCustomer(customer.copy(creditLimit = newLimit))
                            showEditLimitDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) { Text(strings.save) }
                }
            )
        }
    }

    voucherCustomer?.let { (targetCust, isReceipt) ->
        var amountStr by remember { mutableStateOf("") }
        var paymentMethod by remember { mutableStateOf("نقدي") }
        var notes by remember { mutableStateOf("") }
        var voucherDate by remember { mutableStateOf(System.currentTimeMillis()) }
        var showDatePicker by remember { mutableStateOf(false) }
        val dFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }

        AlertDialog(
            onDismissRequest = { voucherCustomer = null },
            title = { Text("${if (isReceipt) strings.receiptVoucher else strings.paymentVoucher} - ${targetCust.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("المبلغ (${targetCust.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payment_amount_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("نقدي", "تحويل بنكي").forEach { method ->
                            FilterChip(selected = paymentMethod == method, onClick = { paymentMethod = method }, label = { Text(method) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات السند") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("${strings.dateLabel}: ${dFormat.format(Date(voucherDate))}")
                    }
                }
            },
            dismissButton = { TextButton(onClick = { voucherCustomer = null }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountStr.toBigDecimalOrNull() ?: BigDecimal.ZERO
                        if (amt > BigDecimal.ZERO) {
                            if (isReceipt) {
                                vm.recordPayment(
                                    type = "receipt",
                                    partyId = targetCust.id,
                                    partyName = targetCust.name,
                                    amount = amt,
                                    paymentMethod = paymentMethod,
                                    date = voucherDate,
                                    notes = notes.trim()
                                )
                            } else {
                                vm.processDisbursement(targetCust.id, targetCust.name, amt.toDouble(), voucherDate, targetCust.currency, paymentMethod, notes.trim(), affectCustomerBalance = true)
                            }
                            voucherCustomer = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isReceipt) BrandGreen else BrandGold),
                    modifier = Modifier.testTag("save_payment_button")
                ) { Text(strings.save) }
            }
        )

        if (showDatePicker) {
            val datePickerState = rememberDatePickerState(initialSelectedDateMillis = voucherDate)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = { datePickerState.selectedDateMillis?.let { voucherDate = it }; showDatePicker = false }) { Text(strings.ok) }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) } }
            ) { DatePicker(state = datePickerState) }
        }
    }

    previewFile?.let { (file, title) ->
        PdfPreviewDialog(file = file, title = title, onDismiss = { previewFile = null })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerEditorDialog(
    initialCustomer: Customer?,
    defaultCurrency: String,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onSave: (Customer) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initialCustomer?.name ?: "") }
    var phone by remember { mutableStateOf(initialCustomer?.phone ?: "") }
    var address by remember { mutableStateOf(initialCustomer?.address ?: "") }
    var currency by remember { mutableStateOf(initialCustomer?.currency ?: defaultCurrency) }
    var showCurrMenu by remember { mutableStateOf(false) }
    var tier by remember {
        mutableStateOf(
            when (initialCustomer?.tier) {
                "ذهبي", "ملتزم", "مماطل", "متوقف", "محظور آجل" -> initialCustomer.tier
                else -> "تلقائي"
            }
        )
    }
    var manualStars by remember { mutableStateOf((initialCustomer?.manualRatingStars ?: 0).coerceIn(0, 5)) }
    var creditLimitStr by remember {
        mutableStateOf(if ((initialCustomer?.creditLimit ?: 0.0) > 0.0) initialCustomer!!.creditLimit.toString() else "")
    }
    var isBlocked by remember { mutableStateOf(initialCustomer?.isCreditBlocked ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialCustomer == null) "إضافة عميل جديد" else "تعديل بيانات العميل") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!errorMessage.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = BrandRed.copy(alpha = 0.12f)),
                        modifier = Modifier.fillMaxWidth().testTag("customer_duplicate_error")
                    ) {
                        Text(
                            text = errorMessage,
                            color = BrandRed,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("customer_name_input"))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف (مع مفتاح الدولة)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(strings.addressLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = creditLimitStr, onValueChange = { creditLimitStr = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("${strings.creditLimitLabel} (0 = بدون سقف)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth().testTag("customer_credit_limit_input"))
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
                Text("تصنيف العميل:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("تلقائي", "ذهبي", "ملتزم", "مماطل", "متوقف").forEach { option ->
                        FilterChip(selected = tier == option, onClick = { tier = option }, label = { Text(option) })
                    }
                }
                Text("تقييم النجوم (0 = تلقائي):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = manualStars == 0,
                        onClick = { manualStars = 0 },
                        label = { Text("تلقائي") }
                    )
                    Row {
                        for (star in 1..5) {
                            IconButton(onClick = { manualStars = star }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    imageVector = if (star <= manualStars) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "$star نجوم",
                                    tint = if (star <= manualStars) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("حظر البيع بالآجل", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isBlocked, onCheckedChange = { isBlocked = it })
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val base = initialCustomer ?: Customer(name = name.trim())
                        onSave(
                            base.copy(
                                name = name.trim(),
                                phone = phone.trim(),
                                address = address.trim(),
                                creditLimit = creditLimitStr.toDoubleOrNull() ?: 0.0,
                                currency = currency,
                                tier = if (isBlocked) "محظور آجل" else tier,
                                manualRatingStars = manualStars,
                                isCreditBlocked = isBlocked
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("save_customer_button")
            ) { Text(strings.save) }
        }
    )
}
