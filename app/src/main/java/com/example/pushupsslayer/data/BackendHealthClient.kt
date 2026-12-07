package com.example.pushupsslayer.data

import com.example.pushupsslayer.domain.model.BackendConnectionState
import com.example.pushupsslayer.domain.model.HealthResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class BackendHealthClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    suspend fun checkHealth(baseUrl: String): BackendConnectionState = withContext(Dispatchers.IO) {
        val normalized = baseUrl.trim().trimEnd('/')
        if (normalized.isEmpty()) {
            return@withContext BackendConnectionState.Offline(
                reason = "Backend URL is empty",
                endpoint = baseUrl,
            )
        }
        val endpoint = "$normalized/health"
        try {
            val request = Request.Builder().url(endpoint).get().build()
            client.newCall(request).execute().use { response ->
                val body = response.body.string()
                if (!response.isSuccessful) {
                    return@withContext BackendConnectionState.Offline(
                        reason = "HTTP ${response.code}",
                        endpoint = endpoint,
                    )
                }
                val parsed = runCatching { json.decodeFromString<HealthResponse>(body) }.getOrNull()
                BackendConnectionState.Connected(
                    status = parsed?.status ?: "ok",
                    endpoint = endpoint,
                )
            }
        } catch (t: Throwable) {
            BackendConnectionState.Offline(
                reason = t.message ?: "Unable to reach backend",
                endpoint = endpoint,
            )
        }
    }
}
