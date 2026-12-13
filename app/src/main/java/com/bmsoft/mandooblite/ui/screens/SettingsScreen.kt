package com.bmsoft.mandooblite.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.bmsoft.mandooblite.MainViewModel
import com.bmsoft.mandooblite.ResetSection
import com.bmsoft.mandooblite.data.AppColorPalette
import com.bmsoft.mandooblite.data.AppFontChoice
import com.bmsoft.mandooblite.data.AppLanguage
import com.bmsoft.mandooblite.data.AppPermission
import com.bmsoft.mandooblite.data.AppThemeMode
import com.bmsoft.mandooblite.data.BottomNavOption
import com.bmsoft.mandooblite.data.CustomerRulesConfig
import com.bmsoft.mandooblite.data.HomeTileGroup
import com.bmsoft.mandooblite.data.HomeTileId
import com.bmsoft.mandooblite.data.InventoryValuationMethod
import com.bmsoft.mandooblite.data.PdfReportTheme
import com.bmsoft.mandooblite.data.ReportLanguage
import com.bmsoft.mandooblite.data.SUPPORTED_CURRENCIES
import com.bmsoft.mandooblite.data.hasPermission
import com.bmsoft.mandooblite.ui.components.ColoredIconBadge
import com.bmsoft.mandooblite.ui.i18n.LocalAppStrings
import com.bmsoft.mandooblite.ui.theme.BrandAmber
import com.bmsoft.mandooblite.ui.theme.BrandBlue
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandPurple
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.ui.theme.BrandTeal
import com.bmsoft.mandooblite.utils.BackupPreviewInfo
import com.bmsoft.mandooblite.utils.BackupWorker
import com.bmsoft.mandooblite.utils.LicenseManager
import com.bmsoft.mandooblite.utils.ShareHelper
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private enum class ExcelTarget(val labelAr: String, val filePrefix: String) {
    CUSTOMERS("العملاء", "mandoob_customers"),
    SUPPLIERS("الموردين", "mandoob_suppliers"),
    PRODUCTS("الأصناف والمخزون", "mandoob_products")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onOpenActivation: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val targetTons by vm.targetTons.collectAsStateWithLifecycle()
    val appSettings by vm.appSettings.collectAsStateWithLifecycle()
    val appearance by vm.appearance.collectAsStateWithLifecycle()
    val repProfile by vm.repProfile.collectAsStateWithLifecycle()
    val salesGuards by vm.salesGuards.collectAsStateWithLifecycle()
    val customerRules by vm.customerRules.collectAsStateWithLifecycle()
    val hiddenHomeTiles by vm.hiddenHomeTiles.collectAsStateWithLifecycle()
    val bottomNavTabs by vm.bottomNavTabs.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val hasAdminAccount by vm.hasAdminAccount.collectAsStateWithLifecycle()
    val canManageSystemSettings = !hasAdminAccount || (currentUser?.hasPermission(AppPermission.MANAGE_BACKUP_SETTINGS) == true)

    var selectedSettingsTab by remember { mutableStateOf("profile") }
    var showAccountantAdvanced by remember { mutableStateOf(false) }
    var showCustomerRulesExpanded by remember { mutableStateOf(false) }

    var selectedTargetType by remember(appSettings.targetType) {
        mutableStateOf(appSettings.targetType.ifBlank { "tons" })
    }
    var targetValueStr by remember(appSettings.targetValue, appSettings.targetType, targetTons) {
        val currentVal = appSettings.targetValue.toDoubleOrNull() ?: 0.0
        val initialText = if (appSettings.targetType == "tons" && currentVal <= 0.0) {
            targetTons.toString()
        } else {
            appSettings.targetValue
        }
        mutableStateOf(initialText)
    }

    var enableTax by remember(appSettings.enableTax) { mutableStateOf(appSettings.enableTax) }
    var defaultTaxRateStr by remember(appSettings.defaultTaxRate) { mutableStateOf(appSettings.defaultTaxRate) }

    var goldMinPurchasesStr by remember(customerRules.goldMinPurchases) {
        mutableStateOf(if (customerRules.goldMinPurchases <= 0.0) "0" else customerRules.goldMinPurchases.toInt().toString())
    }
    var goldMultiplierStr by remember(customerRules.goldAutoMultiplier) { mutableStateOf(customerRules.goldAutoMultiplier.toString()) }
    var goldRequiresBoth by remember(customerRules.goldRequiresBoth) { mutableStateOf(customerRules.goldRequiresBoth) }
    var goldMinCompStr by remember(customerRules.goldMinCompliancePercent) { mutableStateOf(customerRules.goldMinCompliancePercent.toString()) }
    var regularMinCompStr by remember(customerRules.regularMinCompliancePercent) { mutableStateOf(customerRules.regularMinCompliancePercent.toString()) }
    var delinqMinCompStr by remember(customerRules.delinquentMinCompliancePercent) { mutableStateOf(customerRules.delinquentMinCompliancePercent.toString()) }
    var delinqGraceStr by remember(customerRules.delinquentGraceDays) { mutableStateOf(customerRules.delinquentGraceDays.toString()) }
    var stoppedDaysStr by remember(customerRules.stoppedInactiveDays) { mutableStateOf(customerRules.stoppedInactiveDays.toString()) }
    var dueReminderStr by remember(customerRules.dueReminderDaysBefore) { mutableStateOf(customerRules.dueReminderDaysBefore.toString()) }
    var compWeightStr by remember(customerRules.complianceWeightPercent) { mutableStateOf(customerRules.complianceWeightPercent.toString()) }

    var repName by remember(repProfile.repName) { mutableStateOf(repProfile.repName) }
    var companyName by remember(repProfile.companyName) { mutableStateOf(repProfile.companyName) }
    var phone by remember(repProfile.phone) { mutableStateOf(repProfile.phone) }
    var address by remember(repProfile.address) { mutableStateOf(repProfile.address) }
    var defaultCurrency by remember(repProfile.defaultCurrency) { mutableStateOf(repProfile.defaultCurrency) }
    var footerNote by remember(repProfile.footerNote) { mutableStateOf(repProfile.footerNote) }
    var showCurrMenu by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    var activeWorkId by remember { mutableStateOf<UUID?>(null) }
    val workManager = remember { WorkManager.getInstance(context) }
    val workInfoFlow = remember(activeWorkId) {
        activeWorkId?.let { workManager.getWorkInfoByIdFlow(it) }
    }
    val workInfo by (workInfoFlow?.collectAsStateWithLifecycle(initialValue = null) ?: remember { mutableStateOf(null) })
    val isBackingUp = workInfo?.state == WorkInfo.State.ENQUEUED || workInfo?.state == WorkInfo.State.RUNNING

    var driveFormat by remember { mutableStateOf(BackupWorker.FORMAT_JSON) }
    var deleteOlderInDrive by remember { mutableStateOf(true) }
    var pendingDriveAction by remember { mutableStateOf("link") }
    var driveAccessToken by remember { mutableStateOf<String?>(null) }
    var linkedAccountLabel by remember {
        mutableStateOf(
            GoogleSignIn.getLastSignedInAccount(context)?.let { acc ->
                if (GoogleSignIn.hasPermissions(acc, Scope(DriveScopes.DRIVE_FILE))) acc.email ?: acc.displayName else null
            }
        )
    }
    var driveErrorText by remember { mutableStateOf<String?>(null) }
    var isBusyLocalBackup by remember { mutableStateOf(false) }
    var pendingRestorePreview by remember { mutableStateOf<BackupPreviewInfo?>(null) }

    // Excel export/import state
    var activeExcelTarget by remember { mutableStateOf(ExcelTarget.CUSTOMERS) }
    // Flexible Reset Dialogs
    var showResetSettingsConfirm by remember { mutableStateOf(false) }
    var sectionToClear by remember { mutableStateOf<ResetSection?>(null) }
    var wipeStep by remember { mutableStateOf(0) } // 0 = hidden, 1 = confirm, 2 = final confirmation
    var showEmailDialog by remember { mutableStateOf(false) }
    var backupRecipientEmail by remember { mutableStateOf("") }

    val createJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            isBusyLocalBackup = true
            coroutineScope.launch {
                val res = runCatching {
                    val json = vm.createBackupJsonString()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("تعذر فتح مسار الحفظ")
                    }
                }
                isBusyLocalBackup = false
                if (res.isSuccess) {
                    Toast.makeText(context, "تم حفظ النسخة الاحتياطية بصيغة JSON بنجاح", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, res.exceptionOrNull()?.message ?: "فشل حفظ الملف", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isBusyLocalBackup = true
            coroutineScope.launch {
                val rawResult = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: error("تعذر قراءة الملف المحدد")
                    }
                }
                val previewRes = rawResult.fold(
                    onSuccess = { vm.parseBackupPreview(it) },
                    onFailure = { Result.failure(it) }
                )
                isBusyLocalBackup = false
                previewRes.onSuccess { preview ->
                    pendingRestorePreview = preview
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "ملف JSON غير صالح", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val createExcelLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            isBusyLocalBackup = true
            coroutineScope.launch {
                val res = runCatching {
                    val bytes = when (activeExcelTarget) {
                        ExcelTarget.CUSTOMERS -> vm.exportCustomersXlsxBytes()
                        ExcelTarget.SUPPLIERS -> vm.exportSuppliersXlsxBytes()
                        ExcelTarget.PRODUCTS -> vm.exportProductsXlsxBytes()
                    }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(bytes)
                        } ?: error("تعذر حفظ ملف Excel")
                    }
                }
                isBusyLocalBackup = false
                Toast.makeText(
                    context,
                    if (res.isSuccess) "تم تصدير (${activeExcelTarget.labelAr}) بصيغة Excel بنجاح" else (res.exceptionOrNull()?.message ?: "فشل التصدير"),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val openExcelLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isBusyLocalBackup = true
            coroutineScope.launch {
                val bytesRes = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: error("تعذر قراءة ملف Excel المحدد")
                    }
                }
                bytesRes.onSuccess { raw ->
                    when (activeExcelTarget) {
                        ExcelTarget.CUSTOMERS -> vm.importCustomersFromExcelBytes(raw) { _, msg ->
                            isBusyLocalBackup = false
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                        ExcelTarget.SUPPLIERS -> vm.importSuppliersFromExcelBytes(raw) { _, msg ->
                            isBusyLocalBackup = false
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                        ExcelTarget.PRODUCTS -> vm.importProductsFromExcelBytes(raw) { _, msg ->
                            isBusyLocalBackup = false
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    }
                }.onFailure { err ->
                    isBusyLocalBackup = false
                    Toast.makeText(context, err.message ?: "تعذر قراءة الملف", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun enqueueDriveBackup(token: String? = driveAccessToken) {
        driveErrorText = null
        val request = OneTimeWorkRequestBuilder<BackupWorker>()
            .setInputData(
                workDataOf(
                    BackupWorker.KEY_FORMAT to driveFormat,
                    BackupWorker.KEY_DELETE_OLDER to deleteOlderInDrive,
                    BackupWorker.KEY_ACCESS_TOKEN to token
                )
            )
            .build()
        activeWorkId = request.id
        workManager.enqueue(request)
        Toast.makeText(context, "تم بدء رفع نسخة (${driveFormat.uppercase()}) إلى Google Drive", Toast.LENGTH_LONG).show()
    }

    fun fetchDriveRestore(token: String? = driveAccessToken) {
        driveErrorText = null
        isBusyLocalBackup = true
        coroutineScope.launch {
            val res = vm.fetchLatestDriveBackupPreview(token)
            isBusyLocalBackup = false
            res.onSuccess { preview ->
                pendingRestorePreview = preview
            }.onFailure { err ->
                val msg = err.message ?: "تعذر تنزيل النسخة من Drive"
                driveErrorText = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun executePendingDriveAction(token: String?) {
        when (pendingDriveAction) {
            "backup" -> enqueueDriveBackup(token)
            "restore" -> fetchDriveRestore(token)
            else -> Toast.makeText(context, "تم ربط حساب Google Drive بنجاح", Toast.LENGTH_SHORT).show()
        }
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
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            val account = task.getResult(ApiException::class.java)
            linkedAccountLabel = account.email ?: account.displayName ?: "حساب Google مرتبط"
            driveErrorText = null
            executePendingDriveAction(driveAccessToken)
        } catch (e: ApiException) {
            val friendly = when (e.statusCode) {
                12501 -> "تم إلغاء اختيار حساب Google."
                10 -> "رفض التسجيل (رمز 10): تأكد من ربط بصمة SHA-1 ومعرف OAuth."
                12500 -> "تعذر تسجيل الدخول عبر Google (رمز 12500)."
                7 -> "لا يوجد اتصال بالإنترنت للتحقق من حساب Google."
                else -> "فشل ربط الحساب (رمز ${e.statusCode}): ${e.localizedMessage ?: ""}"
            }
            driveErrorText = friendly
            Toast.makeText(context, friendly, Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            if (result.resultCode == Activity.RESULT_OK) {
                val last = GoogleSignIn.getLastSignedInAccount(context)
                linkedAccountLabel = last?.email ?: last?.displayName ?: "حساب Google مرتبط"
                driveErrorText = null
                executePendingDriveAction(driveAccessToken)
            } else {
                val msg = "تم إلغاء تسجيل الدخول بحساب Google."
                driveErrorText = msg
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val authResolutionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            try {
                val authResult = Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(result.data)
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    driveAccessToken = token
                    if (linkedAccountLabel.isNullOrBlank()) {
                        linkedAccountLabel = GoogleSignIn.getLastSignedInAccount(context)?.email ?: "حساب Google Drive مفوّض"
                    }
                    driveErrorText = null
                    executePendingDriveAction(token)
                } else {
                    signInLauncher.launch(signInClient.signInIntent)
                }
            } catch (e: Exception) {
                driveErrorText = e.localizedMessage
                signInLauncher.launch(signInClient.signInIntent)
            }
        } else {
            val msg = "تم إلغاء تفويض الوصول إلى Google Drive."
            driveErrorText = msg
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun startDriveAuthorization(action: String) {
        pendingDriveAction = action
        driveErrorText = null
        val existingAcc = GoogleSignIn.getLastSignedInAccount(context)
        if (existingAcc != null && GoogleSignIn.hasPermissions(existingAcc, Scope(DriveScopes.DRIVE_FILE))) {
            linkedAccountLabel = existingAcc.email ?: existingAcc.displayName ?: linkedAccountLabel
            if (action == "link") {
                Toast.makeText(context, "الحساب مرتبط مسبقاً: $linkedAccountLabel", Toast.LENGTH_SHORT).show()
                return
            }
        }

        val authRequest = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(DriveScopes.DRIVE_FILE)))
            .build()

        Identity.getAuthorizationClient(context)
            .authorize(authRequest)
            .addOnSuccessListener { authResult ->
                if (authResult.hasResolution()) {
                    val pendingIntent = authResult.pendingIntent
                    if (pendingIntent != null) {
                        authResolutionLauncher.launch(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        )
                    } else {
                        signInLauncher.launch(signInClient.signInIntent)
                    }
                } else if (!authResult.accessToken.isNullOrBlank()) {
                    driveAccessToken = authResult.accessToken
                    if (linkedAccountLabel.isNullOrBlank()) {
                        linkedAccountLabel = existingAcc?.email ?: "حساب Google Drive مفوّض"
                    }
                    executePendingDriveAction(authResult.accessToken)
                } else {
                    signInLauncher.launch(signInClient.signInIntent)
                }
            }
            .addOnFailureListener {
                signInLauncher.launch(signInClient.signInIntent)
            }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        startDriveAuthorization("backup")
    }

    LaunchedEffect(workInfo?.state) {
        when (workInfo?.state) {
            WorkInfo.State.SUCCEEDED -> {
                val deleted = workInfo?.outputData?.getInt(BackupWorker.KEY_DELETED_COUNT, 0) ?: 0
                val msg = if (deleted > 0) {
                    "تم رفع النسخة إلى Drive وحذف $deleted نسخة قديمة بنجاح"
                } else {
                    "تم رفع النسخة الاحتياطية إلى Google Drive بنجاح"
                }
                driveErrorText = null
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
            WorkInfo.State.FAILED -> {
                val err = workInfo?.outputData?.getString(BackupWorker.KEY_ERROR_MESSAGE)
                    ?: "فشل النسخ الاحتياطي، تحقق من الاتصال أو الصلاحيات"
                driveErrorText = err
                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            }
            else -> Unit
        }
    }

    val isEnglish = appearance.language == AppLanguage.ENGLISH

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.settingsTitle, color = Color.White, fontWeight = FontWeight.Bold) },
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
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val settingsTabs = listOf(
                    "profile" to (if (isEnglish) "General & Goal" else "عام والهدف"),
                    "backup" to (if (isEnglish) "Backup, Excel & Reset" else "النسخ و Excel والضبط"),
                    "interface" to (if (isEnglish) "Customize UI" else "تخصيص الواجهة"),
                    "appearance" to (if (isEnglish) "Appearance" else "المظهر والخط"),
                    "security" to (if (isEnglish) "Security & Users" else "الأمان والحسابات")
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(settingsTabs) { (key, label) ->
                        FilterChip(
                            selected = selectedSettingsTab == key,
                            onClick = { selectedSettingsTab = key },
                            label = { Text(label, fontWeight = if (selectedSettingsTab == key) FontWeight.Bold else FontWeight.Medium, maxLines = 1) },
                            modifier = Modifier.testTag("settings_tab_$key")
                        )
                    }
                }

                // 0. الأمان والبصمة والوجه وحسابات المستخدمين والصلاحيات
                if (selectedSettingsTab == "security") {
                    SecurityAndUsersSettingsSection(vm = vm, isEnglish = isEnglish)
                }

                // 1. اللغة والخط والمظهر
                if (selectedSettingsTab == "appearance") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ColoredIconBadge(Icons.Filled.Palette, null, BrandPurple, size = 38.dp)
                                Text(strings.appearanceSection, style = MaterialTheme.typography.titleMedium)
                            }

                            Text(strings.languageLabel, style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = appearance.language == lang,
                                        onClick = { vm.setLanguage(lang) },
                                        label = { Text(lang.displayName) },
                                        modifier = Modifier.testTag("lang_chip_${lang.code}")
                                    )
                                }
                            }

                            Text(strings.fontLabel, style = MaterialTheme.typography.labelLarge)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(AppFontChoice.entries) { font ->
                                    FilterChip(
                                        selected = appearance.fontChoice == font,
                                        onClick = { vm.setFontChoice(font) },
                                        label = { Text(if (isEnglish) font.labelEn else font.labelAr) },
                                        modifier = Modifier.testTag("font_chip_${font.key}")
                                    )
                                }
                            }

                            Text(strings.themeModeLabel, style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(AppThemeMode.entries) { mode ->
                                    FilterChip(
                                        selected = appearance.themeMode == mode,
                                        onClick = { vm.setThemeMode(mode) },
                                        label = { Text(if (isEnglish) mode.labelEn else mode.labelAr) },
                                        modifier = Modifier.testTag("theme_chip_${mode.key}")
                                    )
                                }
                            }

                            Text(strings.colorPaletteLabel, style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AppColorPalette.entries.forEach { palette ->
                                    FilterChip(
                                        selected = appearance.colorPalette == palette,
                                        onClick = { vm.setColorPalette(palette) },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(palette.previewHex))
                                                    .border(1.dp, Color.White, CircleShape)
                                            )
                                        },
                                        label = { Text(if (isEnglish) palette.labelEn else palette.labelAr) },
                                        modifier = Modifier.testTag("palette_chip_${palette.key}")
                                    )
                                }
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ColoredIconBadge(Icons.Filled.PictureAsPdf, null, BrandRed, size = 38.dp)
                                Text(strings.pdfThemeSection, style = MaterialTheme.typography.titleMedium)
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PdfReportTheme.entries.forEach { pdfTheme ->
                                    val headerColor = Color(android.graphics.Color.parseColor(pdfTheme.headerHex))
                                    val accentColor = Color(android.graphics.Color.parseColor(pdfTheme.accentHex))
                                    FilterChip(
                                        selected = appearance.pdfTheme == pdfTheme,
                                        onClick = { vm.setPdfTheme(pdfTheme) },
                                        leadingIcon = {
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Box(Modifier.size(12.dp).clip(CircleShape).background(headerColor))
                                                Box(Modifier.size(12.dp).clip(CircleShape).background(accentColor))
                                            }
                                        },
                                        label = { Text(if (isEnglish) pdfTheme.labelEn else pdfTheme.labelAr) },
                                        modifier = Modifier.testTag("pdf_theme_chip_${pdfTheme.key}")
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Text(
                                text = if (isEnglish) "PDF Report Language" else "لغة التقارير والكشوفات (PDF)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ReportLanguage.entries.forEach { repLang ->
                                    FilterChip(
                                        selected = appearance.reportLanguage == repLang,
                                        onClick = { vm.setReportLanguage(repLang) },
                                        label = { Text(if (isEnglish) repLang.labelEn else repLang.labelAr) },
                                        modifier = Modifier.testTag("pdf_lang_chip_${repLang.code}")
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. نظام الوحدات: تخصيص أيقونات الشاشة الرئيسية والشريط السفلي
                if (selectedSettingsTab == "interface") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ColoredIconBadge(Icons.Filled.DashboardCustomize, null, BrandTeal, size = 38.dp)
                                    Text(strings.customizeHomeSection, style = MaterialTheme.typography.titleMedium)
                                }
                                TextButton(onClick = {
                                    vm.resetHomeTilesToDefault()
                                    Toast.makeText(context, "تمت استعادة الاختصارات الافتراضية", Toast.LENGTH_SHORT).show()
                                }) {
                                    Text(if (isEnglish) "Reset" else "استعادة الافتراضي")
                                }
                            }
                            Text(
                                text = "قم بتفعيل أو إخفاء أي زر أو قسم في الشاشة الرئيسية حسب أسلوب عملك.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            HomeTileGroup.entries.forEach { group ->
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (isEnglish) group.labelEn else group.labelAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                HomeTileId.entries.filter { it.group == group }.forEach { tile ->
                                    val visible = tile !in hiddenHomeTiles
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isEnglish) tile.titleEn else tile.titleAr,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = visible,
                                            onCheckedChange = { vm.toggleHomeTile(tile) },
                                            modifier = Modifier.testTag("toggle_home_tile_${tile.key}")
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                }
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ColoredIconBadge(Icons.Filled.ViewCarousel, null, BrandBlue, size = 38.dp)
                                Text(strings.customizeBottomBarSection, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "الافتراضي هو 4 أيقونات أساسية (الرئيسية، فاتورة، العملاء، الإعدادات) ويمكنك إضافة أيقونات أخرى.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BottomNavOption.entries.forEach { option ->
                                    val selected = option in bottomNavTabs
                                    FilterChip(
                                        selected = selected,
                                        enabled = !option.locked,
                                        onClick = { vm.toggleBottomNavOption(option) },
                                        label = { Text(if (isEnglish) option.labelEn else option.labelAr) },
                                        modifier = Modifier.testTag("bottom_nav_opt_${option.key}")
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. عام والهدف (General Profile & Monthly Goal)
                if (selectedSettingsTab == "profile") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ColoredIconBadge(Icons.Filled.Badge, null, BrandBlue, size = 38.dp)
                                Text(strings.repProfileSection, style = MaterialTheme.typography.titleMedium)
                            }

                            OutlinedTextField(value = repName, onValueChange = { repName = it }, label = { Text(strings.repNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("rep_name_input"))
                            OutlinedTextField(value = companyName, onValueChange = { companyName = it }, label = { Text(strings.companyNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phoneLabel) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(strings.addressLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Box {
                                OutlinedButton(onClick = { showCurrMenu = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text("${strings.defaultCurrencyLabel}: $defaultCurrency")
                                }
                                DropdownMenu(expanded = showCurrMenu, onDismissRequest = { showCurrMenu = false }) {
                                    SUPPORTED_CURRENCIES.forEach { curr ->
                                        DropdownMenuItem(text = { Text(curr) }, onClick = { defaultCurrency = curr; showCurrMenu = false })
                                    }
                                }
                            }
                            OutlinedTextField(value = footerNote, onValueChange = { footerNote = it }, label = { Text(strings.footerNoteLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    vm.updateRepProfile(
                                        repProfile.copy(
                                            repName = repName.trim(),
                                            companyName = companyName.trim(),
                                            phone = phone.trim(),
                                            address = address.trim(),
                                            defaultCurrency = defaultCurrency,
                                            footerNote = footerNote.trim()
                                        )
                                    )
                                    Toast.makeText(context, "تم حفظ بيانات المتجر والمندوب", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.saveProfile)
                            }
                        }
                    }

                    // بطاقة حالة الاشتراك وتاريخ الانتهاء
                    val deviceId = remember { LicenseManager.getDeviceId(context) }
                    val licenseVersion by LicenseManager.licenseStateVersion.collectAsStateWithLifecycle()
                    val licenseStatus = remember(licenseVersion) { LicenseManager.getSubscriptionStatus(context) }
                    val expiryDateText = remember(licenseVersion) { LicenseManager.getExpiryDate(context) }
                    val statusDetail = when (licenseStatus) {
                        com.bmsoft.mandooblite.utils.SubscriptionStatus.TRIAL ->
                            "فترة تجريبية، تنتهي في: $expiryDateText"
                        com.bmsoft.mandooblite.utils.SubscriptionStatus.SUBSCRIBED ->
                            if (expiryDateText == "مدى الحياة") "اشتراك نشط، مدى الحياة"
                            else "اشتراك نشط، ينتهي في: $expiryDateText"
                        com.bmsoft.mandooblite.utils.SubscriptionStatus.READ_ONLY ->
                            "انتهى الاشتراك في: $expiryDateText، يرجى التجديد"
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, BrandGreen.copy(alpha = 0.35f)),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ColoredIconBadge(Icons.Filled.Key, null, BrandGreen, size = 38.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "حالة الاشتراك",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = statusDetail,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (licenseStatus == com.bmsoft.mandooblite.utils.SubscriptionStatus.READ_ONLY) BrandRed else BrandBlue
                                    )
                                    Text(
                                        text = "معرف الجهاز: $deviceId",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { LicenseManager.openWhatsAppSubscriptionRenewal(context) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BrandGreen,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_renew_subscription_whatsapp_button")
                                ) {
                                    Icon(Icons.Filled.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "تجديد الآن",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenActivation,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_activation_screen_button")
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null, tint = BrandBlue)
                                Spacer(Modifier.width(8.dp))
                                Text("شاشة التفعيل وإدخال الرمز")
                            }
                        }
                    }

                    if (canManageSystemSettings) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ColoredIconBadge(Icons.Filled.TrackChanges, null, BrandGold, size = 38.dp)
                                    Text(
                                        text = if (isEnglish) "Monthly Target Settings" else "إعدادات الهدف الشهري",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        Triple("tons", "طن", "Tons"),
                                        Triple("quantity", "كمية", "Quantity"),
                                        Triple("value", "مبيعات", "Sales")
                                    ).forEach { (key, arLabel, enLabel) ->
                                        FilterChip(
                                            selected = selectedTargetType == key,
                                            onClick = { selectedTargetType = key },
                                            label = { Text(if (isEnglish) enLabel else arLabel) },
                                            modifier = Modifier.testTag("target_type_$key")
                                        )
                                    }
                                }
                                val targetUnitLabel = when (selectedTargetType) {
                                    "quantity" -> if (isEnglish) "Target Quantity (Units)" else "الهدف بالكمية (عدد الوحدات)"
                                    "value" -> if (isEnglish) "Target Sales Value (${repProfile.defaultCurrency})" else "الهدف بقيمة المبيعات (${repProfile.defaultCurrency})"
                                    else -> if (isEnglish) "Target Weight (Tons)" else "الهدف بالطن"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = targetValueStr,
                                        onValueChange = { input -> targetValueStr = input.filter { ch -> ch.isDigit() || ch == '.' } },
                                        label = { Text(targetUnitLabel) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("target_tons_input")
                                    )
                                    Button(
                                        onClick = {
                                            val newTarget = (targetValueStr.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                                            val cleanStr = if (newTarget <= 0.0) "0.0" else targetValueStr.trim()
                                            vm.updateAppSettings(
                                                appSettings.copy(
                                                    targetType = selectedTargetType,
                                                    targetValue = cleanStr
                                                )
                                            )
                                            if (selectedTargetType == "tons" && newTarget > 0.0) {
                                                vm.updateTargetTons(newTarget)
                                            }
                                            Toast.makeText(context, "تم حفظ الهدف الشهري بنجاح", Toast.LENGTH_SHORT).show()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.height(52.dp).testTag("save_target_tons_button")
                                    ) {
                                        Icon(Icons.Filled.Save, contentDescription = strings.save)
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. النسخ الاحتياطي + إدارة Excel + إعادة الضبط المرنة + متقدم للمحاسب (مطوي افتراضياً)
                if (selectedSettingsTab == "backup") {
                    if (canManageSystemSettings) {
                        // أ. إدارة البيانات الحقيقية Excel (.xlsx)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ColoredIconBadge(Icons.Filled.TableView, null, BrandGreen, size = 38.dp)
                                    Column {
                                        Text("إدارة البيانات (Excel .xlsx)", style = MaterialTheme.typography.titleMedium)
                                        Text("تصدير واستيراد حقيقي عبر القيد المزدوج بدون تكرار", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                val stamp = remember { SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) }
                                ExcelTarget.entries.forEach { target ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(target.labelAr, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = BrandBlue)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        activeExcelTarget = target
                                                        createExcelLauncher.launch("${target.filePrefix}_$stamp.xlsx")
                                                    },
                                                    enabled = !isBusyLocalBackup,
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier.weight(1f).height(38.dp).testTag("excel_export_${target.name}")
                                                ) {
                                                    Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("حفظ .xlsx", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        isBusyLocalBackup = true
                                                        coroutineScope.launch {
                                                            val res = runCatching {
                                                                when (target) {
                                                                    ExcelTarget.CUSTOMERS -> vm.exportCustomersXlsxFile()
                                                                    ExcelTarget.SUPPLIERS -> vm.exportSuppliersXlsxFile()
                                                                    ExcelTarget.PRODUCTS -> vm.exportProductsXlsxFile()
                                                                }
                                                            }
                                                            isBusyLocalBackup = false
                                                            res.onSuccess { f -> ShareHelper.shareExcelFile(context, f, "تصدير ${target.labelAr}") }
                                                                .onFailure { Toast.makeText(context, "تعذر تصدير الملف", Toast.LENGTH_SHORT).show() }
                                                        }
                                                    },
                                                    enabled = !isBusyLocalBackup,
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier.weight(1f).height(38.dp).testTag("excel_share_${target.name}")
                                                ) {
                                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("مشاركة", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                                }
                                                Button(
                                                    onClick = {
                                                        activeExcelTarget = target
                                                        openExcelLauncher.launch(
                                                            arrayOf(
                                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                                "text/csv",
                                                                "text/comma-separated-values",
                                                                "*/*"
                                                            )
                                                        )
                                                    },
                                                    enabled = !isBusyLocalBackup,
                                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                    modifier = Modifier.weight(1f).height(38.dp).testTag("excel_import_${target.name}")
                                                ) {
                                                    Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("استيراد", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ب. النسخ الاحتياطي (JSON + إرسال عبر البريد + Google Drive)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ColoredIconBadge(Icons.Filled.CloudUpload, null, BrandGreen, size = 38.dp)
                                    Text(
                                        text = if (isEnglish) "Backup, Email & Google Drive" else "النسخ الاحتياطي والبريد و Drive",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                            createJsonLauncher.launch("mandoob_backup_$stamp.json")
                                        },
                                        enabled = !isBusyLocalBackup,
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("export_json_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Icon(Icons.Filled.FileDownload, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isEnglish) "Backup JSON" else "حفظ JSON", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            isBusyLocalBackup = true
                                            coroutineScope.launch {
                                                val res = runCatching { vm.exportBackupJsonFile() }
                                                isBusyLocalBackup = false
                                                res.onSuccess { file -> ShareHelper.shareJsonBackup(context, file) }
                                                    .onFailure { Toast.makeText(context, "تعذر تجهيز ملف JSON للمشاركة", Toast.LENGTH_SHORT).show() }
                                            }
                                        },
                                        enabled = !isBusyLocalBackup,
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("share_json_button")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isEnglish) "Share JSON" else "مشاركة", maxLines = 1)
                                    }
                                }

                                // إرسال النسخة عبر البريد الإلكتروني
                                OutlinedButton(
                                    onClick = { showEmailDialog = true },
                                    enabled = !isBusyLocalBackup,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("email_backup_button")
                                ) {
                                    Icon(Icons.Filled.Email, contentDescription = null, tint = BrandBlue)
                                    Spacer(Modifier.width(8.dp))
                                    Text("إرسال النسخة الاحتياطية عبر البريد الإلكتروني", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                OutlinedButton(
                                    onClick = { openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                    enabled = !isBusyLocalBackup,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restore_json_button")
                                ) {
                                    Icon(Icons.Filled.Restore, contentDescription = null, tint = BrandAmber)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (isEnglish) "Restore from JSON Backup" else "استعادة من ملف JSON")
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                Text(
                                    text = "ربط حساب Google Drive والنسخ السحابي",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandGreen
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (!linkedAccountLabel.isNullOrBlank()) BrandGreen.copy(alpha = 0.09f) else BrandAmber.copy(alpha = 0.10f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = if (!linkedAccountLabel.isNullOrBlank()) BrandGreen else BrandAmber)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(if (!linkedAccountLabel.isNullOrBlank()) "الحساب المرتبط:" else "لم يتم ربط حساب Google Drive بعد", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                if (!linkedAccountLabel.isNullOrBlank()) {
                                                    Text(linkedAccountLabel ?: "", style = MaterialTheme.typography.bodySmall, color = BrandGreen)
                                                }
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { startDriveAuthorization("link") },
                                                modifier = Modifier.weight(1f).testTag("link_google_drive_button")
                                            ) {
                                                Text(if (linkedAccountLabel.isNullOrBlank()) "ربط Google Drive" else "تغيير الحساب")
                                            }
                                            if (!linkedAccountLabel.isNullOrBlank()) {
                                                OutlinedButton(
                                                    onClick = {
                                                        driveAccessToken = null
                                                        linkedAccountLabel = null
                                                        driveErrorText = null
                                                        signInClient.signOut()
                                                        Toast.makeText(context, "تم فك ارتباط حساب Google Drive", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.testTag("unlink_google_drive_button")
                                                ) { Icon(Icons.Filled.LinkOff, contentDescription = "فك الربط", tint = BrandRed) }
                                            }
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = driveFormat == BackupWorker.FORMAT_JSON, onClick = { driveFormat = BackupWorker.FORMAT_JSON }, label = { Text("JSON (الأفضل)") })
                                    FilterChip(selected = driveFormat == BackupWorker.FORMAT_DB, onClick = { driveFormat = BackupWorker.FORMAT_DB }, label = { Text("قاعدة SQLite (.db)") })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("حذف النسخ الأقدم تلقائياً في Drive", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Switch(checked = deleteOlderInDrive, onCheckedChange = { deleteOlderInDrive = it })
                                }
                                Button(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            startDriveAuthorization("backup")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("google_drive_backup_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                                    enabled = !isBackingUp
                                ) {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (isBackingUp) strings.backingUp else if (deleteOlderInDrive) "رفع إلى Drive وحذف الأقدم" else strings.backupNow)
                                }
                                OutlinedButton(
                                    onClick = { startDriveAuthorization("restore") },
                                    enabled = !isBusyLocalBackup && !isBackingUp,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("google_drive_restore_button")
                                ) {
                                    Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = BrandGreen)
                                    Spacer(Modifier.width(8.dp))
                                    Text("استعادة أحدث نسخة JSON من Drive")
                                }
                                if (!driveErrorText.isNullOrBlank()) {
                                    Text(text = driveErrorText ?: "", color = BrandRed, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        // ج. خيارات إعادة الضبط المرنة
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BrandRed.copy(alpha = 0.25f)),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ColoredIconBadge(Icons.Filled.RestartAlt, null, BrandRed, size = 38.dp)
                                    Column {
                                        Text("خيارات إعادة الضبط المرنة", style = MaterialTheme.typography.titleMedium)
                                        Text("اختر إعادة الإعدادات فقط أو مسح قسم محدد أو مسح التطبيق بالكامل", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                OutlinedButton(
                                    onClick = { showResetSettingsConfirm = true },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reset_settings_only_button")
                                ) {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = BrandAmber)
                                    Spacer(Modifier.width(8.dp))
                                    Text("إعادة ضبط الإعدادات فقط (مع بقاء كل البيانات)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                Text("مسح بيانات قسم محدد فقط:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ResetSection.entries.forEach { section ->
                                        OutlinedButton(
                                            onClick = { sectionToClear = section },
                                            border = BorderStroke(1.dp, BrandRed.copy(alpha = 0.35f)),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("clear_section_${section.key}")
                                        ) {
                                            Text("مسح ${section.labelAr}", style = MaterialTheme.typography.labelSmall, color = BrandRed)
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                Button(
                                    onClick = { wipeStep = 1 },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wipe_all_app_button")
                                ) {
                                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("مسح التطبيق بالكامل (ضبط المصنع)", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // د. متقدم - للمحاسب (مطوي افتراضياً لتجنب تعقيد الواجهة)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, BrandPurple.copy(alpha = 0.28f)),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showAccountantAdvanced = !showAccountantAdvanced }
                                        .testTag("toggle_accountant_advanced"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        ColoredIconBadge(Icons.Filled.Shield, null, BrandPurple, size = 38.dp)
                                        Column {
                                            Text("متقدم - للمحاسب (CPA / IAS 2)", style = MaterialTheme.typography.titleMedium)
                                            Text("التقييم المخزني، الضريبة، رقابة التسعير، معادلة العملاء، وإصلاح القيود", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Icon(
                                        imageVector = if (showAccountantAdvanced) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null
                                    )
                                }

                                if (showAccountantAdvanced) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                                    Text("طريقة تقييم وصرف المخزون المحاسبية (IAS 2):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        InventoryValuationMethod.entries.forEach { method ->
                                            FilterChip(
                                                selected = salesGuards.valuationMethod == method,
                                                onClick = { vm.updateSalesGuards(salesGuards.copy(valuationMethod = method)) },
                                                label = { Text(if (isEnglish) method.labelEn else method.labelAr) },
                                                modifier = Modifier.testTag("valuation_method_${method.key}")
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                    // إعدادات الضريبة الافتراضية
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("تفعيل ضريبة القيمة المضافة تلقائياً بالفواتير", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = enableTax,
                                            onCheckedChange = { checked ->
                                                enableTax = checked
                                                vm.updateAppSettings(appSettings.copy(enableTax = checked, defaultTaxRate = defaultTaxRateStr.ifBlank { "0.0" }))
                                            },
                                            modifier = Modifier.testTag("switch_enable_tax")
                                        )
                                    }
                                    if (enableTax) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = defaultTaxRateStr,
                                                onValueChange = { defaultTaxRateStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                                label = { Text("نسبة الضريبة الافتراضية %") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Button(onClick = {
                                                vm.updateAppSettings(appSettings.copy(enableTax = true, defaultTaxRate = defaultTaxRateStr.ifBlank { "0.0" }))
                                                Toast.makeText(context, "تم حفظ نسبة الضريبة", Toast.LENGTH_SHORT).show()
                                            }) { Text(strings.save) }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("إلزام البيع بتسعيرة النظام", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text("يقفل تعديل السعر يدوياً ويمنع البيع بأقل من التكلفة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = salesGuards.enforceCatalogPricing,
                                            onCheckedChange = { vm.updateSalesGuards(salesGuards.copy(enforceCatalogPricing = it)) },
                                            modifier = Modifier.testTag("switch_enforce_pricing")
                                        )
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(strings.warnBelowCostLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        Switch(checked = salesGuards.warnBelowCost, onCheckedChange = { vm.updateSalesGuards(salesGuards.copy(warnBelowCost = it)) })
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(strings.warnInsufficientStockLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        Switch(checked = salesGuards.warnInsufficientStock, onCheckedChange = { vm.updateSalesGuards(salesGuards.copy(warnInsufficientStock = it)) })
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(strings.warnCreditLimitLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        Switch(checked = salesGuards.warnCreditLimit, onCheckedChange = { vm.updateSalesGuards(salesGuards.copy(warnCreditLimit = it)) })
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                    // إصلاح ميزان المراجعة
                                    OutlinedButton(
                                        onClick = {
                                            vm.repairOldBalances { message ->
                                                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("repair_trial_balance_button")
                                    ) {
                                        Icon(Icons.Filled.Build, contentDescription = null, tint = BrandGold)
                                        Spacer(Modifier.width(8.dp))
                                        Text("إصلاح ميزان المراجعة والقيود الافتتاحية", fontWeight = FontWeight.Bold)
                                    }

                                    // قواعد ومعادلة تصنيف العملاء
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Filled.Rule, contentDescription = null, tint = BrandGold)
                                            Text("قواعد ومعادلة تصنيف العملاء", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        }
                                        TextButton(onClick = { showCustomerRulesExpanded = !showCustomerRulesExpanded }) {
                                            Text(if (showCustomerRulesExpanded) "إخفاء" else "تخصيص")
                                        }
                                    }

                                    if (showCustomerRulesExpanded) {
                                        val previewCompW = (compWeightStr.toIntOrNull() ?: 70).coerceIn(0, 100)
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(value = goldMinPurchasesStr, onValueChange = { goldMinPurchasesStr = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("مسحوبات الذهبي") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                            OutlinedTextField(value = goldMultiplierStr, onValueChange = { goldMultiplierStr = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("معامل المتوسط (×)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text("شرط الذهبي: المسحوبات + الالتزام معاً", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                            Switch(checked = goldRequiresBoth, onCheckedChange = { goldRequiresBoth = it })
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(value = goldMinCompStr, onValueChange = { goldMinCompStr = it.filter(Char::isDigit) }, label = { Text("التزام الذهبي %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                            OutlinedTextField(value = regularMinCompStr, onValueChange = { regularMinCompStr = it.filter(Char::isDigit) }, label = { Text("التزام العادي %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(value = delinqMinCompStr, onValueChange = { delinqMinCompStr = it.filter(Char::isDigit) }, label = { Text("التزام المماطل < %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                            OutlinedTextField(value = delinqGraceStr, onValueChange = { delinqGraceStr = it.filter(Char::isDigit) }, label = { Text("سماح التأخير (أيام)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(value = stoppedDaysStr, onValueChange = { stoppedDaysStr = it.filter(Char::isDigit) }, label = { Text("أيام التوقف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                            OutlinedTextField(value = dueReminderStr, onValueChange = { dueReminderStr = it.filter(Char::isDigit) }, label = { Text("تنبيه الاستحقاق (أيام)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                        }
                                        OutlinedTextField(
                                            value = compWeightStr,
                                            onValueChange = { compWeightStr = it.filter(Char::isDigit) },
                                            label = { Text("وزن الالتزام % (المشتريات ${100 - previewCompW}%)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Button(
                                            onClick = {
                                                vm.updateCustomerRules(
                                                    CustomerRulesConfig(
                                                        goldMinPurchases = goldMinPurchasesStr.toDoubleOrNull() ?: 0.0,
                                                        goldAutoMultiplier = goldMultiplierStr.toDoubleOrNull() ?: 1.25,
                                                        goldRequiresBoth = goldRequiresBoth,
                                                        goldMinCompliancePercent = goldMinCompStr.toIntOrNull() ?: 70,
                                                        regularMinCompliancePercent = regularMinCompStr.toIntOrNull() ?: 55,
                                                        delinquentMinCompliancePercent = delinqMinCompStr.toIntOrNull() ?: 50,
                                                        delinquentGraceDays = delinqGraceStr.toIntOrNull() ?: 0,
                                                        stoppedInactiveDays = stoppedDaysStr.toIntOrNull() ?: 30,
                                                        dueReminderDaysBefore = dueReminderStr.toIntOrNull() ?: 3,
                                                        complianceWeightPercent = previewCompW
                                                    )
                                                )
                                                Toast.makeText(context, "تم حفظ معادلة التصنيف", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandGold),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Text("حفظ معادلة التصنيف", color = Color.Black, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "إعدادات النسخ الاحتياطي والمحاسبة متاحة للمدير أو من لديه صلاحية الإعدادات.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    // معلومات المطور
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = "معلومات المطور", tint = BrandGold)
                            Text("BM-SOFT®", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("مندوب لايت - الإصدار 2.0.0", style = MaterialTheme.typography.bodyMedium)
                            Text("bm.2026.soft@gmail.com", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("+967717806060", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    // حوار إرسال النسخة بالبريد الإلكتروني
    if (showEmailDialog) {
        AlertDialog(
            onDismissRequest = { showEmailDialog = false },
            title = { Text("إرسال النسخة الاحتياطية عبر البريد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("أدخل البريد الإلكتروني المستلم (اتركه فارغاً للاختيار داخل تطبيق البريد):", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = backupRecipientEmail,
                        onValueChange = { backupRecipientEmail = it },
                        label = { Text("البريد الإلكتروني") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("backup_email_input")
                    )
                }
            },
            dismissButton = { TextButton(onClick = { showEmailDialog = false }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        showEmailDialog = false
                        isBusyLocalBackup = true
                        coroutineScope.launch {
                            val res = runCatching { vm.exportBackupJsonFile() }
                            isBusyLocalBackup = false
                            res.onSuccess { file ->
                                ShareHelper.sendBackupEmail(
                                    context = context,
                                    file = file,
                                    recipientEmail = backupRecipientEmail.trim()
                                )
                            }.onFailure {
                                Toast.makeText(context, "تعذر تجهيز ملف النسخة الاحتياطية", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                ) { Text("إرسال الآن") }
            }
        )
    }

    // حوار إعادة ضبط الإعدادات فقط
    if (showResetSettingsConfirm) {
        AlertDialog(
            onDismissRequest = { showResetSettingsConfirm = false },
            title = { Text("استعادة الإعدادات الافتراضية") },
            text = { Text("ستعود جميع إعدادات المظهر والأزرار والأهداف والضريبة للافتراضي، مع بقاء جميع العملاء والأصناف والفواتير والقيود دون أي مساس.") },
            dismissButton = { TextButton(onClick = { showResetSettingsConfirm = false }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        showResetSettingsConfirm = false
                        vm.resetSettingsOnly { _, msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandAmber, contentColor = Color.Black)
                ) { Text("تأكيد استعادة الإعدادات") }
            }
        )
    }

    // حوار مسح قسم محدد
    sectionToClear?.let { sec ->
        AlertDialog(
            onDismissRequest = { sectionToClear = null },
            title = { Text("مسح ${sec.labelAr}") },
            text = { Text("سيتم حذف جميع بيانات قسم (${sec.labelAr}) بشكل نهائي. هل أنت متأكد؟") },
            dismissButton = { TextButton(onClick = { sectionToClear = null }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        sectionToClear = null
                        vm.clearSectionData(sec) { _, msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text("حذف القسم الآن") }
            }
        )
    }

    // حوار مسح التطبيق بالكامل (بخطوتين للأمان)
    if (wipeStep == 1) {
        AlertDialog(
            onDismissRequest = { wipeStep = 0 },
            title = { Text("تحذير: مسح التطبيق بالكامل", color = BrandRed) },
            text = { Text("سيتم مسح جميع العملاء والموردين والأصناف والفواتير والسندات والقيود وحسابات المستخدمين. يفضل أخذ نسخة احتياطية أولاً!") },
            dismissButton = { TextButton(onClick = { wipeStep = 0 }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = { wipeStep = 2 },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text("متابعة") }
            }
        )
    } else if (wipeStep == 2) {
        AlertDialog(
            onDismissRequest = { wipeStep = 0 },
            title = { Text("تأكيد نهائي لضبط المصنع", color = BrandRed) },
            text = { Text("هل أنت متأكد تماماً من رغبتك في تصفير التطبيق بالكامل؟ لا يمكن التراجع بعد هذه الخطوة.") },
            dismissButton = { TextButton(onClick = { wipeStep = 0 }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        wipeStep = 0
                        vm.wipeAllDataCompletely { _, msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) { Text("مسح الكل نهائياً") }
            }
        )
    }

    pendingRestorePreview?.let { preview ->
        val dateStr = remember(preview.exportedAt) {
            SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(preview.exportedAt))
        }
        AlertDialog(
            onDismissRequest = { pendingRestorePreview = null },
            title = { Text("تأكيد استعادة النسخة الاحتياطية (JSON)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("تاريخ النسخة: $dateStr", fontWeight = FontWeight.Bold)
                    Text("• العملاء: ${preview.customersCount} | الموردون: ${preview.suppliersCount}")
                    Text("• الأصناف: ${preview.productsCount} | الدفعات: ${preview.lotsCount}")
                    Text("• العمليات والقيود: ${preview.transactionsCount}")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "تنبيه: ستستبدل هذه العملية البيانات الحالية بمحتوى هذه النسخة بالكامل.",
                        color = BrandRed,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            dismissButton = { TextButton(onClick = { pendingRestorePreview = null }) { Text(strings.cancel) } },
            confirmButton = {
                Button(
                    onClick = {
                        val raw = preview.rawJson
                        pendingRestorePreview = null
                        isBusyLocalBackup = true
                        coroutineScope.launch {
                            val res = vm.restoreFromBackupJson(raw)
                            isBusyLocalBackup = false
                            res.onSuccess {
                                Toast.makeText(context, "تمت استعادة البيانات والإعدادات بنجاح", Toast.LENGTH_LONG).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "فشلت الاستعادة", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen)
                ) { Text("استعادة الآن") }
            }
        )
    }
}
