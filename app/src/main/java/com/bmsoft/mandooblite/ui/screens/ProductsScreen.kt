package com.bmsoft.mandooblite.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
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
import com.bmsoft.mandooblite.data.Product
import com.bmsoft.mandooblite.data.SUPPORTED_CURRENCIES
import com.bmsoft.mandooblite.data.hasPermission
import com.bmsoft.mandooblite.ui.components.PdfPreviewDialog
import com.bmsoft.mandooblite.ui.components.StatementTableHeader
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.theme.BrandAmber
import com.bmsoft.mandooblite.ui.theme.BrandBlue
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.utils.PdfHelper
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductsScreen(
    vm: MainViewModel,
    onNavigateBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val products by vm.products.collectAsStateWithLifecycle()
    val inventoryLots by vm.inventoryLots.collectAsStateWithLifecycle()
    val repProfile by vm.repProfile.collectAsStateWithLifecycle()
    val appearance by vm.appearance.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val hasAdminAccount by vm.hasAdminAccount.collectAsStateWithLifecycle()
    val canManageProducts = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.MANAGE_PRODUCTS) == true)

    BackHandler(enabled = onNavigateBack != null) {
        onNavigateBack?.invoke()
    }

    var searchQuery by remember { mutableStateOf("") }
    var stockFilter by remember { mutableStateOf("all") } // "all", "low", "expiry"

    var showAddDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var deletingProduct by remember { mutableStateOf<Product?>(null) }
    var salesReportProduct by remember { mutableStateOf<Product?>(null) }
    var lotsDialogProduct by remember { mutableStateOf<Product?>(null) }
    var transferProduct by remember { mutableStateOf<Product?>(null) }
    var stocktakeProduct by remember { mutableStateOf<Product?>(null) }
    var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

    val now = remember { System.currentTimeMillis() }
    val expiryHorizon = remember(now) { now + (30L * 86_400_000L) }
    val dateFormat = remember { SimpleDateFormat("yy/MM/dd", Locale.US) }
    val lowStockCount = remember(products) { products.count { !it.isService && it.quantityCar <= it.minQuantityCar } }

    val filteredProducts = remember(products, searchQuery, stockFilter, expiryHorizon) {
        val q = searchQuery.trim()
        products.filter { prod ->
            val matchesQuery = q.isEmpty() ||
                prod.name.contains(q, ignoreCase = true) ||
                prod.barcode.contains(q, ignoreCase = true) ||
                prod.unit.contains(q, ignoreCase = true)
            val matchesFilter = when (stockFilter) {
                "low" -> !prod.isService && prod.quantityCar <= prod.minQuantityCar
                "expiry" -> prod.expiryDate != null && prod.expiryDate <= expiryHorizon
                else -> true
            }
            matchesQuery && matchesFilter
        }.sortedBy { it.name }
    }

    val totalRetailValue = filteredProducts.sumOf { it.priceRetail * it.quantityCar }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.pricesAndStock, color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("products_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.close, tint = Color.White)
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            val file = if (stockFilter == "expiry") {
                                PdfHelper.generateExpiryAlertPdf(context, products, repProfile, appearance.pdfTheme)
                            } else {
                                PdfHelper.generateProductsReportPdf(context, filteredProducts, repProfile, appearance.pdfTheme)
                            }
                            previewFile = file to strings.pricesAndStock
                        },
                        modifier = Modifier.testTag("products_pdf_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = strings.exportPdf, tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
            )
        },
        floatingActionButton = {
            if (canManageProducts) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = BrandGold,
                    contentColor = Color.Black,
                    modifier = Modifier.testTag("add_product_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "إضافة صنف")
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
                    .widthIn(max = 900.dp)
                    .fillMaxSize()
            ) {
                // شريط البحث الدائم مع مسح الباركود
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchProductsHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = strings.clear)
                                }
                            }
                            IconButton(
                                onClick = {
                                    val options = GmsBarcodeScannerOptions.Builder().build()
                                    GmsBarcodeScanning.getClient(context, options)
                                        .startScan()
                                        .addOnSuccessListener { result ->
                                            result.rawValue?.let { searchQuery = it }
                                        }
                                },
                                modifier = Modifier.testTag("products_barcode_search")
                            ) {
                                Icon(Icons.Filled.QrCodeScanner, contentDescription = "مسح باركود", tint = BrandBlue)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("products_persistent_search")
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        "all" to strings.filterAll,
                        "low" to "قاربت على النفاذ ($lowStockCount)",
                        "expiry" to "الصلاحية والانتهاء"
                    )
                    items(filters) { (key, label) ->
                        FilterChip(
                            selected = stockFilter == key,
                            onClick = { stockFilter = key },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (key == "low") BrandRed else MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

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
                            text = "الأصناف: ${filteredProducts.size}" + if (lowStockCount > 0) " • نواقص: $lowStockCount" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (lowStockCount > 0) BrandRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "قيمة السيارة: ${String.format(Locale.US, "%.2f", totalRetailValue)} ${repProfile.defaultCurrency}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (filteredProducts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                Icons.Filled.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (products.isEmpty()) strings.noProductsYet else strings.noMatchingResults,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (products.isEmpty()) {
                                Text(
                                    text = strings.addFirstProductTip,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    // شبكة بطاقات عصرية من عمودين (Apple / Square Style)
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 166.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredProducts, key = { it.id }) { product ->
                            var menuExpanded by remember { mutableStateOf(false) }
                            val isLow = !product.isService && product.quantityCar <= product.minQuantityCar
                            val stockBadgeBg = if (isLow) BrandRed.copy(alpha = 0.14f) else BrandGreen.copy(alpha = 0.14f)
                            val stockBadgeFg = if (isLow) BrandRed else BrandGreen
                            val expBadge = product.expiryDate?.let { exp ->
                                when {
                                    exp < now -> "منتهي ${dateFormat.format(Date(exp))}" to BrandRed
                                    exp <= expiryHorizon -> "ينتهي ${dateFormat.format(Date(exp))}" to BrandAmber
                                    else -> "صالح ${dateFormat.format(Date(exp))}" to BrandGreen
                                }
                            }
                            val activeLotsCount = remember(inventoryLots, product.id) {
                                inventoryLots.count { it.productId == product.id && it.remainingQty > 0 }
                            }

                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    width = if (isLow) 1.2.dp else 1.dp,
                                    color = if (isLow) BrandRed.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingProduct = product }
                                    .testTag("product_card_${product.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // اسم الصنف + قائمة الخيارات
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = product.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = listOfNotNull(
                                                    product.unit,
                                                    if (product.weightPerUnit > 0.0) "${String.format(Locale.US, "%.3f", product.weightPerUnit)} طن" else null,
                                                    if (activeLotsCount > 1) "$activeLotsCount دفعات" else null
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box {
                                            IconButton(
                                                onClick = { menuExpanded = true },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .testTag("product_row_menu_${product.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.MoreVert,
                                                    contentDescription = "خيارات الصنف",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = menuExpanded,
                                                onDismissRequest = { menuExpanded = false }
                                            ) {
                                                if (canManageProducts) {
                                                    DropdownMenuItem(
                                                        text = { Text("الجرد الفعلي (تسوية الكمية)") },
                                                        onClick = { menuExpanded = false; stocktakeProduct = product }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("تعديل الصنف والصلاحية") },
                                                        onClick = { menuExpanded = false; editingProduct = product }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("تحويل بين المستودع والسيارة") },
                                                        onClick = { menuExpanded = false; transferProduct = product }
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    text = { Text("دفعات الشراء والصلاحية") },
                                                    onClick = { menuExpanded = false; lotsDialogProduct = product }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("سحبيات الصنف") },
                                                    onClick = { menuExpanded = false; salesReportProduct = product }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("معاينة / طباعة PDF") },
                                                    onClick = {
                                                        menuExpanded = false
                                                        val file = PdfHelper.generateProductsReportPdf(
                                                            context, listOf(product), repProfile, appearance.pdfTheme
                                                        )
                                                        previewFile = file to product.name
                                                    }
                                                )
                                                if (canManageProducts) {
                                                    DropdownMenuItem(
                                                        text = { Text("حذف الصنف", color = BrandRed) },
                                                        onClick = { menuExpanded = false; deletingProduct = product }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // شارة الكمية الملونة (أخضر / أحمر)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = stockBadgeBg,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = if (isLow) "نقص: ${product.quantityCar} ${product.unit}" else "السيارة: ${product.quantityCar} ${product.unit}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = stockBadgeFg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                        if (product.quantityStore > 0) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = BrandBlue.copy(alpha = 0.10f)
                                            ) {
                                                Text(
                                                    text = "م:${product.quantityStore}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BrandBlue,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (expBadge != null) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = expBadge.second.copy(alpha = 0.12f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = expBadge.first,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = expBadge.second,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                                    // الأسعار
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(strings.retail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = "${String.format(Locale.US, "%.2f", product.priceRetail)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandBlue,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(strings.wholesale, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = "${String.format(Locale.US, "%.2f", product.priceWholesale)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // أزرار سريعة للبطاقة (نقل + جرد فعلي)
                                    if (canManageProducts) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { stocktakeProduct = product },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(34.dp)
                                                    .testTag("stocktake_button_${product.id}")
                                            ) {
                                                Icon(Icons.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("جرد", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = { transferProduct = product },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(34.dp)
                                                    .testTag("transfer_button_${product.id}")
                                            ) {
                                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("نقل", style = MaterialTheme.typography.labelSmall, maxLines = 1)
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
        ProductEditorDialog(
            initialProduct = null,
            defaultCurrency = repProfile.defaultCurrency,
            onDismiss = { showAddDialog = false },
            onSave = { product -> vm.addProduct(product); showAddDialog = false }
        )
    }

    editingProduct?.let { target ->
        ProductEditorDialog(
            initialProduct = target,
            defaultCurrency = target.currency,
            onDismiss = { editingProduct = null },
            onSave = { updated -> vm.updateProduct(updated); editingProduct = null }
        )
    }

    // حوار الجرد الفعلي (Physical Stocktake)
    stocktakeProduct?.let { target ->
        var countedCarStr by remember(target.id) { mutableStateOf(target.quantityCar.toString()) }
        var countedStoreStr by remember(target.id) { mutableStateOf(target.quantityStore.toString()) }
        var adjNotes by remember { mutableStateOf("") }
        val newCar = countedCarStr.toIntOrNull() ?: 0
        val newStore = countedStoreStr.toIntOrNull() ?: 0
        val diffTotal = (newCar + newStore) - (target.quantityCar + target.quantityStore)

        AlertDialog(
            onDismissRequest = { stocktakeProduct = null },
            title = { Text("الجرد الفعلي: ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "الرصيد الدفتري الحالي: السيارة (${target.quantityCar}) • المستودع (${target.quantityStore})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    OutlinedTextField(
                        value = countedCarStr,
                        onValueChange = { countedCarStr = it.filter(Char::isDigit) },
                        label = { Text("الكمية الفعلية في السيارة (${target.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("stocktake_car_input")
                    )
                    OutlinedTextField(
                        value = countedStoreStr,
                        onValueChange = { countedStoreStr = it.filter(Char::isDigit) },
                        label = { Text("الكمية الفعلية في المستودع (${target.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("stocktake_store_input")
                    )
                    OutlinedTextField(
                        value = adjNotes,
                        onValueChange = { adjNotes = it },
                        label = { Text("سبب التسوية / ملاحظات الجرد") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            diffTotal > 0 -> BrandGreen.copy(alpha = 0.12f)
                            diffTotal < 0 -> BrandRed.copy(alpha = 0.12f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                diffTotal > 0 -> "الفرق: زيادة بمقدار +$diffTotal ${target.unit}"
                                diffTotal < 0 -> "الفرق: عجز بمقدار $diffTotal ${target.unit}"
                                else -> "الرصيد مطابق للجرد الفعلي تماماً"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                diffTotal > 0 -> BrandGreen
                                diffTotal < 0 -> BrandRed
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            dismissButton = { TextButton(onClick = { stocktakeProduct = null }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        vm.performStocktake(target.id, newCar, newStore, adjNotes.trim()) { res ->
                            res.onSuccess {
                                Toast.makeText(context, "تم اعتماد الجرد الفعلي وتسوية المخزون بنجاح", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "تعذر تنفيذ الجرد", Toast.LENGTH_LONG).show()
                            }
                        }
                        stocktakeProduct = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    modifier = Modifier.testTag("confirm_stocktake_button")
                ) { Text("اعتماد الجرد") }
            }
        )
    }

    deletingProduct?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingProduct = null },
            title = { Text("حذف الصنف") },
            text = { Text("هل أنت متأكد من حذف الصنف (${target.name}) من مخزون السيارة؟") },
            dismissButton = { TextButton(onClick = { deletingProduct = null }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = { vm.deleteProduct(target); deletingProduct = null },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text("حذف") }
            }
        )
    }

    salesReportProduct?.let { reportProduct ->
        val sales by vm.getSalesByProduct(reportProduct.id).collectAsStateWithLifecycle(initialValue = emptyList())
        AlertDialog(
            onDismissRequest = { salesReportProduct = null },
            title = { Text("سحبيات الصنف: ${reportProduct.name}") },
            text = {
                Column(modifier = Modifier.height(290.dp)) {
                    StatementTableHeader("التاريخ", "العميل", "الكمية", "المبلغ")
                    if (sales.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("لا توجد مبيعات مسجلة لهذا الصنف بعد.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(sales, key = { it.id }) { tx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(dateFormat.format(Date(tx.date)), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.24f))
                                    Text(tx.partyName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.38f))
                                    Text("${tx.quantity}", style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End, modifier = Modifier.weight(0.16f))
                                    Text(String.format(Locale.US, "%.2f", tx.amount), fontWeight = FontWeight.Bold, color = BrandGreen, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.22f))
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { salesReportProduct = null }) { Text(strings.close) } }
        )
    }

    lotsDialogProduct?.let { target ->
        val prodLots = remember(inventoryLots, target.id) {
            inventoryLots.filter { it.productId == target.id }
                .sortedWith(compareBy<com.bmsoft.mandooblite.data.InventoryLot> { it.expiryDate ?: Long.MAX_VALUE }.thenBy { it.purchaseDate })
        }
        val activeQtySum = prodLots.sumOf { it.remainingQty }
        val totalLotVal = prodLots.sumOf { it.remainingQty * it.unitCost }
        AlertDialog(
            onDismissRequest = { lotsDialogProduct = null },
            title = { Text("دفعات الشراء والصلاحية: ${target.name}") },
            text = {
                Column(modifier = Modifier.height(330.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("المتبقي بالدفعات: $activeQtySum ${target.unit}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text("القيمة: ${String.format(Locale.US, "%.2f", totalLotVal)}", style = MaterialTheme.typography.labelMedium, color = BrandGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                    StatementTableHeader("الدفعة / المورد", "التكلفة", "متبقي", "الصلاحية")
                    if (prodLots.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("لا توجد دفعات مسجلة لهذا الصنف حتى الآن.", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(prodLots, key = { it.id }) { lot ->
                                val expStr = lot.expiryDate?.let { dateFormat.format(Date(it)) } ?: "بدون"
                                val expColor = when {
                                    lot.remainingQty <= 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                                    lot.expiryDate != null && lot.expiryDate < now -> BrandRed
                                    lot.expiryDate != null && lot.expiryDate <= expiryHorizon -> BrandAmber
                                    else -> BrandGreen
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${lot.batchCode.ifBlank { "#${lot.id}" }}\n${lot.supplierName.ifBlank { "رصيد افتتاحي" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(0.36f)
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.2f", lot.unitCost),
                                        style = MaterialTheme.typography.labelSmall,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.weight(0.20f)
                                    )
                                    Text(
                                        text = "${lot.remainingQty}/${lot.initialQty}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (lot.remainingQty > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        modifier = Modifier.weight(0.20f)
                                    )
                                    Text(
                                        text = expStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = expColor,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(0.24f)
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { lotsDialogProduct = null }) { Text(strings.close) } }
        )
    }

    transferProduct?.let { target ->
        var transferQtyStr by remember { mutableStateOf("1") }
        var fromStoreToCar by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { transferProduct = null },
            title = { Text("نقل مخزون: ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "المستودع: ${target.quantityStore} ${target.unit} • السيارة: ${target.quantityCar} ${target.unit}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = fromStoreToCar,
                            onClick = { fromStoreToCar = true },
                            label = { Text("من المستودع ← السيارة") }
                        )
                        FilterChip(
                            selected = !fromStoreToCar,
                            onClick = { fromStoreToCar = false },
                            label = { Text("إرجاع ← المستودع") }
                        )
                    }
                    OutlinedTextField(
                        value = transferQtyStr,
                        onValueChange = { transferQtyStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("الكمية المراد نقلها") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("transfer_stock_qty_input")
                    )
                }
            },
            dismissButton = { TextButton(onClick = { transferProduct = null }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        val qtyVal = transferQtyStr.toIntOrNull() ?: 0
                        if (qtyVal > 0) {
                            vm.transferStock(target.id, qtyVal, fromStoreToCar = fromStoreToCar) { res ->
                                res.onSuccess {
                                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                                        Toast.makeText(context, "تم نقل المخزون بنجاح", Toast.LENGTH_SHORT).show()
                                    }
                                }.onFailure { err ->
                                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                                        Toast.makeText(context, err.message ?: "تعذر النقل", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                            transferProduct = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) { Text("تأكيد النقل") }
            }
        )
    }

    previewFile?.let { (file, title) ->
        PdfPreviewDialog(file = file, title = title, onDismiss = { previewFile = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorDialog(
    initialProduct: Product?,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var barcode by remember { mutableStateOf(initialProduct?.barcode ?: "") }
    var unit by remember { mutableStateOf(initialProduct?.unit ?: "حبة") }
    var cost by remember { mutableStateOf(initialProduct?.costPrice?.toString() ?: "") }
    var pRetail by remember { mutableStateOf(initialProduct?.priceRetail?.toString() ?: "") }
    var pWholesale by remember { mutableStateOf(initialProduct?.priceWholesale?.toString() ?: "") }
    var pSpecial by remember { mutableStateOf(initialProduct?.priceSpecial?.toString() ?: "") }
    var qty by remember { mutableStateOf(initialProduct?.quantityCar?.toString() ?: "") }
    var storeQty by remember { mutableStateOf(initialProduct?.quantityStore?.toString() ?: "0") }
    var minQty by remember { mutableStateOf((initialProduct?.minQuantityCar ?: 5).toString()) }
    var weight by remember { mutableStateOf((initialProduct?.weightPerUnit ?: 0.0).toString()) }
    var expiryDate by remember { mutableStateOf(initialProduct?.expiryDate) }
    var pickExpiry by remember { mutableStateOf(false) }
    var currency by remember { mutableStateOf(initialProduct?.currency ?: defaultCurrency) }
    var showCurrMenu by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialProduct == null) "إضافة صنف جديد" else "تعديل الصنف") },
        text = {
            LazyColumn(
                modifier = Modifier.height(380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم الصنف") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = { barcode = it },
                        label = { Text("الباركود (اختياري)") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = {
                                val options = GmsBarcodeScannerOptions.Builder().build()
                                val scanner = GmsBarcodeScanning.getClient(context, options)
                                scanner.startScan().addOnSuccessListener { result ->
                                    result.rawValue?.let { barcode = it }
                                }
                            }) {
                                Icon(Icons.Filled.QrCodeScanner, contentDescription = "مسح الباركود", tint = BrandGold)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { pickExpiry = true },
                            modifier = Modifier.weight(1f).testTag("product_expiry_picker_button")
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(expiryDate?.let { "الصلاحية: ${dateFormat.format(Date(it))}" } ?: "تاريخ الصلاحية (اختياري)")
                        }
                        if (expiryDate != null) {
                            TextButton(onClick = { expiryDate = null }) { Text(strings.clear) }
                        }
                    }
                }
                item {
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
                item {
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("الوحدة (حبة / كرتون / كجم)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("سعر الشراء (التكلفة)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = pRetail, onValueChange = { pRetail = it }, label = { Text("سعر التجزئة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = pWholesale, onValueChange = { pWholesale = it }, label = { Text("سعر الجملة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = pSpecial, onValueChange = { pSpecial = it }, label = { Text("سعر خاص") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("الكمية في السيارة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = storeQty, onValueChange = { storeQty = it }, label = { Text("الكمية في المستودع") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = minQty, onValueChange = { minQty = it }, label = { Text("حد التنبيه لنقص المخزون") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("الوزن بالطن (للوحدة)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val base = initialProduct ?: Product(name = name.trim())
                        onSave(
                            base.copy(
                                name = name.trim(),
                                barcode = barcode.trim(),
                                unit = unit.ifBlank { "حبة" },
                                costPrice = kotlin.math.abs(cost.toDoubleOrNull() ?: 0.0),
                                priceRetail = kotlin.math.abs(pRetail.toDoubleOrNull() ?: 0.0),
                                priceWholesale = kotlin.math.abs(pWholesale.toDoubleOrNull() ?: 0.0),
                                priceSpecial = kotlin.math.abs(pSpecial.toDoubleOrNull() ?: 0.0),
                                quantityCar = (qty.toIntOrNull() ?: 0).coerceAtLeast(0),
                                quantityStore = (storeQty.toIntOrNull() ?: 0).coerceAtLeast(0),
                                minQuantityCar = (minQty.toIntOrNull() ?: 5).coerceAtLeast(0),
                                weightPerUnit = kotlin.math.abs(weight.toDoubleOrNull() ?: 0.0),
                                expiryDate = expiryDate,
                                currency = currency
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("save_product_button")
            ) { Text(strings.save) }
        }
    )

    if (pickExpiry) {
        val state = rememberDatePickerState(initialSelectedDateMillis = expiryDate ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { pickExpiry = false },
            confirmButton = {
                TextButton(onClick = { state.selectedDateMillis?.let { expiryDate = it }; pickExpiry = false }) { Text(strings.ok) }
            },
            dismissButton = { TextButton(onClick = { pickExpiry = false }) { Text(strings.cancel) } }
        ) { DatePicker(state = state) }
    }
}
