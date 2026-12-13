package com.bmsoft.mandooblite.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bmsoft.mandooblite.MainViewModel
import com.bmsoft.mandooblite.data.isAdmin
import com.bmsoft.mandooblite.ui.theme.BrandBlueDark
import com.bmsoft.mandooblite.ui.theme.BrandGold
import com.bmsoft.mandooblite.ui.theme.BrandGreen
import com.bmsoft.mandooblite.ui.theme.BrandRed
import com.bmsoft.mandooblite.utils.BiometricCapability
import com.bmsoft.mandooblite.utils.SecurityHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LockAndAuthScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val hasAdminAccount by vm.hasAdminAccount.collectAsStateWithLifecycle()
    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val users by vm.users.collectAsStateWithLifecycle()
    val isBiometricEnabled by vm.isBiometricLockEnabled.collectAsStateWithLifecycle()

    val bioCapability = remember(context) { SecurityHelper.getBiometricCapability(context) }
    val canUseBiometric = bioCapability == BiometricCapability.AVAILABLE_BIOMETRIC ||
        bioCapability == BiometricCapability.AVAILABLE_DEVICE_CREDENTIAL_ONLY

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BrandBlueDark, Color(0xFF061B44), Color(0xFF0B2963))
                )
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = BrandGold.copy(alpha = 0.16f),
                modifier = Modifier.size(78.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (!hasAdminAccount) Icons.Filled.AdminPanelSettings else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = BrandGold,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Text(
                text = "مندوب لايت المحاسبي",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            if (!hasAdminAccount) {
                // إعداد حساب المدير لأول مرة بدون أي كلمة مرور افتراضية
                var adminUsername by remember { mutableStateOf("") }
                var adminDisplayName by remember { mutableStateOf("") }
                var password by remember { mutableStateOf("") }
                var confirmPassword by remember { mutableStateOf("") }
                var showPass by remember { mutableStateOf(false) }
                var enableBio by remember { mutableStateOf(canUseBiometric) }
                var errorText by remember { mutableStateOf<String?>(null) }
                var isBusy by remember { mutableStateOf(false) }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "إعداد حساب المدير العام",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "أنشئ حساب المدير بكامل الصلاحيات لتأمين التطبيق وإدارة حسابات المستخدمين المحدودة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = adminUsername,
                            onValueChange = { adminUsername = it; errorText = null },
                            label = { Text("اسم المستخدم للمدير (إنجليزي أو عربي)") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("setup_admin_username")
                        )

                        OutlinedTextField(
                            value = adminDisplayName,
                            onValueChange = { adminDisplayName = it },
                            label = { Text("الاسم الظاهر (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("setup_admin_display_name")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; errorText = null },
                            label = { Text("كلمة المرور (4 أحرف/أرقام فأكثر)") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showPass = !showPass }) {
                                    Icon(
                                        imageVector = if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = "إظهار/إخفاء كلمة المرور"
                                    )
                                }
                            },
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("setup_admin_password")
                        )

                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; errorText = null },
                            label = { Text("تأكيد كلمة المرور") },
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("setup_admin_confirm_password")
                        )

                        if (canUseBiometric) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = BrandGold)
                                    Text(
                                        text = "تفعيل القفل بالبصمة والوجه",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Switch(
                                    checked = enableBio,
                                    onCheckedChange = { enableBio = it },
                                    modifier = Modifier.testTag("setup_biometric_switch")
                                )
                            }
                        }

                        if (!errorText.isNullOrBlank()) {
                            Text(
                                text = errorText ?: "",
                                color = BrandRed,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Button(
                            onClick = {
                                if (password != confirmPassword) {
                                    errorText = "كلمتا المرور غير متطابقتين"
                                    return@Button
                                }
                                isBusy = true
                                vm.createFirstAdmin(
                                    username = adminUsername,
                                    displayName = adminDisplayName,
                                    password = password,
                                    enableBiometric = enableBio && canUseBiometric
                                ) { ok, msg ->
                                    isBusy = false
                                    if (!ok) {
                                        errorText = msg
                                    } else {
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("setup_admin_submit_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("إنشاء حساب المدير والدخول", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                // شاشة القفل وتسجيل الدخول بالبصمة/الوجه أو كلمة المرور
                val activeAccount = currentUser
                var switchUserMode by remember(activeAccount?.id) { mutableStateOf(activeAccount == null) }
                var usernameInput by remember(activeAccount?.id) { mutableStateOf(activeAccount?.username ?: "") }
                var passwordInput by remember { mutableStateOf("") }
                var showPass by remember { mutableStateOf(false) }
                var errorText by remember { mutableStateOf<String?>(null) }
                var autoPromptTriggered by remember { mutableStateOf(false) }

                fun launchBiometric() {
                    if (activity == null) return
                    SecurityHelper.showBiometricPrompt(
                        activity = activity,
                        title = "فتح تطبيق مندوب لايت",
                        subtitle = "استخدم بصمة الإصبع أو التعرف على الوجه للفتح (${activeAccount?.displayName?.ifBlank { activeAccount.username } ?: ""})",
                        negativeButtonText = "استخدام كلمة المرور",
                        onSuccess = {
                            vm.unlockWithBiometric { ok, msg ->
                                if (!ok) {
                                    errorText = msg
                                    switchUserMode = true
                                } else {
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onFallbackToPassword = {
                            // يبقى على شاشة إدخال كلمة المرور
                        },
                        onError = { errMsg ->
                            errorText = errMsg
                        }
                    )
                }

                LaunchedEffect(isBiometricEnabled, canUseBiometric, activeAccount?.id, switchUserMode) {
                    if (!autoPromptTriggered &&
                        !switchUserMode &&
                        activeAccount != null &&
                        isBiometricEnabled &&
                        canUseBiometric &&
                        activity != null
                    ) {
                        autoPromptTriggered = true
                        launchBiometric()
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!switchUserMode && activeAccount != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (activeAccount.isAdmin()) Icons.Filled.AdminPanelSettings else Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeAccount.displayName.ifBlank { activeAccount.username },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (activeAccount.isAdmin()) "مدير (كامل الصلاحيات)" else "مستخدم بصلاحيات محدودة",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (activeAccount.isAdmin()) BrandGold else BrandGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (isBiometricEnabled && canUseBiometric) {
                                Button(
                                    onClick = { launchBiometric() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("biometric_unlock_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandGold)
                                ) {
                                    Icon(Icons.Filled.Fingerprint, contentDescription = "بصمة", tint = Color.Black)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Filled.Face, contentDescription = "وجه", tint = Color.Black)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "فتح بالبصمة أو التعرف على الوجه",
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        } else {
                            Text(
                                text = "تسجيل الدخول",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val activeUsers = users.filter { it.isActive }
                            if (activeUsers.size > 1) {
                                Text(
                                    text = "اختر حساباً أو أدخل اسم المستخدم:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    activeUsers.forEach { u ->
                                        FilterChip(
                                            selected = usernameInput.equals(u.username, ignoreCase = true),
                                            onClick = { usernameInput = u.username; errorText = null },
                                            label = { Text(u.displayName.ifBlank { u.username }) }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = usernameInput,
                                onValueChange = { usernameInput = it; errorText = null },
                                label = { Text("اسم المستخدم") },
                                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("login_username_input")
                            )
                        }

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it; errorText = null },
                            label = { Text("كلمة المرور") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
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
                            modifier = Modifier.fillMaxWidth().testTag("lock_password_input")
                        )

                        if (!errorText.isNullOrBlank()) {
                            Text(
                                text = errorText ?: "",
                                color = BrandRed,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Button(
                            onClick = {
                                val targetUser = if (!switchUserMode && activeAccount != null) {
                                    activeAccount.username
                                } else {
                                    usernameInput
                                }
                                vm.loginWithCredentials(targetUser, passwordInput) { ok, msg ->
                                    if (!ok) {
                                        errorText = msg
                                    } else {
                                        passwordInput = ""
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("password_unlock_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Filled.Login, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("فتح التطبيق", fontWeight = FontWeight.Bold)
                        }

                        if (!switchUserMode && activeAccount != null) {
                            OutlinedButton(
                                onClick = {
                                    switchUserMode = true
                                    usernameInput = ""
                                    passwordInput = ""
                                    errorText = null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("switch_account_toggle")
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("تبديل الحساب / دخول مستخدم آخر")
                            }
                        } else if (activeAccount != null) {
                            TextButton(
                                onClick = {
                                    switchUserMode = false
                                    usernameInput = activeAccount.username
                                    errorText = null
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text("العودة لحساب ${activeAccount.displayName.ifBlank { activeAccount.username }}")
                            }
                        }
                    }
                }
            }
        }
    }
}
