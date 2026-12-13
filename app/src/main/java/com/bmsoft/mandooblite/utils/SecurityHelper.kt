package com.bmsoft.mandooblite.utils

import android.content.Context
import android.os.Build
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class BiometricCapability {
    AVAILABLE_BIOMETRIC,
    AVAILABLE_DEVICE_CREDENTIAL_ONLY,
    NONE_ENROLLED,
    UNAVAILABLE
}

object SecurityHelper {
    private const val PBKDF2_ITERATIONS = 65_536
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class HashedPassword(
        val hashBase64: String,
        val saltBase64: String
    )

    fun hashPassword(password: String): HashedPassword {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = deriveKey(password, salt)
        return HashedPassword(
            hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        )
    }

    fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (password.isEmpty() || expectedHashBase64.isBlank()) return false
        return runCatching {
            val expectedBytes = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            if (saltBase64.isBlank()) {
                // Legacy fallback if an un-salted SHA-256 record existed previously
                val digest = MessageDigest.getInstance("SHA-256")
                    .digest(password.toByteArray(Charsets.UTF_8))
                MessageDigest.isEqual(digest, expectedBytes)
            } else {
                val saltBytes = Base64.decode(saltBase64, Base64.NO_WRAP)
                val actualBytes = deriveKey(password, saltBytes)
                MessageDigest.isEqual(actualBytes, expectedBytes)
            }
        }.getOrDefault(false)
    }

    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        return try {
            val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val encoded = factory.generateSecret(spec).encoded
            spec.clearPassword()
            encoded
        } catch (_: Exception) {
            // Fallback: iterated SHA-256 with salt for older providers
            val md = MessageDigest.getInstance("SHA-256")
            var current = md.digest(salt + password.toByteArray(Charsets.UTF_8))
            repeat(10_000) {
                md.reset()
                md.update(salt)
                current = md.digest(current)
            }
            current
        }
    }

    fun getBiometricCapability(context: Context): BiometricCapability {
        val manager = BiometricManager.from(context)
        val bioAuthenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        return when (manager.canAuthenticate(bioAuthenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricCapability.AVAILABLE_BIOMETRIC
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    manager.canAuthenticate(BiometricManager.Authenticators.DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS
                ) {
                    BiometricCapability.AVAILABLE_DEVICE_CREDENTIAL_ONLY
                } else {
                    BiometricCapability.NONE_ENROLLED
                }
            }
            else -> {
                val credAuthenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    manager.canAuthenticate(credAuthenticators) == BiometricManager.BIOMETRIC_SUCCESS
                ) {
                    BiometricCapability.AVAILABLE_DEVICE_CREDENTIAL_ONLY
                } else {
                    BiometricCapability.UNAVAILABLE
                }
            }
        }
    }

    fun showBiometricPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onFallbackToPassword: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                when (errorCode) {
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED -> onFallbackToPassword()
                    else -> onError(errString.toString())
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                // System prompt remains visible for retry
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val capability = getBiometricCapability(activity)
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setConfirmationRequired(false)

        if (capability == BiometricCapability.AVAILABLE_DEVICE_CREDENTIAL_ONLY &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        ) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            builder.setNegativeButtonText(negativeButtonText)
        }

        prompt.authenticate(builder.build())
    }
}
