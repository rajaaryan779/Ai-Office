package com.officerdiary.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

object PdfDownloader {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build()
    }

    fun cacheFile(context: Context, storagePath: String): File {
        val safeName = storagePath.replace('/', '_').replace('\\', '_')
        return File(context.cacheDir, "pdfs/$safeName")
    }

    fun isCached(context: Context, storagePath: String): Boolean {
        val f = cacheFile(context, storagePath)
        return f.exists() && f.length() > 0
    }

    suspend fun download(context: Context, storagePath: String, downloadUrl: String): File? =
        withContext(Dispatchers.IO) {
            val outFile = cacheFile(context, storagePath)
            outFile.parentFile?.mkdirs()
            if (outFile.exists() && outFile.length() > 0) return@withContext outFile
            if (downloadUrl.isBlank()) return@withContext null
            try {
                val req = Request.Builder().url(downloadUrl).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null
                    outFile.outputStream().use { out ->
                        resp.body?.byteStream()?.copyTo(out)
                    }
                }
                if (outFile.length() > 0) outFile else null
            } catch (_: Exception) {
                outFile.delete()
                null
            }
        }
}
