package com.officerdiary.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Renders an HTML string through an off-screen WebView and hands it to the Android print
 * framework, so the user gets the standard print dialog (Save as PDF / send to printer).
 *
 * Used for document-style outputs (e.g. the pension-case format) where a laid-out A4 page is
 * wanted rather than a spreadsheet.
 */
object HtmlPrinter {

    // Hold a reference until printing starts, else the WebView can be collected mid-job.
    private var pending: WebView? = null

    fun print(context: Context, jobName: String, html: String): Boolean {
        return try {
            val webView = WebView(context)
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    try {
                        val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                        val adapter = view.createPrintDocumentAdapter(jobName)
                        val attrs = PrintAttributes.Builder()
                            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                            .build()
                        pm.print(jobName, adapter, attrs)
                    } finally {
                        pending = null
                    }
                }
            }
            pending = webView
            webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            true
        } catch (t: Throwable) {
            false
        }
    }
}
