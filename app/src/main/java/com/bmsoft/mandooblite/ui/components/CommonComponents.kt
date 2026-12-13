package com.bmsoft.mandooblite.ui.components

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import com.bmsoft.mandooblite.data.Customer
import com.bmsoft.mandooblite.data.CustomerAnalytics
import com.bmsoft.mandooblite.data.CustomerRulesConfig
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.theme.BrandAmber
import com.bmsoft.mandooblite.ui.theme.BrandBlue
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.utils.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class FilterPeriod {
    ALL,
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
    SINGLE_DATE,
    CUSTOM_RANGE
}

enum class SortCriterion { DATE, NAME, BALANCE, AMOUNT }

data class AdvancedFilterState(
    val period: FilterPeriod = FilterPeriod.ALL,
    val sortCriterion: SortCriterion = SortCriterion.DATE,
    val ascending: Boolean = false,
    val selectedCurrency: String = "ريال يمني",
    val filterByCurrency: Boolean = false,
    val fromDate: Long = startOfYearMillis(),
    val toDate: Long = endOfDayMillis(System.currentTimeMillis())
)

fun startOfDayMillis(timeMillis: Long = System.currentTimeMillis()): Long {
    return Calendar.getInstance().apply {
        timeInMillis = timeMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun endOfDayMillis(timeMillis: Long = System.currentTimeMillis()): Long {
    return Calendar.getInstance().apply {
        timeInMillis = timeMillis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

fun startOfWeekMillis(timeMillis: Long = System.currentTimeMillis()): Long {
    return Calendar.getInstance().apply {
        timeInMillis = timeMillis
        add(Calendar.DAY_OF_YEAR, -6)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun startOfMonthMillis(timeMillis: Long = System.currentTimeMillis()): Long {
    return Calendar.getInstance().apply {
        timeInMillis = timeMillis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun startOfYearMillis(timeMillis: Long = System.currentTimeMillis()): Long {
    return Calendar.getInstance().apply {
        timeInMillis = timeMillis
        set(Calendar.MONTH, Calendar.JANUARY)
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

fun applyPeriodPreset(state: AdvancedFilterState, period: FilterPeriod): AdvancedFilterState {
    val now = System.currentTimeMillis()
    val (from, to) = when (period) {
        FilterPeriod.DAILY -> startOfDayMillis(now) to endOfDayMillis(now)
        FilterPeriod.WEEKLY -> startOfWeekMillis(now) to endOfDayMillis(now)
        FilterPeriod.MONTHLY -> startOfMonthMillis(now) to endOfDayMillis(now)
        FilterPeriod.YEARLY -> startOfYearMillis(now) to endOfDayMillis(now)
        FilterPeriod.SINGLE_DATE -> startOfDayMillis(state.fromDate) to endOfDayMillis(state.fromDate)
        FilterPeriod.CUSTOM_RANGE -> state.fromDate to state.toDate
        FilterPeriod.ALL -> startOfYearMillis(now) to endOfDayMillis(now)
    }
    return state.copy(period = period, fromDate = from, toDate = to)
}

fun isDateInFilter(timestamp: Long?, state: AdvancedFilterState): Boolean {
    if (state.period == FilterPeriod.ALL) return true
    if (timestamp == null) return false
    return timestamp in state.fromDate..state.toDate
}

@Composable
fun ColoredIconBadge(
    icon: ImageVector,
    contentDescription: String?,
    primaryColor: Color,
    secondaryColor: Color = primaryColor.copy(alpha = 0.72f),
    size: Dp = 44.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.20f),
                        secondaryColor.copy(alpha = 0.12f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = primaryColor,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun ThreeDIconBadge(
    icon: ImageVector,
    contentDescription: String?,
    topColor: Color,
    bottomColor: Color,
    size: Dp = 50.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp), ambientColor = bottomColor, spotColor = bottomColor)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(topColor, bottomColor)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.55f),
                        Color.Black.copy(alpha = 0.18f)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        // Subtle 3D glossy top highlight
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(size * 0.44f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.30f),
                            Color.Transparent
                        )
                    )
                )
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompactSearchFilterBar(
    visible: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchPlaceholder: String,
    filterState: AdvancedFilterState,
    onFilterStateChange: (AdvancedFilterState) -> Unit,
    showSearchField: Boolean = true
) {
    val strings = LocalAppStrings.current
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }
    var pickSingleDate by remember { mutableStateOf(false) }
    var pickFromDate by remember { mutableStateOf(false) }
    var pickToDate by remember { mutableStateOf(false) }

    AnimatedVisibility(visible = visible) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("compact_search_filter_bar"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showSearchField) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(searchPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = strings.clear, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compact_search_input")
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 0.dp)
                ) {
                    val options = listOf(
                        FilterPeriod.ALL to strings.filterAll,
                        FilterPeriod.DAILY to strings.filterDaily,
                        FilterPeriod.WEEKLY to strings.filterWeekly,
                        FilterPeriod.MONTHLY to strings.filterMonthly,
                        FilterPeriod.YEARLY to strings.filterYearly,
                        FilterPeriod.SINGLE_DATE to strings.filterSpecificDate,
                        FilterPeriod.CUSTOM_RANGE to strings.filterCustomRange
                    )
                    items(options) { (period, label) ->
                        val selected = filterState.period == period
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = applyPeriodPreset(filterState, period)
                                onFilterStateChange(next)
                                if (period == FilterPeriod.SINGLE_DATE) {
                                    pickSingleDate = true
                                }
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                if (filterState.period == FilterPeriod.SINGLE_DATE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { pickSingleDate = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(dateFormat.format(Date(filterState.fromDate)), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } else if (filterState.period == FilterPeriod.CUSTOM_RANGE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { pickFromDate = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("${strings.fromLabel}: ${dateFormat.format(Date(filterState.fromDate))}", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { pickToDate = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("${strings.toLabel}: ${dateFormat.format(Date(filterState.toDate))}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }

    if (pickSingleDate) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = filterState.fromDate)
        DatePickerDialog(
            onDismissRequest = { pickSingleDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        onFilterStateChange(
                            filterState.copy(
                                period = FilterPeriod.SINGLE_DATE,
                                fromDate = startOfDayMillis(it),
                                toDate = endOfDayMillis(it)
                            )
                        )
                    }
                    pickSingleDate = false
                }) { Text(strings.ok) }
            },
            dismissButton = {
                TextButton(onClick = { pickSingleDate = false }) { Text(strings.cancel) }
            }
        ) { DatePicker(state = pickerState) }
    }

    if (pickFromDate) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = filterState.fromDate)
        DatePickerDialog(
            onDismissRequest = { pickFromDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        onFilterStateChange(
                            filterState.copy(
                                period = FilterPeriod.CUSTOM_RANGE,
                                fromDate = startOfDayMillis(it)
                            )
                        )
                    }
                    pickFromDate = false
                }) { Text(strings.ok) }
            },
            dismissButton = {
                TextButton(onClick = { pickFromDate = false }) { Text(strings.cancel) }
            }
        ) { DatePicker(state = pickerState) }
    }

    if (pickToDate) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = filterState.toDate)
        DatePickerDialog(
            onDismissRequest = { pickToDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        onFilterStateChange(
                            filterState.copy(
                                period = FilterPeriod.CUSTOM_RANGE,
                                toDate = endOfDayMillis(it)
                            )
                        )
                    }
                    pickToDate = false
                }) { Text(strings.ok) }
            },
            dismissButton = {
                TextButton(onClick = { pickToDate = false }) { Text(strings.cancel) }
            }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
fun StatementTableHeader(
    col1: String,
    col2: String,
    col3: String,
    col4: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = col1,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(0.22f)
            )
            Text(
                text = col2,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(0.36f)
            )
            Text(
                text = col3,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.19f)
            )
            Text(
                text = col4,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.23f)
            )
            Spacer(Modifier.width(42.dp))
        }
    }
}

@Composable
fun PdfPreviewDialog(
    file: File,
    title: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var pages by remember(file) { mutableStateOf<List<ImageBitmap>>(emptyList()) }

    LaunchedEffect(file) {
        pages = withContext(Dispatchers.IO) {
            val result = mutableListOf<ImageBitmap>()
            try {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val width = (page.width * 2).coerceAtLeast(800)
                                val height = (page.height * width) / page.width.coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                result.add(bmp.asImageBitmap())
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
            result
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = strings.close, tint = Color.White)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (pages.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("جاري تجهيز المعاينة...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    } else {
                        items(pages) { pageImg ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.cardElevation(3.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Image(
                                    bitmap = pageImg,
                                    contentDescription = title,
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(pageImg.width.toFloat() / pageImg.height.coerceAtLeast(1).toFloat())
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { ShareHelper.printPdf(context, file, title) },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        modifier = Modifier.weight(1f).testTag("pdf_preview_print_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.printPdf, maxLines = 1)
                    }
                    Button(
                        onClick = { ShareHelper.sharePdf(context, file, title) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f).testTag("pdf_preview_share_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.sharePdf, maxLines = 1)
                    }
                    Button(
                        onClick = { ShareHelper.sharePdfToWhatsApp(context, file, title) },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                        modifier = Modifier.weight(1f).testTag("pdf_preview_whatsapp_button")
                    ) {
                        Icon(Icons.Filled.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.sendWhatsApp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerStarsRow(
    stars: Int,
    starSize: Dp = 13.dp,
    showNumeric: Boolean = false
) {
    val clamped = stars.coerceIn(1, 5)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        for (i in 1..5) {
            Icon(
                imageVector = if (i <= clamped) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = null,
                tint = if (i <= clamped) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(starSize)
            )
        }
        if (showNumeric) {
            Spacer(Modifier.width(3.dp))
            Text(
                text = "($clamped/5)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerEvaluationDialog(
    customer: Customer,
    analytics: CustomerAnalytics,
    onDismiss: () -> Unit,
    onSave: (tier: String, manualRatingStars: Int, isBlocked: Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTier by remember(customer.id) {
        mutableStateOf(
            when (customer.tier) {
                "ذهبي", "ملتزم", "مماطل", "متوقف", "محظور آجل" -> customer.tier
                else -> "تلقائي"
            }
        )
    }
    var selectedStars by remember(customer.id) { mutableStateOf(customer.manualRatingStars.coerceIn(0, 5)) }
    var isBlocked by remember(customer.id) { mutableStateOf(customer.isCreditBlocked) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تقييم وتصنيف العميل: ${customer.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "نتيجة المعادلة الحالية: ${analytics.ratingScore}/100 • الالتزام ${analytics.compliancePercent}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("التصنيف الفعلي:", style = MaterialTheme.typography.bodySmall)
                            Text(analytics.behaviorClass.labelAr, fontWeight = FontWeight.Bold, color = BrandGold, style = MaterialTheme.typography.bodySmall)
                            CustomerStarsRow(stars = analytics.ratingStars, starSize = 15.dp)
                        }
                    }
                }

                Text("التقييم بالنجوم (0 = تلقائي حسب المعادلة):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectedStars == 0,
                        onClick = { selectedStars = 0 },
                        label = { Text("تلقائي") },
                        modifier = Modifier.testTag("eval_stars_auto")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (star in 1..5) {
                            IconButton(
                                onClick = { selectedStars = star },
                                modifier = Modifier.size(40.dp).testTag("eval_star_$star")
                            ) {
                                Icon(
                                    imageVector = if (star <= selectedStars) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "$star نجوم",
                                    tint = if (star <= selectedStars) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }

                Text("التصنيف اللفظي للعميل:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("تلقائي", "ذهبي", "ملتزم", "مماطل", "متوقف").forEach { option ->
                        FilterChip(
                            selected = selectedTier == option,
                            onClick = { selectedTier = option },
                            label = { Text(option) },
                            modifier = Modifier.testTag("eval_tier_$option")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("حظر البيع بالآجل لهذا العميل", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isBlocked, onCheckedChange = { isBlocked = it })
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
        confirmButton = {
            Button(
                onClick = {
                    val effectiveTier = if (isBlocked) "محظور آجل" else selectedTier
                    onSave(effectiveTier, selectedStars, isBlocked)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("save_customer_eval_button")
            ) { Text(strings.save) }
        }
    )
}

@Composable
fun CustomerRulesFormulaDialog(
    initialRules: CustomerRulesConfig,
    onDismiss: () -> Unit,
    onSave: (CustomerRulesConfig) -> Unit
) {
    val strings = LocalAppStrings.current
    var goldMinPurchasesStr by remember(initialRules) {
        mutableStateOf(if (initialRules.goldMinPurchases <= 0.0) "0" else initialRules.goldMinPurchases.toInt().toString())
    }
    var goldMultiplierStr by remember(initialRules) { mutableStateOf(initialRules.goldAutoMultiplier.toString()) }
    var goldRequiresBoth by remember(initialRules) { mutableStateOf(initialRules.goldRequiresBoth) }
    var goldMinCompStr by remember(initialRules) { mutableStateOf(initialRules.goldMinCompliancePercent.toString()) }
    var regularMinCompStr by remember(initialRules) { mutableStateOf(initialRules.regularMinCompliancePercent.toString()) }
    var delinqMinCompStr by remember(initialRules) { mutableStateOf(initialRules.delinquentMinCompliancePercent.toString()) }
    var delinqGraceStr by remember(initialRules) { mutableStateOf(initialRules.delinquentGraceDays.toString()) }
    var stoppedDaysStr by remember(initialRules) { mutableStateOf(initialRules.stoppedInactiveDays.toString()) }
    var dueReminderStr by remember(initialRules) { mutableStateOf(initialRules.dueReminderDaysBefore.toString()) }
    var compWeightStr by remember(initialRules) { mutableStateOf(initialRules.complianceWeightPercent.toString()) }

    val compW = (compWeightStr.toIntOrNull() ?: initialRules.complianceWeightPercent).coerceIn(0, 100)
    val purchW = 100 - compW

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("معادلة وقواعد تصنيف العملاء") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "معادلة النجوم: ($compW% الالتزام بالسداد) + ($purchW% حجم المسحوبات)\nشرط الذهبي: ${if (goldRequiresBoth) "المسحوبات + الالتزام معاً" else "أحدهما يكفي"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goldMinPurchasesStr,
                        onValueChange = { goldMinPurchasesStr = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("مسحوبات الذهبي (0=تلقائي)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = goldMultiplierStr,
                        onValueChange = { goldMultiplierStr = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("معامل المتوسط (×)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("شرط الذهبي: تحقق الشرطين معاً", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = goldRequiresBoth, onCheckedChange = { goldRequiresBoth = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goldMinCompStr,
                        onValueChange = { goldMinCompStr = it.filter(Char::isDigit) },
                        label = { Text("التزام الذهبي %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = regularMinCompStr,
                        onValueChange = { regularMinCompStr = it.filter(Char::isDigit) },
                        label = { Text("التزام العادي %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = delinqMinCompStr,
                        onValueChange = { delinqMinCompStr = it.filter(Char::isDigit) },
                        label = { Text("المماطل أقل من %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = delinqGraceStr,
                        onValueChange = { delinqGraceStr = it.filter(Char::isDigit) },
                        label = { Text("أيام السماح") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stoppedDaysStr,
                        onValueChange = { stoppedDaysStr = it.filter(Char::isDigit) },
                        label = { Text("أيام التوقف") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dueReminderStr,
                        onValueChange = { dueReminderStr = it.filter(Char::isDigit) },
                        label = { Text("التذكير قبل (يوم)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = compWeightStr,
                    onValueChange = { compWeightStr = it.filter(Char::isDigit) },
                    label = { Text("وزن الالتزام في معادلة النجوم % (المشتريات = $purchW%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CustomerRulesConfig(
                            goldMinPurchases = goldMinPurchasesStr.toDoubleOrNull() ?: 0.0,
                            goldAutoMultiplier = goldMultiplierStr.toDoubleOrNull() ?: 1.25,
                            goldRequiresBoth = goldRequiresBoth,
                            goldMinCompliancePercent = goldMinCompStr.toIntOrNull() ?: 70,
                            regularMinCompliancePercent = regularMinCompStr.toIntOrNull() ?: 55,
                            delinquentGraceDays = delinqGraceStr.toIntOrNull() ?: 0,
                            delinquentMinCompliancePercent = delinqMinCompStr.toIntOrNull() ?: 50,
                            stoppedInactiveDays = stoppedDaysStr.toIntOrNull() ?: 30,
                            dueReminderDaysBefore = dueReminderStr.toIntOrNull() ?: 3,
                            complianceWeightPercent = compW
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) { Text(strings.save) }
        }
    )
}

