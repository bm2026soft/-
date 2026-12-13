package com.bmsoft.mandooblite.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.mandooblite.MainViewModel
import com.bmsoft.mandooblite.data.AppPermission
import com.bmsoft.mandooblite.data.User
import com.bmsoft.mandooblite.data.UserRole
import com.bmsoft.mandooblite.data.isAdmin
import com.bmsoft.mandooblite.data.permissionSet
import com.bmsoft.mandooblite.ui.components.ColoredIconBadge
import com.bmsoft.mandooblite.ui.theme.BrandBlue
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.utils.BiometricCapability
import com.bmsoft.mandooblite.utils.SecurityHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecurityAndUsersSettingsSection(
    vm: MainViewModel,
    isEnglish: Boolean
) {
    val context = LocalContext.current
    val hasAdminAccount by vm.hasAdminAccount.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()
    val isBioEnabled by vm.isBiometricLockEnabled.collectAsStateWithLifecycle()
    val isAppLockEnabled by vm.isAppLockEnabled.collectAsStateWithLifecycle()

    val isAdmin = currentUser?.isAdmin() == true
    val bioCap = remember(context) { SecurityHelper.getBiometricCapability(context) }

    var showCreateAdminDialog by remember { mutableStateOf(false) }
    var showUserEditor by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<User?>(null) }
    var deletingUser by remember { mutableStateOf<User?>(null) }

    if (!hasAdminAccount) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ColoredIconBadge(Icons.Filled.AdminPanelSettings, null, BrandGreen, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "App is Currently Open" else "حماية التطبيق والحسابات",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEnglish) "No admin lock configured" else "التطبيق مفتوح حالياً بدون قفل أو قيود",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = if (isEnglish) {
                        "Everyone can use the app directly. To lock with Fingerprint, Face, or password and create limited-permission users, create an Admin account first."
                    } else {
                        "التطبيق مفتوح حالياً للجميع بدون كلمة مرور. إذا أردت قفل التطبيق بالبصمة والوجه أو إضافة مستخدمين بصلاحيات محددة، أنشئ حساب المدير العام أولاً."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { showCreateAdminDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_create_admin_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isEnglish) "Create Admin Account & Enable Lock" else "إنشاء حساب المدير العام وتفعيل القفل")
                }
            }
        }

        if (showCreateAdminDialog) {
            CreateAdminAccountDialog(
                bioCap = bioCap,
                onDismiss = { showCreateAdminDialog = false },
                onCreate = { username, displayName, password, enableBio, enableLaunchLock, onError ->
                    vm.createFirstAdmin(
                        username = username,
                        displayName = displayName,
                        password = password,
                        enableBiometric = enableBio,
                        enableLockOnLaunch = enableLaunchLock
                    ) { ok, msg ->
                        if (ok) {
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            showCreateAdminDialog = false
                        } else {
                            onError(msg)
                        }
                    }
                }
            )
        }
        return
    }

    // 1. بطاقة الأمان والقفل بالبصمة والوجه والحساب النشط
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ColoredIconBadge(Icons.Filled.Fingerprint, null, BrandGold, size = 38.dp)
                Text(
                    text = if (isEnglish) "App Lock (Fingerprint & Face) & Account" else "الأمان وقفل التطبيق (البصمة والوجه)",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            currentUser?.let { active ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (active.isAdmin()) Icons.Filled.AdminPanelSettings else Icons.Filled.Person,
                                contentDescription = null,
                                tint = if (active.isAdmin()) BrandGold else BrandBlue
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${active.displayName.ifBlank { active.username }} (@${active.username})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (active.isAdmin()) {
                                        if (isEnglish) "Administrator • Full Permissions" else "مدير النظام • كامل الصلاحيات"
                                    } else {
                                        val count = active.permissionSet().size
                                        if (isEnglish) "Limited User • $count Permissions" else "مستخدم بصلاحيات محدودة ($count صلاحيات)"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active.isAdmin()) BrandGold else BrandGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.lockApp() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("lock_app_now_button")
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isEnglish) "Lock Now" else "قفل التطبيق")
                            }
                            OutlinedButton(
                                onClick = { vm.switchUserLogout() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("switch_user_button")
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isEnglish) "Switch User" else "تبديل المستخدم")
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEnglish) "Unlock with Fingerprint & Face" else "قفل وفتح التطبيق بالبصمة والوجه",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    val bioHint = when (bioCap) {
                        BiometricCapability.AVAILABLE_BIOMETRIC -> "مستشعر البصمة / الوجه جاهز ومفعل"
                        BiometricCapability.AVAILABLE_DEVICE_CREDENTIAL_ONLY -> "يدعم قفل الشاشة / النمط بالنظام"
                        BiometricCapability.NONE_ENROLLED -> "لا توجد بصمة أو وجه مسجل في إعدادات الجهاز"
                        BiometricCapability.UNAVAILABLE -> "الجهاز لا يدعم التحقق البيومتري، يتوفر فتح بكلمة المرور"
                    }
                    Text(
                        text = bioHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isBioEnabled,
                    onCheckedChange = { enable ->
                        if (enable && bioCap == BiometricCapability.NONE_ENROLLED) {
                            Toast.makeText(
                                context,
                                "يرجى إضافة بصمة أو تعريف وجه من إعدادات الجهاز أولاً",
                                Toast.LENGTH_LONG
                            ).show()
                        } else if (enable && bioCap == BiometricCapability.UNAVAILABLE) {
                            Toast.makeText(
                                context,
                                "هذا الجهاز لا يدعم المستشعر الحيوي، تم استخدام قفل كلمة المرور",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            vm.setBiometricLockEnabled(enable)
                            Toast.makeText(
                                context,
                                if (enable) "تم تفعيل القفل بالبصمة والوجه" else "تم إيقاف القفل بالبصمة والوجه",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier.testTag("settings_biometric_lock_switch")
                )
            }

            if (isAdmin) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "Require Unlock on Launch" else "طلب التحقق عند تشغيل التطبيق",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "يطلب البصمة/الوجه أو كلمة المرور عند كل فتح للتطبيق",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isAppLockEnabled,
                        onCheckedChange = { enabled ->
                            vm.setAppLockEnabled(enabled) { _, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("settings_app_lock_switch")
                    )
                }
            }
        }
    }

    // 2. بطاقة إدارة المستخدمين والصلاحيات (تظهر للمدير فقط)
    if (isAdmin) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        ColoredIconBadge(Icons.Filled.ManageAccounts, null, BrandBlue, size = 38.dp)
                        Column {
                            Text(
                                text = if (isEnglish) "Users & Permissions (Admin)" else "حسابات المستخدمين والصلاحيات",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "إضافة مستخدمين بصلاحيات محددة، تعيين كلمة السر، أو الحذف",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        editingUser = null
                        showUserEditor = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_user_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("إضافة حساب مستخدم جديد")
                }

                users.forEach { user ->
                    val isSelf = currentUser?.id == user.id
                    val userPerms = user.permissionSet()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${user.displayName.ifBlank { user.username }}${if (isSelf) " (الحالي)" else ""}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "@${user.username} • ${if (user.isAdmin()) "مدير كامل الصلاحيات" else "صلاحيات محدودة (${userPerms.size})"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (user.isAdmin()) BrandGold else BrandBlue
                                    )
                                    if (!user.isActive) {
                                        Text(
                                            text = "الحساب موقوف",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrandRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Row {
                                    IconButton(
                                        onClick = {
                                            editingUser = user
                                            showUserEditor = true
                                        },
                                        modifier = Modifier.testTag("edit_user_${user.id}")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "تعديل المستخدم", tint = BrandBlue)
                                    }
                                    if (!isSelf) {
                                        IconButton(
                                            onClick = { deletingUser = user },
                                            modifier = Modifier.testTag("delete_user_${user.id}")
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "حذف المستخدم", tint = BrandRed)
                                        }
                                    }
                                }
                            }

                            if (!user.isAdmin() && userPerms.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    userPerms.forEach { perm ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                        ) {
                                            Text(
                                                text = perm.labelAr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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

    if (showUserEditor) {
        UserEditorDialog(
            existing = editingUser,
            onDismiss = { showUserEditor = false },
            onSave = { username, displayName, password, role, perms, active, onError ->
                vm.saveManagedUser(
                    editingUserId = editingUser?.id,
                    username = username,
                    displayName = displayName,
                    rawPassword = password,
                    role = role,
                    permissions = perms,
                    isActive = active
                ) { ok, msg ->
                    if (ok) {
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        showUserEditor = false
                    } else {
                        onError(msg)
                    }
                }
            }
        )
    }

    deletingUser?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingUser = null },
            title = { Text("تأكيد حذف المستخدم") },
            text = {
                Text("هل أنت متأكد من حذف حساب (${target.displayName.ifBlank { target.username }}) نهائياً؟ لن يتمكن من الدخول بعد الحذف.")
            },
            dismissButton = {
                TextButton(onClick = { deletingUser = null }) { Text("إلغاء") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteManagedUser(target.id) { ok, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            if (ok) deletingUser = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                    modifier = Modifier.testTag("confirm_delete_user_button")
                ) {
                    Text("حذف الحساب")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserEditorDialog(
    existing: User?,
    onDismiss: () -> Unit,
    onSave: (
        username: String,
        displayName: String,
        password: String?,
        role: UserRole,
        permissions: Set<AppPermission>,
        isActive: Boolean,
        onError: (String) -> Unit
    ) -> Unit
) {
    var username by remember(existing?.id) { mutableStateOf(existing?.username ?: "") }
    var displayName by remember(existing?.id) { mutableStateOf(existing?.displayName ?: "") }
    var password by remember(existing?.id) { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var role by remember(existing?.id) { mutableStateOf(UserRole.fromKey(existing?.role)) }
    var selectedPerms by remember(existing?.id) {
        mutableStateOf(
            if (existing == null) AppPermission.DEFAULT_LIMITED
            else existing.permissionSet()
        )
    }
    var isActive by remember(existing?.id) { mutableStateOf(existing?.isActive ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "إضافة مستخدم جديد" else "تعديل حساب: ${existing.displayName.ifBlank { existing.username }}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; errorMsg = null },
                    label = { Text("اسم المستخدم للدخول *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("editor_username_input")
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("الاسم الكامل / اللقب") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("editor_display_name_input")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = {
                        Text(
                            if (existing == null) "كلمة المرور (4+ أحرف/أرقام) *"
                            else "كلمة مرور جديدة (اتركها فارغة للإبقاء على الحالية)"
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "إظهار/إخفاء"
                            )
                        }
                    },
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("editor_password_input")
                )

                Text("نوع الحساب (الدور):", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UserRole.entries.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.labelAr) },
                            modifier = Modifier.testTag("editor_role_${r.key}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الحساب نشط ومفعل", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }

                if (role == UserRole.LIMITED) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("الصلاحيات الممنوحة:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row {
                            TextButton(onClick = { selectedPerms = AppPermission.entries.toSet() }) {
                                Text("الكل")
                            }
                            TextButton(onClick = { selectedPerms = emptySet() }) {
                                Text("مسح")
                            }
                        }
                    }

                    AppPermission.entries.forEach { perm ->
                        val checked = perm in selectedPerms
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedPerms = if (checked) selectedPerms - perm else selectedPerms + perm
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedPerms = if (isChecked) selectedPerms + perm else selectedPerms - perm
                                },
                                modifier = Modifier.testTag("perm_check_${perm.key}")
                            )
                            Text(
                                text = perm.labelAr,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg ?: "",
                        color = BrandRed,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        username,
                        displayName,
                        password.ifEmpty { null },
                        role,
                        selectedPerms,
                        isActive
                    ) { err -> errorMsg = err }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("save_user_button")
            ) {
                Text("حفظ المستخدم")
            }
        }
    )
}

@Composable
private fun CreateAdminAccountDialog(
    bioCap: BiometricCapability,
    onDismiss: () -> Unit,
    onCreate: (
        username: String,
        displayName: String,
        password: String,
        enableBiometric: Boolean,
        enableLockOnLaunch: Boolean,
        onError: (String) -> Unit
    ) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var enableBiometric by remember {
        mutableStateOf(
            bioCap == BiometricCapability.AVAILABLE_BIOMETRIC ||
                bioCap == BiometricCapability.AVAILABLE_DEVICE_CREDENTIAL_ONLY
        )
    }
    var enableLaunchLock by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = BrandGold)
                Text("إنشاء حساب المدير العام", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "بإنشاء حساب المدير سيتم تفعيل حماية التطبيق ويمكنك بعدها إضافة مستخدمين بصلاحيات محدودة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; errorMsg = null },
                    label = { Text("اسم المستخدم للمدير *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("setup_admin_username_input")
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("الاسم الكامل (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("setup_admin_display_input")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = { Text("كلمة المرور (4 أحرف أو أرقام على الأقل) *") },
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                imageVector = if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "إظهار/إخفاء"
                            )
                        }
                    },
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("setup_admin_password_input")
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; errorMsg = null },
                    label = { Text("تأكيد كلمة المرور *") },
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("setup_admin_confirm_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "قفل التطبيق عند الفتح",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = enableLaunchLock,
                        onCheckedChange = { enableLaunchLock = it }
                    )
                }
                val canUseBio = bioCap == BiometricCapability.AVAILABLE_BIOMETRIC ||
                    bioCap == BiometricCapability.AVAILABLE_DEVICE_CREDENTIAL_ONLY
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (canUseBio) "تفعيل البصمة والوجه" else "البصمة غير متوفرة/غير مسجلة",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (canUseBio) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = enableBiometric && canUseBio,
                        enabled = canUseBio,
                        onCheckedChange = { enableBiometric = it },
                        modifier = Modifier.testTag("setup_admin_biometric_switch")
                    )
                }
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg ?: "",
                        color = BrandRed,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        username.isBlank() -> errorMsg = "يرجى إدخال اسم المستخدم"
                        password.length < 4 -> errorMsg = "كلمة المرور يجب أن تكون 4 أحرف أو أرقام على الأقل"
                        password != confirmPassword -> errorMsg = "كلمتا المرور غير متطابقتين"
                        else -> onCreate(
                            username,
                            displayName,
                            password,
                            enableBiometric && (
                                bioCap == BiometricCapability.AVAILABLE_BIOMETRIC ||
                                    bioCap == BiometricCapability.AVAILABLE_DEVICE_CREDENTIAL_ONLY
                                ),
                            enableLaunchLock
                        ) { err -> errorMsg = err }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("setup_admin_submit_button")
            ) {
                Text("إنشاء وتفعيل القفل")
            }
        }
    )
}
