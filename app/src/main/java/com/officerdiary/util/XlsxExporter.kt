package com.officerdiary.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Minimal, dependency-free writer for real .xlsx (OpenXML) files.
 *
 * An .xlsx is a ZIP of a few XML parts. We inline strings (no sharedStrings part)
 * and ship a small styles part so headers are bold and rupee amounts are grouped
 * Indian-style (#,##,##0). This keeps the APK light while producing a file that
 * opens natively in Excel and Google Sheets.
 */
object XlsxExporter {

    // Cell style indices defined in styles.xml below.
    private const val S_NORMAL = 0
    private const val S_HEADER = 1
    private const val S_RUPEE = 2
    private const val S_RUPEE2 = 3
    private const val S_LABEL = 4 // bold left label

    sealed interface Cell
    data class TextCell(val value: String, val header: Boolean = false, val label: Boolean = false) : Cell
    data class NumberCell(val value: Double, val decimals: Int = 0) : Cell

    fun text(v: String) = TextCell(v)
    fun header(v: String) = TextCell(v, header = true)
    fun label(v: String) = TextCell(v, label = true)
    fun rupee(v: Double) = NumberCell(v, 0)
    fun rupee(v: Long) = NumberCell(v.toDouble(), 0)
    fun number(v: Double, decimals: Int = 2) = NumberCell(v, decimals)

    /**
     * Builds rows for a simple key/value report: a bold title row, a bold
     * column-header row, then one row per item. Numeric values keep real
     * number cells so Excel can re-format / sum them.
     */
    fun kvSheet(
        title: String,
        itemHeader: String,
        valueHeader: String,
        items: List<Pair<String, Cell>>,
    ): List<List<Cell>> {
        val rows = mutableListOf<List<Cell>>()
        rows += listOf(header(title), header(""))
        rows += listOf(label(itemHeader), label(valueHeader))
        items.forEach { (k, v) -> rows += listOf(text(k), v) }
        return rows
    }

    /**
     * Write [rows] to a one-sheet workbook in the app cache and return the File.
     * [sheetName] is shown on the tab (trimmed to 31 chars).
     */
    fun write(
        context: Context,
        baseFileName: String,
        sheetName: String,
        rows: List<List<Cell>>,
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, sanitize(baseFileName) + ".xlsx")

        ZipOutputStream(file.outputStream().buffered()).use { zip ->
            zip.putPart("[Content_Types].xml", CONTENT_TYPES)
            zip.putPart("_rels/.rels", ROOT_RELS)
            zip.putPart("xl/workbook.xml", workbookXml(sheetName))
            zip.putPart("xl/_rels/workbook.xml.rels", WORKBOOK_RELS)
            zip.putPart("xl/styles.xml", STYLES)
            zip.putPart("xl/worksheets/sheet1.xml", sheetXml(rows))
        }
        return file
    }

    /** Write then open the OS share sheet so the user can save/send the file. */
    fun writeAndShare(
        context: Context,
        baseFileName: String,
        sheetName: String,
        rows: List<List<Cell>>,
    ): Boolean {
        return try {
            val file = write(context, baseFileName, sheetName, rows)
            val uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Excel"))
            true
        } catch (t: Throwable) {
            false
        }
    }

    // ---- XML builders ----

    private fun sheetXml(rows: List<List<Cell>>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<cols><col min="1" max="1" width="34" customWidth="1"/>""")
        append("""<col min="2" max="20" width="18" customWidth="1"/></cols>""")
        append("<sheetData>")
        rows.forEachIndexed { rIndex, row ->
            val rowNum = rIndex + 1
            append("""<row r="$rowNum">""")
            row.forEachIndexed { cIndex, cell ->
                val ref = colLetter(cIndex) + rowNum
                when (cell) {
                    is TextCell -> {
                        val style = when {
                            cell.header -> S_HEADER
                            cell.label -> S_LABEL
                            else -> S_NORMAL
                        }
                        append("""<c r="$ref" t="inlineStr" s="$style"><is><t xml:space="preserve">""")
                        append(escape(cell.value))
                        append("</t></is></c>")
                    }
                    is NumberCell -> {
                        val style = if (cell.decimals > 0) S_RUPEE2 else S_RUPEE
                        append("""<c r="$ref" s="$style"><v>""")
                        append(trimNumber(cell.value))
                        append("</v></c>")
                    }
                }
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun workbookXml(sheetName: String): String {
        val safe = escape(sheetName.take(31).ifBlank { "Sheet1" })
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" """ +
            """xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""" +
            """<sheets><sheet name="$safe" sheetId="1" r:id="rId1"/></sheets></workbook>"""
    }

    private fun ZipOutputStream.putPart(name: String, content: String) {
        putNextEntry(ZipEntry(name))
        write(content.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun colLetter(index: Int): String {
        var i = index
        val sb = StringBuilder()
        do {
            sb.insert(0, ('A' + (i % 26)))
            i = i / 26 - 1
        } while (i >= 0)
        return sb.toString()
    }

    private fun trimNumber(v: Double): String =
        if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()

    private fun escape(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun sanitize(s: String): String =
        s.replace(Regex("[^A-Za-z0-9_\\-]"), "_").ifBlank { "export" }

    // ---- Static parts ----

    private const val CONTENT_TYPES =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
        """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
        """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
        """<Default Extension="xml" ContentType="application/xml"/>""" +
        """<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
        """<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" +
        """<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""" +
        """</Types>"""

    private const val ROOT_RELS =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
        """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
        """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
        """</Relationships>"""

    private const val WORKBOOK_RELS =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
        """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
        """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>""" +
        """<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""" +
        """</Relationships>"""

    // numFmt 164 = Indian-grouped integer rupees, 165 = with 2 decimals.
    // Styles: 0 normal, 1 header (bold + fill), 2 rupee int, 3 rupee 2dp, 4 bold label.
    private const val STYLES =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
        """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
        """<numFmts count="2">""" +
        """<numFmt numFmtId="164" formatCode="#,##,##0"/>""" +
        """<numFmt numFmtId="165" formatCode="#,##,##0.00"/>""" +
        """</numFmts>""" +
        """<fonts count="2">""" +
        """<font><sz val="11"/><name val="Calibri"/></font>""" +
        """<font><b/><sz val="11"/><name val="Calibri"/></font>""" +
        """</fonts>""" +
        """<fills count="3">""" +
        """<fill><patternFill patternType="none"/></fill>""" +
        """<fill><patternFill patternType="gray125"/></fill>""" +
        """<fill><patternFill patternType="solid"><fgColor rgb="FFFFE0B2"/><bgColor indexed="64"/></patternFill></fill>""" +
        """</fills>""" +
        """<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""" +
        """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
        """<cellXfs count="5">""" +
        """<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""" +
        """<xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>""" +
        """<xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>""" +
        """<xf numFmtId="165" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>""" +
        """<xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>""" +
        """</cellXfs>""" +
        """<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>""" +
        """</styleSheet>"""
}
