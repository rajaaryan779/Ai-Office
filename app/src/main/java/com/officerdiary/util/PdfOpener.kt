package com.officerdiary.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    /**
     * PDF उघडते — संचिका प्रत करण्याचे काम IO धाग्यावर.
     *
     * बंडल केलेल्या काही PDF मोठ्या आहेत (vimachatra_2026.pdf ≈ १७.५ MB). ती APK
     * मधून उलगडून cache मध्ये लिहायला जुन्या फोनवर काही सेकंद लागतात. हे काम
     * पूर्वी थेट onClick मध्ये — म्हणजे मुख्य धाग्यावर — होत असे, त्यामुळे ॲप
     * काही सेकंद गोठत असे व ANR येऊ शकत असे. आता फक्त प्रत IO वर जाते;
     * Intent मुख्य धाग्यावरच सुरू होतो.
     */
    suspend fun openAsync(context: Context, assetRelativePath: String): Boolean {
        val cacheFile = withContext(Dispatchers.IO) {
            copyAssetToCache(context, assetRelativePath)
        } ?: return false
        return launchViewer(context, cacheFile)
    }

    /**
     * PDF उघडते. संचिका आधीच cache मध्ये असल्यास लगेच; नसल्यास ती IO धाग्यावर
     * उलगडून मग viewer सुरू होतो.
     *
     * मोठ्या PDF (उदा. vimachatra_2026.pdf ≈ १७.५ MB) APK मधून उलगडायला जुन्या
     * फोनवर काही सेकंद लागतात. पूर्वी हे थेट onClick मध्ये होत असे, त्यामुळे ॲप
     * गोठून ANR येऊ शकत असे. आता कॉल करणाऱ्याला coroutine ची गरज नाही —
     * प्रत आतल्या आत IO वर होते.
     *
     * परतावा: viewer *सुरू करण्याचा प्रयत्न झाला* का. संचिका आधीच cache मध्ये
     * नसेल तर तो प्रयत्न नंतर होतो, म्हणून true परत येते.
     */
    fun open(
        context: Context,
        assetRelativePath: String,
        onFailure: (() -> Unit)? = null,
    ): Boolean {
        val cached = cachedFile(context, assetRelativePath)
        if (cached != null) {
            val ok = launchViewer(context, cached)
            if (!ok) onFailure?.invoke()
            return ok
        }

        /*
         * संचिका अजून cache मध्ये नाही — प्रत IO वर होते, म्हणून इथे खरा निकाल
         * अजून माहीत नसतो. म्हणून true परत करून अपयश onFailure ने कळवले जाते;
         * नाहीतर पहिल्या वेळी चूक झाल्यास वापरकर्त्याला काहीच दिसत नाही.
         */
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val file = copyAssetToCache(appContext, assetRelativePath)
            withContext(Dispatchers.Main) {
                val ok = file != null && launchViewer(appContext, file)
                if (!ok) onFailure?.invoke()
            }
        }
        return true
    }

    /** cache मध्ये तयार असल्यासच संचिका देते — डिस्कवर लिहीत नाही. */
    private fun cachedFile(context: Context, assetRelativePath: String): File? {
        val safeName = assetRelativePath.replace('/', '_').replace('\\', '_')
        val f = File(context.cacheDir, "pdfs/$safeName")
        return if (f.exists() && f.length() > 0) f else null
    }

    private fun launchViewer(context: Context, cacheFile: File): Boolean {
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
