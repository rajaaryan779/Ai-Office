package com.officerdiary.tools

import com.officerdiary.util.XlsxExporter.Cell
import com.officerdiary.util.XlsxExporter.FormulaCell
import com.officerdiary.util.XlsxExporter.NumberCell
import com.officerdiary.util.XlsxExporter.TextCell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * वेतन फरक विवरणपत्राची एकच अधिकृत रचना.
 *
 * वेतन निश्चिती, एकस्तर (आदिवासी) व प्राध्यापक — तिन्ही साधने हाच बांधकाम वापरतात. पूर्वी
 * प्रत्येकाची रचना वेगळी होती (प्राध्यापकाच्या पत्रकात मूळ/DA/घरभाडे यांची फोडच नव्हती).
 * आस्थापनेला सादर होणारे पत्रक साधनानुसार बदलू नये, म्हणून स्तंभांचा क्रम येथे पक्का केला आहे.
 */
class DiffStatementSheetTest {

    private val stmt = PayArrears.statementForRange(
        oldBasic = 50_000L,
        newBasic = 56_100L,
        daPct = 55.0,
        hraPct = 20.0,
        fromMillis = 1_704_067_200_000L,   // 01.01.2024
        toMillis = 1_711_929_600_000L,     // 01.04.2024
        npsApplicable = true,
    )

    private fun sheet() = DiffStatementSheet.build(stmt)

    private fun List<List<Cell>>.textAt(row: Int, col: Int): String =
        (this[row].getOrNull(col) as? TextCell)?.value.orEmpty()

    // ── स्तंभांचा क्रम ───────────────────────────────────────────────────────

    @Test
    fun `the group band names Due, Drawn and Difference over their own columns`() {
        val band = sheet()[0]
        assertEquals("देय (Due)", (band[2] as TextCell).value)
        assertEquals("प्राप्त (Drawn)", (band[6] as TextCell).value)
        assertEquals("फरक (Difference)", (band[10] as TextCell).value)
    }

    @Test
    fun `each of Due, Drawn and Difference carries Basic, DA, HRA and Total`() {
        val head = sheet()[1].map { (it as TextCell).value }
        // देय
        assertEquals(listOf("मूळ वेतन", "महागाई भत्ता", "घरभाडे भत्ता", "एकूण"), head.subList(2, 6))
        // प्राप्त
        assertEquals(listOf("मूळ वेतन", "महागाई भत्ता", "घरभाडे भत्ता", "एकूण"), head.subList(6, 10))
        // फरक
        assertEquals(listOf("मूळ वेतन", "महागाई भत्ता", "घरभाडे भत्ता", "एकूण"), head.subList(10, 14))
    }

    @Test
    fun `NPS deduction and Net Difference follow the three groups, in that order`() {
        val head = sheet()[1].map { (it as TextCell).value }
        assertEquals("NPS वजावट (१०%)", head[14])
        assertEquals("निव्वळ फरक", head[15])
    }

    @Test
    fun `voucher number and date are the last two columns and are left blank`() {
        val head = sheet()[1].map { (it as TextCell).value }
        assertEquals("व्हाउचर क्र.", head[16])
        assertEquals("दिनांक", head[17])

        val firstData = sheet()[2]
        assertEquals("", (firstData[16] as TextCell).value)
        assertEquals("", (firstData[17] as TextCell).value)
    }

    @Test
    fun `every row has the full eighteen columns`() {
        sheet().take(3 + stmt.rows.size).forEach { row ->
            assertEquals("a row is not the full width", 18, row.size)
        }
    }

    // ── गणित ────────────────────────────────────────────────────────────────

    @Test
    fun `a data row carries the due, drawn and difference figures unchanged`() {
        val r = stmt.rows.first()
        val row = sheet()[2]
        assertEquals(r.dueBasic.toDouble(), (row[2] as NumberCell).value, 0.01)
        assertEquals(r.dueTotal.toDouble(), (row[5] as NumberCell).value, 0.01)
        assertEquals(r.drawnBasic.toDouble(), (row[6] as NumberCell).value, 0.01)
        assertEquals(r.diffTotal.toDouble(), (row[13] as NumberCell).value, 0.01)
        assertEquals(r.nps.toDouble(), (row[14] as NumberCell).value, 0.01)
    }

    @Test
    fun `net difference per row is difference total less NPS, as a live formula`() {
        val r = stmt.rows.first()
        val net = sheet()[2][15] as FormulaCell
        assertEquals((r.diffTotal - r.nps).toDouble(), net.cached, 0.01)
        assertTrue(
            "net should reference the difference and NPS cells: ${net.formula}",
            Regex("""^N\d+-O\d+$""").matches(net.formula),
        )
    }

    @Test
    fun `the totals row sums each money column with a live SUM`() {
        val totalRow = sheet()[2 + stmt.rows.size]
        assertEquals("एकूण", (totalRow[0] as TextCell).value)
        // every money column from C to O must be a SUM
        (2..14).forEach { col ->
            val cell = totalRow[col]
            assertTrue("column $col is not a live SUM", cell is FormulaCell)
            assertTrue(
                "column $col formula is not a SUM: ${(cell as FormulaCell).formula}",
                cell.formula.startsWith("SUM("),
            )
        }
    }

    @Test
    fun `the totals reconcile with the statement`() {
        val totalRow = sheet()[2 + stmt.rows.size]
        assertEquals(stmt.totalDiffBasic.toDouble(), (totalRow[10] as FormulaCell).cached, 0.01)
        assertEquals(stmt.totalDiffTotal.toDouble(), (totalRow[13] as FormulaCell).cached, 0.01)
        assertEquals(stmt.totalNps.toDouble(), (totalRow[14] as FormulaCell).cached, 0.01)
        assertEquals(
            (stmt.totalDiffTotal - stmt.totalNps).toDouble(),
            (totalRow[15] as FormulaCell).cached, 0.01,
        )
    }

    @Test
    fun `net payable appears in words as well as figures`() {
        val texts = sheet().flatten().filterIsInstance<TextCell>().map { it.value }
        assertTrue(texts.any { it.contains("निव्वळ देय रक्कम") })
        assertTrue("amount in words missing", texts.any { it.contains("(अक्षरी)") })
    }

    // ── NPS लागू नसलेला कर्मचारी ────────────────────────────────────────────

    @Test
    fun `without NPS the column stays but reads zero and net equals the difference`() {
        val noNps = PayArrears.statementForRange(
            oldBasic = 50_000L, newBasic = 56_100L, daPct = 55.0, hraPct = 20.0,
            fromMillis = 1_704_067_200_000L, toMillis = 1_711_929_600_000L,
            npsApplicable = false,
        )
        val rows = DiffStatementSheet.build(noNps)
        // The column is still there — one format for every tool.
        assertEquals("NPS वजावट (१०%)", (rows[1][14] as TextCell).value)
        assertEquals(0.0, (rows[2][14] as NumberCell).value, 0.01)

        val totalRow = rows[2 + noNps.rows.size]
        assertEquals(0.0, (totalRow[14] as FormulaCell).cached, 0.01)
        assertEquals(
            "with no NPS, net must equal the difference total",
            (totalRow[13] as FormulaCell).cached,
            (totalRow[15] as FormulaCell).cached,
            0.01,
        )
    }

    @Test
    fun `the period column label is caller-supplied`() {
        val rows = DiffStatementSheet.build(stmt, periodLabel = "कालावधी (दि.)")
        assertEquals("कालावधी (दि.)", (rows[1][0] as TextCell).value)
    }
}
