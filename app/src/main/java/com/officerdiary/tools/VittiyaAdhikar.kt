package com.officerdiary.tools

import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * वित्तीय अधिकार — वित्तीय अधिकार नियम पुस्तिका १९७८, भाग-पहिला.
 *
 * उपविभाग एक is the मुंबई वित्तीय नियम १९५९ table, transcribed from the ruled table (pages 16-30)
 * of the CURRENT GR: शा.नि. वित्त विभाग क्र. विअप्र-२०२६/प्र.क्र.२२/विनियम, दि. ११ ऑगस्ट २०२६.
 *
 * That GR's परिच्छेद १३ reads: "यापूर्वी निर्गमित करण्यात आलेल्या वित्तीय अधिकार प्रदानांचे आदेश
 * निष्प्रभावित करुन सदर शासन निर्णय निर्गमित करण्यात येत आहे." — it therefore supersedes both the
 * दि. १७.०४.२०१५ GR and the दि. १९.०१.२०१६ ५% नैसर्गिक वाढ GR. The limits below are the revised
 * ones; they are NOT subject to any further yearly escalation. See [NaisargikVadh].
 */
data class VaAuthority(
    /** सक्षम प्राधिकारी */
    val authorityMr: String,
    /** प्रदान केलेली वित्तीय मर्यादा (दि. ११.०८.२०२६ नुसार) */
    val limitMr: String,
    /** Limit in rupees when it is a plain amount; null for "पूर्ण अधिकार". */
    val baseAmount: Long? = null,
)

data class VaRule(
    /** अ.क्र. in the उपविभाग एक table of the ११.०८.२०२६ GR */
    val srNo: String,
    /** मुंबई वित्तीय नियम १९५९ मधील नियम क्रमांक */
    val ruleNo: String,
    val titleMr: String,
    val authorities: List<VaAuthority>,
    /** दि. १७.०४.२०१५ च्या शासन निर्णयातील अनुक्रमांक (क्रमांक बदलले असल्यास संदर्भासाठी). */
    val oldSrNo: String = "",
    val noteMr: String = "",
) {
    /** ११.०८.२०२६ मुळे या नोंदीचा अनुक्रमांक बदलला आहे का. */
    val renumbered: Boolean get() = oldSrNo.isNotBlank() && oldSrNo != srNo

    /** या नोंदीस रुपयातील वित्तीय मर्यादा आहे का (पूर्ण अधिकार नाही). */
    val hasMoneyLimit: Boolean get() = authorities.any { it.baseAmount != null }
}

object VittiyaAdhikar {

    /** The operative GR. */
    const val GR_2026 = "शा.नि. वित्त विभाग क्र. विअप्र-२०२६/प्र.क्र.२२/विनियम, दि. ११ ऑगस्ट २०२६"

    /** Superseded by [GR_2026] — kept for historical / audit reference. */
    const val GR_2015 = "शा.नि. वित्त विभाग क्र. विअप्र-२०१३/प्र.क्र.३०/२०१३/विनियम, भाग-२, दि. १७ एप्रिल २०१५"
    const val GR_2016 = "शा.नि. वित्त विभाग क्र. विअप्र-२०१५/प्र.क्र.२०/२०१५/विनियम, दि. १९ जानेवारी २०१६"
    const val GR_2019 = "शा.नि. वित्त विभाग क्र. विअप्र-२०१३/प्र.क्र.३०/१३/विनियम (भाग-२), दि. २०.०९.२०१९"

    const val SUPERSESSION_NOTE =
        "दि. ११.०८.२०२६ च्या शासन निर्णयाच्या परिच्छेद १३ अन्वये यापूर्वीचे सर्व वित्तीय अधिकार " +
            "प्रदान आदेश निष्प्रभावित करण्यात आले आहेत. खालील मर्यादा या सुधारित (चालू) मर्यादा आहेत."

    private const val PURN = "पूर्ण अधिकार"
    private const val PURN_EACH = "प्रत्येक प्रकरणी पूर्ण अधिकार"
    private const val PRASHA = "प्रशासनिक विभाग"
    private const val VIBHAG = "विभाग प्रमुख"
    private const val PRADESHIK = "प्रादेशिक कार्यालय प्रमुख"
    private const val KARYALAY = "कार्यालय प्रमुख"

    /** उपविभाग एक — मुंबई वित्तीय नियम, १९५९ (दि. ११.०८.२०२६ नुसार, अ.क्र. ३ ते २८) */
    val SUBDIV_ONE: List<VaRule> = listOf(
        VaRule("३", "२", "एखाद्या अधिकाऱ्याला “कार्यालय प्रमुख” म्हणून घोषित करणे.",
            listOf(VaAuthority(PRASHA, PURN), VaAuthority(VIBHAG, PURN)), "३",
            "अधिकारी राजपत्रित व स्वतंत्र कार्यालयाचा प्रभारी असला पाहिजे; हे अधिकार वित्तीय बाबींपुरतेच मर्यादित."),
        VaRule("४", "३९(ब) टीप-४",
            "एक वर्षापेक्षा अधिक परंतु सहा वर्षांपेक्षा अधिक नाही अशा कालावधीपर्यंत प्रशासकीय कारणास्तव प्रलंबित राहिलेल्या शासकीय कर्मचाऱ्यांच्या वेतन व भत्त्यांच्या अथवा वेतनवाढीच्या थकबाकीच्या दाव्यांचे प्रदान करण्यास मंजुरी देणे.",
            listOf(VaAuthority(PRASHA, PURN), VaAuthority(VIBHAG, PURN), VaAuthority(PRADESHIK, PURN)), "४",
            "महाराष्ट्र कोषागार नियम १९६८ मधील नियम १५१ व मुंबई वित्तीय नियम १९५९ मधील नियम ३९ चे अनुपालन आवश्यक."),
        VaRule("५", "३९(ब) टीप-५",
            "सहा वर्षांपेक्षा जास्त काळ प्रशासकीय कारणास्तव प्रलंबित राहिलेल्या परंतु मुदतीच्या कायद्यानुसार कालबाह्य न झालेल्या वेतन/भत्ते/वेतनवाढ दाव्यांचे तसेच शासकीय सेवेत नसलेल्या व्यक्तीच्या दाव्यांचे प्रदान मंजूर करणे.",
            listOf(
                VaAuthority(PRASHA, PURN),
                VaAuthority(VIBHAG, "प्रत्येक प्रकरणी ₹२.०० लक्ष पर्यंत", 200_000),
                VaAuthority(PRADESHIK, "प्रत्येक प्रकरणी ₹१.२० लक्ष पर्यंत", 120_000),
                VaAuthority(KARYALAY, "प्रत्येक प्रकरणी ₹८०,०००/- पर्यंत", 80_000),
            ), "५"),
        VaRule("६", "४०",
            "शासकीय कर्मचाऱ्यांच्या दाव्यांव्यतिरिक्त शासनाकडून देय असलेल्या दाव्यांचे प्रदान करण्यास मंजुरी देणे.",
            listOf(VaAuthority(PRASHA, PURN)), "६"),
        VaRule("७", "५१",
            "रोख रक्कम/भांडार/मुद्रांक आणि इतर मालमत्ता जमा करण्याची/ताब्यात ठेवण्याची जबाबदारी सोपविलेल्या कर्मचाऱ्याकडून घ्यावी लागणारी प्रतिभूतीची रक्कम निश्चित करणे.",
            listOf(VaAuthority(PRASHA, PURN), VaAuthority(VIBHAG, PURN), VaAuthority(PRADESHIK, PURN)), "७"),
        VaRule("८", "९३",
            "विक्रीच्या प्रकरणांत लिलाव झाल्यानंतर ज्यांना मान्यता मिळालेली नाही अशा रकमांच्या परताव्यास मंजुरी देणे.",
            listOf(VaAuthority("लिलावास अंतिम मान्यता देण्यास सक्षम असलेला प्राधिकारी", PURN)), "८"),
        VaRule("९", "११४", "सरकारी इमारत किंवा बांधकाम/संरचना पाडून टाकणे.",
            listOf(
                VaAuthority(PRASHA, PURN),
                VaAuthority(VIBHAG, "₹८०.०० लाखांच्या पुस्तकी मूल्यापर्यंत", 8_000_000),
                VaAuthority(PRADESHIK, "₹४०.०० लाखांच्या पुस्तकी मूल्यापर्यंत", 4_000_000),
            ), "९",
            "संबंधित अधीक्षक अभियंता, सा.बां.वि. यांचे धोकादायक/दुरुस्तीपलीकडचे असल्याचे लेखी प्रमाणपत्र आवश्यक."),
        VaRule("१०", "११५ आणि महाराष्ट्र आकस्मिक खर्च नियम १९६५ मधील नियम १४७(क) खालील टीप-१",
            "कार्यालयासाठी जागा भाड्याने घेण्यास व भाडे प्रदान करण्यास मंजुरी देणे.",
            listOf(
                VaAuthority(PRASHA, PURN),
                VaAuthority(VIBHAG, "(अ) मुंबई, नवी मुंबई, ठाणे, पुणे, पिंपरी-चिंचवड, नागपूर, औरंगाबाद येथील प्रत्येक कार्यालयीन इमारतीसाठी प्रति महा ₹२.०० लक्ष पर्यंत", 200_000),
                VaAuthority(PRADESHIK, "(अ) वरील प्रदेशांत प्रति महा ₹१ लक्ष पर्यंत; (ब) अन्य प्रदेशांत ₹७०,०००/- पर्यंत", 100_000),
                VaAuthority(KARYALAY, "प्रत्येक कार्यालयीन इमारतीसाठी प्रति महा ₹४०,०००/- पर्यंत", 40_000),
            ), "१०",
            "सर्व रकमा सर्व करांव्यतिरिक्त आहेत."),
        VaRule("११", "१३४", "शासकीय अधिकारी/कर्मचारी यांना घर बांधणी अग्रिम मंजूर करणे.",
            listOf(VaAuthority(PRASHA, PURN), VaAuthority(VIBHAG, PURN), VaAuthority(PRADESHIK, PURN)), "११",
            "प्रशासनिक विभागाचे “निधी उपलब्धतेचे प्रमाणपत्र” आवश्यक; परिशिष्ट-२६ मधील नियम व कार्यपद्धतीचे अनुपालन आवश्यक."),
        VaRule("१२", "१३६, १३७ व १३९",
            "मोटारगाडी/जीप/स्टेशनवॅगन/मोटारसायकल/स्कूटर/मोपेड/यांत्रिकी (स्वयंचलित) २ किंवा ३ चाकी वाहन खरेदीसाठी अग्रिम मंजूर करणे.",
            listOf(VaAuthority(PRASHA, PURN), VaAuthority(VIBHAG, PURN), VaAuthority(PRADESHIK, PURN)), "१२"),
        VaRule("१३", "१३६, १३७ व १३९",
            "शासकीय अधिकारी/कर्मचाऱ्यांना संगणक/लॅपटॉप/टॅबलेट संगणक खरेदी करण्यासाठी अग्रिम मंजूर करणे.",
            listOf(VaAuthority(PRASHA, PURN), VaAuthority(VIBHAG, PURN), VaAuthority(PRADESHIK, PURN),
                VaAuthority(KARYALAY, PURN)), "१३"),
        VaRule("१४", "१३६, १३७ व १३९",
            "सायकल खरेदी करण्यासाठी शासकीय चतुर्थश्रेणी कर्मचाऱ्यांना अग्रिम मंजूर करणे.",
            listOf(VaAuthority(PRASHA, PURN), VaAuthority(VIBHAG, PURN), VaAuthority(PRADESHIK, PURN),
                VaAuthority(KARYALAY, PURN)), "१४"),
        VaRule("१५", "१४२-अ",
            "बदली झालेल्या शासकीय कर्मचाऱ्याला वेतन अग्रिम व प्रवास भत्ता अग्रिम मंजूर करणे.",
            listOf(VaAuthority(PRASHA, PURN), VaAuthority(VIBHAG, PURN), VaAuthority(PRADESHIK, PURN),
                VaAuthority(KARYALAY, PURN)), "१५"),
        VaRule("१६", "१४२ क",
            "दौऱ्यावर जाण्यासाठी राजपत्रित अधिकारी/अराजपत्रित शासकीय कर्मचाऱ्यांना प्रवास भत्ता अग्रिम मंजूर करणे.",
            listOf(VaAuthority(PRASHA, PURN), VaAuthority(VIBHAG, PURN), VaAuthority(PRADESHIK, PURN),
                VaAuthority(KARYALAY, PURN)), "१६"),
        VaRule("१७", "१४२ क",
            "मा. मंत्री महोदय व मंत्रालयीन प्रशासनिक विभागांनी मुंबई येथे आयोजित केलेल्या बैठकीसाठीचा खर्च मंजूर करणे.",
            listOf(
                VaAuthority("अशी बैठक आयोजित करणारा विभाग",
                    "प्रति अधिकारी प्रतिदिन — (अ) दक्षिण मुंबई / मुंबई शहराकरिता ₹१६,०००/- पर्यंत; (ब) मुंबई उपनगरांकरिता ₹१२,०००/- पर्यंत", 16_000),
            ), "१८"),
        VaRule("१८", "१४२ जे", "अराजपत्रित शासकीय कर्मचाऱ्यांना सण अग्रिम मंजूर करणे.",
            listOf(VaAuthority(PRASHA, PURN), VaAuthority(VIBHAG, PURN), VaAuthority(PRADESHIK, PURN),
                VaAuthority(KARYALAY, PURN)), "१९"),
        VaRule("१९", "१४२ के",
            "सेवेत असताना मृत्यू पावलेल्या शासकीय कर्मचाऱ्यांच्या कुटुंबाला अग्रिम मंजूर करणे.",
            listOf(VaAuthority("निवृत्तीवेतन मंजूर करण्यास सक्षम प्राधिकारी", PURN),
                VaAuthority(KARYALAY, PURN)), "२०"),
        VaRule("२०", "१४६",
            "भांडार सामानाच्या व जडवस्तूच्या वसूल न होणाऱ्या रकमांचे निर्लेखन करणे.",
            listOf(
                VaAuthority(PRASHA, PURN),
                VaAuthority(VIBHAG, "प्रत्येक प्रकरणी ₹४.०० लक्ष पर्यंत", 400_000),
                VaAuthority(PRADESHIK, "प्रत्येक प्रकरणी ₹२.५० लक्ष पर्यंत", 250_000),
                VaAuthority(KARYALAY, "प्रत्येक प्रकरणी ₹१.२० लक्ष पर्यंत", 120_000),
            ), "२१"),
        VaRule("२१", "१४६", "जडवस्तू संग्रहातील निरुपयोगी वस्तू निर्लेखित करणे.",
            listOf(
                VaAuthority(PRASHA, PURN),
                VaAuthority(VIBHAG, "प्रत्येक प्रकरणी ₹४.०० लक्ष पर्यंत", 400_000),
                VaAuthority(PRADESHIK, "प्रत्येक प्रकरणी ₹२.५० लक्ष पर्यंत", 250_000),
                VaAuthority(KARYALAY, "प्रत्येक प्रकरणी ₹१.२० लक्ष पर्यंत", 120_000),
            ), "२२"),
        VaRule("२२", "१४६",
            "“तपास न लागलेले” व “ए” अविलंबती अशा वर्गीकरणाची, पोलीस शिफारस करतील अशी चोरीची प्रकरणे निर्लेखित करणे.",
            listOf(
                VaAuthority(PRASHA, PURN),
                VaAuthority(VIBHAG, "प्रत्येक प्रकरणी ₹२.५० लक्ष पर्यंत", 250_000),
                VaAuthority(PRADESHIK, "प्रत्येक प्रकरणी ₹१.६० लक्ष पर्यंत", 160_000),
                VaAuthority(KARYALAY, "प्रत्येक प्रकरणी ₹८०,०००/- पर्यंत", 80_000),
            ), "२३"),
        VaRule("२३", "१४६",
            "ज्या चोरीच्या प्रकरणाचा तपास लागला असेल अशा प्रकरणांचे निर्लेखन करणे.",
            listOf(
                VaAuthority(PRASHA, PURN_EACH),
                VaAuthority(VIBHAG, "प्रत्येक प्रकरणी ₹८०,०००/- पर्यंत", 80_000),
                VaAuthority(PRADESHIK, "प्रत्येक प्रकरणी ₹४०,०००/- पर्यंत", 40_000),
                VaAuthority(KARYALAY, "प्रत्येक प्रकरणी ₹२०,०००/- पर्यंत", 20_000),
            ), "२४"),
        VaRule("२४", "१४६",
            "“तपास न लागलेले” व “ए” अविलंबती अशा वर्गीकरणाची प्रकरणे निर्लेखित करणे.",
            listOf(
                VaAuthority(PRASHA, PURN_EACH),
                VaAuthority(VIBHAG, "प्रत्येक प्रकरणी ₹२.५० लक्ष पर्यंत", 250_000),
                VaAuthority(PRADESHIK, "प्रत्येक प्रकरणी ₹१.६० लक्ष पर्यंत", 160_000),
                VaAuthority(KARYALAY, "प्रत्येक प्रकरणी ₹८०,०००/- पर्यंत", 80_000),
            ), "२५"),
        VaRule("२५", "१४६",
            "ज्या प्रकरणी संबंधित शासकीय कर्मचाऱ्याला/कर्मचाऱ्यांना दोषी ठरविण्यात आले आहे अशी प्रकरणे निर्लेखित करणे.",
            listOf(
                VaAuthority(PRASHA, "प्रत्येक प्रकरणी ₹१ लक्ष पर्यंत", 100_000),
                VaAuthority(VIBHAG, "प्रत्येक प्रकरणी ₹४०,०००/- पर्यंत", 40_000),
                VaAuthority(PRADESHIK, "प्रत्येक प्रकरणी ₹२०,०००/- पर्यंत", 20_000),
                VaAuthority(KARYALAY, "प्रत्येक प्रकरणी ₹४,०००/- पर्यंत", 4_000),
            ), "२५ (अ)"),
        VaRule("२६", "१४६",
            "वर नमूद अनुक्रमांकांव्यतिरिक्त अन्य कारणांमुळे होणारे निर्लेखन करणे.",
            listOf(
                VaAuthority(PRASHA, PURN_EACH),
                VaAuthority(VIBHAG, "प्रत्येक प्रकरणी ₹१.०० लक्ष पर्यंत", 100_000),
                VaAuthority(PRADESHIK, "प्रत्येक प्रकरणी ₹४०,०००/- पर्यंत", 40_000),
                VaAuthority(KARYALAY, "प्रत्येक प्रकरणी ₹२०,०००/- पर्यंत", 20_000),
            ), "२५ (ब)"),
        VaRule("२७", "१४६", "वसूल न होणाऱ्या हुकुमनाम्याच्या रकमेचे निर्लेखन करणे.",
            listOf(VaAuthority(PRASHA, "प्रत्येक प्रकरणी ₹४.०० लक्ष पर्यंत", 400_000)), "२६"),
        VaRule("२८", "१४९", "संस्थांना आवर्ती सहाय्यक अनुदान मंजूर करणे.",
            listOf(VaAuthority(PRASHA, PURN)), "२७"),
    )

    /** मुंबई वित्तीय नियम १९५९ मधील नियम क्रमांक -> त्या नियमाखालील प्रदान अधिकार. */
    val BY_RULE: List<Pair<String, List<VaRule>>> =
        SUBDIV_ONE.groupBy { it.ruleNo.substringBefore(" आणि").substringBefore(" टीप").trim() }
            .toList()
            .sortedBy { (k, _) -> ruleSortKey(k) }

    private fun ruleSortKey(rule: String): Int {
        val digits = rule.map { ch ->
            when (ch) {
                in '०'..'९' -> ('0' + (ch - '०'))
                else -> ch
            }
        }.joinToString("")
        return Regex("\\d+").find(digits)?.value?.toIntOrNull() ?: Int.MAX_VALUE
    }
}

/**
 * ५% नैसर्गिक वाढ — शा.नि. क्र. विअप्र-२०१५/प्र.क्र.२०/२०१५/विनियम, दि. १९ जानेवारी २०१६.
 *
 * **निष्प्रभावित.** दि. ११.०८.२०२६ च्या शासन निर्णयाच्या परिच्छेद १३ अन्वये यापूर्वीचे सर्व
 * वित्तीय अधिकार प्रदान आदेश निष्प्रभावित झाले आहेत आणि त्या GR मध्ये ५% वार्षिक वाढीची कोणतीही
 * तरतूद नाही — सुधारित मर्यादा थेट नमूद केल्या आहेत.
 *
 * हा गणक केवळ **दि. ११.०८.२०२६ पूर्वीच्या कालावधीच्या** प्रकरणांसाठी (थकबाकी, लेखापरीक्षा,
 * जुनी मंजुरी तपासणे) ठेवला आहे. चालू प्रकरणांसाठी "नियम" टॅबमधील सुधारित मर्यादा वापराव्यात.
 */
object NaisargikVadh {

    /** The base year of the old sanctioned limits — शा.नि. दि. १७.४.२०१५ (वित्तीय वर्ष 2015-16). */
    const val BASE_FY_START = 2015
    const val RATE = 0.05

    /** ही वाढ ज्या दिवशी निष्प्रभावित झाली त्या शासन निर्णयाचा दिनांक. */
    const val SUPERSEDED_ON = "दि. ११ ऑगस्ट २०२६"

    const val SUPERSEDED_NOTE =
        "ही ५% नैसर्गिक वाढ दि. ११.०८.२०२६ च्या शासन निर्णयाने निष्प्रभावित झाली आहे. " +
            "चालू प्रकरणांसाठी “नियम” टॅबमधील सुधारित मर्यादा वापराव्यात; हा गणक फक्त " +
            "दि. ११.०८.२०२६ पूर्वीच्या कालावधीच्या प्रकरणांसाठी (थकबाकी / लेखापरीक्षा) आहे."

    /** अ.क्र. that carried the 5% वाढ, उपविभागनिहाय — दि.१९.०१.२०१६ च्या GR प्रमाणे (जुने क्रमांक). */
    val GROWTH_ENTRIES: Map<String, List<String>> = linkedMapOf(
        "उपविभाग एक" to listOf("5", "9", "10", "18", "21", "22", "23", "24", "25", "25-अ", "25-ब", "26"),
        "उपविभाग दोन" to listOf("1", "3", "4", "5", "6", "7", "8", "10", "10-अ", "10-ब", "11-अ",
            "12", "13", "16", "17", "18", "19", "19-अ", "25-अ", "27", "27-अ", "27-ब", "29", "30",
            "33", "34", "35", "37", "39", "45", "46", "47"),
        "उपविभाग तीन" to listOf("2", "4"),
        "उपविभाग चार" to listOf("2", "3", "4", "5", "6", "7", "10"),
        "उपविभाग पाच" to listOf("2", "3", "4", "5", "7", "8"),
    )

    /** Number of yearly increments applied by the start of financial year [fyStart]. */
    fun years(fyStart: Int): Int = (fyStart - BASE_FY_START).coerceAtLeast(0)

    /** सरळ वाढ — base + 5% of base per year. */
    fun simple(base: Long, fyStart: Int): Long =
        (base * (1 + RATE * years(fyStart))).roundToLong()

    /** चक्रवाढ — 5% compounded on the previous year's revised limit. */
    fun compound(base: Long, fyStart: Int): Long =
        (base * (1 + RATE).pow(years(fyStart))).roundToLong()

    /** Year-by-year सरळ ladder from the base year up to [fyStart], for the on-screen table. */
    fun ladder(base: Long, fyStart: Int): List<Triple<String, Long, Long>> =
        (BASE_FY_START..fyStart).map { y ->
            Triple("$y-${(y + 1) % 100}".padStart(4, '0'), simple(base, y), compound(base, y))
        }
}
