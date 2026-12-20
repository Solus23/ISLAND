package com.example.dynamicisland.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores per-provider BYO AI API keys exclusively on-device using Android Keystore AES/GCM/NoPadding
 * inside private app SharedPreferences. Never logs, exports, or writes keys to DataStore.
 */
class SecureApiKeyStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val memoryFallbackKeys = ConcurrentHashMap<AiProvider, String>()

    // Backwards-compatible Gemini shortcuts (used by GeminiLiveWsClient & legacy callers)
    fun hasApiKey(): Boolean = hasApiKey(AiProvider.GEMINI)
    fun maskedSuffix(): String = maskedSuffix(AiProvider.GEMINI)
    fun saveApiKey(rawKey: String): Boolean = saveApiKey(AiProvider.GEMINI, rawKey)
    fun getApiKey(): String? = getApiKey(AiProvider.GEMINI)
    fun clearApiKey() = clearApiKey(AiProvider.GEMINI)

    fun hasApiKey(provider: AiProvider): Boolean = !getApiKey(provider).isNullOrBlank()

    fun maskedSuffix(provider: AiProvider): String {
        val key = getApiKey(provider)?.trim().orEmpty()
        return if (key.length >= 4) "••••${key.takeLast(4)}" else if (key.isNotEmpty()) "••••" else ""
    }

    fun configuredProviders(): Set<AiProvider> =
        AiProvider.entries.filterTo(linkedSetOf()) { hasApiKey(it) }

    fun saveApiKey(provider: AiProvider, rawKey: String): Boolean {
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) {
            clearApiKey(provider)
            return false
        }
        return runCatching {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(cleaned.toByteArray(Charsets.UTF_8))
            prefs.edit()
                .putString(cipherKeyFor(provider), Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(ivKeyFor(provider), Base64.encodeToString(iv, Base64.NO_WRAP))
                .apply()
            memoryFallbackKeys[provider] = cleaned
            true
        }.getOrElse {
            // Do NOT fall back to plaintext on disk; keep only in process memory if Keystore is unavailable (e.g. JVM unit tests).
            memoryFallbackKeys[provider] = cleaned
            false
        }
    }

    fun getApiKey(provider: AiProvider): String? {
        val cipherB64 = prefs.getString(cipherKeyFor(provider), null)
        val ivB64 = prefs.getString(ivKeyFor(provider), null)
        if (cipherB64.isNullOrBlank() || ivB64.isNullOrBlank()) {
            return memoryFallbackKeys[provider]
        }
        return runCatching {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val encrypted = Base64.decode(cipherB64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        }.getOrElse {
            memoryFallbackKeys[provider]
        }
    }

    fun clearApiKey(provider: AiProvider) {
        memoryFallbackKeys.remove(provider)
        prefs.edit()
            .remove(cipherKeyFor(provider))
            .remove(ivKeyFor(provider))
            .apply()
    }

    private fun cipherKeyFor(provider: AiProvider): String =
        if (provider == AiProvider.GEMINI) KEY_CIPHERTEXT else "ai_key_${provider.id.lowercase()}_ct"

    private fun ivKeyFor(provider: AiProvider): String =
        if (provider == AiProvider.GEMINI) KEY_IV else "ai_key_${provider.id.lowercase()}_iv"

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val PREFS_NAME = "dynamic_island_secure_ai_key"
        private const val KEY_CIPHERTEXT = "gemini_api_key_ct"
        private const val KEY_IV = "gemini_api_key_iv"
        private const val KEY_ALIAS = "dynamic_island_gemini_key_v1"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
    }
}
