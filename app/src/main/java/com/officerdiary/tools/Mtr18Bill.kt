package com.officerdiary.tools

import com.officerdiary.util.XlsxExporter
import com.officerdiary.util.XlsxExporter.Cell

/**
 * मकोनि-१८ — प्रवास भत्ता देयक (Travelling Allowance Bill),
 * महाराष्ट्र कोषागार नियम, १९६८ — नियम २४९ आणि २७२.
 *
 * हा नमुना मूळ मुद्रित प्रपत्रावरून उतरवला आहे: शीर्षभागातील कोषागार व आहरण-संवितरण अधिकारी
 * संकेतांक, अर्थसंकल्प प्राधिकार पत्र, लेखांकन तपशील व आठ लेखाशिर्षे, अनुदान स्थिती, मागणीचा
 * पाच-ओळींचा तक्ता, तीन वजाती, आदाता तपशील, अ/ब/क ही तीन प्रमाणपत्रे, संदेशवाहक प्राधिकार,
 * प्रतिस्वाक्षरी, आणि कोषागार व लेखापरीक्षा कार्यालयाचे स्वतंत्र रकाने.
 *
 * पूर्वीची आवृत्ती मुद्रित प्रपत्र उपलब्ध नसल्याने प्रचलित रचनेवरून बांधली होती; ती आता मूळ
 * प्रपत्रानुसार बदलली आहे.
 *
 * बदली प्रवास भत्त्याविषयी एक नोंद: मुद्रित तक्त्यातील पाच बाबी दौऱ्याच्या प्रवास भत्त्यासाठी
 * छापलेल्या आहेत. एकत्रित बदली अनुदान (CTG) व सामान वाहतूक खर्च या बदलीच्याच बाबी असल्याने
 * त्या ६ व ७ क्रमांकावर स्पष्टपणे "बदली" म्हणून वेगळ्या दाखवल्या आहेत — मूळ पाच ओळी जशाच्या
 * तशा ठेवून. एकूण रक्कम सातही ओळींची बेरीज आहे.
 *
 * रकमेच्या स्तंभातील प्रत्येक बेरीज **जिवंत सूत्र** आहे — कोणतीही बाब बदलली की एकूण, वजाती व
 * निव्वळ रक्कम आपोआप बदलते.
 */
object Mtr18Bill {

    const val FORM_NAME = "मकोनि-१८ — प्रवास भत्ता देयक (Travelling Allowance Bill)"
    const val FORM_RULE = "महाराष्ट्र कोषागार नियम, १९६८ — नियम २४९ आणि २७२"

    /** मूळ प्रपत्राच्या शीर्षभागातील व तळातील सर्व नोंदी. रिकाम्या ठेवल्यास ठिपक्यांची ओळ येते. */
    data class BillInfo(
        // ── दावेदार ──
        val employeeName: String = "",
        val designation: String = "",
        val office: String = "",
        val payLevel: String = "",
        val headquarters: String = "",
        val fromStation: String = "",
        val toStation: String = "",
        val orderNoDate: String = "",
        val relievedDate: String = "",
        val joinedDate: String = "",
        val familyMembers: String = "",

        // ── शीर्षभाग — कोषागार ──
        val treasuryCode: String = "",
        val treasuryName: String = "",
        val treasuryBillNo: String = "",      // कोषागार देयक क्र. / ओळख चिन्ह क्र.
        val treasuryVoucherNo: String = "",   // कोषागार प्रमाणक क्र.
        val treasuryVoucherDate: String = "", // कोषागार प्रमाणक दि.
        val controllingOfficerCode: String = "",
        val controllingOfficerDesignation: String = "",

        // ── शीर्षभाग — आहरण व संवितरण अधिकारी ──
        val ddoCode: String = "",
        val ddoDesignation: String = "",
        val ddoTan: String = "",
        val officeBillNo: String = "",        // कार्यालय देयक क्र.
        val billDate: String = "",

        // ── अर्थसंकल्प प्राधिकार पत्र ──
        val budgetAuthorityNo: String = "",
        val budgetAuthorityValidTill: String = "",

        // ── लेखांकन तपशील ──
        val planType: String = "",            // योजनांतर्गत / योजनेतर
        val chargedVoted: String = "",        // भारित / दत्तमत
        val fundType: String = "",            // आकस्मिक / एकत्रित निधी

        // ── लेखाशिर्ष — संकेतांक व वर्णन ──
        val adminDeptCode: String = "", val adminDeptDesc: String = "",
        val demandNoCode: String = "", val demandNoDesc: String = "",
        val majorHeadCode: String = "", val majorHeadDesc: String = "",
        val minorHeadCode: String = "", val minorHeadDesc: String = "",
        val subHeadCode: String = "", val subHeadDesc: String = "",
        val detailHeadCode: String = "", val detailHeadDesc: String = "",
        val subDetailHeadCode: String = "", val subDetailHeadDesc: String = "",
        val schemeCode: String = "", val schemeDesc: String = "",

        // ── अनुदान स्थिती ──
        val annualGrant: Long = 0,
        val grantSpentIncludingThis: Long = 0,
        val grantBalance: Long = 0,

        // ── मागणीचा महिना व मर्यादा ──
        val billMonth: String = "",
        val ceilingAmount: Long = 0,          // "……/- रुपयांच्या आत"

        // ── वजाती ──
        val advanceDrawn: Long = 0,           // १) प्रवासभत्ता अग्रीम
        val fixedTa: Long = 0,                // २) स्थायी प्रवास भत्ता
        val conveyanceAllowance: Long = 0,    // ३) वाहन भत्ता

        // ── मूळ प्रपत्रातील उर्वरित मागणी बाबी (२ ते ५) ──
        val roadMileage: Long = 0,            // २) किलोमीटर सडक भत्ता
        val daOrdinary: Long = 0,             // ३) साधारण दराने दैनिक भत्ता
        val daHotel: Long = 0,                // ४) हॉटेल वास्तव्याचा दैनिक भत्ता
        val daSpecialDiff: Long = 0,          // ५) विशेष व सर्वसाधारण दरातील फरक

        // ── आदाता तपशील ──
        val payeePanTan: String = "",
        val payeeBank: String = "",
        val payeeBranch: String = "",
        val payeeAccountNo: String = "",

        // ── संदेशवाहक व स्वाक्षऱ्या ──
        val messengerName: String = "",
        val place: String = "",
    )

    /**
     * प्रत्येक ओळ याच रुंदीची केली जाते, त्यामुळे Excel मध्ये पत्रक सलग स्तंभांचे प्रपत्र
     * दिसते — वेगवेगळ्या रुंदीच्या ओळींची विस्कळीत यादी नव्हे. सर्वांत रुंद ओळ म्हणजे
     * आदाता तक्ता (अ.क्र. ते रक्कम — ७ स्तंभ).
     */
    private const val COLS = 7

    private const val DOTS = "……………………………"

    fun build(info: BillInfo, out: TransferTaOutput, typeMr: String): List<List<Cell>> {
        val rows = mutableListOf<List<Cell>>()
        fun nextRow() = rows.size + 1
        fun pad(c: List<Cell>): List<Cell> =
            if (c.size >= COLS) c else c + List(COLS - c.size) { XlsxExporter.text("") }
        fun add(vararg c: Cell) { rows.add(pad(c.toList())) }
        fun blank() { rows.add(pad(listOf(XlsxExporter.text("")))) }
        fun v(s: String) = s.ifBlank { DOTS }

        /** शीर्षभागातील दोन-स्तंभी जोडी, मूळ प्रपत्राप्रमाणे. */
        fun pair(k1: String, v1: String, k2: String, v2: String) = add(
            XlsxExporter.text(k1), XlsxExporter.text(v(v1)),
            XlsxExporter.text(k2), XlsxExporter.text(v(v2)),
        )

        // ══ शीर्षक ══
        add(XlsxExporter.header("महाराष्ट्र शासन"))
        add(XlsxExporter.header(FORM_NAME))
        add(XlsxExporter.label(FORM_RULE))
        add(XlsxExporter.text("व अर्थसंकल्प प्राधिकार पत्र"), XlsxExporter.text(""),
            XlsxExporter.text("Bar Code"), XlsxExporter.text(DOTS))
        add(XlsxExporter.label("बदली प्रवास भत्ता — $typeMr"))
        blank()

        // ══ कोषागार व आहरण-संवितरण अधिकारी ══
        pair("[Treasury code]", info.treasuryCode, "[Treasury Name]", info.treasuryName)
        pair("कोषागार देयक क्र./ओळख चिन्ह क्र.", info.treasuryBillNo,
            "आ. सं. अधिकारी संकेतांक", info.ddoCode)
        pair("कोषागार प्रमाणक क्र.", info.treasuryVoucherNo,
            "आ. सं. अधिकारी पदनाम", info.ddoDesignation)
        pair("कोषागार प्रमाणक दि.", info.treasuryVoucherDate,
            "कार्यालय देयक क्र.", info.officeBillNo)
        pair("नियंत्रक अधिकारी संकेतांक", info.controllingOfficerCode,
            "दिनांक", info.billDate)
        pair("नियंत्रक अधिकारी पदनाम", info.controllingOfficerDesignation,
            "आ. सं. अधिकारी TAN क्र.", info.ddoTan)
        blank()
        add(XlsxExporter.text("अर्थसंकल्प प्राधिकार पत्र क्र."),
            XlsxExporter.text(v(info.budgetAuthorityNo)),
            XlsxExporter.text("दि. " + v(info.budgetAuthorityValidTill) + " पर्यंत वैध"))
        blank()

        // ══ लेखांकन तपशील ══
        add(XlsxExporter.label("लेखांकन तपशील"))
        add(XlsxExporter.text("योजनांतर्गत / योजनेतर [Plan / Non Plan]"),
            XlsxExporter.text(v(info.planType)))
        add(XlsxExporter.text("भारित / दत्तमत [Charged / Voted]"),
            XlsxExporter.text(v(info.chargedVoted)))
        add(XlsxExporter.text("आकस्मिक / एकत्रित निधी [Contingency / Consolidated fund]"),
            XlsxExporter.text(v(info.fundType)))
        blank()

        // ══ लेखाशिर्ष ══
        add(XlsxExporter.label("लेखाशिर्ष"))
        add(XlsxExporter.label("शिर्ष"), XlsxExporter.label("Code"), XlsxExporter.label("description"))
        listOf(
            Triple("प्रशासकीय विभाग [Admin dept.]", info.adminDeptCode, info.adminDeptDesc),
            Triple("मागणी क्र. [Demand No]", info.demandNoCode, info.demandNoDesc),
            Triple("मुख्यशिर्ष [Major Head]", info.majorHeadCode, info.majorHeadDesc),
            Triple("गौणशिर्ष [Minor Head]", info.minorHeadCode, info.minorHeadDesc),
            Triple("उपशिर्ष [Sub Head]", info.subHeadCode, info.subHeadDesc),
            Triple("तपशीलवारशिर्ष [Detail Head]", info.detailHeadCode, info.detailHeadDesc),
            Triple("उपतपशीलवार शिर्ष [Sub Detail Head]", info.subDetailHeadCode, info.subDetailHeadDesc),
            Triple("योजना संकेतांक [Scheme Code]", info.schemeCode, info.schemeDesc),
        ).forEach { (head, code, desc) ->
            add(XlsxExporter.text(head), XlsxExporter.text(v(code)), XlsxExporter.text(v(desc)))
        }
        blank()

        // ══ मागणीचा तक्ता ══
        add(XlsxExporter.text(v(info.office) + " या कार्यालयाचे " + v(info.billMonth) +
            " या महिन्याचे प्रवास भत्ता देयक."))
        blank()
        add(XlsxExporter.label("अ.क्र."), XlsxExporter.label("तपशील"), XlsxExporter.label("रक्कम रुपये"))

        val rFare = nextRow()
        add(XlsxExporter.text("१"), XlsxExporter.text("विमान/रेल्वे/आगबोट/बस भाडे"),
            XlsxExporter.rupee(out.fareSelfFamily))
        add(XlsxExporter.text("२"), XlsxExporter.text("किलोमीटर सडक भत्ता"),
            XlsxExporter.rupee(info.roadMileage))
        add(XlsxExporter.text("३"), XlsxExporter.text("साधारण दराने मागणी केलेल्या दैनिक भत्त्याची रक्कम"),
            XlsxExporter.rupee(info.daOrdinary))
        add(XlsxExporter.text("४"), XlsxExporter.text("हॉटेल वास्तव्यास मागणी केलेल्या दैनिक भत्त्याची रक्कम"),
            XlsxExporter.rupee(info.daHotel))
        add(XlsxExporter.text("५"), XlsxExporter.text(
            "मागणी केलेला विशेष दर आणि सर्वसाधारण दर यातील फरकाची रक्कम"),
            XlsxExporter.rupee(info.daSpecialDiff))

        // बदली प्रवास भत्त्याच्या स्वतंत्र बाबी — मुद्रित पाच ओळींत त्या नाहीत.
        add(XlsxExporter.text("६"),
            XlsxExporter.text("एकत्रित बदली अनुदान (CTG) — बदली प्रवास भत्ता · " + out.ctgBasisMr),
            XlsxExporter.rupee(out.ctg))
        val rPe = nextRow()
        add(XlsxExporter.text("७"),
            XlsxExporter.text("सामान वाहतूक खर्च — बदली प्रवास भत्ता (पात्रतेच्या मर्यादेत)"),
            XlsxExporter.rupee(out.personalEffectsCost))

        val grossCached = out.total + info.roadMileage + info.daOrdinary +
            info.daHotel + info.daSpecialDiff
        val rGross = nextRow()
        add(XlsxExporter.text(""), XlsxExporter.label("एकूण रक्कम"),
            XlsxExporter.formula("SUM(C$rFare:C$rPe)", grossCached.toDouble(), bold = true))
        blank()

        // ══ वजाती ══
        add(XlsxExporter.text(""), XlsxExporter.label("वजाती"), XlsxExporter.text(""))
        val rAdv = nextRow()
        add(XlsxExporter.text("१"), XlsxExporter.text("प्रवासभत्ता अग्रीम"),
            XlsxExporter.rupee(info.advanceDrawn))
        add(XlsxExporter.text("२"), XlsxExporter.text("स्थायी प्रवास भत्ता"),
            XlsxExporter.rupee(info.fixedTa))
        val rConv = nextRow()
        add(XlsxExporter.text("३"), XlsxExporter.text("वाहन भत्ता"),
            XlsxExporter.rupee(info.conveyanceAllowance))

        val deductCached = info.advanceDrawn + info.fixedTa + info.conveyanceAllowance
        val rDeduct = nextRow()
        add(XlsxExporter.text(""), XlsxExporter.label("एकूण वजातीची रक्कम"),
            XlsxExporter.formula("SUM(C$rAdv:C$rConv)", deductCached.toDouble(), bold = true))

        val net = grossCached - deductCached
        val rNet = nextRow()
        add(XlsxExporter.text(""), XlsxExporter.label("निव्वळ रक्कम"),
            XlsxExporter.formula("C$rGross-C$rDeduct", net.toDouble(), bold = true))
        add(XlsxExporter.text(""), XlsxExporter.text(
            (if (info.ceilingAmount > 0) info.ceilingAmount.toString() else DOTS) + "/- रुपयांच्या आत."))
        blank()

        // ══ अक्षरी रक्कम व प्रदानार्थ संमती ══
        add(XlsxExporter.text("एकूण मागणी रक्कम रुपये"),
            XlsxExporter.formula("C$rGross", grossCached.toDouble()),
            XlsxExporter.text("(अक्षरी) " + Mtr19Bill.amountInWords(grossCached)))
        add(XlsxExporter.text("निव्वळ रक्कम रुपये"),
            XlsxExporter.formula("C$rNet", net.toDouble()),
            XlsxExporter.text("(अक्षरी) " + Mtr19Bill.amountInWords(net) + " — प्रदानार्थ संमत."))
        add(XlsxExporter.text("प्रदानाच्या रकमा खालील तपशीलाप्रमाणे आदात्यांच्या खाती जमा करावयाच्या / " +
            "धनादेश निर्गमित करण्यात यावेत."))
        blank()

        // ══ आदाता तपशील ══
        add(XlsxExporter.label("अ.क्र."), XlsxExporter.label("नाव / पदनाम"),
            XlsxExporter.label("पॅन / टॅन क्र."), XlsxExporter.label("बँक"),
            XlsxExporter.label("शाखा"), XlsxExporter.label("खाते क्र."), XlsxExporter.label("रक्कम"))
        add(XlsxExporter.text("१"),
            XlsxExporter.text(v(info.employeeName) + " / " + v(info.designation)),
            XlsxExporter.text(v(info.payeePanTan)), XlsxExporter.text(v(info.payeeBank)),
            XlsxExporter.text(v(info.payeeBranch)), XlsxExporter.text(v(info.payeeAccountNo)),
            XlsxExporter.formula("C$rNet", net.toDouble()))
        blank()

        // ══ प्रमाणपत्रे — मूळ प्रपत्रातील अ, ब, क ══
        add(XlsxExporter.label("प्रमाणपत्रे"))
        add(XlsxExporter.text("अ) प्रमाणित करण्यात येते की, सदरची मागणी तयार करताना, मुंबई नागरी सेवा " +
            "(प्रवास भत्ता) नियम १९५९ व त्या अंतर्गत आजअखेरपर्यंत झालेल्या सुधारणा तसेच याविषयी " +
            "आजअखेरपर्यंत निर्गमित करण्यात आलेले सर्व शासन निर्णय / शासन परिपत्रकामधील लागू असलेल्या " +
            "सर्व तरतुदींची खात्री करण्यात आलेली आहे. उपरोक्त सर्व नियमांमधील विहित अटी व शर्तीचे तसेच " +
            "वित्तीय औचित्याच्या सुत्राचे पालन करुन परिगणना अचूक असल्याची खात्री केलेली आहे."))
        add(XlsxExporter.text("ब) प्रमाणित करण्यात येते की, सदरची मागणी तयार करताना आदात्याच्या बँक " +
            "खात्यांक्रमांकांचा तपशील योग्य असल्याची खात्री करण्यात आलेली असून त्याप्रमाणे प्रदान " +
            "करण्यात संमती देण्यात येत आहे."))
        add(XlsxExporter.text("क) प्रमाणित करण्यात येते की, सदरचे देयक या पुर्वी उपकोषागारे / कोषागारे / " +
            "अधिदान व लेखा कार्यालयाने पारित करुन प्रदान केले नसल्याबाबत या कार्यालयाच्या देयक " +
            "नोंदवहीवरुन तथा पारगमन नोंदवहीवरुन खात्री करण्यात आलेली आहे."))
        blank()

        // ══ संदेशवाहक ══
        add(XlsxExporter.text("श्री/श्रीमती " + v(info.messengerName) +
            " यांना सदर देयक प्रकरणी संदेशवाहक म्हणून प्राधिकृत करण्यात येत आहे. " +
            "त्यांची नमुना स्वाक्षरी पुढील प्रमाणे आहे."))
        add(XlsxExporter.text("संदेशवाहकाची स्वाक्षरी"), XlsxExporter.text(DOTS))
        blank()

        // ══ स्वाक्षऱ्या ══
        add(XlsxExporter.text("प्रदानार्थ संमत"))
        add(XlsxExporter.text("प्रतिस्वाक्षरीत :-"))
        add(XlsxExporter.text("स्वाक्षरी " + DOTS), XlsxExporter.text(""),
            XlsxExporter.text("स्वाक्षरी " + DOTS))
        add(XlsxExporter.text("नाव " + DOTS), XlsxExporter.text(""),
            XlsxExporter.text("नाव " + DOTS))
        add(XlsxExporter.text("पदनाम " + v(info.controllingOfficerDesignation)), XlsxExporter.text(""),
            XlsxExporter.text("पदनाम " + v(info.ddoDesignation)))
        add(XlsxExporter.text("नियंत्रक अधिकारी"), XlsxExporter.text(""),
            XlsxExporter.text("आहरण व संवितरण अधिकारी"))
        add(XlsxExporter.text("दिनांक " + v(info.billDate)),
            XlsxExporter.text("ठिकाण " + v(info.place)))
        blank()

        // ══ कोषागाराच्या वापरासाठी ══
        add(XlsxExporter.label("For use of Treasury / Sub Treasury / Pay & Accounts Office"))
        add(XlsxExporter.text("Pay Rs. " + DOTS + "/-"),
            XlsxExporter.text("(In words) Rupees " + DOTS))
        add(XlsxExporter.text("Pay by Transfer credit Rs. " + DOTS + "/-"),
            XlsxExporter.text("to (Scheme Code) " + v(info.schemeCode)))
        add(XlsxExporter.text("Auditor " + DOTS), XlsxExporter.text("Supervisor " + DOTS),
            XlsxExporter.text("STO/ATO/TO/APAO " + DOTS))
        add(XlsxExporter.text("Cheque/e-Payment " + DOTS), XlsxExporter.text("Date " + DOTS),
            XlsxExporter.text("Cheque/e-Payment Advise Slip " + DOTS))
        add(XlsxExporter.text("Payment Advise No. " + DOTS),
            XlsxExporter.text("Delivered on date " + DOTS))
        add(XlsxExporter.text("STO/ATO/TO/APAO " + DOTS), XlsxExporter.text("Delivery Clerk " + DOTS))
        blank()

        // ══ लेखापरीक्षा कार्यालयाच्या वापरासाठी ══
        add(XlsxExporter.label("For use of Audit office"))
        add(XlsxExporter.text("Admitted for Rs. " + DOTS + "/-"),
            XlsxExporter.text("Objected for Rs. " + DOTS + "/-"))
        add(XlsxExporter.text("Reason for objection."), XlsxExporter.text(DOTS))
        add(XlsxExporter.text("Auditor"), XlsxExporter.text("Section Officer"),
            XlsxExporter.text("Accounts Officer"))
        blank()

        // ══ अनुदान स्थिती — मूळ प्रपत्रातील उजवा-डावा रकाना ══
        add(XlsxExporter.label("अनुदान स्थिती"))
        add(XlsxExporter.text("देयकाची स्थुल रक्कम"),
            XlsxExporter.formula("C$rGross", grossCached.toDouble()),
            XlsxExporter.text("एकूण वार्षिक अनुदान"), XlsxExporter.rupee(info.annualGrant))
        add(XlsxExporter.text("वजातीची रक्कम"),
            XlsxExporter.formula("C$rDeduct", deductCached.toDouble()),
            XlsxExporter.text("हे देयक धरुन खर्ची झालेले अनुदान"),
            XlsxExporter.rupee(info.grantSpentIncludingThis))
        add(XlsxExporter.text("निव्वळ रक्कम"), XlsxExporter.formula("C$rNet", net.toDouble()),
            XlsxExporter.text("शिल्लक अनुदान"), XlsxExporter.rupee(info.grantBalance))
        blank()

        // ══ जोडपत्र — बदली तपशील ══
        add(XlsxExporter.label("सोबतचे जोडपत्र — दावेदार व बदली तपशील"))
        listOf(
            "नाव" to info.employeeName,
            "पदनाम" to info.designation,
            "वेतनस्तर / मूळ वेतन" to info.payLevel,
            "मुख्यालय" to info.headquarters,
            "बदली आदेश क्रमांक व दिनांक" to info.orderNoDate,
            "पूर्वीचे ठिकाण" to info.fromStation,
            "नवीन ठिकाण" to info.toStation,
            "कार्यमुक्त दिनांक" to info.relievedDate,
            "रुजू दिनांक" to info.joinedDate,
            "सोबतचे कुटुंब सदस्य" to info.familyMembers,
        ).forEach { (k, value) -> add(XlsxExporter.text(k), XlsxExporter.text(v(value))) }
        blank()

        // ══ टीप ══
        add(XlsxExporter.label("टीप"))
        add(XlsxExporter.text("१. रकमेच्या स्तंभातील ठळक आकडे सूत्राने मोजले जातात — कोणतीही बाब किंवा " +
            "वजाती बदलल्यास एकूण व निव्वळ रक्कम आपोआप बदलते."))
        add(XlsxExporter.text("२. अ.क्र. १ ते ५ या मूळ मुद्रित प्रपत्रातील बाबी आहेत. अ.क्र. ६ (एकत्रित बदली " +
            "अनुदान) व ७ (सामान वाहतूक खर्च) या बदली प्रवास भत्त्याच्या स्वतंत्र बाबी असून त्या " +
            "स्पष्टपणे वेगळ्या दाखवल्या आहेत."))
        add(XlsxExporter.text("३. " + TransferTa.RULE))
        add(XlsxExporter.text("४. हे देयक साहाय्यक स्वरूपाचे आहे. लेखाशिर्ष, दर व अंतिम रक्कम कार्यालयीन " +
            "अभिलेख, चालू शासन निर्णय व कोषागाराच्या सूचनेनुसार पडताळून घ्यावी. अराजपत्रित आस्थापनांसाठी " +
            "म.को.नि. २२ हा स्वतंत्र नमुना आहे."))
        return rows
    }
}
