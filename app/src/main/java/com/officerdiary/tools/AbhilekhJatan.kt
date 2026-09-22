package com.officerdiary.tools

import com.officerdiary.util.XlsxExporter
import com.officerdiary.util.XlsxExporter.Cell

/**
 * अभिलेख जतन — **महाराष्ट्र सार्वजनिक अभिलेख नियम, २००७**.
 *
 * महाराष्ट्र सार्वजनिक अभिलेख अधिनियम, २००५ (२००६ चा महा. ४) च्या कलम १७(१) अन्वये केलेले नियम;
 * पर्यटन व सांस्कृतिक कार्य विभाग, अधिसूचना क्रमांक मपुवि. २००६/प्र. क्र. १२/सां. का. २,
 * दिनांक १५ फेब्रुवारी २००८ — महाराष्ट्र शासन राजपत्र, भाग चार-ब, दि. २८ फेब्रुवारी २००८.
 *
 * नियमांना आठ विहित नमुने जोडलेले आहेत. त्यांपैकी चार नमुने **मोजदाद व याद्यांचे** आहेत —
 * म्हणजे कार्यालयाने वर्षभर ठेवलेल्या अभिलेख नोंदवहीतून ते आपोआप भरता येतात. हे साधन नेमके
 * तेच करते: नोंदवहीत फायली एकदा नोंदवल्या की नमुना १, २, ४, ६ व ७ मधील आकडे व याद्या
 * हातांनी मोजाव्या लागत नाहीत.
 *
 * उरलेले तीन (नमुना ३ — मागणी चिठ्ठी, नमुना ५ — वार्षिक अहवाल, नमुना ८ — माहिती
 * मिळण्याचा अर्ज) हे प्रसंगोपात्त भरावयाचे असल्याने विहित मायन्यासह कोरे दिले जातात.
 *
 * **इशारा:** [RecordClass] मधील जतन कालावधी (वर्षे) या नियमांतून येत नाहीत — ते प्रत्येक
 * कार्यालयाच्या *अभिलेख जतन अनुसूचीतून* (नियम ८(१)(४)) येतात. येथे दिलेले आकडे नेहमीच्या
 * कार्यालयीन नियमपुस्तिकेनुसार सर्वसाधारण आहेत आणि नोंदवहीत प्रत्येक फाईलसाठी बदलता येतात.
 * नियमांतून येणारा एकच ठाम आकडा म्हणजे **२५ वर्षे** — तो खाली नमूद केला आहे.
 */
object AbhilekhJatan {

    /** राजपत्रातील अधिसूचनेचा संदर्भ — प्रत्येक नमुन्याच्या तळाशी छापला जातो. */
    const val GAZETTE_REF =
        "महाराष्ट्र सार्वजनिक अभिलेख नियम, २००७ — अधिसूचना क्र. मपुवि. २००६/प्र. क्र. १२/सां. का. २, " +
            "दि. १५ फेब्रुवारी २००८ (राजपत्र, भाग चार-ब, दि. २८ फेब्रुवारी २००८)"

    /** बंडल केलेल्या मूळ अधिसूचनेची संचिका (assets/pdfs मधील). */
    const val PDF_ASSET = "abhilekh_jatan_niyam_2007.pdf"

    /**
     * नियम ५(१) — अभिलेख कक्षात **पंचवीस वर्षे** किंवा त्याहून अधिक काळ ठेवलेला स्थायी
     * स्वरुपाचा अभिलेख संचालक जतनासाठी स्वीकारतात.
     */
    const val TRANSFER_AGE_YEARS = 25

    /**
     * नियम ९(३) — **पंचवीस वर्षांपेक्षा जुन्या** सार्वजनिक अभिलेखांचे मूल्यमापन केल्याखेरीज
     * ते नष्ट करता येत नाहीत.
     */
    const val APPRAISAL_AGE_YEARS = 25

    /** नियम ६(२) — मागवलेला अभिलेख सहा महिन्यांपेक्षा जास्त काळ ठेवता येणार नाही. */
    const val REQUISITION_MAX_MONTHS = 6

    /** नियम ७(२) — वर्गीकृत अभिलेखांचे मूल्यमापन दर पाच वर्षांतून. */
    const val DECLASSIFY_REVIEW_YEARS = 5

    // ── देवनागरी अंक ───────────────────────────────────────────────────────────

    private const val DEV = "०१२३४५६७८९"

    /** आकडा देवनागरीत — नमुन्यांतील सर्व अंक देवनागरीतच छापले जातात. */
    fun mr(n: Int): String =
        n.toString().map { if (it in '0'..'9') DEV[it - '0'] else it }.joinToString("")

    // ── अभिलेखाचे वर्ग ─────────────────────────────────────────────────────────

    /**
     * अभिलेखाचा वर्ग व त्याचा नेहमीचा जतन कालावधी.
     *
     * `defaultRetainYears` हा कार्यालयीन नियमपुस्तिकेतील नेहमीचा कालावधी आहे, नियमांतील नाही —
     * आपल्या कार्यालयाच्या अभिलेख जतन अनुसूचीनुसार तो नोंदवहीत बदलावा.
     */
    enum class RecordClass(val labelMr: String, val defaultRetainYears: Int, val noteMr: String) {
        A("अ — कायमस्वरूपी", 0, "कायम जतन; २५ वर्षांनंतर संचालकाकडे हस्तांतरण (नियम ५)"),
        B("ब — दीर्घ मुदत", 30, "नियमपुस्तिकेनुसार साधारण ३० वर्षे"),
        C("क — मध्यम मुदत", 10, "नियमपुस्तिकेनुसार साधारण १० वर्षे"),
        D("ड — अल्पकालिक", 1, "नियमपुस्तिकेनुसार साधारण १ वर्ष"),
        ;

        /** वर्ग "अ" कधीच मुदतबाह्य होत नाही. */
        val isPermanent: Boolean get() = this == A
    }

    /**
     * वर्गीकृत अभिलेखाचा सुरक्षा दर्जा — गृह विभागाच्या विभागीय सुरक्षा अनुदेशांनुसार
     * (नियम २(ग)). नियम ७ अन्वये याचे दर पाच वर्षांनी पुनर्विलोकन करून दर्जा कमी करावा लागतो.
     */
    enum class SecurityGrade(val labelMr: String) {
        NONE("निर्बंधित नाही"),
        RESTRICTED("निर्बंधित"),
        CONFIDENTIAL("गोपनीय"),
        SECRET("गुप्त"),
        TOP_SECRET("अतिगुप्त"),
        ;

        val isClassified: Boolean get() = this != NONE
    }

    // ── नोंदवही ────────────────────────────────────────────────────────────────

    /** कार्यालयाची ओळख — प्रत्येक नमुन्याच्या मायन्यात जाते. */
    data class Office(
        val agency: String = "",
        val branch: String = "",
        val officer: String = "",
        val place: String = "",
    )

    /**
     * नोंदवहीतील एक फाईल.
     *
     * @param closedYear      फाईल निकाली काढल्याचे वर्ष — जतन कालावधी येथून मोजला जातो
     * @param retainYears     या फाईलचा जतन कालावधी (वर्ग "अ" साठी लागू नाही)
     * @param registered      नियम ९(२) अन्वये नोंद घेतली
     * @param indexed         निर्देशसूची तयार केली
     * @param reviewed        पुनर्विलोकन केले
     * @param weeded          निंदणी (weeding) केली
     */
    data class RecordFile(
        val fileNo: String,
        val subject: String,
        val branch: String = "",
        val recordClass: RecordClass = RecordClass.C,
        val grade: SecurityGrade = SecurityGrade.NONE,
        val closedYear: Int = 0,
        val retainYears: Int = recordClass.defaultRetainYears,
        val remark: String = "",
        val registered: Boolean = false,
        val indexed: Boolean = false,
        val reviewed: Boolean = false,
        val weeded: Boolean = false,
        val transferred: Boolean = false,
        val destroyed: Boolean = false,
        val destroyedYear: Int = 0,
    ) {
        /** जतन कोणत्या वर्षअखेर संपते; वर्ग "अ" साठी शून्य (कधीच नाही). */
        val retainUntilYear: Int
            get() = if (recordClass.isPermanent) 0 else closedYear + retainYears
    }

    /** नोंदवहीतून निघणारी फाईलची सद्यस्थिती. */
    enum class Status(val labelMr: String, val ruleMr: String) {
        RETAIN("जतन सुरू", ""),
        TRANSFER_DUE("संचालकाकडे हस्तांतरण देय", "नियम ५(१)"),
        APPRAISAL_DUE("मूल्यमापनाशिवाय नष्ट करता येणार नाही", "नियम ९(३)"),
        DESTROY_ELIGIBLE("नष्ट करण्यास पात्र", "नियम ९"),
        TRANSFERRED("हस्तांतरित", "नियम ५(३)"),
        DESTROYED("नष्ट केले", "नियम ९(६)"),
    }

    /** फाईलचे वय (वर्षे) — निकाली वर्षापासून. */
    fun ageOf(f: RecordFile, currentYear: Int): Int =
        if (f.closedYear <= 0) 0 else (currentYear - f.closedYear).coerceAtLeast(0)

    /**
     * फाईलची सद्यस्थिती ठरवते.
     *
     * क्रम महत्त्वाचा आहे: आधीच झालेली कार्यवाही (हस्तांतरण / नष्ट) प्रथम; नंतर वर्ग "अ" चे
     * पंचवीस वर्षांचे हस्तांतरण; नंतर जतन कालावधी संपला का; आणि सर्वात शेवटी पंचवीस
     * वर्षांपेक्षा जुन्या अभिलेखाला लागणारी मूल्यमापनाची अट.
     */
    fun statusOf(f: RecordFile, currentYear: Int): Status {
        if (f.destroyed) return Status.DESTROYED
        if (f.transferred) return Status.TRANSFERRED
        if (f.closedYear <= 0) return Status.RETAIN
        val age = ageOf(f, currentYear)
        if (f.recordClass.isPermanent) {
            return if (age >= TRANSFER_AGE_YEARS) Status.TRANSFER_DUE else Status.RETAIN
        }
        if (currentYear < f.retainUntilYear) return Status.RETAIN
        return if (age > APPRAISAL_AGE_YEARS) Status.APPRAISAL_DUE else Status.DESTROY_ELIGIBLE
    }

    /** नियम ७(२) — वर्गीकृत अभिलेख पुनर्विलोकनास पात्र आहे का (दर ५ वर्षांनी). */
    fun isDeclassifyDue(f: RecordFile, currentYear: Int): Boolean =
        f.grade.isClassified && !f.reviewed &&
            f.closedYear > 0 && ageOf(f, currentYear) >= DECLASSIFY_REVIEW_YEARS

    // ── विहित नमुने ────────────────────────────────────────────────────────────

    /** राजपत्रात जोडलेल्या आठ नमुन्यांची यादी. */
    data class FormSpec(
        val id: Int,
        val nameMr: String,
        val ruleRef: String,
        val purposeMr: String,
        /** नोंदवहीतून आपोआप भरता येतो का. */
        val auto: Boolean,
    )

    val FORMS: List<FormSpec> = listOf(
        FormSpec(1, "नमुना - एक", "नियम ५(२)",
            "मूल्यांकनासाठी प्रलंबित असलेल्या कायमस्वरुपी अभिलेखांचा तपशील", auto = true),
        FormSpec(2, "नमुना - दोन", "नियम ५(३)",
            "हस्तांतरण सूची — संचालकाकडे जमा करावयाच्या अभिलेखांची (तीन प्रतीत)", auto = true),
        FormSpec(3, "नमुना - ३", "नियम ६(१)",
            "संचालकाकडे जमा केलेला अभिलेख परत मागविण्याची मागणी चिठ्ठी", auto = false),
        FormSpec(4, "नमुना - ४", "नियम ७(५)",
            "वर्गीकृत अभिलेखाच्या नियतकालीक पुनर्विलोकनाचे सहामाही विवरण", auto = true),
        FormSpec(5, "नमुना - ५", "नियम ८(१)",
            "पुराभिलेख संचालकांना सादर करावयाचा वार्षिक अहवाल", auto = false),
        FormSpec(6, "नमुना - ६", "नियम ९(३)",
            "या वर्षात नष्ट केलेल्या अभिलेखाचा तपशील", auto = true),
        FormSpec(7, "नमुना - ७", "नियम ९(४)",
            "नोंदणी, निर्देशसूची, पुनर्विलोकन व निंदणीबाबतचा सहामाही अहवाल", auto = true),
        FormSpec(8, "नमुना - ८", "नियम १०(२) व ११(१)(एक)",
            "खाजगी व सार्वजनिक अभिलेखातून माहिती मिळविण्याच्या परवानगीसाठी अर्ज", auto = false),
    )

    // ── वार्षिक कालदर्शिका ─────────────────────────────────────────────────────

    /** नियमांनी घालून दिलेली मुदत. */
    data class Deadline(val whenMr: String, val ruleRef: String, val actionMr: String, val formId: Int?)

    /** नियमांतील सर्व मुदती — वर्षभराच्या क्रमाने. */
    val CALENDAR: List<Deadline> = listOf(
        Deadline("जानेवारी — दरवर्षी", "नियम ९(२)",
            "अभिलेख जतन अनुसूचीनुसार व ज्या फायलींवरील कार्यवाही पूर्ण झाली आहे अशा फायली " +
                "विचारात घेऊन त्यांची नोंद घेणे (अभिलेख अधिकाऱ्याशी विचारविनिमय करून)", null),
        Deadline("३१ जानेवारीपूर्वी — दरवर्षी", "नियम ५(२)",
            "वर्षभरातील मूल्यमापनासाठी पात्र स्थायी स्वरुपाच्या सर्व सार्वजनिक अभिलेखांच्या " +
                "तपशीलाची सूचना संचालकाला देणे", 1),
        Deadline("मार्च — दरवर्षी", "नियम ८(१)",
            "मागील वर्षाचा वार्षिक अहवाल पुराभिलेख संचालकाला सादर करणे", 5),
        Deadline("जून — शेवटचा आठवडा", "नियम ७(५)",
            "वर्गीकृत सार्वजनिक अभिलेखाचे मूल्यमापन व दर्जा कमी करण्याबाबतचे सहामाही विवरण " +
                "संचालकाला सादर करणे", 4),
        Deadline("डिसेंबर — शेवटचा आठवडा", "नियम ७(५)",
            "वर्गीकृत सार्वजनिक अभिलेखाचे मूल्यमापन व दर्जा कमी करण्याबाबतचे सहामाही विवरण " +
                "संचालकाला सादर करणे", 4),
        Deadline("सहामाही", "नियम ९(४)",
            "अभिलेखाची नोंदणी, निर्देशसूची, पुनर्विलोकन व निंदण याबाबतचा सहामाही अहवाल " +
                "संचालकाला सादर करणे", 7),
        Deadline("दर ५ वर्षांतून", "नियम ७(२)",
            "प्राधिकृत अधिकाऱ्याने वर्गीकृत सार्वजनिक अभिलेखांचे मूल्यमापन करणे " +
                "(दर्जा कमी करण्यासाठी)", null),
        Deadline("मागणीपासून ६ महिन्यांच्या आत", "नियम ६(२)",
            "मागवलेला सार्वजनिक अभिलेख संचालकाला परत करणे — सहा महिन्यांपेक्षा जास्त काळ " +
                "ठेवता येणार नाही", 3),
    )

    /** नियमांचा सारांश — साधनातील "नियम" पानासाठी. */
    data class RuleNote(val no: String, val titleMr: String, val textMr: String)

    val RULE_NOTES: List<RuleNote> = listOf(
        RuleNote("३", "अभिलेख अधिकाऱ्याचे नामनिर्देशन",
            "अभिलेख निर्मिती अभिकरण, कक्ष अधिकाऱ्याच्या दर्जापेक्षा किंवा श्रेणीपेक्षा कमी दर्जा " +
                "नसलेल्या आपल्या एका अधिकाऱ्याचे अभिलेख अधिकारी म्हणून नामनिर्देशन करील; " +
                "अशा आदेशाची एक प्रत संचालकाला पाठविण्यात येईल."),
        RuleNote("४", "कायम ठेवावयाच्या फाईलीचे परिरक्षण",
            "अभिलेख अधिकारी कायम ठेवावयाची फाईल योग्य प्रकारे ठेवण्यासाठी व तिचे परिरक्षण " +
                "करण्यासाठी जबाबदार असेल; संचालकास आवश्यक वाटेल त्या वेळी तो अभिलेख " +
                "तपासणीसाठी सादर करील."),
        RuleNote("५", "स्थायी स्वरुपाचा अभिलेख स्वीकारणे",
            "अभिलेख कक्षात पंचवीस किंवा त्याहून अधिक वर्षे ठेवलेला स्थायी स्वरुपाचा अभिलेख " +
                "संचालक जतनासाठी स्वीकारील. अभिलेख अधिकारी दरवर्षी ३१ जानेवारीपूर्वी नमुना-१ " +
                "मध्ये सूचना देईल आणि मूल्यनानंतर नमुना-२ मध्ये तीन प्रतींत हस्तांतरण सूची " +
                "तयार करील. पंचवीस वर्षांपेक्षा जास्त काळ अभिलेख ठेवायचा असल्यास त्याची कारणे " +
                "लेखी नमूद करून संचालकाला कळवावी लागतील."),
        RuleNote("६", "सार्वजनिक अभिलेख काढून घेणे",
            "जमा केलेला अभिलेख कार्यालयीन प्रयोजनासाठी आवश्यक असल्यास अभिलेख अधिकारी नमुना-३ " +
                "मध्ये स्वाक्षरी व शिक्का असलेली मागणी चिठ्ठी पाठवील. प्रयोजन साध्य होताच " +
                "अभिलेख परत करण्यात येईल; तो सहा महिन्यांपेक्षा जास्त काळ ठेवता येणार नाही."),
        RuleNote("७", "वर्गीकृत अभिलेखाचा दर्जा कमी करणे",
            "अवर सचिवाच्या दर्जापेक्षा कमी दर्जा नसलेला प्राधिकृत अधिकारी दर पाच वर्षांतून " +
                "वर्गीकृत अभिलेखांचे मूल्यमापन करील. दर्जा कमी केल्यानंतर तो अभिलेख स्थायी " +
                "स्वरुपाचा घोषित केल्यास संचालकाकडे जमा करण्यात येईल. जून व डिसेंबरच्या " +
                "शेवटच्या आठवड्यात नमुना-४ मध्ये सहामाही विवरण सादर करावे."),
        RuleNote("८", "वार्षिक अहवाल सादर करणे",
            "नामनिर्देशित अभिलेख अधिकारी प्रत्येक वर्षी नमुना-५ मध्ये वार्षिक अहवाल पुढील " +
                "वर्षाच्या मार्च महिन्यात संचालकाला सादर करील."),
        RuleNote("९", "सार्वजनिक अभिलेख नष्ट करणे",
            "नोंद घेतल्याखेरीज व पुनर्विलोकन केल्याशिवाय कोणताही सार्वजनिक अभिलेख नष्ट करता " +
                "येणार नाही. पंचवीस वर्षांपेक्षा जुन्या अभिलेखांचे मूल्यमापन केल्याखेरीज ते नष्ट " +
                "करता येणार नाहीत. नष्ट करावयाच्या अभिलेखांची नमुना-६ मध्ये सूची तयार करून ती " +
                "कायम जतन करण्यात येईल. अभिलेख, अभिलेख अधिकाऱ्याच्या उपस्थितीत जाळून किंवा " +
                "बारीक तुकडे करून नष्ट करण्यात येतील."),
        RuleNote("१०-११", "अभिलेख पाहण्यासाठी खुले असणे",
            "संशोधन शिष्यवृत्तीधारकास व माहिती मिळविण्यास इच्छुक व्यक्तीस नमुना-८ मध्ये " +
                "संचालकाकडे परवानगीसाठी अर्ज करावा लागेल. लोकहितास्तव व कारणे लेखी नमूद करून " +
                "संचालक अशी परवानगी नाकारू शकतील. सूक्ष्मचित्रीकरण (मायक्रोफिल्म) उपलब्ध असेल " +
                "तेव्हा मूळ अभिलेख पुरविण्यात येणार नाही."),
    )

    // ── Excel — सामाईक रचना ────────────────────────────────────────────────────

    /**
     * सर्वांत रुंद नमुना (नमुना-७) सहा स्तंभांचा आहे. प्रत्येक ओळ याच रुंदीची केल्याने Excel
     * मध्ये पत्रक सलग स्तंभांचे प्रपत्र दिसते — वेगवेगळ्या रुंदीच्या ओळींची विस्कळीत यादी नव्हे.
     */
    private const val COLS = 6

    private fun pad(cells: List<Cell>): List<Cell> =
        if (cells.size >= COLS) cells else cells + List(COLS - cells.size) { XlsxExporter.text("") }

    private class Sheet {
        val rows = mutableListOf<List<Cell>>()
        fun add(vararg c: Cell) { rows.add(pad(c.toList())) }
        fun blank() { rows.add(pad(listOf(XlsxExporter.text("")))) }
        fun title(t: String, ruleRef: String, caption: String) {
            add(XlsxExporter.label(t))
            add(XlsxExporter.text("[ $ruleRef पहा ]"))
            if (caption.isNotBlank()) add(XlsxExporter.text(caption))
            blank()
        }
        fun office(o: Office, showBranch: Boolean = true) {
            add(XlsxExporter.text("अभिलेख निर्मिती अभिकरणाचे नाव"), XlsxExporter.text(o.agency))
            if (showBranch) add(XlsxExporter.text("शाखा / उपविभागाचे नांव"), XlsxExporter.text(o.branch))
            add(XlsxExporter.text("अभिलेख अधिकाऱ्याचे नाव"), XlsxExporter.text(o.officer))
            blank()
        }
        fun footer() {
            blank(); blank()
            add(XlsxExporter.text(""), XlsxExporter.text(""), XlsxExporter.text(""),
                XlsxExporter.text(""), XlsxExporter.text("अभिलेख अधिकाऱ्याची सही व मुद्रा (शिक्का)"))
            blank()
            add(XlsxExporter.text(GAZETTE_REF))
        }
    }

    private fun serialCol(i: Int) = XlsxExporter.text(mr(i))

    /** स्तंभ क्रमांकांची ओळ — राजपत्रातील नमुन्यांप्रमाणे (१) (२) (३) … */
    private fun numberRow(n: Int): List<Cell> =
        pad((1..n).map { XlsxExporter.text("(${mr(it)})") })

    // ── नमुना - एक : मूल्यांकनासाठी प्रलंबित कायमस्वरुपी अभिलेख ─────────────────

    /**
     * नियम ५(२). राजपत्रातील पाच स्तंभ *मोजदादीचे* आहेत — म्हणून नोंदवहीतून थेट मोजले जातात.
     *
     * @param transferredThisYear अहवाल कालावधीत अभिलेख कक्षात हस्तांतरित झालेल्या फायली
     */
    fun namuna1(office: Office, files: List<RecordFile>, year: Int): List<List<Cell>> {
        val s = Sheet()
        s.title("नमुना - एक", "नियम ५ (२)",
            "वर्ष ${mr(year)} मध्ये मूल्यांकनासाठी प्रलंबित असलेल्या कायमस्वरुपी अभिलेखांचा तपशील")
        s.office(office)

        val ab = files.filter { it.recordClass == RecordClass.A || it.recordClass == RecordClass.B }
        val inRoom = ab.count { !it.destroyed }
        val transferredThisYear = ab.count { it.transferred }
        val sentDown = ab.count { statusOf(it, year) == Status.TRANSFER_DUE }
        val pending = inRoom - transferredThisYear

        s.add(
            XlsxExporter.header("अभिलेख निर्मिती अभिकरणाच्या अभिलेख कक्षातील \"अ\" व \"ब\" वर्गातील फायलींची एकूण संख्या"),
            XlsxExporter.header("अहवालाधीन कालावधी दरम्यान विभागांनी अभिलेख कक्षात हस्तांतरित केलेल्या \"अ\" व \"ब\" वर्गातील फायलींची एकूण संख्या"),
            XlsxExporter.header("स्तंभ (१) व (२) खाली पाठवण्यात आलेल्या फायलींची एकूण संख्या"),
            XlsxExporter.header("मूल्यांकनासाठी प्रलंबित असलेल्या फायलींची एकूण संख्या"),
            XlsxExporter.header("शेरा असल्यास"),
        )
        s.rows.add(numberRow(5))
        s.add(
            XlsxExporter.text(mr(inRoom)),
            XlsxExporter.text(mr(transferredThisYear)),
            XlsxExporter.text(mr(sentDown)),
            XlsxExporter.text(mr(pending.coerceAtLeast(0))),
            XlsxExporter.text(""),
        )
        s.footer()
        return s.rows
    }

    // ── नमुना - दोन : हस्तांतरण सूची ────────────────────────────────────────────

    /**
     * नियम ५(३). संचालकाकडे जमा करावयाच्या अभिलेखांची सूची — नोंदवहीतील
     * [Status.TRANSFER_DUE] व आधीच हस्तांतरित फायली आपोआप भरल्या जातात.
     */
    fun namuna2(office: Office, files: List<RecordFile>, year: Int): List<List<Cell>> {
        val s = Sheet()
        s.title("नमुना - दोन", "नियम ५ (३)", "हस्तांतरण सूची")
        s.add(XlsxExporter.text("अभिलेख निर्मिती अभिकरणाचे नाव, जसे,"))
        s.add(XlsxExporter.text("मंत्रालय / मंत्रालयाचा विभाग व"), XlsxExporter.text(office.agency))
        s.add(XlsxExporter.text("स्थानिक प्राधिकरणाचे कार्यालय / वैधानिक मंडळ /"))
        s.add(XlsxExporter.text("निकाय / आयोग / समिती इत्यादी:"))
        s.add(XlsxExporter.text("शाखा / उपविभागाचे नांव"), XlsxExporter.text(office.branch))
        s.add(XlsxExporter.text("वर्ष"), XlsxExporter.text(mr(year)))
        s.blank()

        s.add(
            XlsxExporter.header("अनुक्रमांक"), XlsxExporter.header("फाईल क्र."),
            XlsxExporter.header("फायलीचा विषय"), XlsxExporter.header("शेरा असल्यास"),
        )
        s.rows.add(numberRow(4))

        val list = files.filter { it.transferred || statusOf(it, year) == Status.TRANSFER_DUE }
        if (list.isEmpty()) {
            s.add(XlsxExporter.text(""), XlsxExporter.text(""),
                XlsxExporter.text("— हस्तांतरणास पात्र अभिलेख नाही —"), XlsxExporter.text(""))
        } else {
            list.forEachIndexed { i, f ->
                s.add(serialCol(i + 1), XlsxExporter.text(f.fileNo),
                    XlsxExporter.text(f.subject), XlsxExporter.text(f.remark))
            }
        }
        s.blank()
        s.add(XlsxExporter.text("एकूण फायली"), XlsxExporter.text(mr(list.size)))
        s.add(XlsxExporter.text("सूचना: ही सूची तीन प्रतींत तयार करावी — नियम ५(३)."))
        s.footer()
        return s.rows
    }

    // ── नमुना - ३ : मागणी चिठ्ठी ───────────────────────────────────────────────

    /** नियम ६(१). प्रसंगोपात्त भरावयाचे असल्याने विहित मायन्यासह कोरे. */
    fun namuna3(office: Office, fileNo: String = "", purpose: String = ""): List<List<Cell>> {
        val s = Sheet()
        s.title("नमुना - ३", "नियम ६ (१)", "")
        s.add(XlsxExporter.text("अभिलेख निर्मिती अभिकरणाचे, म्हणजे मंत्रालयीन विभागाचे"))
        s.add(XlsxExporter.text("आणि स्थानिक प्राधिकरण / सांविधिक मंडळ / महामंडळ /"))
        s.add(XlsxExporter.text("आयोग किंवा समिती, इत्यादी यांच्या कार्यालयाचे नाव"),
            XlsxExporter.text(office.agency))
        s.blank()
        s.add(XlsxExporter.text("अभिलेख अधिकाऱ्याचे नाव व तपशील"), XlsxExporter.text(office.officer))
        s.add(XlsxExporter.text("मागितलेल्या अभिलेखाचा तपशील किंवा फाईल क्रमांक"),
            XlsxExporter.text(fileNo))
        s.add(XlsxExporter.text("ज्यासाठी अभिलेख / फाईल हवी आहे ते प्रयोजन"),
            XlsxExporter.text(purpose))
        s.blank()
        s.add(XlsxExporter.text(
            "अभिलेख अधिकाऱ्याचे वचनपत्र — मी, श्री./श्रीमती ……………………………………………… " +
                "याद्वारे घोषित करतो / करते की, मागणी केलेला अभिलेख किंवा फाईल, नियम ६ च्या " +
                "पोट-नियम (२) अन्वये आवश्यक असल्याप्रमाणे सहा महिने संपण्यापूर्वी संचालकाला " +
                "परत करण्यात येईल."))
        s.blank()
        s.add(XlsxExporter.text("दिनांक :"), XlsxExporter.text(""))
        s.add(XlsxExporter.text("ठिकाण :"), XlsxExporter.text(office.place))
        s.blank(); s.blank()
        s.add(XlsxExporter.text(""), XlsxExporter.text(""), XlsxExporter.text(""),
            XlsxExporter.text(""), XlsxExporter.text("अभिलेख अधिकाऱ्याची सही व मोहोर / मुद्रा"))
        s.blank()
        s.add(XlsxExporter.text(GAZETTE_REF))
        return s.rows
    }

    // ── नमुना - ४ : वर्गीकृत अभिलेख पुनर्विलोकन सहामाही विवरण ───────────────────

    /** नियम ७(५). तिन्ही आकडे नोंदवहीतील सुरक्षा दर्जावरून मोजले जातात. */
    fun namuna4(office: Office, files: List<RecordFile>, year: Int, halfMr: String): List<List<Cell>> {
        val s = Sheet()
        s.title("नमुना - ४", "नियम ७ (५)",
            "वर्गीकृत अभिलेखाच्या नियतकालीक पुनर्विलोकनाचे सहामाही विवरण — $halfMr ${mr(year)}")
        s.office(office)

        val classified = files.filter { it.grade.isClassified && !it.destroyed }
        val eligible = classified.count { isDeclassifyDue(it, year) || it.reviewed }
        val reviewed = classified.count { it.reviewed }

        s.add(
            XlsxExporter.header("सध्या विभाग / कार्यालय / मंडळ / संस्थेत पडून असलेल्या वर्गीकृत अभिलेखांची एकूण संख्या"),
            XlsxExporter.header("पुनर्विलोकनासाठी पात्र असलेल्या वर्गीकृत अभिलेखांची संख्या"),
            XlsxExporter.header("अहवाल कालावधीत पुनर्विलोकन केलेल्या व दर्जा कमी केलेल्या फाईलींची संख्या"),
            XlsxExporter.header("शेरा, असल्यास"),
        )
        s.rows.add(numberRow(4))
        s.add(
            XlsxExporter.text(mr(classified.size)),
            XlsxExporter.text(mr(eligible)),
            XlsxExporter.text(mr(reviewed)),
            XlsxExporter.text(""),
        )
        s.blank()
        s.add(XlsxExporter.text("सुरक्षा दर्जानिहाय तपशील"))
        SecurityGrade.entries.filter { it.isClassified }.forEach { g ->
            s.add(XlsxExporter.text(g.labelMr),
                XlsxExporter.text(mr(classified.count { it.grade == g })))
        }
        s.footer()
        return s.rows
    }

    // ── नमुना - ५ : वार्षिक अहवाल ──────────────────────────────────────────────

    /**
     * नियम ८(१). हा प्रश्नावलीवजा अहवाल आहे — प्रश्न राजपत्राप्रमाणे जसेच्या तसे, उत्तराचा
     * रकाना कोरा. जिथे नोंदवहीतून आकडा मिळतो तिथे तो *सूचक* म्हणून दिला आहे.
     */
    fun namuna5(office: Office, files: List<RecordFile>, year: Int): List<List<Cell>> {
        val s = Sheet()
        s.title("नमुना - ५", "नियम ८ (१)",
            "पुराभिलेख संचालक, महाराष्ट्र शासन यांना वार्षिक अहवाल सादर करण्यासाठीचा नमुना — " +
                "वर्ष ${mr(year)}")
        s.office(office)

        fun q(no: String, text: String, hint: String = "") {
            s.add(XlsxExporter.text(no), XlsxExporter.text(text), XlsxExporter.text(hint))
        }
        fun head(t: String) { s.blank(); s.add(XlsxExporter.label(t)) }

        head("१. (क) व्यवस्थाबद्ध विभागीय अभिलेख कक्षाची उभारणी करणे")
        q("", "आपल्या विभाग / कार्यालय / मंडळ / संस्थेने व्यवस्थाबद्ध अभिलेख कक्षाची उभारणी केली आहे काय? केली असल्यास, ती जागा पुरेशी आहे काय?")

        head("(ख) अभिलेख अधिकाऱ्यांचे नामनिर्देशन")
        q("", "आपल्या विभाग / कार्यालय / मंडळ / संस्थेने विभागीय अभिलेख अधिकारी म्हणून एखाद्या अधिकाऱ्यास नामनिर्देशित केले आहे काय? केले नसल्यास, त्याची कारणे?",
            if (office.officer.isNotBlank()) "नामनिर्देशित: ${office.officer}" else "")

        head("(ग) अभिलेख अधिकारी आणि कर्मचारी यांचे प्रशिक्षण")
        q("(एक)", "विभागीय अभिलेख अधिकाऱ्याने अभिलेख व्यवस्थापनाचे प्रशिक्षण घेतले आहे काय?")
        q("(दोन)", "विभागीय अभिलेख कक्षात काम करणाऱ्या कनिष्ठ कर्मचाऱ्यांना अभिलेख व्यवस्थापनाच्या विविध पैलूंचे प्रशिक्षण दिले आहे काय?")
        q("(तीन)", "नसल्यास, पुराभिलेख विभागात असलेल्या प्रशिक्षणाच्या सुविधा मिळविण्याचा तुमचा मानस आहे का?")

        head("(घ) पुराभिलेख विभागातील निम प्रचलित (निम वापरातील) अभिलेखांसाठी जागा वाटून देणे")
        q("(एक)", "मुंबई येथील पुराभिलेख विभाग आणि पुणे, कोल्हापूर, औरंगाबाद व नागपूर येथील प्रादेशिक कार्यालयातील अभिलेखकेंद्रे येथील जागा वाटून देण्यास तुमच्या संघटनेची तयारी आहे काय?")
        q("(दोन)", "असल्यास, कृपया हस्तांतरित करावयाच्या प्रस्तावित अभिलेखाचे प्रमाण नमूद करावे.")

        head("२. निम प्रचलित अभिलेखाची नियतकालिक नोंदणी, पुनर्विलोकन व निंदणी करणे")
        q("(एक)", "अल्पकालिक (कच्च्या) अभिलेखाची नोंदणी, पुनर्विलोकन आणि निंदणी करण्यासाठी तुमच्या विभाग / कार्यालय / मंडळ / समितीने उपाय योजले आहेत काय?")
        q("(दोन)", "अहवाल कालावधीत नोंदणी केलेल्या, पुनर्विलोकन केलेल्या आणि निंदणी केलेल्या अभिलेखांची एकूण संख्या नमूद करावी.",
            "नोंदवहीनुसार — नोंदणी ${mr(files.count { it.registered })}, " +
                "पुनर्विलोकन ${mr(files.count { it.reviewed })}, निंदणी ${mr(files.count { it.weeded })}")

        head("३. अप्रचलित (वापरात नसलेल्या) अभिलेखांचे मूल्यमापन")
        q("(एक)", "तुमच्या विभाग / कार्यालय / मंडळ / समितीने पुराभिलेख विभागाशी विचारविनिमय करून अप्रचलित अभिलेखाच्या मुल्यांकनाची कार्यवाही सुरू केली आहे काय?")
        q("(दोन)", "मुल्यांकनाच्या प्रतीक्षेत असलेल्या अभिलेखाचे एकूण प्रमाण नमूद करावे.",
            "नोंदवहीनुसार " + mr(files.count { statusOf(it, year) == Status.APPRAISAL_DUE }))

        head("४. अभिलेख जतन करण्याच्या सूचीचे संकलन किंवा पुनरिक्षण")
        q("(एक)", "तुमच्या विभाग / कार्यालय / मंडळ / समितीने पुराभिलेख विभागाशी विचारविनिमय करून मूळ कार्यविषयक अभिलेख जतन अनुसूचीचे संकलन केले आहे काय? केले नसल्यास, ते करण्यासाठी तुम्ही काय कार्यवाही करणार आहात?")
        q("(दोन)", "तुमच्या विभाग / कार्यालय / मंडळ / समितीने पाच वर्षे पूर्ण झाल्यानंतर वरील अनुसूची सुधारणा करण्यासाठी उपाय योजले आहेत काय?")

        head("५. वर्गीकृत अभिलेखांचा नियतकालिक आढावा")
        q("(एक)", "तुमच्या विभाग / कार्यालय / मंडळ / समितीने अहवाल कालावधीत वर्गीकृत अभिलेखाचे निर्वगीकरण केले आहे काय?",
            "नोंदवहीनुसार वर्गीकृत " + mr(files.count { it.grade.isClassified }))
        q("(दोन)", "केले नसल्यास, त्याबद्दल कारणे नमूद करावीत?")

        head("६. अभिलेखाच्या वार्षिक निर्देशसूचीचे संकलन")
        q("(एक)", "तुमच्या विभाग / कार्यालय / मंडळ / समितीने वार्षिक निर्देशसूच्यांचे संकलन केले आहे काय?",
            "नोंदवहीनुसार निर्देशसूची " + mr(files.count { it.indexed }))
        q("(दोन)", "मालिकांच्या नावासह वर्षे नमूद करावीत.")

        head("७. संघटनात्मक इतिहासाचे संकलन")
        q("", "तुमच्या विभाग / कार्यालय / मंडळ / समितीने त्यांच्या निर्मिती दिनांकाबरोबरच आपली विविध कार्ये तसेच संघटनात्मक इतिहासाचे संकलन केले आहे काय? केले असल्यास, त्याबाबतची एक प्रत पुराभिलेख विभागाला पाठवावी.")

        head("८. मृत निकायांचा अभिलेख")
        q("(एक)", "तुमच्या विभाग / कार्यालय / मंडळ / समितीकडे मृत निकायांचा अभिलेख आहे काय? तपशील द्यावा.")
        q("(दोन)", "असल्यास, तो पुराभिलेख विभागाकडे हस्तांतरित करण्यासाठी तुम्ही कोणती कार्यवाही केली आहे?")

        s.footer()
        return s.rows
    }

    // ── नमुना - ६ : नष्ट केलेल्या अभिलेखाचा तपशील ───────────────────────────────

    /**
     * नियम ९(३). ही सूची **कायम जतन** करावयाची असते (नियम ९(४)) — म्हणून तिच्यावर तसा
     * शेरा छापला जातो.
     */
    fun namuna6(office: Office, files: List<RecordFile>, year: Int): List<List<Cell>> {
        val s = Sheet()
        s.title("नमुना - ६", "नियम ९ (३)",
            "${mr(year)} या वर्षात नष्ट केलेल्या अभिलेखाचा तपशील")
        s.office(office)

        s.add(
            XlsxExporter.header("अनुक्रमांक"), XlsxExporter.header("फाईल क्रमांक"),
            XlsxExporter.header("फाईलीचा विषय"), XlsxExporter.header("शेरा असल्यास"),
        )
        s.rows.add(numberRow(4))

        val list = files.filter { it.destroyed && (it.destroyedYear == 0 || it.destroyedYear == year) }
        if (list.isEmpty()) {
            s.add(XlsxExporter.text(""), XlsxExporter.text(""),
                XlsxExporter.text("— या वर्षात कोणताही अभिलेख नष्ट केलेला नाही —"), XlsxExporter.text(""))
        } else {
            list.forEachIndexed { i, f ->
                s.add(serialCol(i + 1), XlsxExporter.text(f.fileNo),
                    XlsxExporter.text(f.subject), XlsxExporter.text(f.remark))
            }
        }
        s.blank()
        s.add(XlsxExporter.text("एकूण नष्ट केलेल्या फायली"), XlsxExporter.text(mr(list.size)))
        s.add(XlsxExporter.text(
            "टीप: ही सूची भविष्यात संदर्भासाठी वापरता यावी याकरिता **कायम जतन** करण्यात येईल " +
                "— नियम ९(४). अभिलेख, अभिलेख अधिकाऱ्याच्या उपस्थितीत जाळून किंवा बारीक तुकडे " +
                "करून नष्ट करण्यात येतील — नियम ९(६)."))
        s.footer()
        return s.rows
    }

    // ── नमुना - ७ : सहामाही अहवाल ──────────────────────────────────────────────

    /** नियम ९(४). चारही आकडे नोंदवहीतील खुणांवरून मोजले जातात. */
    fun namuna7(office: Office, files: List<RecordFile>, periodEndMr: String): List<List<Cell>> {
        val s = Sheet()
        s.title("नमुना - ७", "नियम ९ (४)",
            "$periodEndMr रोजी संपणाऱ्या सहामाही कालावधीत अभिलेखाची नोंदणी करणे, निर्देशसूची करणे, " +
                "पुनर्विलोकन करणे आणि अभिलेखाचे निंदण करणे याबाबतचा सहामाही अहवाल")
        s.office(office)

        s.add(
            XlsxExporter.header("अनुक्रमांक"),
            XlsxExporter.header("नोंदणी केलेल्या फाईलींची एकूण संख्या"),
            XlsxExporter.header("निर्देशसूची केलेल्या फाईलींची एकूण संख्या"),
            XlsxExporter.header("पुनर्विलोकन केलेल्या फाईलींची एकूण संख्या"),
            XlsxExporter.header("निंदणी केलेल्या फाईलींची एकूण संख्या"),
            XlsxExporter.header("शेरा असल्यास"),
        )
        s.rows.add(numberRow(6))
        s.add(
            serialCol(1),
            XlsxExporter.text(mr(files.count { it.registered })),
            XlsxExporter.text(mr(files.count { it.indexed })),
            XlsxExporter.text(mr(files.count { it.reviewed })),
            XlsxExporter.text(mr(files.count { it.weeded })),
            XlsxExporter.text(""),
        )
        s.footer()
        return s.rows
    }

    // ── नमुना - ८ : माहिती मिळण्याच्या परवानगीसाठी अर्ज ─────────────────────────

    /** नियम १०(२) व ११(१)(एक). अर्जदाराने भरावयाचा असल्याने कोरा. */
    fun namuna8(): List<List<Cell>> {
        val s = Sheet()
        s.title("नमुना - ८", "नियम १० (२) व नियम ११ (१) (एक)",
            "खाजगी व सार्वजनिक अभिलेखातून माहिती मिळविण्याच्या परवानगीसाठी अर्जांचा नमुना")
        s.add(XlsxExporter.text("प्रति,"))
        s.add(XlsxExporter.text("संचालक, पुराभिलेख विभाग, महाराष्ट्र शासन,"))
        s.add(XlsxExporter.text("एलफिन्स्टन महाविद्यालय इमारत, महात्मा गांधी मार्ग, मुंबई ४०० ०३२."))
        s.blank()
        s.add(XlsxExporter.text("महोदय,"))
        s.add(XlsxExporter.text(
            "मी याद्वारे, पुराभिलेख विभाग, महाराष्ट्र शासन यांच्या संशोधन कक्षातील अभिलेखामधून " +
                "माहिती मिळविण्यासाठी एक संशोधन अध्येता म्हणून नावनोंदणी करण्यासाठी अर्ज करीत आहे. " +
                "मी, अमलात असलेल्या नियमांचे आणि शर्तींचे अनुपालन करण्यास संमती देत असून महाराष्ट्र " +
                "शासनाच्या पुराभिलेख विभागातून माहिती मिळविण्यात आलेल्या साहित्यावर आधारित असलेल्या " +
                "माझ्या शोधकार्याची एक प्रत जमा करण्याचे वचन देत आहे."))
        s.blank()
        listOf(
            "आडनावासह नाव : श्री./श्रीमती/कु.",
            "वडिलांचे / पतीचे नाव",
            "जन्म दिनांक",
            "अर्हता",
            "राष्ट्रीयत्व",
            "व्यवसाय",
            "संशोधनाचा विषय",
            "ज्याच्याकडे नोंदणी केली आहे त्या विद्यापीठाचे / संस्थेचे नाव",
            "जेवढ्या कालावधीसाठी प्रवेश मागितला आहे तो कालावधी",
            "सही आणि दिनांक",
            "पत्ता (एक) स्थानिक",
        ).forEachIndexed { i, label ->
            s.add(serialCol(i + 1), XlsxExporter.text(label), XlsxExporter.text(""))
        }
        s.add(XlsxExporter.text(""), XlsxExporter.text("(दोन) कायमचा"), XlsxExporter.text(""))
        s.blank()
        s.add(XlsxExporter.text(GAZETTE_REF))
        return s.rows
    }

    // ── नोंदवही — Excel ────────────────────────────────────────────────────────

    /** संपूर्ण अभिलेख नोंदवही, सद्यस्थितीसह. साधनाचा मुख्य कार्यरत तक्ता. */
    fun registerSheet(office: Office, files: List<RecordFile>, year: Int): List<List<Cell>> {
        val rows = mutableListOf<List<Cell>>()
        fun padded(vararg c: Cell) = rows.add(padTo(c.toList(), 11))

        padded(XlsxExporter.label("अभिलेख नोंदवही — ${mr(year)}"))
        padded(XlsxExporter.text("अभिलेख निर्मिती अभिकरण"), XlsxExporter.text(office.agency))
        padded(XlsxExporter.text("शाखा / उपविभाग"), XlsxExporter.text(office.branch))
        padded(XlsxExporter.text("अभिलेख अधिकारी"), XlsxExporter.text(office.officer))
        padded(XlsxExporter.text(""))

        padded(
            XlsxExporter.header("अ.क्र."), XlsxExporter.header("फाईल क्र."),
            XlsxExporter.header("फायलीचा विषय"), XlsxExporter.header("शाखा"),
            XlsxExporter.header("वर्ग"), XlsxExporter.header("सुरक्षा दर्जा"),
            XlsxExporter.header("निकाली वर्ष"), XlsxExporter.header("जतन कालावधी (वर्षे)"),
            XlsxExporter.header("जतन अंतिम वर्ष"), XlsxExporter.header("वय (वर्षे)"),
            XlsxExporter.header("सद्यस्थिती"),
        )
        files.forEachIndexed { i, f ->
            val st = statusOf(f, year)
            padded(
                XlsxExporter.text(mr(i + 1)),
                XlsxExporter.text(f.fileNo),
                XlsxExporter.text(f.subject),
                XlsxExporter.text(f.branch),
                XlsxExporter.text(f.recordClass.labelMr),
                XlsxExporter.text(f.grade.labelMr),
                XlsxExporter.text(if (f.closedYear > 0) mr(f.closedYear) else ""),
                XlsxExporter.text(if (f.recordClass.isPermanent) "—" else mr(f.retainYears)),
                XlsxExporter.text(if (f.retainUntilYear > 0) mr(f.retainUntilYear) else "—"),
                XlsxExporter.text(if (f.closedYear > 0) mr(ageOf(f, year)) else ""),
                XlsxExporter.text(
                    st.labelMr + if (st.ruleMr.isNotBlank()) " (${st.ruleMr})" else ""),
            )
        }
        rows.add(padTo(listOf(XlsxExporter.text("")), 11))
        padded(XlsxExporter.label("एकूण फायली"), XlsxExporter.text(mr(files.size)))
        Status.entries.forEach { st ->
            val n = files.count { statusOf(it, year) == st }
            if (n > 0) padded(XlsxExporter.text(st.labelMr), XlsxExporter.text(mr(n)))
        }
        rows.add(padTo(listOf(XlsxExporter.text("")), 11))
        padded(XlsxExporter.text(GAZETTE_REF))
        return rows
    }

    private fun padTo(cells: List<Cell>, n: Int): List<Cell> =
        if (cells.size >= n) cells else cells + List(n - cells.size) { XlsxExporter.text("") }

    // ── नोंदवही साठवणे ─────────────────────────────────────────────────────────

    /**
     * नोंदवही एका ओळीत साठवण्यासाठीचे सांकेतन.
     *
     * JSON न वापरण्याचे कारण: `org.json` हे android.jar मधून येते, आणि युनिट चाचण्यांमध्ये
     * ते खरे काम न करता रिकामी मूल्ये परत करते — त्यामुळे सांकेतन चाचणीच करता येत नाही.
     * विभाजक म्हणून वापरलेली नियंत्रण-अक्षरे कोणत्याही कळफलकातून टंकता येत नाहीत, त्यामुळे
     * विषयात कोणताही मजकूर आला तरी सांकेतन तुटत नाही.
     */
    private const val FS = '\u001F'   // क्षेत्र विभाजक
    private const val RS = '\u001E'   // नोंद विभाजक

    private fun clean(s: String) = s.filterNot { it == FS || it == RS }

    fun encode(files: List<RecordFile>): String = files.joinToString(RS.toString()) { f ->
        listOf(
            clean(f.fileNo), clean(f.subject), clean(f.branch),
            f.recordClass.name, f.grade.name,
            f.closedYear.toString(), f.retainYears.toString(), clean(f.remark),
            f.registered.toString(), f.indexed.toString(), f.reviewed.toString(),
            f.weeded.toString(), f.transferred.toString(), f.destroyed.toString(),
            f.destroyedYear.toString(),
        ).joinToString(FS.toString())
    }

    /** सांकेतन बिघडलेले असल्यास ती नोंद वगळली जाते — संपूर्ण नोंदवही गमावण्यापेक्षा बरे. */
    fun decode(raw: String): List<RecordFile> {
        if (raw.isBlank()) return emptyList()
        return raw.split(RS).mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val p = line.split(FS)
            if (p.size < 15) return@mapNotNull null
            runCatching {
                RecordFile(
                    fileNo = p[0], subject = p[1], branch = p[2],
                    recordClass = RecordClass.valueOf(p[3]),
                    grade = SecurityGrade.valueOf(p[4]),
                    closedYear = p[5].toIntOrNull() ?: 0,
                    retainYears = p[6].toIntOrNull() ?: 0,
                    remark = p[7],
                    registered = p[8].toBoolean(), indexed = p[9].toBoolean(),
                    reviewed = p[10].toBoolean(), weeded = p[11].toBoolean(),
                    transferred = p[12].toBoolean(), destroyed = p[13].toBoolean(),
                    destroyedYear = p[14].toIntOrNull() ?: 0,
                )
            }.getOrNull()
        }
    }

    fun encodeOffice(o: Office): String =
        listOf(clean(o.agency), clean(o.branch), clean(o.officer), clean(o.place))
            .joinToString(FS.toString())

    fun decodeOffice(raw: String): Office {
        val p = raw.split(FS)
        return Office(
            agency = p.getOrElse(0) { "" }, branch = p.getOrElse(1) { "" },
            officer = p.getOrElse(2) { "" }, place = p.getOrElse(3) { "" },
        )
    }
}
