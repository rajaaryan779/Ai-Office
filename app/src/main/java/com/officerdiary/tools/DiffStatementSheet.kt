package com.officerdiary.tools

import com.officerdiary.util.XlsxExporter
import com.officerdiary.util.XlsxExporter.Cell

/**
 * वेतन फरक विवरणपत्र — **एकच अधिकृत रचना**, सर्व साधनांसाठी.
 *
 * वेतन निश्चिती, एकस्तर (आदिवासी), प्राध्यापक व जिल्हा परिषद — या प्रत्येक साधनाचे फरक
 * विवरणपत्र पूर्वी स्वतंत्रपणे बांधले जात होते आणि त्यांचे स्तंभ वेगवेगळे होते: कुठे
 * मूळ/DA/घरभाडे यांची फोड होती, तर कुठे फक्त एकूण रक्कम. आस्थापनेला सादर होणारे विवरणपत्र
 * साधनानुसार बदलता कामा नये — म्हणून रचना येथे एकदाच ठरवली आहे आणि सर्व साधने हीच वापरतात.
 *
 * स्तंभ (डावीकडून उजवीकडे):
 *
 *     कालावधी · दिवस
 *     देय        : मूळ वेतन · महागाई भत्ता · घरभाडे भत्ता · एकूण
 *     प्राप्त     : मूळ वेतन · महागाई भत्ता · घरभाडे भत्ता · एकूण
 *     फरक        : मूळ वेतन · महागाई भत्ता · घरभाडे भत्ता · एकूण
 *     NPS वजावट (१०%) · निव्वळ फरक · व्हाउचर क्र. · दिनांक
 *
 * प्रत्येक बेरीज व निव्वळ रक्कम **जिवंत सूत्र** आहे — Excel मध्ये कोणताही आकडा बदलला की
 * एकूण व निव्वळ आपोआप बदलतात.
 *
 * व्हाउचर क्रमांक व दिनांक हे रकाने कोषागारात भरण्यासाठी मुद्दाम रिकामे ठेवले आहेत.
 */
object DiffStatementSheet {

    /** NPS वजावटीचा दर — फरकातील (मूळ वेतन + महागाई भत्ता) वर. */
    const val NPS_PCT = 10

    /** पत्रकातील आकडे देवनागरीत असतात, म्हणून शीर्षकही देवनागरीतच. */
    private const val NPS_PCT_MR = "१०"

    /** स्तंभांची संख्या — शीर्षक ओळी याच रुंदीच्या ठेवल्या जातात. */
    private const val COLS = 18

    private fun pad(cells: List<Cell>): List<Cell> =
        if (cells.size >= COLS) cells else cells + List(COLS - cells.size) { XlsxExporter.text("") }

    /**
     * फरक विवरणपत्राच्या ओळी तयार करते.
     *
     * @param stmt        [PayArrears] ने काढलेले विवरणपत्र
     * @param periodLabel पहिल्या स्तंभाचे शीर्षक — महिनानिहाय असल्यास "महिना",
     *                    दिनांक-ते-दिनांक असल्यास "कालावधी (दि.)"
     * @param periodOf    प्रत्येक ओळीसाठी पहिल्या स्तंभात काय दाखवायचे
     */
    fun build(
        stmt: PayArrears.Statement,
        periodLabel: String = "कालावधी",
        periodOf: (PayArrears.DiffRow) -> String = { it.monthLabel },
        startRow: Int = 1,
    ): List<List<Cell>> {
        val rows = mutableListOf<List<Cell>>()

        // ── गट-पट्टी: देय / प्राप्त / फरक हे तीन गट कोणत्या स्तंभांवर पसरतात ते दाखवते ──
        rows += pad(listOf(
            XlsxExporter.text(""), XlsxExporter.text(""),
            XlsxExporter.label("देय (Due)"), XlsxExporter.text(""), XlsxExporter.text(""), XlsxExporter.text(""),
            XlsxExporter.label("प्राप्त (Drawn)"), XlsxExporter.text(""), XlsxExporter.text(""), XlsxExporter.text(""),
            XlsxExporter.label("फरक (Difference)"), XlsxExporter.text(""), XlsxExporter.text(""), XlsxExporter.text(""),
            XlsxExporter.text(""), XlsxExporter.text(""), XlsxExporter.text(""), XlsxExporter.text(""),
        ))

        // ── स्तंभ शीर्षके ──
        rows += pad(listOf(
            XlsxExporter.header(periodLabel),
            XlsxExporter.header("दिवस"),
            XlsxExporter.header("मूळ वेतन"), XlsxExporter.header("महागाई भत्ता"),
            XlsxExporter.header("घरभाडे भत्ता"), XlsxExporter.header("एकूण"),
            XlsxExporter.header("मूळ वेतन"), XlsxExporter.header("महागाई भत्ता"),
            XlsxExporter.header("घरभाडे भत्ता"), XlsxExporter.header("एकूण"),
            XlsxExporter.header("मूळ वेतन"), XlsxExporter.header("महागाई भत्ता"),
            XlsxExporter.header("घरभाडे भत्ता"), XlsxExporter.header("एकूण"),
            XlsxExporter.header("NPS वजावट ($NPS_PCT_MR%)"),
            XlsxExporter.header("निव्वळ फरक"),
            XlsxExporter.header("व्हाउचर क्र."),
            XlsxExporter.header("दिनांक"),
        ))

        // दोन शीर्षक ओळींनंतर पहिली आकडेवारीची ओळ.
        val firstDataRow = startRow + 2

        stmt.rows.forEach { r ->
            val excelRow = startRow + rows.size
            rows += pad(listOf(
                XlsxExporter.text(periodOf(r)),
                XlsxExporter.text(if (r.daysInMonth > 0) "${r.days}/${r.daysInMonth}" else "${r.days}"),
                XlsxExporter.rupee(r.dueBasic), XlsxExporter.rupee(r.dueDa),
                XlsxExporter.rupee(r.dueHra), XlsxExporter.rupee(r.dueTotal),
                XlsxExporter.rupee(r.drawnBasic), XlsxExporter.rupee(r.drawnDa),
                XlsxExporter.rupee(r.drawnHra), XlsxExporter.rupee(r.drawnTotal),
                XlsxExporter.rupee(r.diffBasic), XlsxExporter.rupee(r.diffDa),
                XlsxExporter.rupee(r.diffHra), XlsxExporter.rupee(r.diffTotal),
                XlsxExporter.rupee(r.nps),
                // निव्वळ फरक = फरक एकूण − NPS वजावट
                XlsxExporter.formula("N$excelRow-O$excelRow", (r.diffTotal - r.nps).toDouble()),
                XlsxExporter.text(""),   // व्हाउचर क्र. — कोषागारात भरावा
                XlsxExporter.text(""),   // दिनांक — कोषागारात भरावा
            ))
        }

        val lastDataRow = startRow + rows.size - 1
        val totalRow = startRow + rows.size

        fun sum(col: String, cached: Long) =
            XlsxExporter.formula("SUM($col$firstDataRow:$col$lastDataRow)", cached.toDouble(), bold = true)

        val netTotal = stmt.totalDiffTotal - stmt.totalNps

        rows += pad(listOf(
            XlsxExporter.label("एकूण"),
            XlsxExporter.text("${stmt.totalDays}"),
            sum("C", stmt.rows.sumOf { it.dueBasic }), sum("D", stmt.rows.sumOf { it.dueDa }),
            sum("E", stmt.rows.sumOf { it.dueHra }), sum("F", stmt.rows.sumOf { it.dueTotal }),
            sum("G", stmt.rows.sumOf { it.drawnBasic }), sum("H", stmt.rows.sumOf { it.drawnDa }),
            sum("I", stmt.rows.sumOf { it.drawnHra }), sum("J", stmt.rows.sumOf { it.drawnTotal }),
            sum("K", stmt.totalDiffBasic), sum("L", stmt.totalDiffDa),
            sum("M", stmt.totalDiffHra), sum("N", stmt.totalDiffTotal),
            sum("O", stmt.totalNps),
            XlsxExporter.formula("N$totalRow-O$totalRow", netTotal.toDouble(), bold = true),
            XlsxExporter.text(""), XlsxExporter.text(""),
        ))

        // ── निव्वळ देय, अक्षरी ──
        rows += listOf(XlsxExporter.text(""))
        rows += listOf(
            XlsxExporter.label("निव्वळ देय रक्कम (Net Payable)"),
            XlsxExporter.formula("P$totalRow", netTotal.toDouble(), bold = true),
            XlsxExporter.text("(अक्षरी) " + Mtr19Bill.amountInWords(netTotal)),
        )
        rows += listOf(XlsxExporter.text(""))
        rows += listOf(XlsxExporter.text(
            "टीप: NPS वजावट फरकातील (मूळ वेतन + महागाई भत्ता) रकमेवर $NPS_PCT_MR% दराने. " +
                "निव्वळ फरक = फरक एकूण − NPS वजावट. ठळक आकडे सूत्राने मोजले जातात — " +
                "कोणताही आकडा बदलल्यास एकूण व निव्वळ रक्कम आपोआप बदलते. " +
                "व्हाउचर क्रमांक व दिनांक कोषागारात भरावेत."
        ))
        return rows
    }
}
