package com.bmsoft.mandooblite.ui.screens

import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.bmsoft.mandooblite.JournalTrialBalanceReport
import com.bmsoft.mandooblite.MainViewModel
import com.bmsoft.mandooblite.data.AppThemeMode
import com.bmsoft.mandooblite.data.CustomerBehaviorClass
import com.bmsoft.mandooblite.ui.components.PdfPreviewDialog
import com.bmsoft.mandooblite.ui.components.StatementTableHeader
import com.bmsoft.mandooblite.ui.components.startOfDayMillis
import com.bmsoft.mandooblite.ui.theme.BrandBlue
import com.bmsoft.mandooblite.ui.theme.BrandBlueDark
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.utils.BackupPreviewInfo
import com.bmsoft.mandooblite.utils.BackupWorker
import com.bmsoft.mandooblite.utils.PdfHelper
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// ==================== 1. تدفق البداية وإخلاء المسؤولية (StartupFlow) ====================

@Composable
fun StartupFlow(
    onNavigateToHome: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("mandoob_prefs", Context.MODE_PRIVATE) }
    var currentStep by remember { mutableIntStateOf(0) } // 0 = الترحيب، 1 = إخلاء المسؤولية

    if (currentStep == 0) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(BrandBlueDark, BrandBlue)))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "بسم الله الرحمن الرحيم",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandGold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "اللهم صل على نبينا محمد",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandGold,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BrandGold.copy(alpha = 0.16f),
                        border = BorderStroke(2.dp, BrandGold),
                        modifier = Modifier.size(96.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = "مندوب لايت",
                                tint = BrandGold,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                    Text(
                        text = "مندوب لايت",
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "إدارة مبيعات المندوب، المخزون، والمحاسبة بدقة",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = {
                        val accepted = prefs.getBoolean("disclaimer_accepted", false)
                        if (accepted) {
                            onNavigateToHome()
                        } else {
                            currentStep = 1
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandGold,
                        contentColor = BrandBlueDark
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("phase4_start_button")
                ) {
                    Text(
                        text = "ابدأ الاستخدام",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = BrandBlue)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = "إخلاء المسؤولية",
                                tint = BrandGold,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "إخلاء المسؤولية",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "• التطبيق هو أداة محاسبية وإدارية مساعدة لتسهيل عمل المندوب ومتابعة الفواتير والديون والمخزون.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Text(
                                text = "• تحفظ البيانات محلياً على جهازك؛ لذا فإن أخذ النسخ الاحتياطية الدورية (عبر ملفات JSON أو Google Drive) والتحقق من سلامتها هو مسؤولية المستخدم بالكامل.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Text(
                                text = "• لا يتحمل مطور التطبيق أي مسؤولية قانونية أو مالية عن فقدان البيانات نتيجة تلف الهاتف أو حذف التطبيق دون نسخة احتياطية.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = {
                        prefs.edit().putBoolean("disclaimer_accepted", true).apply()
                        onNavigateToHome()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlue,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.5.dp, BrandGold),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("phase4_accept_disclaimer_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = BrandGold)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "أوافق",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ==================== كائن شاشات المرحلة الرابعة (Phase4Screens) ====================

object Phase4Screens {

    @Composable
    fun StartupFlow(onNavigateToHome: () -> Unit) {
        com.bmsoft.mandooblite.ui.screens.StartupFlow(onNavigateToHome = onNavigateToHome)
    }

    // ==================== 2. شاشة الإعدادات (SettingsScreen) ====================

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun SettingsScreen(vm: MainViewModel) {
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()
        val appSettings by vm.appSettings.collectAsStateWithLifecycle()
        val appearance by vm.appearance.collectAsStateWithLifecycle()
        val targetTons by vm.targetTons.collectAsStateWithLifecycle()
        val repProfile by vm.repProfile.collectAsStateWithLifecycle()

        var selectedTargetType by remember(appSettings.targetType) {
            mutableStateOf(appSettings.targetType.ifBlank { "tons" })
        }
        var targetValueInput by remember(appSettings.targetValue, appSettings.targetType, targetTons) {
            val numeric = appSettings.targetValue.toDoubleOrNull() ?: 0.0
            val initial = if (appSettings.targetType == "tons" && numeric <= 0.0) {
                targetTons.toString()
            } else {
                appSettings.targetValue
            }
            mutableStateOf(initial)
        }

        var isBusyBackup by remember { mutableStateOf(false) }
        var pendingRestorePreview by remember { mutableStateOf<BackupPreviewInfo?>(null) }
        var activeWorkId by remember { mutableStateOf<UUID?>(null) }
        val workManager = remember { WorkManager.getInstance(context) }
        val workInfoFlow = remember(activeWorkId) { activeWorkId?.let { workManager.getWorkInfoByIdFlow(it) } }
        val workInfo by (workInfoFlow?.collectAsStateWithLifecycle(initialValue = null) ?: remember { mutableStateOf(null) })
        val isUploadingDrive = workInfo?.state == WorkInfo.State.ENQUEUED || workInfo?.state == WorkInfo.State.RUNNING

        val createJsonLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            if (uri != null) {
                isBusyBackup = true
                coroutineScope.launch {
                    val res = runCatching {
                        val json = vm.createBackupJsonString()
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(json.toByteArray(Charsets.UTF_8))
                            } ?: error("تعذر فتح مسار الحفظ")
                        }
                    }
                    isBusyBackup = false
                    Toast.makeText(
                        context,
                        if (res.isSuccess) "تم حفظ النسخة الاحتياطية JSON بنجاح" else (res.exceptionOrNull()?.message ?: "فشل الحفظ"),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        val openJsonLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                isBusyBackup = true
                coroutineScope.launch {
                    val rawRes = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                                ?: error("تعذر قراءة الملف")
                        }
                    }
                    val previewRes = rawRes.fold(
                        onSuccess = { vm.parseBackupPreview(it) },
                        onFailure = { Result.failure(it) }
                    )
                    isBusyBackup = false
                    previewRes.onSuccess { pendingRestorePreview = it }
                        .onFailure { Toast.makeText(context, it.message ?: "ملف غير صالح", Toast.LENGTH_LONG).show() }
                }
            }
        }

        fun launchDriveUpload(token: String?) {
            val request = OneTimeWorkRequestBuilder<BackupWorker>()
                .setInputData(
                    workDataOf(
                        BackupWorker.KEY_FORMAT to BackupWorker.FORMAT_JSON,
                        BackupWorker.KEY_DELETE_OLDER to true,
                        BackupWorker.KEY_ACCESS_TOKEN to token
                    )
                )
                .build()
            activeWorkId = request.id
            workManager.enqueue(request)
            Toast.makeText(context, "بدء رفع النسخة الاحتياطية إلى Google Drive...", Toast.LENGTH_SHORT).show()
        }

        val signInClient = remember {
            GoogleSignIn.getClient(
                context,
                GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestEmail()
                    .requestScopes(Scope(DriveScopes.DRIVE_FILE))
                    .build()
            )
        }

        val signInLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            try {
                GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(ApiException::class.java)
                launchDriveUpload(null)
            } catch (e: Exception) {
                if (result.resultCode == Activity.RESULT_OK) {
                    launchDriveUpload(null)
                } else {
                    Toast.makeText(context, "تعذر تسجيل الدخول لحساب Google Drive", Toast.LENGTH_LONG).show()
                }
            }
        }

        val authLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                runCatching {
                    Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(result.data).accessToken
                }.onSuccess { token ->
                    launchDriveUpload(token)
                }.onFailure {
                    signInLauncher.launch(signInClient.signInIntent)
                }
            }
        }

        fun startGoogleDriveBackup() {
            val req = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DriveScopes.DRIVE_FILE)))
                .build()
            Identity.getAuthorizationClient(context)
                .authorize(req)
                .addOnSuccessListener { auth ->
                    if (auth.hasResolution()) {
                        auth.pendingIntent?.let { pi ->
                            authLauncher.launch(IntentSenderRequest.Builder(pi).build())
                        }
                    } else {
                        launchDriveUpload(auth.accessToken)
                    }
                }
                .addOnFailureListener {
                    signInLauncher.launch(signInClient.signInIntent)
                }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text("الإعدادات", color = Color.White, fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = BrandBlue)
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. قسم الهدف الشهري
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.TrackChanges, contentDescription = null, tint = BrandGold)
                            Text("قسم الهدف الشهري", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BrandBlue)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("tons" to "طن", "quantity" to "كمية", "value" to "مبيعات").forEach { (key, label) ->
                                FilterChip(
                                    selected = selectedTargetType == key,
                                    onClick = { selectedTargetType = key },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandBlue,
                                        selectedLabelColor = BrandGold
                                    )
                                )
                            }
                        }
                        val unitHint = when (selectedTargetType) {
                            "quantity" -> "الهدف بالكمية (وحدة)"
                            "value" -> "الهدف بقيمة المبيعات (${repProfile.defaultCurrency})"
                            else -> "الهدف بالطن"
                        }
                        OutlinedTextField(
                            value = targetValueInput,
                            onValueChange = { input -> targetValueInput = input.filter { it.isDigit() || it == '.' } },
                            label = { Text(unitHint) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val parsed = (targetValueInput.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                                val strVal = if (parsed <= 0.0) "0.0" else targetValueInput.trim()
                                vm.updateAppSettings(appSettings.copy(targetType = selectedTargetType, targetValue = strVal))
                                if (selectedTargetType == "tons" && parsed > 0.0) {
                                    vm.updateTargetTons(parsed)
                                }
                                Toast.makeText(context, "تم حفظ الهدف الشهري بنجاح", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, tint = BrandGold)
                            Spacer(Modifier.width(8.dp))
                            Text("حفظ الهدف", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 2. قسم المظهر (الوضع الليلي)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = BrandBlue)
                            Column {
                                Text("الوضع الليلي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("تفعيل المظهر الداكن للتطبيق", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = appearance.themeMode == AppThemeMode.DARK,
                            onCheckedChange = { dark ->
                                vm.setThemeMode(if (dark) AppThemeMode.DARK else AppThemeMode.LIGHT)
                            }
                        )
                    }
                }

                // 3. قسم النسخ الاحتياطي
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("قسم النسخ الاحتياطي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BrandBlue)
                        Button(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                createJsonLauncher.launch("mandoob_backup_$stamp.json")
                            },
                            enabled = !isBusyBackup,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.FileDownload, contentDescription = null, tint = BrandGold)
                            Spacer(Modifier.width(8.dp))
                            Text("حفظ JSON")
                        }
                        OutlinedButton(
                            onClick = { openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            enabled = !isBusyBackup,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, tint = BrandGold)
                            Spacer(Modifier.width(8.dp))
                            Text("استعادة")
                        }
                        Button(
                            onClick = { startGoogleDriveBackup() },
                            enabled = !isUploadingDrive,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isUploadingDrive) "جاري الرفع..." else "رفع Google Drive")
                        }
                    }
                }

                // 4. قسم الإصلاح المحاسبي
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("قسم الإصلاح المحاسبي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = BrandBlue)
                        Text(
                            text = "إنشاء القيود الافتتاحية المزدوجة تلقائياً لأي أرصدة عملاء أو موردين قديمة غير مقيدة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                vm.repairOldBalances { msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandGold, contentColor = BrandBlueDark),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("phase4_repair_button")
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("إصلاح ميزان المراجعة", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        pendingRestorePreview?.let { preview ->
            AlertDialog(
                onDismissRequest = { pendingRestorePreview = null },
                title = { Text("تأكيد الاستعادة") },
                text = { Text("العملاء: ${preview.customersCount} • الموردون: ${preview.suppliersCount} • الأصناف: ${preview.productsCount}") },
                dismissButton = { TextButton(onClick = { pendingRestorePreview = null }) { Text("إلغاء") } },
                confirmButton = {
                    Button(
                        onClick = {
                            val raw = preview.rawJson
                            pendingRestorePreview = null
                            coroutineScope.launch {
                                val res = vm.restoreFromBackupJson(raw)
                                Toast.makeText(
                                    context,
                                    if (res.isSuccess) "تمت الاستعادة بنجاح" else (res.exceptionOrNull()?.message ?: "فشلت الاستعادة"),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    ) { Text("استعادة الآن") }
                }
            )
        }
    }

    // ==================== 3. شاشة التقارير (ReportsScreen) ====================

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun ReportsScreen(
        vm: MainViewModel,
        onNavigateBack: () -> Unit = {}
    ) {
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()
        val transactions by vm.transactions.collectAsStateWithLifecycle()
        val analytics by vm.customerAnalytics.collectAsStateWithLifecycle()
        val repProfile by vm.repProfile.collectAsStateWithLifecycle()
        val appearance by vm.appearance.collectAsStateWithLifecycle()
        val legacyTrialBalance by vm.trialBalance.collectAsStateWithLifecycle()
        val salesGuards by vm.salesGuards.collectAsStateWithLifecycle()

        var activeSection by remember { mutableStateOf("trial_balance") } // "trial_balance" | "daily_collection" | "delinquent"
        var journalTrialBalance by remember { mutableStateOf<JournalTrialBalanceReport?>(null) }
        var isLoadingTrial by remember { mutableStateOf(false) }
        var previewFile by remember { mutableStateOf<Pair<File, String>?>(null) }

        val dayStart = remember { startOfDayMillis() }
        val todayCollections = remember(transactions, dayStart) {
            transactions.filter { tx ->
                tx.date >= dayStart && (
                    tx.type == "payment" ||
                        (tx.type == "sale" && (tx.paymentMethod == "نقد" || tx.paymentMethod == "Cash"))
                    )
            }.sortedByDescending { it.date }
        }
        val delinquentCustomers = remember(analytics) {
            analytics.filter {
                it.behaviorClass == CustomerBehaviorClass.DELINQUENT ||
                    it.overdueCount > 0 ||
                    it.customer.isCreditBlocked
            }
        }
        val currencySuffix = repProfile.defaultCurrency

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text("التقارير المحاسبية", color = Color.White, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = BrandBlue)
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // أزرار التحكم الرئيسية
                Button(
                    onClick = {
                        activeSection = "trial_balance"
                        isLoadingTrial = true
                        coroutineScope.launch {
                            journalTrialBalance = vm.getTrialBalance()
                            isLoadingTrial = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("phase4_show_trial_balance_btn")
                ) {
                    Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = BrandGold)
                    Spacer(Modifier.width(8.dp))
                    Text("عرض ميزان المراجعة", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { activeSection = "daily_collection" },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Payments, contentDescription = null, tint = BrandBlue)
                        Spacer(Modifier.width(6.dp))
                        Text("تقرير التحصيل اليومي", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { activeSection = "delinquent" },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = BrandRed)
                        Spacer(Modifier.width(6.dp))
                        Text("تقرير العملاء المماطلين", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                when (activeSection) {
                    "trial_balance" -> {
                        val tb = journalTrialBalance
                        if (isLoadingTrial) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = BrandBlue)
                            }
                        } else if (tb == null) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Text(
                                    text = "اضغط على زر \"عرض ميزان المراجعة\" أعلاه لتحميل الأرصدة المحاسبية من دفتر اليومية.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (tb.isBalanced) BrandGreen.copy(alpha = 0.12f) else BrandRed.copy(alpha = 0.12f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (tb.isBalanced) "ميزان المراجعة متوازن (CPA)" else "ميزان المراجعة غير متوازن",
                                        fontWeight = FontWeight.Bold,
                                        color = if (tb.isBalanced) BrandGreen else BrandRed
                                    )
                                    TextButton(
                                        onClick = {
                                            val file = PdfHelper.generateTrialBalancePdf(
                                                context, legacyTrialBalance, salesGuards.valuationMethod, repProfile, appearance.pdfTheme
                                            )
                                            previewFile = file to "ميزان المراجعة المحاسبي"
                                        }
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("تصدير PDF")
                                    }
                                }
                            }
                            StatementTableHeader("الرمز", "اسم الحساب", "مدين", "دائن")
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(tb.rows, key = { it.code }) { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(row.code, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandBlue, modifier = Modifier.weight(0.16f))
                                        Text(row.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.40f))
                                        Text(row.debit.toPlainString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandGreen, textAlign = TextAlign.End, modifier = Modifier.weight(0.22f))
                                        Text(row.credit.toPlainString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = BrandRed, textAlign = TextAlign.End, modifier = Modifier.weight(0.22f))
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                }
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                        colors = CardDefaults.cardColors(containerColor = BrandBlue),
                                        border = BorderStroke(1.dp, BrandGold)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("الإجمالي", color = BrandGold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.56f))
                                            Text(tb.totalDebit.toPlainString(), color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.22f))
                                            Text(tb.totalCredit.toPlainString(), color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.22f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "daily_collection" -> {
                        val totalToday = todayCollections.sumOf { it.amount }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = BrandBlue.copy(alpha = 0.08f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "تحصيل اليوم: ${String.format(Locale.US, "%.2f", totalToday)} $currencySuffix",
                                    fontWeight = FontWeight.Bold,
                                    color = BrandBlue
                                )
                                Button(
                                    onClick = {
                                        val file = PdfHelper.generateFinancialReportPdf(
                                            context = context,
                                            reportTitle = "تقرير التحصيل اليومي",
                                            summaryLines = listOf("إجمالي تحصيل اليوم: ${String.format(Locale.US, "%.2f", totalToday)} $currencySuffix"),
                                            transactions = todayCollections,
                                            repProfile = repProfile,
                                            pdfTheme = appearance.pdfTheme
                                        )
                                        previewFile = file to "تقرير التحصيل اليومي"
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = BrandGold)
                                    Spacer(Modifier.width(6.dp))
                                    Text("تصدير PDF")
                                }
                            }
                        }
                        StatementTableHeader("النوع", "العميل", "الطريقة", "المبلغ")
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(todayCollections, key = { it.id }) { tx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(if (tx.type == "payment") "قبض" else "نقد", color = BrandGreen, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.20f))
                                    Text(tx.partyName, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.38f))
                                    Text(tx.paymentMethod, textAlign = TextAlign.End, modifier = Modifier.weight(0.20f))
                                    Text(String.format(Locale.US, "%.2f", tx.amount), fontWeight = FontWeight.Bold, color = BrandBlue, textAlign = TextAlign.End, modifier = Modifier.weight(0.22f))
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            }
                        }
                    }

                    else -> {
                        val totalDelinq = delinquentCustomers.filter { it.customer.balance > 0 }.sumOf { it.customer.balance }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = BrandRed.copy(alpha = 0.08f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "المماطلون (${delinquentCustomers.size}) • ${String.format(Locale.US, "%.2f", totalDelinq)} $currencySuffix",
                                    fontWeight = FontWeight.Bold,
                                    color = BrandRed
                                )
                                Button(
                                    onClick = {
                                        val file = PdfHelper.generateCustomerBehaviorPdf(
                                            context, delinquentCustomers, repProfile, appearance.pdfTheme
                                        )
                                        previewFile = file to "تقرير العملاء المماطلين"
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = BrandGold)
                                    Spacer(Modifier.width(6.dp))
                                    Text("تصدير PDF")
                                }
                            }
                        }
                        StatementTableHeader("العميل", "التصنيف", "الالتزام", "الرصيد")
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(delinquentCustomers, key = { it.customer.id }) { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.customer.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(0.36f))
                                    Text(item.behaviorClass.labelAr, color = BrandRed, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.24f))
                                    Text("${item.compliancePercent}%", textAlign = TextAlign.End, modifier = Modifier.weight(0.18f))
                                    Text(String.format(Locale.US, "%.2f", item.customer.balance), fontWeight = FontWeight.Bold, color = BrandRed, textAlign = TextAlign.End, modifier = Modifier.weight(0.22f))
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            }
                        }
                    }
                }
            }
        }

        previewFile?.let { (file, title) ->
            PdfPreviewDialog(file = file, title = title, onDismiss = { previewFile = null })
        }
    }
}
