package com.example.vpn

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

sealed interface FetchResult {
    data class Success(val body: String) : FetchResult
    data class Failure(val reason: String) : FetchResult
}

/**
 * Fetches user-configured HTTPS subscription feeds safely with strict timeouts and size cap.
 */
object SubscriptionFetcher {
    private const val MAX_BYTES = 2 * 1024 * 1024 // 2 MB cap to protect mid-range RAM

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    suspend fun fetch(url: String): FetchResult = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) {
            return@withContext FetchResult.Failure("Only secure HTTPS subscription URLs are allowed.")
        }
        try {
            val request = Request.Builder()
                .url(trimmed)
                .header("User-Agent", "QaderVPN/1.0 (Android)")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext FetchResult.Failure("HTTP ${response.code}: ${response.message.ifBlank { "Error" }}")
                }
                val source = response.body?.source()
                    ?: return@withContext FetchResult.Failure("Empty response body.")
                source.request(MAX_BYTES.toLong() + 1)
                if (source.buffer.size > MAX_BYTES) {
                    return@withContext FetchResult.Failure("Subscription feed exceeds 2 MB limit.")
                }
                val text = source.readUtf8()
                if (text.isBlank()) {
                    FetchResult.Failure("Subscription returned empty content.")
                } else {
                    FetchResult.Success(text)
                }
            }
        } catch (e: Exception) {
            FetchResult.Failure(e.localizedMessage ?: "Network error while fetching subscription.")
        }
    }
}
