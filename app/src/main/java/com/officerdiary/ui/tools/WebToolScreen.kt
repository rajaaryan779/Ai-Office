package com.officerdiary.ui.tools

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.officerdiary.data.BookContentRepository
import com.officerdiary.util.PdfOpener

/**
 * Generic host for the self-contained HTML tools bundled in assets/.
 *
 * Each page keeps its own data in the WebView's IndexedDB (via the in-page window.storage shim),
 * so it is loaded from a stable per-tool https base URL — browser storage is granted and retained
 * per origin, and two tools never share a store.
 *
 * @param asset  file name under assets/, e.g. "seva_pustak.html"
 * @param origin stable base URL that scopes this tool's storage, e.g. "https://sevapustak.local/"
 * @param printJobName when set, a 🖨 action is shown and the page's window.print() is routed to the
 *        Android print framework (print / Save as PDF); pages opt in via the AndroidPrint bridge.
 * @param attachedPdfAsset optional GR / reference PDF bundled under assets/pdfs/, offered as a
 *        toolbar action so the rule sits alongside the tool that applies it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebToolScreen(
    navController: NavController,
    titleMr: String,
    icon: ImageVector,
    asset: String,
    origin: String,
    printJobName: String? = null,
    /** GR / reference PDFs bundled under assets/pdfs/, offered as toolbar actions. */
    attachedPdfAssets: List<String> = emptyList(),
    /**
     * true = [asset] APK मध्ये नाही; Firebase Storage books/<asset> मधून येतो
     * (डिजिटल पुस्तके — storage.rules ने बंद). [BooksGate] सोबतच वापरा.
     */
    remoteBook: Boolean = false,
) {
    val context = LocalContext.current
    var reloadKey by remember { mutableStateOf(0) }
    var loadFailed by remember(asset) { mutableStateOf(false) }
    val html by produceState<String?>(initialValue = null, asset, remoteBook, reloadKey) {
        loadFailed = false
        value = try {
            if (remoteBook) BookContentRepository.load(context, asset)
            else context.assets.open(asset).bufferedReader().use { it.readText() }
        } catch (_: Throwable) {
            loadFailed = true
            null
        }
    }
    var webRef by remember { mutableStateOf<WebView?>(null) }

    /*
     * ही साधने अनेक पानांची HTML आहेत. पूर्वी प्रणालीचे "मागे" बटण थेट संपूर्ण साधन
     * बंद करत होते — वापरकर्ता आत दोन पाने गेला असेल तरी. आता आधी WebView च्या
     * इतिहासात मागे जाते; इतिहास संपल्यावरच पडदा बंद होतो.
     */
    BackHandler {
        val wv = webRef
        if (wv != null && wv.canGoBack()) wv.goBack() else navController.popBackStack()
    }

    fun printPage() {
        val wv = webRef ?: return
        val job = printJobName ?: return
        wv.post {
            val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            pm.print(
                job, wv.createPrintDocumentAdapter(job),
                PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build(),
            )
        }
    }
    // One-slot holder shared by the chrome client and the activity-result callback.
    val fileCb = remember { arrayOfNulls<ValueCallback<Array<Uri>>>(1) }
    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        fileCb[0]?.onReceiveValue(
            WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        )
        fileCb[0] = null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(titleMr,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        val wv = webRef
                        if (wv != null && wv.canGoBack()) wv.goBack()
                        else navController.popBackStack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                actions = {
                    attachedPdfAssets.forEach { asset ->
                        IconButton(onClick = { PdfOpener.open(context, asset) }) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = "शासन निर्णय",
                                tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                    if (printJobName != null) {
                        IconButton(onClick = { printPage() }) {
                            Icon(Icons.Filled.Print, contentDescription = "छापा / PDF",
                                tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { padding ->
        // Composable च्या बाहेर (factory मध्ये) थीम वाचता येत नाही, म्हणून इथेच.
        val pageBg = MaterialTheme.colorScheme.background.toArgb()
        val page = html
        if (page == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (loadFailed) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("पुस्तक उघडता आले नाही. इंटरनेट तपासून पुन्हा प्रयत्न करा.",
                            style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { reloadKey++ }) { Text("पुन्हा प्रयत्न करा") }
                    }
                } else {
                    CircularProgressIndicator()
                }
            }
        } else AndroidView(
            modifier = Modifier.fillMaxSize().padding(padding),
            factory = { ctx ->
                WebView(ctx).apply {
                    // WebView ची डीफॉल्ट पार्श्वभूमी पांढरी आहे; गडद थीममध्ये पान
                    // उघडताच पांढरा झटका बसत होता. थीमच्या रंगानेच सुरुवात होते.
                    setBackgroundColor(pageBg)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    @Suppress("DEPRECATION")
                    settings.databaseEnabled = true
                    @Suppress("DEPRECATION")
                    // file:// प्रवेश बंद — मजकूर bundled assets मधून
                    // loadDataWithBaseURL ने येतो, त्यासाठी याची गरज नाही.
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.setSupportMultipleWindows(false)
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
                            fileCb[0]?.onReceiveValue(null)
                            fileCb[0] = cb
                            val intent = params?.createIntent()
                            return if (intent != null) {
                                try {
                                    fileLauncher.launch(intent); true
                                } catch (t: Throwable) {
                                    fileCb[0] = null; false
                                }
                            } else {
                                fileCb[0] = null; false
                            }
                        }
                    }
                    if (printJobName != null) {
                        addJavascriptInterface(object {
                            @JavascriptInterface
                            fun printDoc() {
                                post {
                                    val pm = ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager
                                    pm.print(
                                        printJobName, createPrintDocumentAdapter(printJobName),
                                        PrintAttributes.Builder()
                                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4).build(),
                                    )
                                }
                            }
                        }, "AndroidPrint")
                    }
                    loadDataWithBaseURL(origin, page, "text/html", "UTF-8", null)
                    webRef = this
                }
            },
        )
    }
}
