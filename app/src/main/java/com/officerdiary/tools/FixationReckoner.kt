package com.officerdiary.tools

/**
 * Department-wise pay-fixation ready reckoner — rules, types and occasions.
 *
 * The post→level DIRECTORY (every department, every post, with 6th-CPC grade pay and
 * 7th-CPC level) is loaded from the bundled asset `pay_reckoner.json` via
 * `com.officerdiary.data.PayReckonerRepository`. That data is extracted verbatim from the
 * official Maharashtra RPS-2019 notification (No. RPS 2019/CR-1/SER-9 dt 30.01.2019) —
 * the SCHEDULE of post-wise levels and ANNEXURE-II Pay Matrix.
 *
 * This object holds the reliable, language-level reference content that sits alongside that
 * directory: the per-commission fixation RULES, the TYPES of fixation, and the OCCASIONS on
 * which pay must be re-fixed. The 7th-CPC pay maths come from [PayMatrix].
 */
object FixationReckoner {

    /**
     * One pay commission's fixation rules. Shown inside the Pay Fixation tool against the
     * commission the user has selected — see [rulesFor].
     */
    data class CpcRule(
        val commission: PayCommission,
        val cpcMr: String,
        val effectiveMr: String,
        val points: List<String>,
    )

    /** The fixation rules that apply to [cpc]; null when none are recorded (e.g. 8th CPC). */
    fun rulesFor(cpc: PayCommission): CpcRule? = CPC_RULES.firstOrNull { it.commission == cpc }

    /** A type of fixation, with the governing rule / scheme. */
    data class FixationType(val nameMr: String, val ruleMr: String)

    /** An occasion (event) on which pay must be re-fixed. */
    data class FixationOccasion(val nameMr: String, val detailMr: String)

    const val VETANIKA_NOTE =
        "हा रेडी रेकनर अधिकृत RPS-२०१९ अधिसूचनेतील (दि. ३०.०१.२०१९) पदनिहाय अनुसूचीवर आधारित आहे. " +
        "पदाचे नाव अनुसूचीत छापल्याप्रमाणे (इंग्रजी) आहे; ग्रेड पे ६ वा वेतन आयोग, स्तर ७ वा वेतन आयोग. " +
        "अंतिम निर्णयापूर्वी 'वेतनिका' (महाकोष) व मूळ अधिसूचनेशी पडताळणी करावी."

    // ── Reliable per-commission fixation rules (same basis as the Pay Fixation tool) ──
    val CPC_RULES: List<CpcRule> = listOf(
        CpcRule(
            commission = PayCommission.FOURTH,
            cpcMr = "४ था वेतन आयोग",
            effectiveMr = "दि. ०१.०१.१९८६ पासून",
            points = listOf(
                "वेतनश्रेणी आधारित (Pay Scale); प्रत्येक श्रेणीस ठराविक वेतनवाढ रक्कम.",
                "वार्षिक वेतनवाढ — रुजू / पदोन्नती / कालबद्ध दिनांकाच्या वर्धापन दिनी.",
                "पदोन्नती (FR २२): चालू श्रेणीत एक वेतनवाढ देऊन वरिष्ठ श्रेणीत निश्चिती.",
            ),
        ),
        CpcRule(
            commission = PayCommission.FIFTH,
            cpcMr = "५ वा वेतन आयोग",
            effectiveMr = "दि. ०१.०१.१९९६ पासून",
            points = listOf(
                "वेतनश्रेणी आधारित; ४ → ५ संक्रमण गुणक अंदाजे ३.५७.",
                "वार्षिक वेतनवाढ — ठराविक रक्कम, वैयक्तिक वर्धापन दिनी.",
                "पदोन्नती (FR २२): एक वेतनवाढ देऊन वरिष्ठ श्रेणीत निश्चिती.",
            ),
        ),
        CpcRule(
            commission = PayCommission.SIXTH,
            cpcMr = "६ वा वेतन आयोग (पे बँड + ग्रेड पे)",
            effectiveMr = "दि. ०१.०१.२००६ पासून",
            points = listOf(
                "५ → ६ निश्चिती: मूळ वेतन × १.८६ = पे बँड; त्यात ग्रेड पे स्वतंत्रपणे जोडला जातो.",
                "वार्षिक वेतनवाढ = (पे बँड + ग्रेड पे) च्या ३%, ₹१० ला पूर्णांकित; एकसमान दि. १ जुलै.",
                "पदोन्नती / आश्वासित प्रगती / कालबद्ध: एक वेतनवाढ देऊन वरिष्ठ पदाचा ग्रेड पे जोडला जातो; " +
                    "वेतननिश्चिती दिनांकाचा विकल्प (पदोन्नती दिनांक वा दि. १ जुलै).",
            ),
        ),
        CpcRule(
            commission = PayCommission.SEVENTH,
            cpcMr = "७ वा वेतन आयोग (पे मॅट्रिक्स S-१ ते S-३१)",
            effectiveMr = "दि. ०१.०१.२०१६ पासून (MCSRPR-२०१९)",
            points = listOf(
                "६ → ७ निश्चिती: (मूळ वेतन + ग्रेड पे) × २.५७, संबंधित स्तरातील लगतच्या वरच्या सेलवर.",
                "वार्षिक वेतनवाढ = ३%, ₹१०० ला पूर्णांकित; दि. १ जानेवारी व १ जुलै (सहा महिन्यांचा नियम).",
                "पदोन्नती (FR २२): चालू स्तरात एक वेतनवाढ देऊन वरिष्ठ स्तरातील सेलवर; दिनांक विकल्प लागू.",
                "आश्वासित प्रगती योजना: १०/२०/३० वर्षे — तीन लाभ, स्तर S-२० पर्यंत (शा.नि. दि.०२.०३.२०१९).",
                "कालबद्ध पदोन्नती योजना: १२ व २४ वर्षे — दोन लाभ (पुढे आश्वासित प्रगती योजनेने अधिक्रमित).",
            ),
        ),
    )

    // ── Types of pay fixation ──
    val TYPES: List<FixationType> = listOf(
        FixationType("वेतन आयोग संक्रमण (Transition)",
            "एका वेतन आयोगातून पुढील आयोगात — निर्धारित गुणक/फिटमेंटने निश्चिती."),
        FixationType("वार्षिक वेतनवाढ (Annual Increment)",
            "६ वा: ३% (₹१०) दि.१ जुलै; ७ वा: ३% (₹१००) दि.१ जाने./१ जुलै."),
        FixationType("पदोन्नती वेतन निश्चिती (Promotion — FR 22)",
            "एक वेतनवाढ देऊन वरिष्ठ स्तर/श्रेणीत निश्चिती; दिनांकाचा विकल्प."),
        FixationType("आश्वासित प्रगती योजना (Assured Progression)",
            "१०/२०/३० वर्षे सेवेनंतर तीन लाभ, स्तर S-२० पर्यंत (शा.नि. दि.०२.०३.२०१९)."),
        FixationType("कालबद्ध पदोन्नती योजना (Time-Bound)",
            "१२ व २४ वर्षे सेवेनंतर दोन लाभ (आश्वासित प्रगती योजनेने अधिक्रमित)."),
        FixationType("नवीन नियुक्ती (Direct Recruitment)",
            "संबंधित स्तराच्या Index-१ (प्रारंभिक सेल) वर वेतन निश्चिती."),
        FixationType("पदावनती (Reversion — FR 22/28)",
            "कनिष्ठ पदावर आल्यास कनिष्ठ स्तरात वेतन निश्चिती (प्रकरणपरत्वे)."),
    )

    /** Maharashtra-state framing: what does NOT apply here. */
    const val STATE_NOTE =
        "ही सर्व वेतन निश्चिती महाराष्ट्र राज्य शासनाच्या नियमांनुसार (म.ना.से. वेतन नियम व MCSRPR-२०१९) आहे. " +
        "केंद्र शासनाची MACP योजना राज्य कर्मचाऱ्यांना लागू नाही — त्याऐवजी आश्वासित प्रगती योजना लागू आहे."

    // ── Occasions on which pay must be re-fixed ──
    val OCCASIONS: List<FixationOccasion> = listOf(
        FixationOccasion("नवीन वेतन आयोग लागू", "नवीन आयोगाच्या फिटमेंट सूत्राने पुनर्निश्चिती."),
        FixationOccasion("सरळसेवा नियुक्ती", "पदाच्या स्तराच्या प्रारंभिक सेलवर."),
        FixationOccasion("पदोन्नती", "FR २२ नुसार एक वेतनवाढ देऊन वरिष्ठ स्तरात."),
        FixationOccasion("आश्वासित प्रगती / कालबद्ध लाभ", "सेवा कालावधीनंतर लाभ मंजुरीच्या दिनांकास."),
        FixationOccasion("वेतनश्रेणी सुधारणा", "पदाची श्रेणी सुधारल्यास पुनर्निश्चिती."),
        FixationOccasion("पदावनती (Reversion)", "कनिष्ठ पदावर परत आल्यास वेतन कमी निश्चित."),
        FixationOccasion("तांत्रिक राजीनामा / पुनर्नियुक्ती", "पूर्वसेवेचा लाभ धरून वेतन संरक्षण."),
        FixationOccasion("बदली / प्रतिनियुक्ती", "भिन्न वेतनाच्या पदी — वेतन संरक्षण विकल्प."),
    )

    /** 7th-CPC entry (Index-1) pay for a level. */
    fun entryPay(level: Int): Int = PayMatrix.startingPay(level)

    /** First [n] cells of a level's column, for a quick progression preview. */
    fun cellsPreview(level: Int, n: Int = 6): List<Int> =
        PayMatrix.cellsForLevel(level).take(n)
}
