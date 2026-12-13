package com.bmsoft.mandooblite

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bmsoft.mandooblite.data.AppLanguage
import com.bmsoft.mandooblite.data.AppPermission
import com.bmsoft.mandooblite.data.AppThemeMode
import com.bmsoft.mandooblite.data.BottomNavOption
import com.bmsoft.mandooblite.data.hasPermission
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.i18n.stringsFor
import com.bmsoft.mandooblite.ui.screens.ActivationScreen
import com.bmsoft.mandooblite.ui.screens.BulkMessagingScreen
import com.bmsoft.mandooblite.ui.screens.CustomersScreen
import com.bmsoft.mandooblite.ui.screens.DashboardScreen
import com.bmsoft.mandooblite.ui.screens.DisclaimerScreen
import com.bmsoft.mandooblite.ui.screens.InvoiceScreen
import com.bmsoft.mandooblite.ui.screens.LedgerScreen
import com.bmsoft.mandooblite.ui.screens.LockAndAuthScreen
import com.bmsoft.mandooblite.ui.screens.ProductsScreen
import com.bmsoft.mandooblite.ui.screens.ReportsScreen
import com.bmsoft.mandooblite.ui.screens.SettingsScreen
import com.bmsoft.mandooblite.ui.screens.SplashScreen
import com.bmsoft.mandooblite.ui.screens.SuppliersScreen
import com.bmsoft.mandooblite.ui.screens.VouchersScreen
import com.bmsoft.mandooblite.ui.theme.BrandBlueDark
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.MandoobTheme
import com.bmsoft.mandooblite.utils.LicenseManager

const val ROUTE_SPLASH = "splash"
const val ROUTE_DISCLAIMER = "disclaimer"
const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_PRODUCTS = "products"
const val ROUTE_INVOICE = "invoice?mode={mode}"
const val ROUTE_CUSTOMERS = "customers?filter={filter}"
const val ROUTE_SUPPLIERS = "suppliers?purchase={purchase}"
const val ROUTE_VOUCHERS = "vouchers?type={type}"
const val ROUTE_LEDGER = "ledger?filter={filter}"
const val ROUTE_REPORTS = "reports?tab={tab}"
const val ROUTE_BULK_MESSAGES = "bulk_messages"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_ACTIVATION = "activation"

private fun iconsForOption(option: BottomNavOption): Pair<ImageVector, ImageVector> = when (option) {
    BottomNavOption.HOME -> Icons.Filled.Home to Icons.Outlined.Home
    BottomNavOption.INVOICE -> Icons.Filled.ShoppingCart to Icons.Outlined.ShoppingCart
    BottomNavOption.CUSTOMERS -> Icons.Filled.People to Icons.Outlined.People
    BottomNavOption.SUPPLIERS -> Icons.Filled.LocalShipping to Icons.Outlined.LocalShipping
    BottomNavOption.PRODUCTS -> Icons.Filled.Store to Icons.Outlined.Store
    BottomNavOption.LEDGER -> Icons.Filled.ListAlt to Icons.Outlined.ListAlt
    BottomNavOption.VOUCHERS -> Icons.Filled.ReceiptLong to Icons.Outlined.ReceiptLong
    BottomNavOption.REPORTS -> Icons.Filled.Assessment to Icons.Outlined.Assessment
    BottomNavOption.SETTINGS -> Icons.Filled.Settings to Icons.Outlined.Settings
}

private fun requiredPermissionForNav(option: BottomNavOption): AppPermission? = when (option) {
    BottomNavOption.HOME, BottomNavOption.SETTINGS -> null
    BottomNavOption.INVOICE -> AppPermission.CREATE_SALES
    BottomNavOption.CUSTOMERS -> AppPermission.MANAGE_CUSTOMERS
    BottomNavOption.SUPPLIERS -> AppPermission.MANAGE_SUPPLIERS
    BottomNavOption.PRODUCTS -> AppPermission.MANAGE_PRODUCTS
    BottomNavOption.LEDGER -> AppPermission.VIEW_LEDGER
    BottomNavOption.VOUCHERS -> AppPermission.MANAGE_VOUCHERS
    BottomNavOption.REPORTS -> AppPermission.VIEW_REPORTS
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        LicenseManager.ensureTrialInitialized(this)
        setContent {
            val vm: MainViewModel = viewModel()
            val appearance by vm.appearance.collectAsStateWithLifecycle()
            val bottomNavTabs by vm.bottomNavTabs.collectAsStateWithLifecycle()
            val currentUser by vm.currentUser.collectAsStateWithLifecycle()
            val authInitialized by vm.authInitialized.collectAsStateWithLifecycle()
            val isAppUnlocked by vm.isAppUnlocked.collectAsStateWithLifecycle()
            val hasAdminAccount by vm.hasAdminAccount.collectAsStateWithLifecycle()
            val isAppLockEnabled by vm.isAppLockEnabled.collectAsStateWithLifecycle()
            val isBiometricEnabled by vm.isBiometricLockEnabled.collectAsStateWithLifecycle()

            val strings = stringsFor(appearance.language)
            val isEnglish = appearance.language == AppLanguage.ENGLISH
            val layoutDir = if (appearance.language == AppLanguage.ARABIC) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }
            val isDark = when (appearance.themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            val visibleBottomTabs = remember(bottomNavTabs, currentUser, hasAdminAccount) {
                bottomNavTabs.filter { tab ->
                    val perm = requiredPermissionForNav(tab)
                    perm == null || !hasAdminAccount || (currentUser?.hasPermission(perm) == true)
                }
            }

            CompositionLocalProvider(
                LocalLayoutDirection provides layoutDir,
                LocalAppStrings provides strings
            ) {
                MandoobTheme(appearance = appearance) {
                    val navController = rememberNavController()
                    val backStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = backStackEntry?.destination?.route
                    val currentBaseRoute = currentRoute?.substringBefore("?")
                    val activeBaseRoutes = visibleBottomTabs.map { it.route.substringBefore("?") }
                    val isOnboarding = currentBaseRoute == ROUTE_SPLASH || currentBaseRoute == ROUTE_DISCLAIMER
                    val requiresLockGate = !isOnboarding && (
                        !authInitialized || (
                            hasAdminAccount && (
                                currentUser == null ||
                                    (!isAppUnlocked && (isAppLockEnabled || isBiometricEnabled))
                                )
                            )
                    )
                    val showBottomBar = !requiresLockGate && (currentBaseRoute in activeBaseRoutes)
                    val prefs = remember { getSharedPreferences("mandoob_prefs", Context.MODE_PRIVATE) }
                    val startDestination = remember {
                        if (prefs.getBoolean("disclaimer_accepted", false)) ROUTE_DASHBOARD else ROUTE_SPLASH
                    }

                    val navBg = if (isDark) Color(0xFF0B1324) else MaterialTheme.colorScheme.surface
                    val navSelectedColor = MaterialTheme.colorScheme.primary
                    val navUnselectedColor = MaterialTheme.colorScheme.onSurfaceVariant

                    Scaffold(
                        contentWindowInsets = if (isOnboarding || requiresLockGate) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
                        bottomBar = {
                            if (showBottomBar) {
                                Column {
                                    HorizontalDivider(
                                        thickness = 0.8.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    )
                                    NavigationBar(
                                        containerColor = navBg,
                                        tonalElevation = 0.dp
                                    ) {
                                        visibleBottomTabs.forEach { tab ->
                                            val tabBase = tab.route.substringBefore("?")
                                            val selected = currentBaseRoute == tabBase
                                            val (selectedIcon, unselectedIcon) = iconsForOption(tab)
                                            val label = if (isEnglish) tab.labelEn else tab.labelAr

                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = {
                                                    navController.navigate(tab.route) {
                                                        popUpTo(ROUTE_DASHBOARD) {
                                                            saveState = true
                                                        }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) selectedIcon else unselectedIcon,
                                                        contentDescription = label
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = label,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = navSelectedColor,
                                                    selectedTextColor = navSelectedColor,
                                                    unselectedIconColor = navUnselectedColor.copy(alpha = 0.78f),
                                                    unselectedTextColor = navUnselectedColor.copy(alpha = 0.82f),
                                                    indicatorColor = navSelectedColor.copy(alpha = 0.12f)
                                                ),
                                                modifier = Modifier.testTag("nav_${tab.key}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { paddingValues ->
                        if (requiresLockGate) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(paddingValues)
                            ) {
                                if (!authInitialized) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.align(Alignment.Center),
                                        color = BrandGold
                                    )
                                } else {
                                    LockAndAuthScreen(vm = vm)
                                }
                            }
                        } else {
                        NavHost(
                            navController = navController,
                            startDestination = startDestination,
                            modifier = Modifier.padding(paddingValues)
                        ) {
                            composable(ROUTE_SPLASH) {
                                SplashScreen(
                                    onStartClick = {
                                        val accepted = prefs.getBoolean("disclaimer_accepted", false)
                                        val nextRoute = if (accepted) ROUTE_DASHBOARD else ROUTE_DISCLAIMER
                                        navController.navigate(nextRoute) {
                                            popUpTo(ROUTE_SPLASH) { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable(ROUTE_DISCLAIMER) {
                                DisclaimerScreen(
                                    onAccept = {
                                        prefs.edit().putBoolean("disclaimer_accepted", true).apply()
                                        navController.navigate(ROUTE_DASHBOARD) {
                                            popUpTo(ROUTE_DISCLAIMER) { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable(ROUTE_DASHBOARD) {
                                DashboardScreen(
                                    vm = vm,
                                    onOpenInvoice = { mode -> navController.navigate("invoice?mode=$mode") },
                                    onOpenVouchers = { type -> navController.navigate("vouchers?type=$type") },
                                    onOpenCustomers = { filter -> navController.navigate("customers?filter=$filter") },
                                    onOpenSuppliers = { openPur -> navController.navigate("suppliers?purchase=$openPur") },
                                    onOpenLedger = { filter -> navController.navigate("ledger?filter=$filter") },
                                    onOpenProducts = { navController.navigate(ROUTE_PRODUCTS) },
                                    onOpenReports = { tab -> navController.navigate("reports?tab=$tab") },
                                    onOpenBulkMessaging = { navController.navigate(ROUTE_BULK_MESSAGES) },
                                    onOpenActivation = { navController.navigate(ROUTE_ACTIVATION) }
                                )
                            }
                            composable(ROUTE_PRODUCTS) {
                                ProductsScreen(
                                    vm = vm,
                                    onNavigateBack = if (BottomNavOption.PRODUCTS !in visibleBottomTabs) {
                                        { navController.popBackStack() }
                                    } else null
                                )
                            }
                            composable(
                                route = ROUTE_INVOICE,
                                arguments = listOf(navArgument("mode") { type = NavType.StringType; defaultValue = "sale" })
                            ) { entry ->
                                val mode = entry.arguments?.getString("mode") ?: "sale"
                                InvoiceScreen(
                                    vm = vm,
                                    initialMode = mode,
                                    onNavigateBack = if (BottomNavOption.INVOICE !in visibleBottomTabs) {
                                        { navController.popBackStack() }
                                    } else null
                                )
                            }
                            composable(
                                route = ROUTE_CUSTOMERS,
                                arguments = listOf(navArgument("filter") { type = NavType.StringType; defaultValue = "all" })
                            ) { entry ->
                                val filter = entry.arguments?.getString("filter") ?: "all"
                                CustomersScreen(
                                    vm = vm,
                                    initialFilter = filter,
                                    onNavigateBack = if (BottomNavOption.CUSTOMERS !in visibleBottomTabs) {
                                        { navController.popBackStack() }
                                    } else null
                                )
                            }
                            composable(
                                route = ROUTE_SUPPLIERS,
                                arguments = listOf(navArgument("purchase") { type = NavType.BoolType; defaultValue = false })
                            ) { entry ->
                                val openPurchase = entry.arguments?.getBoolean("purchase") ?: false
                                SuppliersScreen(
                                    vm = vm,
                                    openPurchaseOnLaunch = openPurchase,
                                    onNavigateBack = if (BottomNavOption.SUPPLIERS !in visibleBottomTabs) {
                                        { navController.popBackStack() }
                                    } else null
                                )
                            }
                            composable(
                                route = ROUTE_VOUCHERS,
                                arguments = listOf(navArgument("type") { type = NavType.StringType; defaultValue = "all" })
                            ) { entry ->
                                val type = entry.arguments?.getString("type") ?: "all"
                                VouchersScreen(
                                    vm = vm,
                                    initialType = type,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                            composable(
                                route = ROUTE_LEDGER,
                                arguments = listOf(navArgument("filter") { type = NavType.StringType; defaultValue = "all" })
                            ) { entry ->
                                val filter = entry.arguments?.getString("filter") ?: "all"
                                LedgerScreen(
                                    vm = vm,
                                    initialFilter = filter,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                            composable(
                                route = ROUTE_REPORTS,
                                arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })
                            ) { entry ->
                                val tab = entry.arguments?.getInt("tab") ?: 0
                                ReportsScreen(
                                    vm = vm,
                                    initialTab = tab,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_BULK_MESSAGES) {
                                BulkMessagingScreen(
                                    vm = vm,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                            composable(ROUTE_SETTINGS) {
                                SettingsScreen(
                                    vm = vm,
                                    onOpenActivation = { navController.navigate(ROUTE_ACTIVATION) }
                                )
                            }
                            composable(ROUTE_ACTIVATION) {
                                ActivationScreen(
                                    onNavigateBack = { navController.popBackStack() }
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
