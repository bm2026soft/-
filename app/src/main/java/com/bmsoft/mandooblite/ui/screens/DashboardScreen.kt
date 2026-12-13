package com.bmsoft.mandooblite.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.mandooblite.MainViewModel
import com.bmsoft.mandooblite.data.AppLanguage
import com.bmsoft.mandooblite.data.AppPermission
import com.bmsoft.mandooblite.data.HomeTileId
import com.bmsoft.mandooblite.data.hasPermission
import com.bmsoft.mandooblite.ui.components.startOfDayMillis
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.theme.BrandAmber
import com.bmsoft.mandooblite.ui.theme.BrandBlue
import com.bmsoft.mandooblite.ui.theme.BrandBlueDark
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandPurple
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.ui.theme.BrandTeal
import com.bmsoft.mandooblite.utils.LicenseManager
import java.util.Locale

private data class ExtraShortcutMeta(
    val tileId: HomeTileId,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    vm: MainViewModel,
    onOpenInvoice: (mode: String) -> Unit,
    onOpenVouchers: (type: String) -> Unit,
    onOpenCustomers: (filter: String) -> Unit,
    onOpenSuppliers: (openPurchase: Boolean) -> Unit,
    onOpenLedger: (filter: String) -> Unit,
    onOpenProducts: () -> Unit,
    onOpenReports: (tab: Int) -> Unit,
    onOpenBulkMessaging: () -> Unit,
    onOpenActivation: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val licenseVersion by LicenseManager.licenseStateVersion.collectAsStateWithLifecycle()
    val repProfile by vm.repProfile.collectAsStateWithLifecycle()
    val appearance by vm.appearance.collectAsStateWithLifecycle()
    val hiddenTiles by vm.hiddenHomeTiles.collectAsStateWithLifecycle()
    val profitToday by vm.todayProfit.collectAsStateWithLifecycle()
    val cashBoxBalance by vm.cashBoxBalance.collectAsStateWithLifecycle()
    val totalReceivables by vm.totalReceivables.collectAsStateWithLifecycle()
    val targetProgress by vm.targetProgress.collectAsStateWithLifecycle()
    val lowStock by vm.lowStockAlerts.collectAsStateWithLifecycle()
    val expiringProducts by vm.expiringProducts.collectAsStateWithLifecycle()
    val stoppedCustomers by vm.stoppedCustomers.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val hasAdminAccount by vm.hasAdminAccount.collectAsStateWithLifecycle()

    val isEnglish = appearance.language == AppLanguage.ENGLISH
    val currency = repProfile.defaultCurrency
    val canSale = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.CREATE_SALES) == true)
    val canPurchase = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.MANAGE_SUPPLIERS) == true)
    val canProducts = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.MANAGE_PRODUCTS) == true)
    val canReports = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.VIEW_REPORTS) == true)
    val canCustomers = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.MANAGE_CUSTOMERS) == true)
    val canVouchers = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.MANAGE_VOUCHERS) == true)
    val canLedger = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.VIEW_LEDGER) == true)

    val todayStart = remember { startOfDayMillis() }
    val todaySales = remember(transactions, todayStart) {
        transactions.filter { it.type == "sale" && it.date >= todayStart }.sumOf { it.amount }
    }

    var fabExpanded by remember { mutableStateOf(false) }

    val showSaleBtn = canSale && HomeTileId.NEW_SALE !in hiddenTiles
    val showPurchaseBtn = canPurchase && HomeTileId.PURCHASE_INVOICE !in hiddenTiles
    val showReturnBtn = canSale && HomeTileId.SALES_RETURN !in hiddenTiles
    val showProductsShortcut = canProducts && HomeTileId.PRICES_STOCK !in hiddenTiles
    val showReportsShortcut = canReports && HomeTileId.FINANCIAL_REPORTS !in hiddenTiles

    val extraShortcuts = remember(
        hiddenTiles, isEnglish, canVouchers, canCustomers, canPurchase, canLedger, canReports
    ) {
        buildList {
            if (canVouchers && HomeTileId.RECEIPT_VOUCHER !in hiddenTiles) {
                add(ExtraShortcutMeta(HomeTileId.RECEIPT_VOUCHER, if (isEnglish) "Receipt" else "تحصيل / قبض", Icons.Filled.Payments, BrandGreen) { onOpenVouchers("payment") })
            }
            if (canVouchers && HomeTileId.EXPENSE_VOUCHER !in hiddenTiles) {
                add(ExtraShortcutMeta(HomeTileId.EXPENSE_VOUCHER, if (isEnglish) "Expense" else "مصروف / صرف", Icons.Filled.MoneyOff, BrandRed) { onOpenVouchers("disbursement") })
            }
            if (canPurchase && HomeTileId.SUPPLIERS !in hiddenTiles) {
                add(ExtraShortcutMeta(HomeTileId.SUPPLIERS, if (isEnglish) "Suppliers" else "الموردين", Icons.Filled.LocalShipping, BrandPurple) { onOpenSuppliers(false) })
            }
            if (canCustomers && HomeTileId.ALL_CUSTOMERS !in hiddenTiles) {
                add(ExtraShortcutMeta(HomeTileId.ALL_CUSTOMERS, if (isEnglish) "All Clients" else "كافة العملاء", Icons.Filled.Groups, BrandBlue) { onOpenCustomers("all") })
            }
            if (canLedger && HomeTileId.ALL_OPERATIONS !in hiddenTiles) {
                add(ExtraShortcutMeta(HomeTileId.ALL_OPERATIONS, if (isEnglish) "Operations Log" else "سجل العمليات", Icons.AutoMirrored.Filled.ReceiptLong, BrandTeal) { onOpenLedger("all") })
            }
            if (canCustomers && HomeTileId.BULK_MESSAGES !in hiddenTiles) {
                add(ExtraShortcutMeta(HomeTileId.BULK_MESSAGES, if (isEnglish) "Messages" else "رسائل جماعية", Icons.Filled.Campaign, BrandAmber) { onOpenBulkMessaging() })
            }
        }
    }

    val totalAlertsCount = lowStock.size + expiringProducts.size + stoppedCustomers.size

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (showSaleBtn || showPurchaseBtn || showReturnBtn) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedVisibility(visible = fabExpanded) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (showSaleBtn) {
                                ExtendedFloatingActionButton(
                                    onClick = { fabExpanded = false; onOpenInvoice("sale") },
                                    icon = { Icon(Icons.Filled.PointOfSale, contentDescription = null) },
                                    text = { Text(if (isEnglish) "New Sale" else "بيع جديد", fontWeight = FontWeight.Bold) },
                                    containerColor = BrandGreen,
                                    contentColor = Color.White,
                                    modifier = Modifier.testTag("fab_quick_sale")
                                )
                            }
                            if (showPurchaseBtn) {
                                ExtendedFloatingActionButton(
                                    onClick = { fabExpanded = false; onOpenSuppliers(true) },
                                    icon = { Icon(Icons.Filled.ShoppingBag, contentDescription = null) },
                                    text = { Text(if (isEnglish) "Purchase" else "شراء بضاعة", fontWeight = FontWeight.Bold) },
                                    containerColor = BrandBlue,
                                    contentColor = Color.White,
                                    modifier = Modifier.testTag("fab_quick_purchase")
                                )
                            }
                            if (showReturnBtn) {
                                ExtendedFloatingActionButton(
                                    onClick = { fabExpanded = false; onOpenInvoice("return") },
                                    icon = { Icon(Icons.Filled.AssignmentReturn, contentDescription = null) },
                                    text = { Text(if (isEnglish) "Return" else "مرتجع", fontWeight = FontWeight.Bold) },
                                    containerColor = BrandAmber,
                                    contentColor = Color.White,
                                    modifier = Modifier.testTag("fab_quick_return")
                                )
                            }
                        }
                    }

                    FloatingActionButton(
                        onClick = { fabExpanded = !fabExpanded },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .size(62.dp)
                            .testTag("dashboard_main_fab")
                    ) {
                        Icon(
                            imageVector = if (fabExpanded) Icons.Filled.Close else Icons.Filled.Add,
                            contentDescription = if (isEnglish) "Quick Actions" else "عملية سريعة",
                            modifier = Modifier.size(30.dp)
                        )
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 0. Show Red Banner ONLY when trial/subscription has expired (Read-Only mode)
                item {
                    val isReadOnly = remember(licenseVersion) {
                        LicenseManager.isReadOnly(context)
                    }
                    if (isReadOnly) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = BrandRed.copy(alpha = 0.12f)
                            ),
                            border = BorderStroke(1.dp, BrandRed.copy(alpha = 0.45f)),
                            elevation = CardDefaults.cardElevation(0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_subscription_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BrandRed.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = BrandRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = if (isEnglish) {
                                        "Your subscription has expired, please renew to add items"
                                    } else {
                                        "انتهى اشتراكك، يرجى التجديد للإضافة"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandRed,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dashboard_subscription_status_text")
                                )
                                Button(
                                    onClick = onOpenActivation,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BrandRed,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("dashboard_upgrade_now_button")
                                ) {
                                    Text(
                                        text = if (isEnglish) "Renew Now" else "تجديد الآن",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 1. Clean Apple-style Top Header + Compact Monthly Target Pill
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        elevation = CardDefaults.cardElevation(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(BrandBlueDark, BrandBlue)
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = BrandGold.copy(alpha = 0.2f),
                                            border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.65f)),
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Storefront,
                                                    contentDescription = null,
                                                    tint = BrandGold,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = repProfile.companyName.ifBlank { strings.appName },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = currentUser?.displayName?.takeIf { it.isNotBlank() }
                                                    ?: repProfile.repName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (hasAdminAccount) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.14f),
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clickable { vm.lockApp() }
                                                .testTag("lock_app_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Lock,
                                                    contentDescription = if (isEnglish) "Lock App" else "قفل التطبيق",
                                                    tint = BrandGold,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Clean Goal Progress Pill
                                val targetPct = (targetProgress.progressFraction * 100f).toInt().coerceIn(0, 100)
                                val unitWord = when (targetProgress.targetType) {
                                    "quantity" -> if (isEnglish) "units" else "وحدة"
                                    "value" -> currency
                                    else -> if (isEnglish) "tons" else "طن"
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White.copy(alpha = 0.10f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isEnglish) "Monthly Target" else "الهدف الشهري",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White.copy(alpha = 0.85f)
                                            )
                                            Text(
                                                text = "${targetProgress.achieved.toPlainString()} / ${targetProgress.target.toPlainString()} $unitWord ($targetPct%)",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandGold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { targetProgress.progressFraction },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = BrandGold,
                                            trackColor = Color.White.copy(alpha = 0.18f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. The 4 Essential Apple/Square Stat Cards (2x2)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppleStatCard(
                                title = if (isEnglish) "Today's Sales" else "مبيعات اليوم",
                                value = "${String.format(Locale.US, "%.2f", todaySales)} $currency",
                                icon = Icons.Filled.PointOfSale,
                                accentColor = BrandBlue,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_today_sales"),
                                onClick = { if (canReports) onOpenReports(0) }
                            )
                            AppleStatCard(
                                title = if (isEnglish) "Net Profit" else "صافي الربح",
                                value = "${String.format(Locale.US, "%.2f", profitToday)} $currency",
                                icon = Icons.Filled.TrendingUp,
                                accentColor = if (profitToday >= 0.0) BrandGreen else BrandRed,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_today_profit"),
                                onClick = { if (canReports) onOpenReports(0) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppleStatCard(
                                title = if (isEnglish) "Cash Box" else "الصندوق",
                                value = "${String.format(Locale.US, "%.2f", cashBoxBalance)} $currency",
                                icon = Icons.Filled.AccountBalanceWallet,
                                accentColor = BrandTeal,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_cash_box"),
                                onClick = { if (canVouchers) onOpenVouchers("all") }
                            )
                            AppleStatCard(
                                title = if (isEnglish) "Receivables" else "الديون",
                                value = "${String.format(Locale.US, "%.2f", totalReceivables)} $currency",
                                icon = Icons.Filled.CreditCard,
                                accentColor = BrandAmber,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_receivables"),
                                onClick = { if (canCustomers) onOpenCustomers("debtors") }
                            )
                        }
                    }
                }

                // 3. Giant Primary Operation Buttons (Sale / Purchase / Return)
                if (showSaleBtn || showPurchaseBtn || showReturnBtn) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (isEnglish) "Quick Actions" else "العمليات الرئيسية",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (showSaleBtn) {
                                    GiantActionTile(
                                        title = if (isEnglish) "Sale" else "بيع",
                                        subtitle = if (isEnglish) "POS Invoice" else "فاتورة بيع",
                                        icon = Icons.Filled.Receipt,
                                        containerColor = BrandGreen,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("dash_action_sale"),
                                        onClick = { onOpenInvoice("sale") }
                                    )
                                }
                                if (showPurchaseBtn) {
                                    GiantActionTile(
                                        title = if (isEnglish) "Purchase" else "شراء",
                                        subtitle = if (isEnglish) "Add Stock" else "توريد مخزون",
                                        icon = Icons.Filled.ShoppingBag,
                                        containerColor = BrandBlue,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("dash_action_purchase"),
                                        onClick = { onOpenSuppliers(true) }
                                    )
                                }
                                if (showReturnBtn) {
                                    GiantActionTile(
                                        title = if (isEnglish) "Return" else "مرتجع",
                                        subtitle = if (isEnglish) "Credit Note" else "إرجاع أصناف",
                                        icon = Icons.Filled.AssignmentReturn,
                                        containerColor = BrandAmber,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("dash_action_return"),
                                        onClick = { onOpenInvoice("return") }
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Prominent Middle Feature Cards (Products & Reports - always clean & accessible)
                if (showProductsShortcut || showReportsShortcut) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (showProductsShortcut) {
                                MiddleFeatureCard(
                                    title = if (isEnglish) "Products & Stock" else "الأصناف والمخزون",
                                    subtitle = if (isEnglish) {
                                        "${products.size} items • ${lowStock.size} low"
                                    } else {
                                        "${products.size} صنف • ${lowStock.size} ناقص"
                                    },
                                    icon = Icons.Filled.Inventory2,
                                    accentColor = BrandPurple,
                                    badgeCount = lowStock.size,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dash_middle_products"),
                                    onClick = onOpenProducts
                                )
                            }
                            if (showReportsShortcut) {
                                MiddleFeatureCard(
                                    title = if (isEnglish) "Reports & Analytics" else "التقارير والأرباح",
                                    subtitle = if (isEnglish) "Simple & Accountant" else "بسيط + متقدم للمحاسب",
                                    icon = Icons.Filled.Assessment,
                                    accentColor = BrandTeal,
                                    badgeCount = 0,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dash_middle_reports"),
                                    onClick = { onOpenReports(0) }
                                )
                            }
                        }
                    }
                }

                // 5. Additional Enabled Shortcuts (Controlled via Settings -> Interface Customization)
                if (extraShortcuts.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isEnglish) "More Shortcuts" else "اختصارات إضافية",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                extraShortcuts.forEach { shortcut ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .clickable { shortcut.onClick() }
                                            .testTag("dash_extra_${shortcut.tileId.key}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = shortcut.icon,
                                                contentDescription = null,
                                                tint = shortcut.tint,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = shortcut.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Smart Compact Alerts Strip (Zero noise when everything is healthy)
                if (totalAlertsCount > 0) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(20.dp))
                                    Text(
                                        text = if (isEnglish) "Needs Attention ($totalAlertsCount)" else "تنبيهات تحتاج متابعة ($totalAlertsCount)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (lowStock.isNotEmpty() && canProducts) {
                                    AlertSummaryRow(
                                        label = if (isEnglish) "${lowStock.size} items low on car stock" else "${lowStock.size} أصناف قاربت على النفاد من السيارة",
                                        tint = BrandRed,
                                        onClick = onOpenProducts
                                    )
                                }
                                if (expiringProducts.isNotEmpty() && canProducts) {
                                    AlertSummaryRow(
                                        label = if (isEnglish) "${expiringProducts.size} items expiring within 30 days" else "${expiringProducts.size} أصناف صلاحيتها خلال 30 يوماً",
                                        tint = BrandAmber,
                                        onClick = onOpenProducts
                                    )
                                }
                                if (stoppedCustomers.isNotEmpty() && canCustomers) {
                                    AlertSummaryRow(
                                        label = if (isEnglish) "${stoppedCustomers.size} dormant customers (30+ days)" else "${stoppedCustomers.size} عملاء راقدون (لم يشتروا منذ +30 يوماً)",
                                        tint = BrandBlue,
                                        onClick = { onOpenCustomers("stopped") }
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

@Composable
private fun AppleStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GiantActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        shadowElevation = 2.dp,
        modifier = modifier
            .height(94.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MiddleFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    badgeCount: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badgeCount > 0) {
                Surface(shape = CircleShape, color = BrandRed) {
                    Text(
                        text = "$badgeCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertSummaryRow(
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.08f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
