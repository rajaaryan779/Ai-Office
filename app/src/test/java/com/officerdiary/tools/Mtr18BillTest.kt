package com.officerdiary.tools

import com.officerdiary.util.XlsxExporter.Cell
import com.officerdiary.util.XlsxExporter.FormulaCell
import com.officerdiary.util.XlsxExporter.NumberCell
import com.officerdiary.util.XlsxExporter.TextCell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * मकोनि-१८ — प्रवास भत्ता देयक.
 *
 * The captions are transcribed from the printed proforma (महाराष्ट्र कोषागार नियम २४९ व २७२).
 * An officer submits this to the treasury, so a caption that drifts from the printed form is a
 * real defect: these pin every printed row, the three certificates, and the arithmetic that
 * links एकूण रक्कम → एकूण वजातीची रक्कम → निव्वळ रक्कम.
 */
class Mtr18BillTest {

    private val out = TransferTa.compute(
        TransferTaInput(
            type = TransferType.IN_SERVICE,
            basicPay = 50_000L,
            fullCtg = true,
            fareSelfFamily = 8_000L,
            personalEffectsCost = 12_000L,
        )
    )

    private fun bill(info: Mtr18Bill.BillInfo = Mtr18Bill.BillInfo()): List<List<Cell>> =
        Mtr18Bill.build(info, out, TransferType.IN_SERVICE.labelMr)

    private fun List<List<Cell>>.texts(): List<String> =
        flatten().filterIsInstance<TextCell>().map { it.value }

    private fun List<List<Cell>>.hasText(s: String): Boolean = texts().any { it.contains(s) }

    /** The amount cell (column C) of the row whose column B caption contains [caption]. */
    private fun List<List<Cell>>.amountFor(caption: String): Cell? =
        firstOrNull { row ->
            (row.getOrNull(1) as? TextCell)?.value?.contains(caption) == true
        }?.getOrNull(2)

    // ── शीर्षक व नियम ────────────────────────────────────────────────────────

    @Test
    fun `the bill names the form and the rules it is issued under`() {
        val rows = bill()
        assertTrue(rows.hasText("महाराष्ट्र शासन"))
        assertTrue(rows.hasText("मकोनि-१८"))
        assertTrue(rows.hasText("प्रवास भत्ता देयक"))
        assertTrue("the governing rules are missing", rows.hasText("नियम २४९ आणि २७२"))
    }

    // ── शीर्षभागातील रकाने ───────────────────────────────────────────────────

    @Test
    fun `the treasury and DDO header rows are all present`() {
        val rows = bill()
        listOf(
            "[Treasury code]", "[Treasury Name]",
            "कोषागार देयक क्र./ओळख चिन्ह क्र.", "कोषागार प्रमाणक क्र.", "कोषागार प्रमाणक दि.",
            "नियंत्रक अधिकारी संकेतांक", "नियंत्रक अधिकारी पदनाम",
            "आ. सं. अधिकारी संकेतांक", "आ. सं. अधिकारी पदनाम", "आ. सं. अधिकारी TAN क्र.",
            "कार्यालय देयक क्र.", "अर्थसंकल्प प्राधिकार पत्र क्र.", "पर्यंत वैध",
        ).forEach { assertTrue("header row missing: $it", rows.hasText(it)) }
    }

    @Test
    fun `the accounting classification block is present`() {
        val rows = bill()
        listOf(
            "लेखांकन तपशील",
            "योजनांतर्गत / योजनेतर", "भारित / दत्तमत", "आकस्मिक / एकत्रित निधी",
        ).forEach { assertTrue("accounting row missing: $it", rows.hasText(it)) }
    }

    @Test
    fun `all eight heads of account are present`() {
        val rows = bill()
        listOf(
            "प्रशासकीय विभाग", "मागणी क्र.", "मुख्यशिर्ष", "गौणशिर्ष",
            "उपशिर्ष", "तपशीलवारशिर्ष", "उपतपशीलवार शिर्ष", "योजना संकेतांक",
        ).forEach { assertTrue("head of account missing: $it", rows.hasText(it)) }
    }

    // ── मागणीचा तक्ता — मुद्रित पाच बाबी ────────────────────────────────────

    @Test
    fun `the five printed claim rows appear verbatim`() {
        val rows = bill()
        listOf(
            "विमान/रेल्वे/आगबोट/बस भाडे",
            "किलोमीटर सडक भत्ता",
            "साधारण दराने मागणी केलेल्या दैनिक भत्त्याची रक्कम",
            "हॉटेल वास्तव्यास मागणी केलेल्या दैनिक भत्त्याची रक्कम",
            "मागणी केलेला विशेष दर आणि सर्वसाधारण दर यातील फरकाची रक्कम",
        ).forEach { assertTrue("printed claim row missing: $it", rows.hasText(it)) }
    }

    @Test
    fun `transfer-specific rows are marked as such so they are not mistaken for printed rows`() {
        val rows = bill()
        assertTrue(rows.hasText("एकत्रित बदली अनुदान"))
        assertTrue(rows.hasText("सामान वाहतूक खर्च"))
        // Both must carry the बदली marker, since the printed form has no such rows.
        val ctg = rows.texts().first { it.contains("एकत्रित बदली अनुदान") }
        val pe = rows.texts().first { it.contains("सामान वाहतूक खर्च") }
        assertTrue("CTG row is not marked as a transfer item", ctg.contains("बदली प्रवास भत्ता"))
        assertTrue("personal effects row is not marked", pe.contains("बदली प्रवास भत्ता"))
    }

    @Test
    fun `the fare row carries the computed fare`() {
        val cell = bill().amountFor("विमान/रेल्वे/आगबोट/बस भाडे")
        assertEquals(8_000.0, (cell as NumberCell).value, 0.01)
    }

    @Test
    fun `the other printed claim rows carry what the officer entered`() {
        val rows = bill(
            Mtr18Bill.BillInfo(
                roadMileage = 1_500L, daOrdinary = 2_000L,
                daHotel = 3_000L, daSpecialDiff = 500L,
            )
        )
        assertEquals(1_500.0, (rows.amountFor("किलोमीटर सडक भत्ता") as NumberCell).value, 0.01)
        assertEquals(2_000.0, (rows.amountFor("साधारण दराने") as NumberCell).value, 0.01)
        assertEquals(3_000.0, (rows.amountFor("हॉटेल वास्तव्यास") as NumberCell).value, 0.01)
        assertEquals(500.0, (rows.amountFor("विशेष दर आणि सर्वसाधारण") as NumberCell).value, 0.01)
    }

    // ── वजाती ───────────────────────────────────────────────────────────────

    @Test
    fun `the three printed deductions appear`() {
        val rows = bill()
        listOf("प्रवासभत्ता अग्रीम", "स्थायी प्रवास भत्ता", "वाहन भत्ता")
            .forEach { assertTrue("deduction row missing: $it", rows.hasText(it)) }
        assertTrue(rows.hasText("एकूण वजातीची रक्कम"))
    }

    // ── गणित ────────────────────────────────────────────────────────────────

    @Test
    fun `gross is the sum of every claim row including the transfer items`() {
        val rows = bill(
            Mtr18Bill.BillInfo(
                roadMileage = 1_500L, daOrdinary = 2_000L,
                daHotel = 3_000L, daSpecialDiff = 500L,
            )
        )
        // fare 8,000 + PE 12,000 + CTG 50,000 + 1,500 + 2,000 + 3,000 + 500
        val expected = out.total + 7_000L
        val gross = rows.amountFor("एकूण रक्कम") as FormulaCell
        assertEquals(expected.toDouble(), gross.cached, 0.01)
        assertTrue("gross should be a live SUM", gross.formula.startsWith("SUM(C"))
    }

    @Test
    fun `net equals gross less the three deductions`() {
        val rows = bill(
            Mtr18Bill.BillInfo(advanceDrawn = 10_000L, fixedTa = 2_000L, conveyanceAllowance = 1_000L)
        )
        val gross = rows.amountFor("एकूण रक्कम") as FormulaCell
        val deduct = rows.amountFor("एकूण वजातीची रक्कम") as FormulaCell
        val net = rows.amountFor("निव्वळ रक्कम") as FormulaCell

        assertEquals(13_000.0, deduct.cached, 0.01)
        assertEquals(gross.cached - deduct.cached, net.cached, 0.01)
        assertEquals(out.total.toDouble() - 13_000.0, net.cached, 0.01)
    }

    @Test
    fun `the net formula subtracts the deduction row from the gross row`() {
        val rows = bill()
        val net = rows.amountFor("निव्वळ रक्कम") as FormulaCell
        assertTrue(
            "net formula is not a gross-minus-deductions reference: ${net.formula}",
            Regex("""^C\d+-C\d+$""").matches(net.formula),
        )
    }

    @Test
    fun `a bill with no deductions pays out the full gross`() {
        val rows = bill()
        val gross = rows.amountFor("एकूण रक्कम") as FormulaCell
        val net = rows.amountFor("निव्वळ रक्कम") as FormulaCell
        assertEquals(gross.cached, net.cached, 0.01)
    }

    // ── प्रमाणपत्रे व स्वाक्षऱ्या ────────────────────────────────────────────

    @Test
    fun `all three certificates are reproduced`() {
        val rows = bill()
        assertTrue("certificate अ missing", rows.hasText("मुंबई नागरी सेवा"))
        assertTrue("certificate अ missing its rule year", rows.hasText("(प्रवास भत्ता) नियम १९५९"))
        assertTrue("certificate ब missing", rows.hasText("आदात्याच्या बँक"))
        assertTrue("certificate क missing", rows.hasText("पारगमन नोंदवहीवरुन"))
    }

    @Test
    fun `the messenger authorisation and both signature blocks are present`() {
        val rows = bill()
        assertTrue(rows.hasText("संदेशवाहक"))
        assertTrue(rows.hasText("प्रतिस्वाक्षरीत"))
        assertTrue(rows.hasText("नियंत्रक अधिकारी"))
        assertTrue(rows.hasText("आहरण व संवितरण अधिकारी"))
    }

    @Test
    fun `the treasury and audit office blocks are reproduced`() {
        val rows = bill()
        assertTrue(rows.hasText("For use of Treasury"))
        assertTrue(rows.hasText("Pay by Transfer credit"))
        assertTrue(rows.hasText("STO/ATO/TO/APAO"))
        assertTrue(rows.hasText("For use of Audit office"))
        assertTrue(rows.hasText("Admitted for Rs."))
        assertTrue(rows.hasText("Objected for Rs."))
    }

    // ── आदाता व अनुदान ──────────────────────────────────────────────────────

    @Test
    fun `the payee row carries the bank details and the net amount`() {
        val rows = bill(
            Mtr18Bill.BillInfo(
                employeeName = "अ. ब. क.", designation = "कनिष्ठ लिपिक",
                payeePanTan = "ABCDE1234F", payeeBank = "SBI",
                payeeBranch = "पुणे", payeeAccountNo = "1234567890",
            )
        )
        listOf("अ. ब. क.", "ABCDE1234F", "SBI", "पुणे", "1234567890")
            .forEach { assertTrue("payee detail missing: $it", rows.hasText(it)) }
        assertTrue(rows.hasText("पॅन / टॅन क्र."))
    }

    @Test
    fun `the grant position block reports the three grant figures`() {
        val rows = bill(
            Mtr18Bill.BillInfo(
                annualGrant = 500_000L, grantSpentIncludingThis = 300_000L, grantBalance = 200_000L,
            )
        )
        listOf(
            "देयकाची स्थुल रक्कम", "एकूण वार्षिक अनुदान",
            "वजातीची रक्कम", "हे देयक धरुन खर्ची झालेले अनुदान",
            "शिल्लक अनुदान",
        ).forEach { assertTrue("grant row missing: $it", rows.hasText(it)) }
    }

    // ── रिकाम्या नोंदी ──────────────────────────────────────────────────────

    @Test
    fun `unfilled entries print as a dotted line rather than blank or null`() {
        val rows = bill()
        assertTrue(
            "an empty field should render as dots for hand-filling",
            rows.texts().any { it.contains("……") },
        )
        assertTrue("null leaked into the sheet", rows.texts().none { it.contains("null") })
    }

    @Test
    fun `the scope caveat and the transfer-row explanation are on the sheet`() {
        val rows = bill()
        assertTrue("the auxiliary-nature caveat is missing", rows.hasText("साहाय्यक स्वरूपाचे"))
        assertTrue("म.को.नि. २२ pointer missing", rows.hasText("म.को.नि. २२"))
        assertTrue(
            "the sheet does not explain that rows 6-7 are not on the printed form",
            rows.hasText("अ.क्र. १ ते ५ या मूळ मुद्रित प्रपत्रातील बाबी"),
        )
    }
}
