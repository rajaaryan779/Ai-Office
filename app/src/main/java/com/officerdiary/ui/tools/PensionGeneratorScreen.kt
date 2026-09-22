package com.officerdiary.ui.tools

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.officerdiary.util.DocExporter

/**
 * Pension Case Generator — hosts the self-contained pension-case generator web app
 * (assets/pension_generator.html) in a WebView. Fill the form, tap "प्रस्ताव तयार करा", then use
 * the toolbar 🖨 (or the in-page button) to print / Save as PDF via the Android print framework.
 *
 * The page also reaches back through the `Android` bridge to save a sheet as an editable Word
 * document ([DocExporter]) — the forwarding letter to the Accountant General is worded
 * differently by every office, so a fixed PDF is not enough.
 */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PensionGeneratorScreen(navController: NavController) {
    val context = LocalContext.current
    var webRef by remember { mutableStateOf<WebView?>(null) }
    // One-slot holder so the WebChromeClient and the activity-result callback share the pending
    // <input type=file> callback (for the optional photo upload).
    val photoCb = remember { arrayOfNulls<ValueCallback<Array<Uri>>>(1) }
    // Word निर्यातीसाठी पृष्ठाकडून तुकड्यांत येणारा HTML येथे जमा होतो.
    val docBuffer = remember { StringBuilder() }
    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        photoCb[0]?.onReceiveValue(
            WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        )
        photoCb[0] = null
    }

    fun printCase() {
        val wv = webRef ?: return
        wv.post {
            val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val adapter = wv.createPrintDocumentAdapter("Pension_Case")
            pm.print(
                "Pension_Case", adapter,
                PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build(),
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Print, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Pension Case Generator",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { printCase() }) {
                        Icon(Icons.Filled.Print, contentDescription = "Print / PDF",
                            tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { padding ->
        AndroidView(
            modifier = Modifier.fillMaxSize().padding(padding),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    @Suppress("DEPRECATION")
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    webViewClient = WebViewClient()
                    webChromeClient = object : WebChromeClient() {
                        override fun onShowFileChooser(
                            wv: WebView?,
                            cb: ValueCallback<Array<Uri>>?,
                            params: FileChooserParams?,
                        ): Boolean {
                            photoCb[0]?.onReceiveValue(null)
                            photoCb[0] = cb
                            val intent = params?.createIntent()
                            return if (intent != null) {
                                try {
                                    fileLauncher.launch(intent); true
                                } catch (t: Throwable) {
                                    photoCb[0] = null; false
                                }
                            } else {
                                photoCb[0] = null; false
                            }
                        }
                    }
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun printCase() {
                            post {
                                val pm = ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager
                                val adapter = createPrintDocumentAdapter("Pension_Case")
                                pm.print(
                                    "Pension_Case", adapter,
                                    PrintAttributes.Builder()
                                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4).build(),
                                )
                            }
                        }

                        /**
                         * पत्रक Word मध्ये उतरवते — तुकड्या-तुकड्याने.
                         *
                         * WebView मध्ये `<a download>` किंवा blob: दुवा चालत नाही (त्यासाठी
                         * DownloadListener लागतो, आणि तरीही संचिका कुठे गेली ते वापरकर्त्याला
                         * दिसत नाही). म्हणून HTML इथे पाठवून [DocExporter] मार्फत `.doc` लिहिली
                         * जाते व share पत्रक उघडते.
                         *
                         * संपूर्ण प्रकरण (१५+ पत्रके, सोबत छायाचित्राचा data: URI) काही MB चा
                         * मजकूर होतो; तो एकाच bridge-कॉलमध्ये पाठवल्यास IPC मर्यादा ओलांडून
                         * अपयशी ठरू शकतो. म्हणून तो [docChunk] मधून तुकड्यांत जमा केला जातो.
                         */
                        @JavascriptInterface
                        fun docBegin() {
                            synchronized(docBuffer) { docBuffer.setLength(0) }
                        }

                        @JavascriptInterface
                        fun docChunk(part: String) {
                            synchronized(docBuffer) { docBuffer.append(part) }
                        }

                        @JavascriptInterface
                        fun docSave(fileName: String, title: String) {
                            val html = synchronized(docBuffer) { docBuffer.toString() }
                            post {
                                val ok = html.isNotBlank() &&
                                    DocExporter.writeAndShare(ctx, fileName, title, html)
                                if (!ok) {
                                    Toast.makeText(
                                        ctx,
                                        "Word संचिका तयार करता आली नाही",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                            }
                        }
                    }, "Android")
                    loadUrl("file:///android_asset/pension_generator.html")
                    webRef = this
                }
            },
        )
    }
}
