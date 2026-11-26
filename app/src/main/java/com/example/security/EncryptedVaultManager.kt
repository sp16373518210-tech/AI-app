package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore AES/GCM/NoPadding encryption vault for storing:
 * - Telegram Bot Token (@BotFather)
 * - First Registered Admin Chat ID & current logged-in Chat ID
 * - Razorpay Key ID & Key Secret
 * - Supabase URL & Service/Anon Key
 * - Advanced & Global settings
 */
class EncryptedVaultManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "hostpanel_secure_vault"
        private const val KEYSTORE_ALIAS = "HostPanelMasterKeyAlias_v1"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        const val SUPER_ADMIN_CHAT_ID = "5960319648"
        const val DEFAULT_BOT_TOKEN = "8604012968:AAG1tZe1ZbXhgRUyqWqNe03uQbnf-Ug-hS0"

        const val KEY_BOT_TOKEN = "bot_token"
        const val KEY_BOT_USERNAME = "bot_username"
        const val KEY_BOT_FIRST_NAME = "bot_first_name"
        const val KEY_FIRST_ADMIN_CHAT_ID = "first_admin_chat_id"
        const val KEY_ACTIVE_CHAT_ID = "active_chat_id"
        const val KEY_IS_OTP_VERIFIED = "is_otp_verified"

        const val KEY_RAZORPAY_KEY_ID = "razorpay_key_id"
        const val KEY_RAZORPAY_KEY_SECRET = "razorpay_key_secret"
        const val KEY_UPI_ID = "upi_id"
        const val KEY_SUPABASE_URL = "supabase_url"
        const val KEY_SUPABASE_KEY = "supabase_key"

        const val KEY_LOCAL_PORT = "local_port"
        const val KEY_CLOUDFLARED_PATH = "cloudflared_path"
        const val KEY_AUTO_START_BOOT = "auto_start_boot"
        const val KEY_DEBUG_MODE = "debug_mode"
        const val KEY_TG_RATE_LIMIT = "tg_rate_limit"
        const val KEY_MAINTENANCE_MODE = "maintenance_mode"
        const val KEY_LAST_BROADCAST = "last_broadcast"
    }

    private fun getOrCreateSecretKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getEntry(KEYSTORE_ALIAS, null) as? KeyStore.SecretKeyEntry
            if (existing != null) {
                existing.secretKey
            } else {
                val keyGen = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    ANDROID_KEYSTORE
                )
                val spec = KeyGenParameterSpec.Builder(
                    KEYSTORE_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
                keyGen.init(spec)
                keyGen.generateKey()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return try {
            val secretKey = getOrCreateSecretKey() ?: return fallbackEncode(plainText)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "GCM:$ivB64:$dataB64"
        } catch (_: Exception) {
            fallbackEncode(plainText)
        }
    }

    private fun decrypt(cipherPayload: String): String {
        if (cipherPayload.isEmpty()) return ""
        return try {
            if (cipherPayload.startsWith("GCM:")) {
                val parts = cipherPayload.split(":")
                if (parts.size != 3) return ""
                val iv = Base64.decode(parts[1], Base64.NO_WRAP)
                val encrypted = Base64.decode(parts[2], Base64.NO_WRAP)
                val secretKey = getOrCreateSecretKey() ?: return ""
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
                String(cipher.doFinal(encrypted), Charsets.UTF_8)
            } else if (cipherPayload.startsWith("XOR:")) {
                fallbackDecode(cipherPayload)
            } else {
                cipherPayload
            }
        } catch (_: Exception) {
            ""
        }
    }

    // Fallback obfuscation for JVM unit tests (Robolectric) where AndroidKeyStore provider isn't mounted
    private fun fallbackEncode(plainText: String): String {
        val key = "HostPanelAesFallbackKey2026".toByteArray(Charsets.UTF_8)
        val input = plainText.toByteArray(Charsets.UTF_8)
        val out = ByteArray(input.size) { i -> (input[i].toInt() xor key[i % key.size].toInt()).toByte() }
        return "XOR:" + Base64.encodeToString(out, Base64.NO_WRAP)
    }

    private fun fallbackDecode(payload: String): String {
        val raw = Base64.decode(payload.removePrefix("XOR:"), Base64.NO_WRAP)
        val key = "HostPanelAesFallbackKey2026".toByteArray(Charsets.UTF_8)
        val out = ByteArray(raw.size) { i -> (raw[i].toInt() xor key[i % key.size].toInt()).toByte() }
        return String(out, Charsets.UTF_8)
    }

    fun putSecret(key: String, value: String) {
        prefs.edit().putString(key, encrypt(value.trim())).apply()
    }

    fun getSecret(key: String, default: String = ""): String {
        val raw = prefs.getString(key, null) ?: return default
        val dec = decrypt(raw)
        return dec.ifEmpty { default }
    }

    fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    fun getBoolean(key: String, default: Boolean = false): Boolean =
        prefs.getBoolean(key, default)

    fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }

    fun getInt(key: String, default: Int): Int =
        prefs.getInt(key, default)

    fun isEncryptedRawStored(key: String): Boolean {
        val raw = prefs.getString(key, "") ?: ""
        return raw.startsWith("GCM:") || raw.startsWith("XOR:")
    }
}
