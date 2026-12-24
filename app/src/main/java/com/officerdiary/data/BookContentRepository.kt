package com.officerdiary.data

import android.content.Context
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

/**
 * डिजिटल पुस्तकांचा मजकूर Firebase Storage (books/<file>.html) मधून आणतो.
 *
 * प्रत्येक वेळी सर्व्हरवरून आणतो, जेणेकरून प्रवेश काढल्यावर लगेच बंद होईल.
 * नेटवर्क नसल्यास शेवटची प्रत (noBackupFilesDir — बॅकअपमध्ये जात नाही) वापरतो.
 * प्रवेश नसल्यास [clearCache] ने ती प्रतही काढली जाते.
 */
object BookContentRepository {

    private const val DIR = "books"
    private const val MAX_BYTES = 20L * 1024 * 1024

    private fun cacheDir(context: Context) = File(context.noBackupFilesDir, DIR)

    suspend fun load(context: Context, fileName: String): String = withContext(Dispatchers.IO) {
        val cached = File(cacheDir(context), fileName)
        try {
            val bytes = FirebaseStorage.getInstance().reference
                .child("$DIR/$fileName").getBytes(MAX_BYTES).await()
            cached.parentFile?.mkdirs()
            cached.writeBytes(bytes)
            String(bytes, Charsets.UTF_8)
        } catch (t: Throwable) {
            if (cached.exists()) cached.readText(Charsets.UTF_8) else throw t
        }
    }

    fun clearCache(context: Context) {
        cacheDir(context).deleteRecursively()
    }
}
