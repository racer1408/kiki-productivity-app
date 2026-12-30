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
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun sendToBackend(
        endpointUrl: String,
        authToken: String,
        requestPayload: KikiBackendRequest
    ): Result<KikiBackendResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanUrl = endpointUrl.trim()
            require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
                "AI backend URL must start with https:// or http://"
            }
            val bodyString = json.encodeToString(requestPayload)
            val body = bodyString.toRequestBody("application/json; charset=utf-8".toMediaType())
            val reqBuilder = Request.Builder()
                .url(cleanUrl)
                .post(body)
                .addHeader("Content-Type", "application/json")
            if (authToken.isNotBlank()) {
                reqBuilder.addHeader("Authorization", "Bearer ${authToken.trim()}")
            }

            client.newCall(reqBuilder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error("Server returned HTTP ${response.code}: ${raw.take(180)}")
                }
                json.decodeFromString<KikiBackendResponse>(raw)
            }
        }
    }
}
