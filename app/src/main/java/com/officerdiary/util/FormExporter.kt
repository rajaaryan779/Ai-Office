package com.officerdiary.util

import android.content.Context
import com.officerdiary.data.SavedForm
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Export a saved form as Excel or formatted text.
 *
 * Usage:
 * ```
 * FormExporter.exportAsExcel(context, form, listOf(
 *     "basicPay" to "आधार वेतन",
 *     "da" to "महंगाई भत्ता",
 * ))
 * ```
 */
object FormExporter {

    private val dateFormat = SimpleDateFormat("dd-MMM-yyyy HH:mm", Locale("mr", "IN"))

    /**
     * Export form as Excel (.xlsx).
     *
     * @param form the saved form
     * @param fieldLabels pairs of (dataKey, marathi-label) for display
     */
    fun exportAsExcel(
        context: Context,
        form: SavedForm,
        fieldLabels: List<Pair<String, String>>,
    ): Boolean {
        val rows = mutableListOf<List<XlsxExporter.Cell>>()

        // Header
        rows.add(listOf(
            XlsxExporter.header("नोंद"),
            XlsxExporter.text(form.title),
        ))
        rows.add(listOf(
            XlsxExporter.label("प्रकार"),
            XlsxExporter.text(form.formType),
        ))
        rows.add(listOf(
            XlsxExporter.label("अपडेट"),
            XlsxExporter.text(dateFormat.format(Date(form.updatedAt))),
        ))
        rows.add(listOf(XlsxExporter.text(""), XlsxExporter.text("")))

        // Form data
        for ((key, label) in fieldLabels) {
            val value = form.data[key]
            rows.add(listOf(
                XlsxExporter.label(label),
                XlsxExporter.text(valueToString(value)),
            ))
        }

        val fileName = "${form.formType}_${System.currentTimeMillis()}"
        return XlsxExporter.writeAndShare(context, fileName, form.title, rows)
    }

    /**
     * Export form as plain text (for sharing, printing).
     *
     * @param form the saved form
     * @param fieldLabels pairs of (dataKey, marathi-label) for display
     */
    fun exportAsText(
        form: SavedForm,
        fieldLabels: List<Pair<String, String>>,
    ): String {
        val lines = mutableListOf<String>()
        lines.add("━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        lines.add(form.title)
        lines.add("━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        lines.add("")
        lines.add("प्रकार: ${form.formType}")
        lines.add("अपडेट: ${dateFormat.format(Date(form.updatedAt))}")
        lines.add("")

        for ((key, label) in fieldLabels) {
            val value = form.data[key]
            if (value != null) {
                lines.add("$label:")
                lines.add("  ${valueToString(value)}")
                lines.add("")
            }
        }

        lines.add("━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        return lines.joinToString("\n")
    }

    private fun valueToString(value: Any?): String = when (value) {
        null -> "—"
        is Boolean -> if (value) "हो" else "नाही"
        is Number -> value.toString()
        is List<*> -> value.joinToString(", ") { valueToString(it) }
        is Map<*, *> -> value.entries.joinToString("; ") { (k, v) ->
            "$k: ${valueToString(v)}"
        }
        else -> value.toString()
    }
}
