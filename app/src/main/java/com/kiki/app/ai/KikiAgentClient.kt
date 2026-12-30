package com.kiki.app.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class KikiAgentClient {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    suspend fun sendToBackend(
        baseUrl: String,
        requestPayload: KikiBackendRequest
    ): Result<KikiBackendResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = baseUrl.trim().trimEnd('/')
            require(trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
                "Kiki AI backend URL must start with https:// or http://"
            }
            val chatUrl = if (trimmed.endsWith("/api/kiki/chat")) trimmed else "$trimmed/api/kiki/chat"
            val bodyString = json.encodeToString(requestPayload)
            val body = bodyString.toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url(chatUrl)
                .post(body)
                .addHeader("Content-Type", "application/json")
                .build()

            client.newCall(req).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val parsedErr = runCatching {
                        json.decodeFromString<KikiBackendResponse>(raw).error
                    }.getOrNull()
                    error(parsedErr ?: "Server returned HTTP ${response.code}")
                }
                json.decodeFromString<KikiBackendResponse>(raw)
            }
        }
    }
}
