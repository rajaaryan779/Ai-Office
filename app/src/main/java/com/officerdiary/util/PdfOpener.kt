package com.officerdiary.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object PdfOpener {

    fun openFile(context: Context, file: File): Boolean {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Open PDF"))
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun open(context: Context, assetRelativePath: String): Boolean {
        val cacheFile = copyAssetToCache(context, assetRelativePath) ?: return false
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Open PDF"))
            true
        } catch (t: Throwable) {
            false
        }
    }

    private fun copyAssetToCache(context: Context, assetRelativePath: String): File? {
        val safeName = assetRelativePath.replace('/', '_').replace('\\', '_')
        val outFile = File(context.cacheDir, "pdfs/$safeName")
        outFile.parentFile?.mkdirs()
        if (outFile.exists() && outFile.length() > 0) return outFile
        return try {
            context.assets.open("pdfs/$assetRelativePath").use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            outFile
        } catch (t: Throwable) {
            null
        }
    }
}
