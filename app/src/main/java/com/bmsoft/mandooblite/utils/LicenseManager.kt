package com.bmsoft.mandooblite.utils

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Base64
import android.widget.Toast
import com.bmsoft.mandooblite.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class SubscriptionStatus {
    TRIAL,
    SUBSCRIBED,
    READ_ONLY
}

data class RemainingTimeInfo(
    val days: Long,
    val hours: Long,
    val totalMillis: Long,
    val isLifetime: Boolean
)

data class LicensePayload(
    val rawClaimsJson: String,
    val subject: String = "",
    val licenseId: String = "",
    val tier: String = "",
    val deviceId: String = "",
    val issuedAtSeconds: Long? = null,
    val expiresAtSeconds: Long? = null
) {
    fun isExpired(nowSeconds: Long = System.currentTimeMillis() / 1000L): Boolean {
        val exp = expiresAtSeconds ?: return false
        return nowSeconds > exp
    }
}

object LicenseManager {

    private const val PREFS_NAME = "mandoob_license_prefs"
    private const val KEY_LICENSE_TOKEN = "saved_jwt_license_token"
    private const val KEY_FALLBACK_DEVICE_ID = "fallback_device_id"
    private const val KEY_TRIAL_START_DATE = "trial_start_date"
    private const val KEY_TRIAL_END_DATE = "trial_end_date"
    private const val KEY_IS_SUBSCRIBED = "is_subscribed"
    private const val WHATSAPP_DEVELOPER_PHONE = "967717806060"

    const val TRIAL_DURATION_DAYS = 14L
    const val MILLIS_PER_HOUR = 60L * 60L * 1000L
    const val MILLIS_PER_DAY = 24L * MILLIS_PER_HOUR

    private val _licenseStateVersion = MutableStateFlow(0L)
    val licenseStateVersion: StateFlow<Long> = _licenseStateVersion.asStateFlow()

    const val PUBLIC_KEY_PEM: String = """-----BEGIN PUBLIC KEY-----
MIIBITANBgkqhkiG9w0BAQEFAAOCAQ4AMIIBCQKCAQBUkIelwMuCQ7M2ohjg76cv
EC/i83pK3Ax+iouGgCMT2YwA9xwTywrAaxZCLs2Cc1dLGF7OrEoj2R5nToIxNPmu
kSdKNgzJuA7qkZYUN59nN+zlsJRtvBrRKsA2/0fptRhqryegS3g2GvhaAEHD/7hT
i3Nz9q4GgTQzOgCArJICf4SL46w4/IoIXIRKSVrG+MGg08KsqGXZ4lulQ1B26hEk
xtn/8lEd4rf3BO5zzV6Q8UlbcueHkCAdXApJElFo8zsGXNYvj+/MCmtQiTBCbWpj
r7DGu+dwg1ELO8R5AGRUXJD2zHVvBkSDWF8+fI71JZKTtzniJVAqJEY4FyINBZkl
AgMBAAE=
-----END PUBLIC KEY-----"""

    private fun notifyStateChanged() {
        _licenseStateVersion.value = _licenseStateVersion.value + 1L
    }

    /**
     * عند أول تشغيل للتطبيق:
     * يحفظ trial_start_date = الوقت الحالي، ويحسب trial_end_date = trial_start_date + 14 يوماً.
     * تتم جميع الحسابات محلياً عبر SharedPreferences وساعة النظام دون الحاجة للإنترنت.
     */
    fun ensureTrialInitialized(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existingStart = prefs.getLong(KEY_TRIAL_START_DATE, 0L)
        if (existingStart <= 0L || !prefs.contains(KEY_TRIAL_END_DATE)) {
            val now = System.currentTimeMillis()
            val trialStart = if (existingStart > 0L) existingStart else now
            val trialEnd = trialStart + (TRIAL_DURATION_DAYS * MILLIS_PER_DAY)
            prefs.edit()
                .putLong(KEY_TRIAL_START_DATE, trialStart)
                .putLong(KEY_TRIAL_END_DATE, trialEnd)
                .apply()
            notifyStateChanged()
        }
    }

    fun getTrialStartDate(context: Context): Long {
        ensureTrialInitialized(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_TRIAL_START_DATE, System.currentTimeMillis())
    }

    fun getTrialEndDate(context: Context): Long {
        ensureTrialInitialized(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_TRIAL_END_DATE, System.currentTimeMillis())
    }

    /**
     * يتحقق محلياً من وجود اشتراك مدفوع صالح لم تنتهِ مدته.
     */
    fun isSubscribed(context: Context): Boolean {
        ensureTrialInitialized(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_IS_SUBSCRIBED, false)) return false
        val savedLicense = getVerifiedSavedLicense(context) ?: return false
        if (savedLicense.isExpired()) return false
        val endDate = prefs.getLong(KEY_TRIAL_END_DATE, 0L)
        return endDate == Long.MAX_VALUE || System.currentTimeMillis() < endDate
    }

    /**
     * ترجع true إذا كان المستخدم في فترة التجربة المجانية (ولم يشترك بعد ولم تنتهِ المدة).
     */
    fun isTrialActive(context: Context): Boolean {
        ensureTrialInitialized(context)
        if (isSubscribed(context)) return false
        val endDate = getTrialEndDate(context)
        return System.currentTimeMillis() < endDate
    }

    fun isReadOnly(context: Context): Boolean {
        return !isSubscribed(context) && !isTrialActive(context)
    }

    fun getSubscriptionStatus(context: Context): SubscriptionStatus {
        return when {
            isSubscribed(context) -> SubscriptionStatus.SUBSCRIBED
            isTrialActive(context) -> SubscriptionStatus.TRIAL
            else -> SubscriptionStatus.READ_ONLY
        }
    }

    fun getRemainingTimeInfo(context: Context): RemainingTimeInfo {
        ensureTrialInitialized(context)
        val endDate = getTrialEndDate(context)
        if (endDate == Long.MAX_VALUE) {
            return RemainingTimeInfo(
                days = Long.MAX_VALUE,
                hours = Long.MAX_VALUE,
                totalMillis = Long.MAX_VALUE,
                isLifetime = true
            )
        }
        val diff = (endDate - System.currentTimeMillis()).coerceAtLeast(0L)
        if (diff <= 0L) {
            return RemainingTimeInfo(days = 0L, hours = 0L, totalMillis = 0L, isLifetime = false)
        }
        val days = (diff + MILLIS_PER_DAY - 1L) / MILLIS_PER_DAY
        val hours = (diff + MILLIS_PER_HOUR - 1L) / MILLIS_PER_HOUR
        return RemainingTimeInfo(
            days = days,
            hours = hours,
            totalMillis = diff,
            isLifetime = false
        )
    }

    /**
     * تحسب الفرق بين تاريخ الانتهاء الحالي وتاريخ اليوم (بصيغة عدد الأيام المتبقية).
     */
    fun getRemainingDays(context: Context): Long {
        return getRemainingTimeInfo(context).days
    }

    /**
     * ترجع الساعات المتبقية عندما يكون المتبقي أقل من يوم أو لحساب التفاصيل الدقيقة.
     */
    fun getRemainingHours(context: Context): Long {
        return getRemainingTimeInfo(context).hours
    }

    /**
     * تُرجع تاريخ الانتهاء الحالي كنص منسق (yyyy/MM/dd) محلياً دون إنترنت.
     */
    fun getExpiryDate(context: Context): String {
        val endDate = getTrialEndDate(context)
        if (endDate == Long.MAX_VALUE) {
            return "مدى الحياة"
        }
        val formatter = SimpleDateFormat("yyyy/MM/dd", Locale.US)
        return formatter.format(Date(endDate))
    }

    @SuppressLint("HardwareIds")
    fun getDeviceId(context: Context): String {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.trim().orEmpty()

        if (androidId.isNotEmpty() && !androidId.equals("9774d56d682e549c", ignoreCase = true)) {
            return androidId
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_FALLBACK_DEVICE_ID, null)?.trim().orEmpty()
        if (existing.isNotEmpty()) return existing

        val generated = UUID.randomUUID().toString().replace("-", "").take(16).uppercase()
        prefs.edit().putString(KEY_FALLBACK_DEVICE_ID, generated).apply()
        return generated
    }

    fun openWhatsAppSubscriptionRenewal(context: Context) {
        val appName = runCatching { context.getString(R.string.app_name) }.getOrDefault("مندوب لايت")
        val deviceId = getDeviceId(context)
        val message = "مرحباً، أريد تجديد اشتراك تطبيق $appName. معرف جهازي هو: $deviceId"
        val url = "https://wa.me/$WHATSAPP_DEVELOPER_PHONE?text=${Uri.encode(message)}"
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "تطبيق واتساب غير متاح على هذا الجهاز", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * دالة التحقق من رمز التفعيل (JWT RS256) وقراءة بيانات الترخيص باستخدام المفتاح العام RSA.
     */
    @Suppress("FunctionName")
    fun JwtLicenseKeyVerifyingReader(
        jwtToken: String,
        publicKeyPem: String = PUBLIC_KEY_PEM
    ): Result<LicensePayload> = runCatching {
        val cleanedToken = jwtToken.trim()
        require(cleanedToken.isNotEmpty()) { "رمز الترخيص فارغ" }

        val parts = cleanedToken.split('.')
        require(parts.size == 3) { "صيغة رمز الترخيص (JWT) غير صالحة" }

        val headerSegment = parts[0]
        val payloadSegment = parts[1]
        val signatureSegment = parts[2]

        val headerJson = JSONObject(String(decodeBase64Url(headerSegment), Charsets.UTF_8))
        val algorithm = headerJson.optString("alg", "")
        require(algorithm.equals("RS256", ignoreCase = false)) {
            "خوارزمية التوقيع غير مدعومة: $algorithm"
        }

        val publicKey = parseRsaPublicKey(publicKeyPem)
        val signedBytes = "$headerSegment.$payloadSegment".toByteArray(Charsets.US_ASCII)
        val signatureBytes = decodeBase64Url(signatureSegment)

        val verifier = Signature.getInstance("SHA256withRSA").apply {
            initVerify(publicKey)
            update(signedBytes)
        }
        require(verifier.verify(signatureBytes)) { "فشل التحقق من التوقيع الرقمي للترخيص" }

        val payloadRaw = String(decodeBase64Url(payloadSegment), Charsets.UTF_8)
        val claims = JSONObject(payloadRaw)

        val expSeconds = parseTimestampSeconds(claims, "exp")
            ?: parseTimestampSeconds(claims, "end_date")
            ?: parseTimestampSeconds(claims, "expires_at")
        val iatSeconds = parseTimestampSeconds(claims, "iat")

        val license = LicensePayload(
            rawClaimsJson = payloadRaw,
            subject = claims.optString("sub", ""),
            licenseId = claims.optString("jti", claims.optString("license_id", "")),
            tier = claims.optString("tier", claims.optString("plan", "")),
            deviceId = claims.optString("device_id", ""),
            issuedAtSeconds = iatSeconds,
            expiresAtSeconds = expSeconds
        )
        require(!license.isExpired()) { "انتهت صلاحية رمز الترخيص" }
        license
    }

    /**
     * التحقق من كود الاشتراك المدفوع وتحديث trial_end_date إلى تاريخ الانتهاء الجديد
     * وتغيير حالة التطبيق إلى "مشترك" محلياً بدون إنترنت.
     */
    fun verifyCode(context: Context, code: String): Result<LicensePayload> {
        ensureTrialInitialized(context)
        val verified = JwtLicenseKeyVerifyingReader(code, PUBLIC_KEY_PEM)
        verified.onSuccess { payload ->
            val newEndDateMillis = payload.expiresAtSeconds?.let { it * 1000L } ?: Long.MAX_VALUE
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LICENSE_TOKEN, code.trim())
                .putLong(KEY_TRIAL_END_DATE, newEndDateMillis)
                .putBoolean(KEY_IS_SUBSCRIBED, true)
                .apply()
            notifyStateChanged()
        }
        return verified
    }

    fun activateWithToken(context: Context, jwtToken: String): Result<LicensePayload> {
        return verifyCode(context, jwtToken)
    }

    fun getVerifiedSavedLicense(context: Context): LicensePayload? {
        val token = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LICENSE_TOKEN, null)
            ?.trim()
            .orEmpty()
        if (token.isEmpty()) return null
        return JwtLicenseKeyVerifyingReader(token, PUBLIC_KEY_PEM).getOrNull()
    }

    fun clearSavedLicense(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val trialStart = prefs.getLong(KEY_TRIAL_START_DATE, System.currentTimeMillis())
        val originalTrialEnd = trialStart + (TRIAL_DURATION_DAYS * MILLIS_PER_DAY)
        prefs.edit()
            .remove(KEY_LICENSE_TOKEN)
            .putBoolean(KEY_IS_SUBSCRIBED, false)
            .putLong(KEY_TRIAL_END_DATE, originalTrialEnd)
            .apply()
        notifyStateChanged()
    }

    private fun parseTimestampSeconds(claims: JSONObject, key: String): Long? {
        if (!claims.has(key) || claims.isNull(key)) return null
        val raw = claims.optLong(key, -1L)
        if (raw <= 0L) return null
        return if (raw > 1_000_000_000_000L) raw / 1000L else raw
    }

    private fun parseRsaPublicKey(pem: String): PublicKey {
        val normalized = pem
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace("\\s+".toRegex(), "")
        val keyBytes = Base64.decode(normalized, Base64.DEFAULT)
        val keySpec = X509EncodedKeySpec(keyBytes)
        return KeyFactory.getInstance("RSA").generatePublic(keySpec)
    }

    private fun decodeBase64Url(segment: String): ByteArray {
        return Base64.decode(
            segment,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
    }
}
