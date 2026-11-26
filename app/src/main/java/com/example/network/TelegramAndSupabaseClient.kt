package com.example.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class TelegramBotInfo(
    val id: Long,
    val firstName: String,
    val username: String
)

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String) : ApiResult<Nothing>()
}

class TelegramAndSupabaseClient {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Calls https://api.telegram.org/bot<token>/getMe to verify the bot token.
     */
    suspend fun verifyBotToken(botToken: String): ApiResult<TelegramBotInfo> = withContext(Dispatchers.IO) {
        val cleanToken = botToken.trim()
        if (cleanToken.isEmpty() || !cleanToken.contains(":")) {
            return@withContext ApiResult.Error("Invalid Bot Token format. Expected <bot_id>:<secret> from @BotFather.")
        }
        try {
            val request = Request.Builder()
                .url("https://api.telegram.org/bot$cleanToken/getMe")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val desc = runCatching { JSONObject(bodyStr).optString("description") }.getOrDefault("")
                    return@withContext ApiResult.Error(
                        if (desc.isNotBlank()) "Telegram API Error: $desc"
                        else "HTTP ${response.code}: Unable to verify Bot Token."
                    )
                }
                val root = JSONObject(bodyStr)
                if (!root.optBoolean("ok", false)) {
                    return@withContext ApiResult.Error(root.optString("description", "Bot token verification failed."))
                }
                val res = root.getJSONObject("result")
                ApiResult.Success(
                    TelegramBotInfo(
                        id = res.optLong("id", 0L),
                        firstName = res.optString("first_name", "Telegram Bot"),
                        username = res.optString("username", "bot")
                    )
                )
            }
        } catch (e: Exception) {
            ApiResult.Error("Network error while reaching api.telegram.org: ${e.localizedMessage ?: "Check connection"}")
        }
    }

    /**
     * Sends a 6-digit OTP with an emoji or a broadcast message to a Chat ID via Telegram Bot API.
     */
    suspend fun sendTelegramMessage(
        botToken: String,
        chatId: String,
        text: String
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val cleanToken = botToken.trim()
        val cleanChat = chatId.trim()
        if (cleanToken.isEmpty() || cleanChat.isEmpty()) {
            return@withContext ApiResult.Error("Bot Token and Chat ID are required.")
        }
        try {
            val payload = JSONObject().apply {
                put("chat_id", cleanChat)
                put("text", text)
                put("parse_mode", "HTML")
            }
            val request = Request.Builder()
                .url("https://api.telegram.org/bot$cleanToken/sendMessage")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val desc = runCatching { JSONObject(bodyStr).optString("description") }.getOrDefault("")
                    return@withContext ApiResult.Error(
                        if (desc.isNotBlank()) "Telegram Error: $desc"
                        else "HTTP ${response.code}: Could not deliver message to chat $cleanChat."
                    )
                }
                ApiResult.Success(Unit)
            }
        } catch (e: Exception) {
            ApiResult.Error("Network error delivering Telegram message: ${e.localizedMessage ?: "Offline"}")
        }
    }

    /**
     * Backs up local HostPanel snapshot JSON to a Supabase REST table/endpoint.
     */
    suspend fun backupToSupabase(
        supabaseUrl: String,
        supabaseKey: String,
        payloadJson: JSONObject
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val cleanUrl = supabaseUrl.trim().trimEnd('/')
        val cleanKey = supabaseKey.trim()
        if (cleanUrl.isEmpty() || cleanKey.isEmpty()) {
            return@withContext ApiResult.Error("Configure both Supabase Project URL and API Key first.")
        }
        try {
            val endpoint = if (cleanUrl.endsWith("/rest/v1/hostpanel_backups")) {
                cleanUrl
            } else {
                "$cleanUrl/rest/v1/hostpanel_backups"
            }
            val row = JSONObject().apply {
                put("backup_id", "primary_snapshot")
                put("payload", payloadJson)
                put("updated_at", System.currentTimeMillis())
            }
            val request = Request.Builder()
                .url(endpoint)
                .addHeader("apikey", cleanKey)
                .addHeader("Authorization", "Bearer $cleanKey")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(row.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = response.body?.string().orEmpty().take(160)
                    return@withContext ApiResult.Error("Supabase HTTP ${response.code}: $err")
                }
                ApiResult.Success("Cloud backup synced to Supabase successfully.")
            }
        } catch (e: Exception) {
            ApiResult.Error("Supabase connection failed: ${e.localizedMessage ?: "Network unavailable"}")
        }
    }

    /**
     * Restores the latest HostPanel snapshot JSON from Supabase REST endpoint.
     */
    suspend fun restoreFromSupabase(
        supabaseUrl: String,
        supabaseKey: String
    ): ApiResult<JSONObject> = withContext(Dispatchers.IO) {
        val cleanUrl = supabaseUrl.trim().trimEnd('/')
        val cleanKey = supabaseKey.trim()
        if (cleanUrl.isEmpty() || cleanKey.isEmpty()) {
            return@withContext ApiResult.Error("Configure both Supabase Project URL and API Key first.")
        }
        try {
            val endpoint = "$cleanUrl/rest/v1/hostpanel_backups?backup_id=eq.primary_snapshot&select=payload"
            val request = Request.Builder()
                .url(endpoint)
                .addHeader("apikey", cleanKey)
                .addHeader("Authorization", "Bearer $cleanKey")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext ApiResult.Error("Supabase HTTP ${response.code}: ${bodyStr.take(140)}")
                }
                val arr = JSONArray(bodyStr)
                if (arr.length() == 0) {
                    return@withContext ApiResult.Error("No backup snapshot found on Supabase for primary_snapshot.")
                }
                val payload = arr.getJSONObject(0).getJSONObject("payload")
                ApiResult.Success(payload)
            }
        } catch (e: Exception) {
            ApiResult.Error("Supabase restore error: ${e.localizedMessage ?: "Network unavailable"}")
        }
    }
}
