package com.officerdiary.tools

import com.officerdiary.util.XlsxExporter
import com.officerdiary.util.XlsxExporter.Cell

/**
 * MTR-19 [नियम २५९] format bill, used here for a रजा रोखीकरण (leave encashment) claim.
 *
 * WHAT THE RULE ACTUALLY SAYS. म.को.नि. १९ is the monthly pay bill of NON-GAZETTED ESTABLISHMENTS
 * under Rule 259(1) of the Maharashtra Treasury Rules, 1968 (Chapter 4, "अराजपत्रित आस्थापनांची
 * बिले"). Verbatim: "वेतन, नियत भत्ते व रजा वेतन यासंबंधीची बिले, म. को. नि. १९ या नमुन्यात … तयार
 * करण्यात येतील" — i.e. pay, FIXED ALLOWANCES and LEAVE SALARY, drawn separately for permanent and
 * temporary establishments.
 *
 * CAVEAT, stated on the sheet itself: "रजा वेतन" (leave salary — pay drawn while ON leave) is not
 * the same payment as "रजा रोखीकरण" (encashment of unutilised earned leave on retirement). No rule,
 * GR or treasury circular could be found prescribing MTR-19 for a leave-encashment claim, so using
 * this format for that purpose is the office's practice, not a confirmed statutory requirement —
 * the drawing officer must confirm the correct form and head of account locally.
 *
 * Structure follows what the rules confirm and what a Sevaarth/ePay-generated MTR 19 prints:
 * the office / month / bill-id / treasury / voucher header, the full HEAD OF ACCOUNT block, a
 * "Sub-Detailed Head → Amount" money table with a शेरा (Remarks) column, deductions split into
 * block A (adjustable by Accountant General) and block B (adjustable by Treasury) each with its own
 * total, then Total Deductions and Net Pay, then the drawing officer's check and certificates.
 *
 * Every derived figure is written as a **live spreadsheet formula** — DA, total emoluments, per-day
 * rate, gross encashment, block totals and net payable — so changing any input in Excel / Sheets
 * re-totals the whole bill.
 *
 * The exact printed captions of the official blank म.को.नि. १९ are in Volume 2 (नमुने) of the
 * Treasury Rules, which is not published online; column captions here follow the rule text and the
 * ePay printout. Verify against the office's own form before submission.
 */
object Mtr19Bill {

    data class BillInfo(
        val employeeName: String = "",
        val designation: String = "",
        val office: String = "",
        val headOfAccount: String = "",
        val billNo: String = "",
        val billDate: String = "",
        val treasury: String = "",
        val ddoCode: String = "",
        val retireDate: String = "",
    )

    private const val AMT_COL = "C"   // the money column (index 2)

    /**
     * Every row is padded to this width so Excel renders the sheet as a form grid with
     * aligned columns, rather than a ragged two-column list.
     */
    private const val COLS = 4

    private const val DOTS = "……………………"

    /**
     * @param out the computed leave-encashment figures; used as the cached values behind the
     *            formulas so the bill reads correctly even before the app recalculates.
     */
    fun build(info: BillInfo, out: LeaveEncashment.Output): List<List<Cell>> {
        val rows = mutableListOf<List<Cell>>()
        // Excel is 1-indexed: the next row we add lands on rows.size + 1.
        fun nextRow() = rows.size + 1
        fun pad(c: List<Cell>): List<Cell> =
            if (c.size >= COLS) c else c + List(COLS - c.size) { XlsxExporter.text("") }
        fun add(vararg c: Cell) { rows.add(pad(c.toList())) }
        fun blank() { rows.add(listOf(XlsxExporter.text(""))) }
        fun row(vararg c: Cell) { rows.add(pad(c.toList())) }
        fun kv(k: String, v: String) =
            row(XlsxExporter.text(k), XlsxExporter.text(v.ifBlank { DOTS }))
        /** Two field-pairs on one line, as the printed treasury forms set them. */
        fun pair(k1: String, v1: String, k2: String, v2: String) = row(
            XlsxExporter.text(k1), XlsxExporter.text(v1.ifBlank { DOTS }),
            XlsxExporter.text(k2), XlsxExporter.text(v2.ifBlank { DOTS }),
        )

        // ── Title ──
        add(XlsxExporter.header("महाराष्ट्र शासन — कोषागार देयक"))
        add(XlsxExporter.header("नमुना MTR-19  [महाराष्ट्र कोषागार नियम, १९६८ — नियम २५९]"))
        add(XlsxExporter.label("रजा रोखीकरण देयक (Leave Encashment Bill)"))
        blank()

        // ── Bill / office header ──
        add(XlsxExporter.label("देयक व कार्यालय तपशील"))
        pair("आस्थापनेचे वर्णन", "रजा रोखीकरण — " + info.designation.ifBlank { DOTS },
            "कार्यालयाचे नाव", info.office)
        pair("महिना व वर्ष", info.billDate, "देयक क्रमांक", info.billNo)
        pair("देयक दिनांक", info.billDate, "कोषागार संकेतांक", info.treasury)
        pair("आहरण व संवितरण अधिकारी (DDO)", info.ddoCode, "मागणी क्रमांक", "")
        pair("प्रपत्र क्रमांक (Voucher No.)", "", "कोषागार प्रमाणक क्र.", "")
        blank()
        // HEAD OF ACCOUNT block, as printed on MTR 19.
        add(XlsxExporter.label("लेखाशीर्ष (Head of Account)"))
        kv("पूर्ण लेखाशीर्ष", info.headOfAccount)
        pair("मुख्य शीर्ष (Major Head)", "", "उप-मुख्य शीर्ष (Sub-Major Head)", "")
        pair("लघु शीर्ष (Minor Head)", "", "उप-शीर्ष (Sub Head)", "")
        pair("तपशील शीर्ष (Detail Head)", "", "योजना संकेतांक (Scheme Code)", "")
        blank()

        // ── Payee ──
        add(XlsxExporter.label("कर्मचारी तपशील (Payee)"))
        pair("कर्मचाऱ्याचे नाव", info.employeeName, "पद", info.designation)
        pair("सेवानिवृत्ती दिनांक", info.retireDate, "पॅन क्रमांक", "")
        blank()

        // ── Money table (Sub-Detailed Head → Amount). "शेरा" is a rule-confirmed column
        // (Rule 259(1) टीप); all derived cells are live formulas.
        add(XlsxExporter.label("अ.क्र."), XlsxExporter.label("तपशील (Sub-Detailed Head)"),
            XlsxExporter.label("रक्कम रु."), XlsxExporter.label("शेरा (Remarks)"))

        val rBasic = nextRow()
        add(XlsxExporter.text("१"), XlsxExporter.text("शेवटचे मूळ वेतन (Basic Pay)"),
            XlsxExporter.rupee(out.basic), XlsxExporter.text("इनपुट"))

        val rDa = nextRow()
        add(XlsxExporter.text("२"),
            XlsxExporter.text("महागाई भत्ता (Dearness Allowance) @ ${out.daPct.toInt()}%"),
            XlsxExporter.formula("ROUND($AMT_COL$rBasic*${out.daPct}/100,0)", out.da.toDouble()),
            XlsxExporter.text("= मूळ वेतन × ${out.daPct.toInt()}%"))

        val rEmol = nextRow()
        add(XlsxExporter.text("३"), XlsxExporter.text("एकूण मासिक वेतन (Total Emoluments)"),
            XlsxExporter.formula("$AMT_COL$rBasic+$AMT_COL$rDa", out.emolument.toDouble(), bold = true),
            XlsxExporter.text("= मूळ वेतन + महागाई भत्ता"))

        val rPerDay = nextRow()
        add(XlsxExporter.text("४"), XlsxExporter.text("प्रतिदिन दर (Per-day rate)"),
            XlsxExporter.formulaNum("$AMT_COL$rEmol/30", out.emolument / 30.0, 2),
            XlsxExporter.text("= एकूण मासिक वेतन ÷ ३०"))

        val rDays = nextRow()
        add(XlsxExporter.text("५"), XlsxExporter.text("ग्राह्य अर्जित रजा दिवस (कमाल ३००)"),
            XlsxExporter.number(out.elDaysAllowed.toDouble(), 0), XlsxExporter.text("इनपुट"))

        val rGross = nextRow()
        add(XlsxExporter.text("६"), XlsxExporter.text("एकूण रोखीकरण रक्कम (Gross Amount)"),
            XlsxExporter.formula("ROUND($AMT_COL$rPerDay*$AMT_COL$rDays,0)", out.encashment.toDouble(), bold = true),
            XlsxExporter.text("= प्रतिदिन दर × रजा दिवस"))
        blank()

        // ── Block A — deductions adjustable by the Accountant General ──
        add(XlsxExporter.label("अ — महालेखापालांमार्फत समायोजित वजावटी (Deductions Adjustable by A.G.)"))
        val rAgFirst = nextRow()
        add(XlsxExporter.text("१"), XlsxExporter.text("भविष्य निर्वाह निधी अग्रिम (GPF Advance)"), XlsxExporter.rupee(0L))
        add(XlsxExporter.text("२"), XlsxExporter.text("वैद्यकीय प्रतिपूर्ती अग्रिम (M.C.A.)"), XlsxExporter.rupee(0L))
        add(XlsxExporter.text("३"), XlsxExporter.text("घरबांधणी अग्रिम (H.B.A.)"), XlsxExporter.rupee(0L))
        val rAgLast = nextRow()
        add(XlsxExporter.text("४"), XlsxExporter.text("संगणक अग्रिम (Computer Advance)"), XlsxExporter.rupee(0L))
        val rTotA = nextRow()
        add(XlsxExporter.text(""), XlsxExporter.label("एकूण (अ) — Total (A) A.G. Ded."),
            XlsxExporter.formula("SUM($AMT_COL$rAgFirst:$AMT_COL$rAgLast)", 0.0, bold = true))
        blank()

        // ── Block B — deductions adjustable by the Treasury ──
        add(XlsxExporter.label("ब — कोषागारामार्फत समायोजित वजावटी (Deductions Adjustable by Treasury)"))
        val rTrFirst = nextRow()
        add(XlsxExporter.text("१"), XlsxExporter.text("आयकर (Income Tax)"), XlsxExporter.rupee(0L))
        add(XlsxExporter.text("२"), XlsxExporter.text("सामूहिक विमा योजना (GIS)"), XlsxExporter.rupee(0L))
        add(XlsxExporter.text("३"), XlsxExporter.text("व्यवसाय कर (Profession Tax)"), XlsxExporter.rupee(0L))
        add(XlsxExporter.text("४"), XlsxExporter.text("डाक जीवन विमा (Postal Life Insurance)"), XlsxExporter.rupee(0L))
        add(XlsxExporter.text("५"), XlsxExporter.text("घरभाडे वसुली (House Rent Recovery)"), XlsxExporter.rupee(0L))
        add(XlsxExporter.text("६"), XlsxExporter.text("DCPS / NPS वजावट"), XlsxExporter.rupee(0L))
        val rTrLast = nextRow()
        add(XlsxExporter.text("७"), XlsxExporter.text("इतर वसुली (Other Recovery)"), XlsxExporter.rupee(0L))
        val rTotB = nextRow()
        add(XlsxExporter.text(""), XlsxExporter.label("एकूण (ब) — Total (B) Treasury Ded."),
            XlsxExporter.formula("SUM($AMT_COL$rTrFirst:$AMT_COL$rTrLast)", 0.0, bold = true))
        blank()

        val rTotDed = nextRow()
        add(XlsxExporter.text(""), XlsxExporter.label("एकूण वजावट (Total Deductions) = अ + ब"),
            XlsxExporter.formula("$AMT_COL$rTotA+$AMT_COL$rTotB", 0.0, bold = true))

        // ── Net payable ──
        val rNet = nextRow()
        add(XlsxExporter.label("निव्वळ देय रक्कम (Net Pay)"), XlsxExporter.text(""),
            XlsxExporter.formula("$AMT_COL$rGross-$AMT_COL$rTotDed", out.encashment.toDouble(), bold = true))
        add(XlsxExporter.text("अक्षरी रक्कम (Amount in words)"),
            XlsxExporter.text(amountInWords(out.encashment)))
        blank()

        // ── Rule 261 check (totals verified by the DDO personally, not the preparing clerk) ──
        add(XlsxExporter.label("तपासणी (नियम २६१)"))
        add(XlsxExporter.text("बिलातील रकमेच्या सर्व स्तंभांतील बेरजा आहरण अधिकाऱ्याने स्वतः किंवा बिल तयार " +
            "करणाऱ्या लिपिकाव्यतिरिक्त इतर जबाबदार व्यक्तीने तपासल्या पाहिजेत."))
        add(XlsxExporter.text("बेरीज तपासणारे नाव व पद : ____________________"),
            XlsxExporter.text(""), XlsxExporter.text("सही : ____________"))
        blank()

        // ── Certificates. MTR-19 carries PRE-PRINTED numbered certificates (Rule 264(2) refers to
        // "मुद्रित प्रमाणपत्र क्रमांक २"); their exact wording is in Volume 2, which is not
        // published online — so these are stated as the claim being certified, not as a
        // transcription of the printed form.
        add(XlsxExporter.label("प्रमाणपत्रे (Certificates)"))
        add(XlsxExporter.text("१. प्रमाणित करण्यात येते की, वरील कर्मचाऱ्याच्या नावे नमूद अर्जित रजा शिल्लक असून " +
            "ती रोखीकरणासाठी अनुज्ञेय आहे."))
        add(XlsxExporter.text("२. प्रमाणित करण्यात येते की, या देयकाची रक्कम यापूर्वी आहरित करण्यात आलेली नाही."))
        add(XlsxExporter.text("३. रोखीकरण महाराष्ट्र नागरी सेवा (रजा) नियम, १९८१ मधील तरतुदीनुसार (कमाल ३०० दिवस) आहे."))
        add(XlsxExporter.text("टीप: नमुन्यावर मुद्रित प्रमाणपत्रांचा मजकूर कार्यालयातील मूळ म.को.नि. १९ " +
            "नमुन्यानुसार वापरावा (नियम २५९(१) — नमुन्यावर मुद्रित अनुदेश काळजीपूर्वक पाळावेत)."))
        blank()
        add(XlsxExporter.text("दिनांक : ____________"), XlsxExporter.text(""),
            XlsxExporter.text("आहरण व संवितरण अधिकारी"))
        add(XlsxExporter.text("स्थळ : ____________"), XlsxExporter.text(""),
            XlsxExporter.text("(सही व शिक्का)"))
        blank()

        // ── Notes & scope caveat ──
        add(XlsxExporter.label("टीप व मर्यादा"))
        add(XlsxExporter.text("१. रक्कम स्तंभातील ठळक आकडे सूत्राने मोजले जातात — मूळ वेतन, रजा दिवस किंवा " +
            "वजावटी बदलल्यास एकूण व निव्वळ रक्कम आपोआप बदलते."))
        add(XlsxExporter.text("२. म.को.नि. १९ हा नियम २५९(१) अन्वये अराजपत्रित आस्थापनांच्या 'वेतन, नियत भत्ते व " +
            "रजा वेतन' यांचे मासिक देयक आहे. 'रजा वेतन' (रजेवर असताना मिळणारे वेतन) व 'रजा रोखीकरण' " +
            "(शिल्लक अर्जित रजेचे रोखीकरण) या भिन्न बाबी आहेत."))
        add(XlsxExporter.text("३. रजा रोखीकरणासाठी म.को.नि. १९ हाच नमुना विहित असल्याचा कोणताही नियम / शासन " +
            "निर्णय आढळला नाही. त्यामुळे योग्य देयक नमुना व लेखाशीर्ष कार्यालयाच्या प्रचलित पद्धतीनुसार व " +
            "कोषागाराच्या सूचनेनुसार निश्चित करावा."))
        add(XlsxExporter.text("४. " + LeaveEncashment.RULE))
        add(XlsxExporter.text("५. हे देयक साहाय्यक स्वरूपाचे आहे. लेखाशीर्ष, वजावटी व अंतिम रक्कम कार्यालयीन " +
            "अभिलेख व लागू शासन निर्णयानुसार पडताळून घ्यावी."))
        return rows
    }

    /** Indian-system amount in words, e.g. 1,25,000 → "Rupees One Lakh Twenty Five Thousand Only". */
    fun amountInWords(amount: Long): String {
        if (amount == 0L) return "Rupees Zero Only"
        /*
         * पदावनतीच्या (reversion) प्रकरणात निव्वळ रक्कम ऋण असू शकते. पूर्वी ती
         * "Rupees Zero Only" अशी छापली जात होती — म्हणजे कोषागार देयकावर आकडा
         * ऋण आणि अक्षरी शून्य. आता "Minus" असे स्पष्ट लिहिले जाते.
         */
        if (amount < 0) return "Minus " + amountInWords(-amount)
        val ones = listOf(
            "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
            "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen",
            "Eighteen", "Nineteen",
        )
        val tens = listOf("", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety")
        fun two(n: Int): String = when {
            n == 0 -> ""
            n < 20 -> ones[n]
            else -> (tens[n / 10] + if (n % 10 != 0) " " + ones[n % 10] else "")
        }
        fun three(n: Int): String {
            val h = n / 100
            val r = n % 100
            val sb = StringBuilder()
            if (h > 0) sb.append(ones[h]).append(" Hundred")
            if (r > 0) { if (h > 0) sb.append(" "); sb.append(two(r)) }
            return sb.toString()
        }
        var n = amount
        val parts = mutableListOf<String>()
        val crore = (n / 1_00_00_000).toInt(); n %= 1_00_00_000
        val lakh = (n / 1_00_000).toInt(); n %= 1_00_000
        val thousand = (n / 1_000).toInt(); n %= 1_000
        val rest = n.toInt()
        /*
         * three() फक्त ९९९ पर्यंत चालते. ₹२,००० कोटीच्या वर crore ≥ 1000 होऊन
         * ones[] यादीबाहेर जात होते व ॲप बंद पडत होते. अशा रकमा प्रत्यक्षात येत
         * नाहीत, पण चुकीच्या टंकलेखनानेही ॲप कोसळू नये.
         */
        if (crore >= 1000) return "Rupees " + java.text.NumberFormat
            .getInstance(java.util.Locale("en", "IN")).format(amount) + " Only"
        if (crore > 0) parts.add(three(crore) + " Crore")
        if (lakh > 0) parts.add(three(lakh) + " Lakh")
        if (thousand > 0) parts.add(three(thousand) + " Thousand")
        if (rest > 0) parts.add(three(rest))
        return "Rupees " + parts.joinToString(" ") + " Only"
    }
}
