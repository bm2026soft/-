package com.bmsoft.mandooblite.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.mandooblite.ui.components.ColoredIconBadge
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.theme.BrandAmber
import com.bmsoft.mandooblite.ui.theme.BrandBlue
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.utils.LicenseManager
import com.bmsoft.mandooblite.utils.SubscriptionStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivationScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current

    BackHandler { onNavigateBack() }

    val deviceId = remember { LicenseManager.getDeviceId(context) }
    val licenseVersion by LicenseManager.licenseStateVersion.collectAsStateWithLifecycle()
    val subscriptionStatus = remember(licenseVersion) { LicenseManager.getSubscriptionStatus(context) }
    val remainingInfo = remember(licenseVersion) { LicenseManager.getRemainingTimeInfo(context) }
    var activeLicense by remember(licenseVersion) { mutableStateOf(LicenseManager.getVerifiedSavedLicense(context)) }
    var tokenInput by remember { mutableStateOf("") }
    var statusError by remember { mutableStateOf<String?>(null) }
    val dateFormat = remember { SimpleDateFormat("yyyy/MM/dd", Locale.US) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("تفعيل والاشتراك", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("activation_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.close, tint = Color.White)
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
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // بطاقة حالة الاشتراك ومعرف الجهاز
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, (if (activeLicense != null) BrandGreen else BrandAmber).copy(alpha = 0.4f)),
                    elevation = CardDefaults.cardElevation(1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ColoredIconBadge(
                                icon = if (subscriptionStatus == SubscriptionStatus.SUBSCRIBED) Icons.Filled.CheckCircle else Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                primaryColor = when (subscriptionStatus) {
                                    SubscriptionStatus.SUBSCRIBED -> BrandGreen
                                    SubscriptionStatus.TRIAL -> BrandAmber
                                    SubscriptionStatus.READ_ONLY -> BrandRed
                                },
                                size = 40.dp
                            )
                            Column {
                                Text(
                                    text = when (subscriptionStatus) {
                                        SubscriptionStatus.SUBSCRIBED -> "اشتراكك نشط ومفعّل"
                                        SubscriptionStatus.TRIAL -> "متبقي على انتهاء التجربة: ${remainingInfo.days} أيام"
                                        SubscriptionStatus.READ_ONLY -> "انتهى الاشتراك، يرجى التجديد"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when (subscriptionStatus) {
                                        SubscriptionStatus.SUBSCRIBED -> BrandGreen
                                        SubscriptionStatus.TRIAL -> BrandBlue
                                        SubscriptionStatus.READ_ONLY -> BrandRed
                                    }
                                )
                                activeLicense?.let { lic ->
                                    val expText = lic.expiresAtSeconds?.let { dateFormat.format(Date(it * 1000L)) } ?: "مدى الحياة"
                                    val daysLabel = if (remainingInfo.isLifetime) "مدى الحياة" else "متبقي ${remainingInfo.days} أيام"
                                    Text(
                                        text = "الخطة: ${lic.tier.ifBlank { "Pro" }} • الانتهاء: $expText ($daysLabel)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } ?: run {
                                    val endDateText = dateFormat.format(Date(LicenseManager.getTrialEndDate(context)))
                                    Text(
                                        text = "نهاية الفترة المجانية: $endDateText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("معرف الجهاز (Device ID):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = deviceId,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.testTag("activation_device_id_text")
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(deviceId))
                                        Toast.makeText(context, "تم نسخ معرف الجهاز", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.testTag("copy_device_id_button")
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ معرف الجهاز", tint = BrandBlue)
                                }
                            }
                        }

                        // زر تجديد الاشتراك عبر واتساب بضغطة واحدة
                        Button(
                            onClick = { LicenseManager.openWhatsAppSubscriptionRenewal(context) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("renew_subscription_whatsapp_button")
                        ) {
                            Icon(Icons.Filled.Message, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "تجديد الاشتراك عبر واتساب",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // إدخال رمز التفعيل
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ColoredIconBadge(Icons.Filled.Key, null, BrandBlue, size = 38.dp)
                            Text("تفعيل رمز الاشتراك", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = {
                                tokenInput = it
                                statusError = null
                            },
                            label = { Text("الصق رمز التفعيل (JWT) هنا") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth().testTag("activation_token_input")
                        )
                        if (!statusError.isNullOrBlank()) {
                            Text(
                                text = statusError ?: "",
                                color = BrandRed,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val res = LicenseManager.verifyCode(context, tokenInput)
                                    res.onSuccess { payload ->
                                        activeLicense = payload
                                        tokenInput = ""
                                        statusError = null
                                        Toast.makeText(context, "تم تفعيل الاشتراك بنجاح!", Toast.LENGTH_LONG).show()
                                    }.onFailure { err ->
                                        statusError = err.message ?: "رمز التفعيل غير صالح"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("activate_license_button")
                            ) {
                                Text("تفعيل الآن", fontWeight = FontWeight.Bold)
                            }
                            if (activeLicense != null) {
                                OutlinedButton(
                                    onClick = {
                                        LicenseManager.clearSavedLicense(context)
                                        activeLicense = null
                                        Toast.makeText(context, "تم مسح التفعيل الحالي", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("إلغاء", color = BrandRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
