package com.bmsoft.mandooblite.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.mandooblite.MainViewModel
import com.bmsoft.mandooblite.data.Customer
import com.bmsoft.mandooblite.ui.components.ColoredIconBadge
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.theme.BrandBlue
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.utils.ShareHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkMessagingScreen(
    vm: MainViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val customers by vm.customers.collectAsStateWithLifecycle()
    val stoppedCustomers by vm.stoppedCustomers.collectAsStateWithLifecycle()
    val delinquentCustomers by vm.delinquentCustomers.collectAsStateWithLifecycle()
    val upcomingDueInvoices by vm.upcomingDueInvoices.collectAsStateWithLifecycle()
    val repProfile by vm.repProfile.collectAsStateWithLifecycle()

    BackHandler {
        onNavigateBack()
    }

    var audienceFilter by remember { mutableStateOf("debtors") } // "all", "debtors", "upcoming_due", "delinquent", "stopped", "gold"
    var isVariableMessage by remember { mutableStateOf(true) }
    var messageTemplate by remember {
        mutableStateOf("مرحباً {الاسم}، نود تذكيركم بأن الرصيد المستحق عليكم هو {الرصيد} {العملة}. مع تحيات {المندوب}.")
    }

    val selectedIds = remember { mutableStateMapOf<Long, Boolean>() }
    val sentIds = remember { mutableStateMapOf<Long, Boolean>() }

    val filteredRecipients = remember(customers, stoppedCustomers, delinquentCustomers, upcomingDueInvoices, audienceFilter) {
        val upcomingPartyIds = upcomingDueInvoices.map { it.partyId }.toSet()
        val delinquentIds = delinquentCustomers.map { it.customer.id }.toSet()
        when (audienceFilter) {
            "debtors" -> customers.filter { it.balance > 0 }
            "upcoming_due" -> customers.filter { it.id in upcomingPartyIds }
            "delinquent" -> customers.filter { it.id in delinquentIds }
            "stopped" -> stoppedCustomers
            "gold" -> customers.filter { it.tier == "ذهبي" }
            else -> customers
        }
    }

    val presets = listOf(
        "تذكير قبل الاستحقاق" to "مرحباً {الاسم}، تذكير ودي من {الشركة} بقرب موعد استحقاق رصيدكم ({الرصيد} {العملة}) خلال الأيام القادمة. نشكركم على حسن تعاونكم.",
        "تحذير تأخر سداد" to "تنبيه رسمي من {الشركة}: الأخ {الاسم}، نرجو سرعة سداد المتأخرات البالغة {الرصيد} {العملة} لتجنب إيقاف التسهيلات الآجلة. للتواصل: {الهاتف}",
        "تذكير بالرصيد" to "مرحباً {الاسم}، نود تذكيركم بأن الرصيد المستحق هو {الرصيد} {العملة}. يرجى الترتيب للسداد ولكم جزيل الشكر. {المندوب}",
        "عرض خاص" to "عرض خاص لعملائنا الكرام في {الشركة}! خصومات مميزة على الطلبات النقدية اليوم. للتواصل: {الهاتف}",
        "عملاء متوقفين" to "مرحباً {الاسم}، افتقدناكم! وصلتنا أصناف جديدة بأسعار منافسة. يسعدنا تواصلكم معنا - {المندوب}."
    )

    val todayStr = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date()) }

    fun renderMessage(customer: Customer): String {
        if (!isVariableMessage) return messageTemplate
        val balText = when {
            customer.balance > 0.005 -> "${String.format(Locale.US, "%.2f", customer.balance)} (عليه لك)"
            customer.balance < -0.005 -> "${String.format(Locale.US, "%.2f", kotlin.math.abs(customer.balance))} (له عليك)"
            else -> "0.00 (متزن)"
        }
        return messageTemplate
            .replace("{الاسم}", customer.name)
            .replace("{الرصيد}", balText)
            .replace("{العملة}", customer.currency)
            .replace("{المندوب}", repProfile.repName)
            .replace("{الشركة}", repProfile.companyName)
            .replace("{الهاتف}", repProfile.phone)
            .replace("{التاريخ}", todayStr)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.bulkMessagesTitle, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("bulk_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.close, tint = Color.White)
                    }
                },
                actions = {
                    if (!isVariableMessage) {
                        IconButton(onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, messageTemplate)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, strings.bulkMessagesTitle))
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = "مشاركة النص", tint = Color.White)
                        }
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ColoredIconBadge(Icons.Filled.Campaign, null, BrandGreen, size = 38.dp)
                                Text("إعداد الرسالة الجماعية", style = MaterialTheme.typography.titleMedium)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = isVariableMessage,
                                    onClick = { isVariableMessage = true },
                                    label = { Text("رسالة متغيرة بالرصيد") }
                                )
                                FilterChip(
                                    selected = !isVariableMessage,
                                    onClick = { isVariableMessage = false },
                                    label = { Text("رسالة موحدة") }
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(presets) { (title, body) ->
                                    FilterChip(
                                        selected = messageTemplate == body,
                                        onClick = { messageTemplate = body },
                                        label = { Text(title) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = messageTemplate,
                                onValueChange = { messageTemplate = it },
                                label = { Text("نص الرسالة") },
                                minLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_message_input")
                            )

                            if (isVariableMessage) {
                                Text(
                                    text = "المتغيرات المتاحة: {الاسم} • {الرصيد} • {العملة} • {المندوب} • {الهاتف}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = audienceFilter == "upcoming_due",
                                onClick = { audienceFilter = "upcoming_due" },
                                label = { Text("استحقاق خلال 3 أيام") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = audienceFilter == "delinquent",
                                onClick = { audienceFilter = "delinquent" },
                                label = { Text("المماطلون المتأخرون") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = audienceFilter == "debtors",
                                onClick = { audienceFilter = "debtors" },
                                label = { Text("أصحاب الديون") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = audienceFilter == "stopped",
                                onClick = { audienceFilter = "stopped" },
                                label = { Text("متوقفين >30 يوم") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = audienceFilter == "gold",
                                onClick = { audienceFilter = "gold" },
                                label = { Text("التصنيف الذهبي") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = audienceFilter == "all",
                                onClick = { audienceFilter = "all" },
                                label = { Text("كل العملاء") }
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "المستلمون (${filteredRecipients.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row {
                            TextButton(onClick = {
                                filteredRecipients.forEach { selectedIds[it.id] = true }
                            }) { Text("تحديد الكل") }
                            TextButton(onClick = {
                                filteredRecipients.forEach { selectedIds[it.id] = false }
                            }) { Text("إلغاء") }
                        }
                    }
                }

                items(filteredRecipients, key = { it.id }) { customer ->
                    val checked = selectedIds[customer.id] ?: true
                    val wasSent = sentIds[customer.id] == true
                    val previewText = renderMessage(customer)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { selectedIds[customer.id] = it }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(customer.name, fontWeight = FontWeight.Bold)
                                        if (wasSent) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(Icons.Filled.CheckCircle, contentDescription = "تم الإرسال", tint = BrandGreen)
                                        }
                                    }
                                    val balTag = when {
                                        customer.balance > 0.005 -> "عليه لك"
                                        customer.balance < -0.005 -> "له عليك"
                                        else -> "متزن"
                                    }
                                    Text(
                                        text = "${customer.phone.ifBlank { "بدون رقم" }} • ${String.format(Locale.US, "%.2f", kotlin.math.abs(customer.balance))} ${customer.currency} ($balTag)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (customer.balance > 0.005) BrandRed else BrandBlue
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        ShareHelper.sendWhatsAppMessage(context, customer.phone, previewText)
                                        sentIds[customer.id] = true
                                    },
                                    enabled = checked,
                                    modifier = Modifier.testTag("send_bulk_whatsapp_${customer.id}")
                                ) {
                                    Icon(Icons.Filled.Message, contentDescription = null, tint = BrandGreen)
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (wasSent) "إعادة" else "إرسال")
                                }
                            }
                            Text(
                                text = previewText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
