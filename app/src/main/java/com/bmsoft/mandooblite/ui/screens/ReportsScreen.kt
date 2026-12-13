package com.bmsoft.mandooblite.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.mandooblite.JournalTrialBalanceReport
import com.bmsoft.mandooblite.MainViewModel
import com.bmsoft.mandooblite.data.AppPermission
import com.bmsoft.mandooblite.data.Customer
import com.bmsoft.mandooblite.data.CustomerAnalytics
import com.bmsoft.mandooblite.data.CustomerBehaviorClass
import com.bmsoft.mandooblite.data.MandoobRepository
import com.bmsoft.mandooblite.data.hasPermission
import com.bmsoft.mandooblite.ui.components.AdvancedFilterState
import com.bmsoft.mandooblite.ui.components.CompactSearchFilterBar
import com.bmsoft.mandooblite.ui.components.CustomerEvaluationDialog
import com.bmsoft.mandooblite.ui.components.CustomerRulesFormulaDialog
import com.bmsoft.mandooblite.ui.components.CustomerStarsRow
import com.bmsoft.mandooblite.ui.components.PdfPreviewDialog
import com.bmsoft.mandooblite.ui.components.StatementTableHeader
import com.bmsoft.mandooblite.ui.components.isDateInFilter
import com.bmsoft.mandooblite.ui.components.startOfDayMillis
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.theme.BrandAmber
import com.bmsoft.mandooblite.ui.theme.BrandBlue
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandPurple
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.utils.PdfHelper
import com.bmsoft.mandooblite.utils.ShareHelper
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class RepQuickReport(val titleAr: String) {
    DAILY_INFLOW_OUTFLOW("تقرير الدخل والخرج اليومي"),
    DAILY_COLLECTION("تقرير التحصيل اليومي"),
    DELINQUENT_CUSTOMERS("تقرير العملاء المتأخرين"),
    LOW_STOCK_PRODUCTS("تقرير نواقص السيارة")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    vm: MainViewModel,
    initialTab: Int = 0,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val inventoryLots by vm.inventoryLots.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val suppliers by vm.suppliers.collectAsStateWithLifecycle()
    val analytics by vm.customerAnalytics.collectAsStateWithLifecycle()
    val trialBalance by vm.trialBalance.collectAsStateWithLifecycle()
    val todayProfit by vm.todayProfit.collectAsStateWithLifecycle()
    val totalReceivables by vm.totalReceivables.collectAsStateWithLifecycle()
    val salesGuards by vm.salesGuards.collectAsStateWithLifecycle()
    val customerRules by vm.customerRules.collectAsStateWithLifecycle()
    val repProfile by vm.repProfile.collectAsStateWithLifecycle()
    val appearance by vm.appearance.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val hasAdminAccount by vm.hasAdminAccount.collectAsStateWithLifecycle()
    val canViewReports = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.VIEW_REPORTS) == true)

    BackHandler { onNavigateBack() }

    val coroutineScope = rememberCoroutineScope()
    // 0 = بسيط (الافتراضي), 1 = متقدم - للمحاسب
    var reportMode by remember { mutableIntStateOf(if (initialTab > 0) 1 else 0) }
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 6)) }
    var activeQuickReport by remember { mutableStateOf<RepQuickReport?>(RepQuickReport.DAILY_INFLOW_OUTFLOW) }
    var journalTrialBalance by remember { mutableStateOf<JournalTrialBalanceReport?>(null) }

    LaunchedEffect(initialTab) {
        if (initialTab > 0) {
            reportMode = 1
            selectedTab = initialTab.coerceIn(0, 6)
        }
    }

    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var filterState by remember(repProfile.defaultCurrency) {
        mutableStateOf(AdvancedFilterState(selectedCurrency = repProfile.defaultCurrency))
    }
    var selectedDrawingsCustomer by remember(customers) { mutableStateOf<Customer?>(customers.firstOrNull()) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var evaluatingCustomer by remember { mutableStateOf<CustomerAnalytics?>(null) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val filteredTransactions = remember(transactions, searchQuery, filterState) {
        val q = searchQuery.trim()
        transactions.filter { tx ->
            val matchesDate = isDateInFilter(tx.date, filterState)
            val matchesQuery = q.isEmpty() ||
                tx.partyName.contains(q, ignoreCase = true) ||
                (tx.productName?.contains(q, ignoreCase = true) == true)
            matchesDate && matchesQuery
        }
    }

    val salesTotal = filteredTransactions.filter { it.type == "sale" }.sumOf { it.amount }
    val purchasesTotal = filteredTransactions.filter { it.type == "purchase" }.sumOf { it.amount }
    val salesNet = filteredTransactions.filter { it.type == "sale" }.sumOf { it.profit - it.loss }
    val returnsNet = filteredTransactions.filter { it.type == "return" }.sumOf { it.profit - it.loss }
    val grossProfit = salesNet - returnsNet
    val returnsTotal = filteredTransactions.filter { it.type == "return" }.sumOf { it.amount }
    val receiptsTotal = filteredTransactions.filter { it.type == "payment" }.sumOf { it.amount }
    val expensesTotal = filteredTransactions.filter { it.type == "disbursement" }.sumOf { it.amount }
    val netProfit = grossProfit - expensesTotal
    val currencySuffix = repProfile.defaultCurrency
    val dateFormat = remember { SimpleDateFormat("yy/MM/dd", Locale.US) }

    val productMovements = remember(products, filteredTransactions, inventoryLots, searchQuery) {
        val q = searchQuery.trim()
        MandoobRepository.computeProductMovements(products, filteredTransactions, inventoryLots)
            .filter { q.isEmpty() || it.product.name.contains(q, ignoreCase = true) }
    }

    val now = remember { System.currentTimeMillis() }
    val expiryHorizon = remember(now) { now + (30L * 86_400_000L) }
    val expiryBatches = remember(inventoryLots, products, searchQuery) {
        val q = searchQuery.trim()
        val trackedLots = inventoryLots.filter {
            it.remainingQty > 0 && it.expiryDate != null &&
                (q.isEmpty() || it.productName.contains(q, ignoreCase = true) || it.supplierName.contains(q, ignoreCase = true))
        }
        val lotProdIds = trackedLots.map { it.productId }.toSet()
        val fallbackProds = products.filter {
            it.expiryDate != null && it.id !in lotProdIds &&
                (q.isEmpty() || it.name.contains(q, ignoreCase = true))
        }
        trackedLots to fallbackProds
    }

    val dayStart = remember { startOfDayMillis() }
    val todayTransactions = remember(transactions, dayStart) {
        transactions.filter { it.date >= dayStart }.sortedByDescending { it.date }
    }
    val todaySales = remember(todayTransactions) {
        todayTransactions.filter { it.type == "sale" }.sumOf { it.amount }
    }

    // حساب الدخل والخرج اليومي (نقدي ومحافظ بنكية مقابل مشتريات ومصروفات)
    val todayCashInSales = remember(todayTransactions) {
        todayTransactions.filter {
            it.type == "sale" && !it.paymentMethod.equals("آجل", ignoreCase = true) && !it.paymentMethod.equals("Credit", ignoreCase = true)
        }
    }
    val todayReceiptVouchers = remember(todayTransactions) {
        todayTransactions.filter { it.type == "payment" }
    }
    val todayCashInflowList = remember(todayCashInSales, todayReceiptVouchers) {
        (todayCashInSales + todayReceiptVouchers).sortedByDescending { it.date }
    }
    val todayCashInCashOnly = remember(todayCashInflowList) {
        todayCashInflowList.filter { it.paymentMethod.contains("نقد") || it.paymentMethod.equals("Cash", ignoreCase = true) }.sumOf { it.amount }
    }
    val todayWalletInTotal = remember(todayCashInflowList) {
        todayCashInflowList.filter { !(it.paymentMethod.contains("نقد") || it.paymentMethod.equals("Cash", ignoreCase = true)) }.sumOf { it.amount }
    }
    val todayTotalInflow = todayCashInCashOnly + todayWalletInTotal

    val todayOutflowList = remember(todayTransactions) {
        todayTransactions.filter { tx ->
            val isCredit = tx.paymentMethod == "آجل" || tx.paymentMethod.equals("Credit", ignoreCase = true)
            tx.type == "disbursement" || tx.type == "supplier_payment" || ((tx.type == "purchase" || tx.type == "return") && !isCredit)
        }.sortedByDescending { it.date }
    }
    val todayPurchasesOut = remember(todayOutflowList) {
        todayOutflowList.filter { it.type == "purchase" || it.type == "supplier_payment" }.sumOf { it.amount }
    }
    val todayExpensesOut = remember(todayOutflowList) {
        todayOutflowList.filter { it.type == "disbursement" || it.type == "return" }.sumOf { it.amount }
    }
    val todayTotalOutflow = todayPurchasesOut + todayExpensesOut
    val todayNetCashFlow = todayTotalInflow - todayTotalOutflow

    val delinquentCustomers = remember(analytics) {
        analytics.filter {
            it.behaviorClass == CustomerBehaviorClass.DELINQUENT ||
                it.overdueCount > 0 ||
                it.customer.isCreditBlocked
        }
    }
    val lowCarStockProducts = remember(products) {
        products.filter { !it.isService && it.quantityCar <= it.minQuantityCar }
            .sortedBy { it.quantityCar }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.reportsTitle, color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("reports_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.close, tint = Color.White)
                    }
                },
                actions = {
                    if (reportMode == 1) {
                        IconButton(onClick = { showSearch = !showSearch }, modifier = Modifier.testTag("reports_filter_toggle")) {
                            Icon(Icons.Filled.Search, contentDescription = "بحث وفلترة", tint = Color.White)
                        }
                    }
                    IconButton(
                        onClick = {
                            val (file, title) = if (reportMode == 0) {
                                when (activeQuickReport) {
                                    RepQuickReport.DELINQUENT_CUSTOMERS -> PdfHelper.generateCustomerBehaviorPdf(
                                        context, delinquentCustomers, repProfile, appearance.pdfTheme
                                    ) to "تقرير العملاء المتأخرين"
                                    RepQuickReport.LOW_STOCK_PRODUCTS -> PdfHelper.generateProductsReportPdf(
                                        context, lowCarStockProducts, repProfile, appearance.pdfTheme
                                    ) to "تقرير نواقص السيارة"
                                    RepQuickReport.DAILY_COLLECTION -> PdfHelper.generateFinancialReportPdf(
                                        context = context,
                                        reportTitle = "تقرير التحصيل اليومي",
                                        summaryLines = listOf(
                                            "إجمالي التحصيل والمبيعات النقدية اليوم: ${fmt(todayTotalInflow)} $currencySuffix"
                                        ),
                                        transactions = todayCashInflowList,
                                        repProfile = repProfile,
                                        pdfTheme = appearance.pdfTheme
                                    ) to "تقرير التحصيل اليومي"
                                    else -> PdfHelper.generateFinancialReportPdf(
                                        context = context,
                                        reportTitle = "تقرير الدخل والخرج اليومي",
                                        summaryLines = listOf(
                                            "الداخل (نقدي: ${fmt(todayCashInCashOnly)} • محافظ/بنك: ${fmt(todayWalletInTotal)}): ${fmt(todayTotalInflow)} $currencySuffix",
                                            "الخارج (مشتريات: ${fmt(todayPurchasesOut)} • مصروفات ومرتجع: ${fmt(todayExpensesOut)}): ${fmt(todayTotalOutflow)} $currencySuffix",
                                            "صافي حركة اليوم: ${fmt(todayNetCashFlow)} $currencySuffix"
                                        ),
                                        transactions = todayCashInflowList + todayOutflowList,
                                        repProfile = repProfile,
                                        pdfTheme = appearance.pdfTheme
                                    ) to "تقرير الدخل والخرج اليومي"
                                }
                            } else {
                                when (selectedTab) {
                                    0 -> PdfHelper.generateFinancialReportPdf(
                                        context = context,
                                        reportTitle = "قائمة الدخل والأرباح والخسائر",
                                        summaryLines = listOf(
                                            "إجمالي المبيعات: ${fmt(salesTotal)} $currencySuffix   •   المشتريات: ${fmt(purchasesTotal)} $currencySuffix",
                                            "المرتجعات: ${fmt(returnsTotal)} $currencySuffix   •   المقبوضات: ${fmt(receiptsTotal)} $currencySuffix",
                                            "إجمالي الربح: ${fmt(grossProfit)} $currencySuffix   •   المصروفات والصرف: ${fmt(expensesTotal)} $currencySuffix",
                                            "صافي الربح المحاسبي: ${fmt(netProfit)} $currencySuffix"
                                        ),
                                        transactions = filteredTransactions,
                                        repProfile = repProfile,
                                        pdfTheme = appearance.pdfTheme
                                    ) to "قائمة الدخل والأرباح والخسائر"
                                    1 -> PdfHelper.generateProductMovementPdf(
                                        context, productMovements, repProfile, appearance.pdfTheme
                                    ) to "تقرير حركة الأصناف"
                                    2 -> PdfHelper.generateBatchExpiryPdf(
                                        context, inventoryLots, products, repProfile, appearance.pdfTheme
                                    ) to "تقرير الصلاحية والدفعات"
                                    3 -> PdfHelper.generateCustomerBehaviorPdf(
                                        context, analytics, repProfile, appearance.pdfTheme
                                    ) to "تقرير تصنيف والتزام العملاء"
                                    4 -> {
                                        val cust = selectedDrawingsCustomer ?: customers.firstOrNull()
                                        if (cust != null) {
                                            val draws = MandoobRepository.computeCustomerProductDrawings(cust.id, filteredTransactions)
                                            val paid = filteredTransactions.filter { it.partyId == cust.id && it.type == "payment" }.sumOf { it.amount }
                                            PdfHelper.generateCustomerProductDrawingsPdf(
                                                context, cust, draws, paid, repProfile, appearance.pdfTheme
                                            ) to "مسحوبات ${cust.name}"
                                        } else {
                                            PdfHelper.generateCustomersSummaryPdf(
                                                context, customers, repProfile, strings.filterAll, appearance.pdfTheme
                                            ) to "تقرير العملاء"
                                        }
                                    }
                                    5 -> PdfHelper.generateSuppliersSummaryPdf(
                                        context, suppliers, repProfile, appearance.pdfTheme
                                    ) to "تقرير الموردين والسداد"
                                    else -> PdfHelper.generateTrialBalancePdf(
                                        context, trialBalance, salesGuards.valuationMethod, repProfile, appearance.pdfTheme
                                    ) to "ميزان المراجعة المحاسبي (CPA)"
                                }
                            }
                            previewFile = file to title
                        },
                        modifier = Modifier.testTag("reports_print_button")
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
            if (!canViewReports) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "عذراً، ليست لديك صلاحية عرض التقارير وميزان المراجعة. يرجى مراجعة المدير.",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandRed,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 880.dp)
                        .fillMaxSize()
                ) {
                    // مبدّل النمط المزدوج: بسيط vs متقدم - للمحاسب
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0 to "بسيط (تقرير اليوم والمندوب)", 1 to "متقدم - للمحاسب (CPA)").forEach { (idx, label) ->
                                val selected = reportMode == idx
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) BrandBlue else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { reportMode = idx }
                                        .testTag(if (idx == 0) "reports_mode_simple" else "reports_mode_advanced")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (reportMode == 0) {
                        // ==================== الوضع البسيط ====================
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 4 بطاقات ملخص اليوم الفوري
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SimpleKpiCard(
                                        title = "مبيعات اليوم",
                                        value = "${fmt(todaySales)} $currencySuffix",
                                        accent = BrandBlue,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SimpleKpiCard(
                                        title = "أرباح اليوم",
                                        value = "${fmt(todayProfit)} $currencySuffix",
                                        accent = BrandGreen,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SimpleKpiCard(
                                        title = "ديون العملاء",
                                        value = "${fmt(totalReceivables)} $currencySuffix",
                                        accent = BrandRed,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SimpleKpiCard(
                                        title = "نواقص السيارة",
                                        value = "${lowCarStockProducts.size} صنف",
                                        accent = BrandAmber,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // شرائح التقارير الفورية البسيطة
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(RepQuickReport.entries) { report ->
                                        val selected = activeQuickReport == report
                                        FilterChip(
                                            selected = selected,
                                            onClick = { activeQuickReport = report },
                                            label = { Text(report.titleAr, maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = BrandBlue,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("quick_chip_${report.name}")
                                        )
                                    }
                                }
                            }

                            val currentQuick = activeQuickReport ?: RepQuickReport.DAILY_INFLOW_OUTFLOW
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, BrandBlue.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = currentQuick.titleAr,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandBlue
                                        )

                                        when (currentQuick) {
                                            RepQuickReport.DAILY_INFLOW_OUTFLOW -> {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = BrandGreen.copy(alpha = 0.10f),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Icon(Icons.Filled.ArrowDownward, contentDescription = null, tint = BrandGreen)
                                                                Spacer(Modifier.width(4.dp))
                                                                Text("الداخل اليوم", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = BrandGreen)
                                                            }
                                                            Text(
                                                                text = "${fmt(todayTotalInflow)} $currencySuffix",
                                                                style = MaterialTheme.typography.titleMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = BrandGreen,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = "نقدي: ${fmt(todayCashInCashOnly)}\nمحافظ/بنك: ${fmt(todayWalletInTotal)}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = BrandRed.copy(alpha = 0.10f),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Icon(Icons.Filled.ArrowUpward, contentDescription = null, tint = BrandRed)
                                                                Spacer(Modifier.width(4.dp))
                                                                Text("الخارج اليوم", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = BrandRed)
                                                            }
                                                            Text(
                                                                text = "${fmt(todayTotalOutflow)} $currencySuffix",
                                                                style = MaterialTheme.typography.titleMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = BrandRed,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = "مشتريات: ${fmt(todayPurchasesOut)}\nمصروفات ومرتجع: ${fmt(todayExpensesOut)}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (todayNetCashFlow >= 0) BrandBlue.copy(alpha = 0.10f) else BrandAmber.copy(alpha = 0.14f),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("صافي حركة الصندوق والمحافظ اليوم", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                                        Text(
                                                            text = "${fmt(todayNetCashFlow)} $currencySuffix",
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (todayNetCashFlow >= 0) BrandBlue else BrandRed,
                                                            maxLines = 1,
                                                            softWrap = false
                                                        )
                                                    }
                                                }
                                            }

                                            RepQuickReport.DAILY_COLLECTION -> {
                                                Text(
                                                    text = "إجمالي التحصيل اليوم: ${fmt(todayTotalInflow)} $currencySuffix (عدد الحركات: ${todayCashInflowList.size})",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }

                                            RepQuickReport.DELINQUENT_CUSTOMERS -> {
                                                val totalDelinquentDebt = delinquentCustomers.filter { it.customer.balance > 0 }.sumOf { it.customer.balance }
                                                Text(
                                                    text = "عدد المتأخرين: ${delinquentCustomers.size} • إجمالي المديونية: ${fmt(totalDelinquentDebt)} $currencySuffix",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }

                                            RepQuickReport.LOW_STOCK_PRODUCTS -> {
                                                Text(
                                                    text = "الأصناف التي وصلت لحد التنبيه في السيارة: ${lowCarStockProducts.size} صنف",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        // أزرار التصدير الفوري
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    val (file, title) = when (currentQuick) {
                                                        RepQuickReport.DAILY_INFLOW_OUTFLOW -> PdfHelper.generateFinancialReportPdf(
                                                            context = context,
                                                            reportTitle = "تقرير الدخل والخرج اليومي",
                                                            summaryLines = listOf(
                                                                "الداخل (نقدي: ${fmt(todayCashInCashOnly)} • محافظ/بنك: ${fmt(todayWalletInTotal)}): ${fmt(todayTotalInflow)} $currencySuffix",
                                                                "الخارج (مشتريات: ${fmt(todayPurchasesOut)} • مصروفات ومرتجع: ${fmt(todayExpensesOut)}): ${fmt(todayTotalOutflow)} $currencySuffix",
                                                                "صافي حركة اليوم: ${fmt(todayNetCashFlow)} $currencySuffix"
                                                            ),
                                                            transactions = todayCashInflowList + todayOutflowList,
                                                            repProfile = repProfile,
                                                            pdfTheme = appearance.pdfTheme
                                                        ) to "تقرير الدخل والخرج اليومي"
                                                        RepQuickReport.DAILY_COLLECTION -> PdfHelper.generateFinancialReportPdf(
                                                            context = context,
                                                            reportTitle = "تقرير التحصيل اليومي",
                                                            summaryLines = listOf("إجمالي التحصيل النقدي اليوم: ${fmt(todayTotalInflow)} $currencySuffix"),
                                                            transactions = todayCashInflowList,
                                                            repProfile = repProfile,
                                                            pdfTheme = appearance.pdfTheme
                                                        ) to "تقرير التحصيل اليومي"
                                                        RepQuickReport.DELINQUENT_CUSTOMERS -> PdfHelper.generateCustomerBehaviorPdf(
                                                            context, delinquentCustomers, repProfile, appearance.pdfTheme
                                                        ) to "تقرير العملاء المتأخرين"
                                                        RepQuickReport.LOW_STOCK_PRODUCTS -> PdfHelper.generateProductsReportPdf(
                                                            context, lowCarStockProducts, repProfile, appearance.pdfTheme
                                                        ) to "تقرير نواقص السيارة"
                                                    }
                                                    previewFile = file to title
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                                modifier = Modifier.weight(1f).testTag("quick_report_export_pdf_button")
                                            ) {
                                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = BrandGold)
                                                Spacer(Modifier.width(6.dp))
                                                Text("تصدير PDF", maxLines = 1)
                                            }
                                            Button(
                                                onClick = {
                                                    val dateStamp = SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())
                                                    val msg = buildString {
                                                        append("*${repProfile.companyName.ifBlank { "مندوب لايت" }}*\n")
                                                        append("*${currentQuick.titleAr}* ($dateStamp)\n")
                                                        append("----------------\n")
                                                        when (currentQuick) {
                                                            RepQuickReport.DAILY_INFLOW_OUTFLOW -> {
                                                                append("• الداخل اليوم: ${fmt(todayTotalInflow)} $currencySuffix (نقدي: ${fmt(todayCashInCashOnly)} | محافظ/بنك: ${fmt(todayWalletInTotal)})\n")
                                                                append("• الخارج اليوم: ${fmt(todayTotalOutflow)} $currencySuffix (مشتريات: ${fmt(todayPurchasesOut)} | مصروفات: ${fmt(todayExpensesOut)})\n")
                                                                append("• الصافي: ${fmt(todayNetCashFlow)} $currencySuffix\n")
                                                            }
                                                            RepQuickReport.DAILY_COLLECTION -> {
                                                                append("إجمالي التحصيل: ${fmt(todayTotalInflow)} $currencySuffix\n")
                                                                todayCashInflowList.take(15).forEach { tx ->
                                                                    append("• ${tx.partyName}: ${fmt(tx.amount)} ${tx.currency}\n")
                                                                }
                                                            }
                                                            RepQuickReport.DELINQUENT_CUSTOMERS -> {
                                                                delinquentCustomers.take(15).forEach { item ->
                                                                    append("• ${item.customer.name}: ${fmt(item.customer.balance)} ${item.customer.currency} (تأخر ${item.maxOverdueDays} يوم)\n")
                                                                }
                                                            }
                                                            RepQuickReport.LOW_STOCK_PRODUCTS -> {
                                                                lowCarStockProducts.take(15).forEach { prod ->
                                                                    append("• ${prod.name}: بالسيارة ${prod.quantityCar} ${prod.unit}\n")
                                                                }
                                                            }
                                                        }
                                                    }
                                                    ShareHelper.sendWhatsAppMessage(context, "", msg)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                                                modifier = Modifier.weight(1f).testTag("quick_report_share_whatsapp_button")
                                            ) {
                                                Icon(Icons.Filled.Share, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text("واتساب", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }

                            // قائمة التفاصيل السفلية للتقرير البسيط المختار
                            when (currentQuick) {
                                RepQuickReport.DAILY_INFLOW_OUTFLOW -> {
                                    val combined = (todayCashInflowList + todayOutflowList).sortedByDescending { it.date }
                                    if (combined.isEmpty()) {
                                        item {
                                            Text("لا توجد حركات دخل أو خرج مسجلة اليوم.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    } else {
                                        items(combined, key = { "io_${it.id}" }) { tx ->
                                            val isIn = tx.type == "payment" || tx.type == "sale"
                                            Card(
                                                shape = RoundedCornerShape(12.dp),
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = if (isIn) "دخل" else "خرج",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isIn) BrandGreen else BrandRed,
                                                        modifier = Modifier.weight(0.16f)
                                                    )
                                                    Text(
                                                        text = "${tx.partyName.ifBlank { "مصروفات عامة" }}\n${tx.notes.ifBlank { tx.productName ?: tx.paymentMethod }}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(0.46f)
                                                    )
                                                    Text(
                                                        text = tx.paymentMethod,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(0.16f)
                                                    )
                                                    Text(
                                                        text = fmt(tx.amount),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isIn) BrandGreen else BrandRed,
                                                        textAlign = TextAlign.End,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(0.22f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                RepQuickReport.DAILY_COLLECTION -> {
                                    items(todayCashInflowList, key = { "col_${it.id}" }) { tx ->
                                        Card(
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (tx.type == "payment") "قبض" else "نقدي",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BrandGreen,
                                                    modifier = Modifier.weight(0.18f)
                                                )
                                                Text(
                                                    text = tx.partyName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(0.44f)
                                                )
                                                Text(
                                                    text = tx.paymentMethod,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.weight(0.16f)
                                                )
                                                Text(
                                                    text = fmt(tx.amount),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BrandBlue,
                                                    textAlign = TextAlign.End,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.weight(0.22f)
                                                )
                                            }
                                        }
                                    }
                                }

                                RepQuickReport.DELINQUENT_CUSTOMERS -> {
                                    items(delinquentCustomers, key = { "del_${it.customer.id}" }) { item ->
                                        Card(
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(0.46f)) {
                                                    Text(item.customer.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    CustomerStarsRow(stars = item.ratingStars, starSize = 11.dp)
                                                }
                                                Text(
                                                    text = if (item.maxOverdueDays > 0) "تأخر ${item.maxOverdueDays}ي" else "التزام ${item.compliancePercent}%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = BrandRed,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    modifier = Modifier.weight(0.26f)
                                                )
                                                Text(
                                                    text = fmt(item.customer.balance),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BrandRed,
                                                    textAlign = TextAlign.End,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.weight(0.28f)
                                                )
                                            }
                                        }
                                    }
                                }

                                RepQuickReport.LOW_STOCK_PRODUCTS -> {
                                    items(lowCarStockProducts, key = { "low_${it.id}" }) { prod ->
                                        Card(
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${prod.name} (${prod.unit})", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.50f))
                                                Text("سيارة: ${prod.quantityCar}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandRed, maxLines = 1, modifier = Modifier.weight(0.25f))
                                                Text("مستودع: ${prod.quantityStore}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandBlue, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.weight(0.25f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // ==================== الوضع المتقدم - للمحاسب (CPA) ====================
                        CompactSearchFilterBar(
                            visible = showSearch,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            searchPlaceholder = "ابحث بالعميل أو المورد أو الصنف...",
                            filterState = filterState,
                            onFilterStateChange = { filterState = it }
                        )

                        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 8.dp) {
                            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("الأرباح والخسائر") })
                            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("حركة الأصناف والتقييم") })
                            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("الصلاحية والدفعات") })
                            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("التزام العملاء") })
                            Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text("مسحوبات العملاء") })
                            Tab(selected = selectedTab == 5, onClick = { selectedTab = 5 }, text = { Text("الموردين والذمم") })
                            Tab(selected = selectedTab == 6, onClick = { selectedTab = 6 }, text = { Text("ميزان المراجعة CPA") })
                        }

                        when (selectedTab) {
                            0 -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item { ReportStatementRow("إجمالي المبيعات", "${fmt(salesTotal)} $currencySuffix", BrandBlue) }
                                    item { ReportStatementRow("إجمالي المشتريات", "${fmt(purchasesTotal)} $currencySuffix", BrandPurple) }
                                    item { ReportStatementRow("مجمل ربح المبيعات", "${fmt(grossProfit)} $currencySuffix", BrandGreen) }
                                    item { ReportStatementRow("إجمالي المرتجعات", "${fmt(returnsTotal)} $currencySuffix", BrandAmber) }
                                    item { ReportStatementRow("سندات القبض (التحصيل)", "${fmt(receiptsTotal)} $currencySuffix", BrandGreen) }
                                    item { ReportStatementRow("سندات الصرف والمصروفات", "${fmt(expensesTotal)} $currencySuffix", BrandRed) }
                                    item {
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = BrandPurple.copy(alpha = 0.12f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("صافي الربح المحاسبي", style = MaterialTheme.typography.titleMedium, color = BrandPurple, modifier = Modifier.weight(1f))
                                                Text(
                                                    text = "${fmt(netProfit)} $currencySuffix",
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (netProfit >= 0) BrandGreen else BrandRed,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                val totalValuation = productMovements.sumOf { it.stockValuation }
                                val totalCogs = productMovements.sumOf { it.cogsAmount }
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("تقييم المخزون (${salesGuards.valuationMethod.name}): ${fmt(totalValuation)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandBlue, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Text("COGS: ${fmt(totalCogs)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandPurple, maxLines = 1, softWrap = false)
                                        }
                                    }
                                    StatementTableHeader("وارد/مرتجع", "الصنف / الربح", "المباع", "المتبقي / التقييم")
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        items(productMovements, key = { it.product.id }) { m ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("+${m.purchasedQty} / ر:${m.returnedQty}", style = MaterialTheme.typography.labelMedium, maxLines = 1, modifier = Modifier.weight(0.22f))
                                                Text(
                                                    text = "${m.product.name}\nربح: ${fmt(m.netProfit)} • تكلفة: ${fmt(m.cogsAmount)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(0.36f)
                                                )
                                                Text("${m.soldQty}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = BrandBlue, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.weight(0.14f))
                                                Text(
                                                    text = "${m.product.quantityCar}\n${fmt(m.stockValuation)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (m.product.quantityCar <= m.product.minQuantityCar) BrandRed else BrandGreen,
                                                    textAlign = TextAlign.End,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(0.28f)
                                                )
                                            }
                                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                        }
                                    }
                                }
                            }

                            2 -> {
                                val (trackedLots, fallbackProds) = expiryBatches
                                Column(modifier = Modifier.fillMaxSize()) {
                                    StatementTableHeader("الانتهاء", "الصنف / الدفعة", "المتبقي", "الحالة")
                                    if (trackedLots.isEmpty() && fallbackProds.isEmpty()) {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text("لا توجد دفعات أو أصناف بتاريخ صلاحية محدد بعد.")
                                        }
                                    } else {
                                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                                            items(trackedLots.sortedBy { it.expiryDate }, key = { "lot_${it.id}" }) { lot ->
                                                val exp = lot.expiryDate ?: now
                                                val daysLeft = ((exp - now) / 86_400_000L).toInt()
                                                val (statusText, statusColor) = when {
                                                    daysLeft < 0 -> "منتهي" to BrandRed
                                                    daysLeft <= 30 -> "باقي $daysLeft يوم" to BrandAmber
                                                    else -> "سليم ($daysLeft يوم)" to BrandGreen
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(dateFormat.format(Date(exp)), style = MaterialTheme.typography.labelMedium, maxLines = 1, modifier = Modifier.weight(0.22f))
                                                    Text("${lot.productName}\nدفعة ${lot.batchCode.ifBlank { "#${lot.id}" }} • ${lot.supplierName.ifBlank { "افتتاحي" }}", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.36f))
                                                    Text("${lot.remainingQty}/${lot.initialQty}", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.weight(0.18f))
                                                    Text(statusText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = statusColor, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.24f))
                                                }
                                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                            }
                                            items(fallbackProds.sortedBy { it.expiryDate }, key = { "prod_${it.id}" }) { prod ->
                                                val exp = prod.expiryDate ?: now
                                                val daysLeft = ((exp - now) / 86_400_000L).toInt()
                                                val (statusText, statusColor) = when {
                                                    daysLeft < 0 -> "منتهي" to BrandRed
                                                    daysLeft <= 30 -> "باقي $daysLeft يوم" to BrandAmber
                                                    else -> "سليم ($daysLeft يوم)" to BrandGreen
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(dateFormat.format(Date(exp)), style = MaterialTheme.typography.labelMedium, maxLines = 1, modifier = Modifier.weight(0.22f))
                                                    Text("${prod.name} (${prod.unit})", style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.36f))
                                                    Text("${prod.quantityCar}", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.weight(0.18f))
                                                    Text(statusText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = statusColor, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.24f))
                                                }
                                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                            }
                                        }
                                    }
                                }
                            }

                            3 -> {
                                val q = searchQuery.trim()
                                val list = analytics.filter { q.isEmpty() || it.customer.name.contains(q, ignoreCase = true) }
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "سقف الذهبي: ${if (customerRules.goldMinPurchases <= 0) "تلقائي (${customerRules.goldAutoMultiplier}×)" else customerRules.goldMinPurchases.toInt()} • وزن الالتزام ${customerRules.complianceWeightPercent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = { showRulesDialog = true },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier.testTag("edit_customer_rules_shortcut")
                                        ) {
                                            Icon(Icons.Filled.Tune, contentDescription = null)
                                            Spacer(Modifier.width(4.dp))
                                            Text("تعديل المعادلة", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    StatementTableHeader("التصنيف", "العميل", "الالتزام", "الرصيد")
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        items(list, key = { it.customer.id }) { item ->
                                            var menuExpanded by remember { mutableStateOf(false) }
                                            val c = item.customer
                                            val classColor = when (item.behaviorClass) {
                                                CustomerBehaviorClass.GOLD_COMMITTED -> Color(0xFFB45309)
                                                CustomerBehaviorClass.REGULAR_COMMITTED -> BrandGreen
                                                CustomerBehaviorClass.DELINQUENT -> BrandRed
                                                CustomerBehaviorClass.STOPPED -> BrandAmber
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth().clickable { menuExpanded = true }.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(0.22f)) {
                                                    Text(item.behaviorClass.labelAr, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = classColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    CustomerStarsRow(stars = item.ratingStars, starSize = 11.dp)
                                                }
                                                Text("${c.name}\nمسحوب: ${fmt(item.totalPurchased)} • سداد: ${fmt(item.totalPaid)}", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.36f))
                                                Text("${item.compliancePercent}%\n${item.ratingScore}ن", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.18f))
                                                Text(fmt(kotlin.math.abs(c.balance)), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (c.balance > 0.005) BrandRed else BrandGreen, textAlign = TextAlign.End, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.24f))
                                                Box {
                                                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.width(36.dp)) {
                                                        Icon(Icons.Filled.MoreVert, contentDescription = "خيارات")
                                                    }
                                                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                                        DropdownMenuItem(text = { Text("تعديل التقييم والنجوم والتصنيف") }, onClick = { menuExpanded = false; evaluatingCustomer = item })
                                                        DropdownMenuItem(
                                                            text = { Text("إرسال رسالة تحذير / تذكير واتساب") },
                                                            onClick = {
                                                                menuExpanded = false
                                                                val msg = if (item.behaviorClass == CustomerBehaviorClass.DELINQUENT) {
                                                                    "تحذير تأخر سداد - ${repProfile.companyName}: الأخ ${c.name}، الرصيد المتأخر ${fmt(c.balance)} ${c.currency}."
                                                                } else {
                                                                    "مرحباً ${c.name}، نشكركم في ${repProfile.companyName} على التزامكم."
                                                                }
                                                                ShareHelper.sendWhatsAppMessage(context, c.phone, msg)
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

                            4 -> {
                                val activeCustomer = selectedDrawingsCustomer ?: customers.firstOrNull()
                                val drawings = remember(activeCustomer, filteredTransactions) {
                                    if (activeCustomer == null) emptyList()
                                    else MandoobRepository.computeCustomerProductDrawings(activeCustomer.id, filteredTransactions)
                                }
                                val paid = remember(activeCustomer, filteredTransactions) {
                                    if (activeCustomer == null) 0.0
                                    else filteredTransactions.filter { it.partyId == activeCustomer.id && it.type == "payment" }.sumOf { it.amount }
                                }
                                Column(modifier = Modifier.fillMaxSize()) {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(customers, key = { it.id }) { cust ->
                                            FilterChip(
                                                selected = activeCustomer?.id == cust.id,
                                                onClick = { selectedDrawingsCustomer = cust },
                                                label = { Text(cust.name) }
                                            )
                                        }
                                    }
                                    if (activeCustomer != null) {
                                        Card(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("إجمالي السداد: ${fmt(paid)} ${activeCustomer.currency}", color = BrandGreen, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                Text("المتبقي: ${fmt(kotlin.math.abs(activeCustomer.balance))}", color = if (activeCustomer.balance > 0) BrandRed else BrandGreen, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                            }
                                        }
                                        StatementTableHeader("الصنف", "مسحوب", "مرتجع", "صافي القيمة")
                                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                                            items(drawings, key = { it.productName }) { d ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(d.productName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.28f))
                                                    Text("${d.soldQty}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, modifier = Modifier.weight(0.22f))
                                                    Text("${d.returnedQty}", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.weight(0.20f))
                                                    Text(fmt(d.netAmount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = BrandBlue, textAlign = TextAlign.End, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.30f))
                                                }
                                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                            }
                                        }
                                    }
                                }
                            }

                            5 -> {
                                val totalCustomerDebts = customers.filter { it.balance > 0.005 }.sumOf { it.balance }
                                val totalSupOwed = suppliers.filter { it.balance > 0.005 }.sumOf { it.balance }
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("مستحقات لك عند العملاء: ${fmt(totalCustomerDebts)} $currencySuffix", color = BrandGreen, fontWeight = FontWeight.Bold)
                                            Text("مستحقات عليك للموردين: ${fmt(totalSupOwed)} $currencySuffix", color = BrandRed, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    StatementTableHeader("النوع", "الطرف", "العملة", "الرصيد")
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        items(suppliers, key = { "sup_${it.id}" }) { sup ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("مورد", style = MaterialTheme.typography.labelMedium, color = BrandPurple, modifier = Modifier.weight(0.20f))
                                                Text(sup.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.38f))
                                                Text(sup.currency, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End, modifier = Modifier.weight(0.16f))
                                                Text(fmt(kotlin.math.abs(sup.balance)), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandRed, textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.weight(0.26f))
                                            }
                                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                        }
                                        items(customers.sortedByDescending { kotlin.math.abs(it.balance) }, key = { "cust_${it.id}" }) { cust ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("عميل", style = MaterialTheme.typography.labelMedium, color = BrandBlue, modifier = Modifier.weight(0.20f))
                                                Text(cust.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.38f))
                                                Text(cust.currency, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End, modifier = Modifier.weight(0.16f))
                                                Text(fmt(kotlin.math.abs(cust.balance)), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = if (cust.balance > 0) BrandGreen else BrandAmber, textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.weight(0.26f))
                                            }
                                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                        }
                                    }
                                }
                            }

                            else -> {
                                val journalReport = journalTrialBalance
                                val balanced = journalReport?.isBalanced
                                    ?: (kotlin.math.abs(trialBalance.totalDebit - trialBalance.totalCredit) < 0.05)
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Button(
                                        onClick = {
                                            coroutineScope.launch {
                                                journalTrialBalance = vm.getTrialBalance()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("show_trial_balance_button")
                                    ) {
                                        Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = BrandGold)
                                        Spacer(Modifier.width(8.dp))
                                        Text("تحديث ميزان المراجعة (دفتر اليومية CPA)", fontWeight = FontWeight.Bold)
                                    }
                                    Card(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (balanced) BrandGreen.copy(alpha = 0.10f) else BrandRed.copy(alpha = 0.10f)
                                        )
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "ميزان المراجعة العام (${salesGuards.valuationMethod.labelAr}) • ${if (balanced) "متوازن محاسبياً" else "غير متوازن"}",
                                                fontWeight = FontWeight.Bold,
                                                color = if (balanced) BrandGreen else BrandRed,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            Text(
                                                text = "صافي الربح: ${fmt(trialBalance.netIncome)} $currencySuffix • قيمة المخزون: ${fmt(trialBalance.inventoryValuation)} $currencySuffix",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                    StatementTableHeader("الرمز", "اسم الحساب المحاسبي", "مدين", "دائن")
                                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                                        if (journalReport != null) {
                                            items(journalReport.rows, key = { it.code }) { row ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(row.code, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1, modifier = Modifier.weight(0.14f))
                                                    Text(row.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.38f))
                                                    Text(row.debit.toPlainString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandGreen, textAlign = TextAlign.End, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.24f))
                                                    Text(row.credit.toPlainString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandRed, textAlign = TextAlign.End, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.24f))
                                                }
                                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                            }
                                            item {
                                                Card(
                                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("الإجمالي", fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.52f))
                                                        Text(journalReport.totalDebit.toPlainString(), fontWeight = FontWeight.Bold, color = BrandGreen, textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.weight(0.24f))
                                                        Text(journalReport.totalCredit.toPlainString(), fontWeight = FontWeight.Bold, color = BrandRed, textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.weight(0.24f))
                                                    }
                                                }
                                            }
                                        } else {
                                            items(trialBalance.rows, key = { it.accountCode }) { row ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(row.accountCode, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1, modifier = Modifier.weight(0.14f))
                                                    Text(row.accountNameAr, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.38f))
                                                    Text(if (row.debit > 0.005) fmt(row.debit) else "-", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandGreen, textAlign = TextAlign.End, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.24f))
                                                    Text(if (row.credit > 0.005) fmt(row.credit) else "-", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandRed, textAlign = TextAlign.End, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.24f))
                                                }
                                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                            }
                                            item {
                                                Card(
                                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("الإجمالي المتوازن", fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.52f))
                                                        Text(fmt(trialBalance.totalDebit), fontWeight = FontWeight.Bold, color = BrandGreen, textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.weight(0.24f))
                                                        Text(fmt(trialBalance.totalCredit), fontWeight = FontWeight.Bold, color = BrandRed, textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.weight(0.24f))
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
    }

    if (showRulesDialog) {
        CustomerRulesFormulaDialog(
            initialRules = customerRules,
            onDismiss = { showRulesDialog = false },
            onSave = { updated ->
                vm.updateCustomerRules(updated)
                showRulesDialog = false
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

    previewFile?.let { (file, title) ->
        PdfPreviewDialog(file = file, title = title, onDismiss = { previewFile = null })
    }
}

@Composable
private fun SimpleKpiCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReportStatementRow(
    title: String,
    value: String,
    color: Color
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color, maxLines = 1, softWrap = false)
        }
    }
}

private fun fmt(value: Double): String = String.format(Locale.US, "%.2f", value)
