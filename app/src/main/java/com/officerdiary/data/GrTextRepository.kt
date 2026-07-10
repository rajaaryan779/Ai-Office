package com.officerdiary.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Fetches the extracted plain-text of a GR (the `{downloadUrl}.txt` sidecar in R2)
 * so the AI can answer from the GR's actual content. Cached in memory per session.
 */
object GrTextRepository {

    private val cache = mutableMapOf<String, String>()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    /** Returns the GR's extracted text, or null if unavailable. */
    suspend fun fetch(gr: RemoteGr): String? = withContext(Dispatchers.IO) {
        if (!gr.hasText || gr.downloadUrl.isBlank()) return@withContext null
        cache[gr.storagePath]?.let { return@withContext it }
        val url = gr.downloadUrl + ".txt"
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val text = resp.body?.string()?.trim().orEmpty()
                if (text.isNotEmpty()) cache[gr.storagePath] = text
                text.ifBlank { null }
            }
        } catch (_: Exception) {
            null
        }
    }
}
