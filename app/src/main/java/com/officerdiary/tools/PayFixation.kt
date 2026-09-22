package com.officerdiary.tools

import kotlin.math.ceil

enum class PayCommission(val labelMr: String, val labelEn: String) {
    FOURTH("४ था वेतन आयोग", "4th CPC"),
    FIFTH("५ वा वेतन आयोग", "5th CPC"),
    SIXTH("६ वा वेतन आयोग (पे बँड + ग्रेड पे)", "6th CPC"),
    SEVENTH("७ वा वेतन आयोग (पे मॅट्रिक्स)", "7th CPC"),
    EIGHTH("८ वा वेतन आयोग (अंदाजे)", "8th CPC (estimated)"),
}

enum class FixationScenario(val labelMr: String) {
    TRANSITION("पुढील वेतन आयोग संक्रमण"),
    ANNUAL_INCREMENT("वार्षिक वेतनवाढ"),
    INITIAL_DR("नवीन नियुक्ती (सरळसेवा)"),
    PROMOTION("पदोन्नती वेतन निश्चिती"),
    KALBADH("कालबद्ध पदोन्नती योजना"),
    ASHWASIT_PRAGATI("आश्वासित प्रगती योजना"),
    REVERSION("पदावनती वेतन निश्चिती"),
    MACP("MACP (केंद्र)"),
    EX_SERVICEMAN("माजी सैनिक पुनर्नियुक्ती"),
}

/**
 * Rank category of a re-employed ex-serviceman — it decides how the military pension is
 * treated on re-employment in a civil post:
 *   PBOR         — Personnel Below Officer Rank (जवान/नाईक/हवालदार …). Pay is fixed at the
 *                  minimum of the civil post's scale and the ENTIRE military pension is
 *                  ignored (not deducted); pension continues separately.
 *   COMMISSIONED — राजपत्रित (commissioned) officer. Last pay drawn is protected in the civil
 *                  scale, but the pension is deducted from the pay so fixed.
 */
enum class ExRank(val labelMr: String) {
    PBOR("अराजपत्रित (जवान / नाईक / हवालदार)"),
    COMMISSIONED("राजपत्रित (कमिशन्ड) अधिकारी"),
}

/**
 * FR 22(I)(a)(1) gives the employee a choice of WHEN pay is fixed on promotion / आश्वासित
 * प्रगती / कालबद्ध पदोन्नती. Presented to the officer as two tabs:
 *   ON_PROMOTION        — fix pay on the actual promotion / benefit date itself.
 *   NEXT_INCREMENT_DATE — defer fixation to the next regular increment date (विकल्प);
 *                         6th CPC → 1 July, 7th CPC → next 1 Jan / 1 Jul (six-month rule).
 */
enum class PromotionOption(val labelMr: String) {
    ON_PROMOTION("पदोन्नती / लाभ दिनांकास निश्चिती"),
    NEXT_INCREMENT_DATE("नियमित वेतनवाढ दिनांकास निश्चिती (विकल्प)"),
}

/** Employee cadre class — Maharashtra वर्ग-१ … वर्ग-४. Drives the level range shown. */
enum class EmployeeClass(val labelMr: String, val typicalLevels: IntRange) {
    CLASS_4("वर्ग-४ (गट-ड)", 1..4),
    CLASS_3("वर्ग-३ (गट-क)", 3..14),
    CLASS_2("वर्ग-२ (गट-ब)", 12..20),
    CLASS_1("वर्ग-१ (गट-अ)", 14..30),
}

/**
 * Regular vs एकाकी (isolated) post. Isolated posts — driver, हमाल, शिपाई-cum-अन्य —
 * have no promotional chain, so their assured-progression scale is set by a
 * post-specific GR, not a formula. We surface the known ones and flag the rest.
 */
enum class PostType(val labelMr: String) {
    REGULAR("नियमित पदोन्नती साखळीतील पद"),
    EKAKI("एकाकी पद (उदा. वाहनचालक)"),
}

data class PayFixationInput(
    val scenario: FixationScenario,
    val fromCpc: PayCommission = PayCommission.SEVENTH,
    val basicPay: Int = 0,
    val gradePay: Int = 0,         // for 5→6 input (6th CPC has Grade Pay)
    val currentLevel: Int = 1,     // 7th CPC (S1-S30)
    val nextLevel: Int = 2,        // for promotion/MACP
    val promotionOption: PromotionOption = PromotionOption.ON_PROMOTION,
    val targetCpc: PayCommission = PayCommission.SEVENTH,  // which CPC the fixation is in
    val newGradePay: Int = 0,      // 6th CPC promotion/MACP — grade pay of higher post
    val incrementAmount: Int = 0,  // 5th CPC — annual increment amount of employee's scale
    val newScaleMin: Int = 0,      // 5th CPC promotion — minimum of higher scale
    val newScaleIncrement: Int = 0,// 5th CPC promotion — increment of higher scale
    val employeeClass: EmployeeClass = EmployeeClass.CLASS_3,
    val postType: PostType = PostType.REGULAR,
    val benefitTier: Int = 1,      // ASP benefit number: 1/2/3 → 10/20/30 years of service
    // आश्वासित प्रगती — prior benefits already counted against the 3-benefit cap:
    val priorBenefits: Int = 0,    // कालबद्ध (१२/२४ वर्षे) / earlier ASP benefits already availed
    val priorPromotions: Int = 0,  // functional promotions already received
    // Ex-serviceman re-employment (माजी सैनिक पुनर्नियुक्ती):
    val exRank: ExRank = ExRank.PBOR,   // rank category — drives pension treatment
    val pensionAmount: Int = 0,         // monthly military pension (₹)
    // एकाकी पद key (विभाग::पद) selected from the department-wise isolated-post catalogue.
    val isolatedPostKey: String? = null,
    // Employee-supplied event date (promotion / joining / benefit / increment date).
    // Epoch millis; null when not entered.
    val effectiveDateMillis: Long? = null,
)

data class PayFixationOutput(
    val titleMr: String,
    val newBasicPay: Int,
    val resultLabelMr: String,
    val steps: List<Pair<String, String>>,   // (label, value) bullet steps
    val warningMr: String? = null,
    val ruleMr: String? = null,               // specific governing rule citation
    val effectiveDateMr: String? = null,      // employee-entered date (formatted)
    val nextIncrementDateMr: String? = null,  // computed next 1 Jan / 1 Jul increment date
    /**
     * Pay drawn between the benefit date and the regular-increment date when the employee
     * opts to be fixed on that later date (PromotionOption.NEXT_INCREMENT_DATE).
     *
     * On the promotion / लाभ date the employee moves into the higher level but does NOT yet
     * get the increment; that comes only on the increment date, when pay is re-fixed to
     * [newBasicPay]. Arrears therefore run at two different rates, and paying the whole
     * period at the re-fixed rate overstates what is owed. Null when one rate applies.
     */
    val interimBasicPay: Int? = null,
)

object PayFixation {

    fun calculate(input: PayFixationInput): PayFixationOutput {
        val base = when (input.targetCpc) {
            PayCommission.SIXTH -> calculateSixth(input)
            PayCommission.FIFTH, PayCommission.FOURTH -> calculateScaleBased(input)
            else -> when (input.scenario) {
                FixationScenario.TRANSITION -> calculateTransition(input)
                FixationScenario.ANNUAL_INCREMENT -> calculateAnnualIncrement(input)
                FixationScenario.PROMOTION -> calculatePromotion(input)
                FixationScenario.KALBADH -> calculateKalbadh(input)
                FixationScenario.ASHWASIT_PRAGATI -> calculateAshwasit(input)
                FixationScenario.REVERSION -> calculateReversion(input)
                FixationScenario.MACP -> calculateMacp(input)
                FixationScenario.INITIAL_DR -> calculateInitialDR(input)
                FixationScenario.EX_SERVICEMAN -> calculateExServiceman(input)
            }
        }
        // Attach the employee-entered date and the next annual-increment date it implies.
        val millis = input.effectiveDateMillis ?: return base
        // Increment-date policy per pay commission:
        //   7th CPC   → two fixed dates (1 Jan & 1 Jul), six-month rule.
        //   6th CPC   → single uniform annual increment on 1 July.
        //   4th/5th   → individual increment on the ANNIVERSARY of the joining / promotion /
        //               कालबद्ध पदोन्नती date (one year later), not on a uniform 1 July.
        val incMonths = incrementMonthsFor(input.targetCpc)
        /*
         * Under the विकल्प the two options end on DIFFERENT increment dates, and the six-month
         * rule only governs one of them.
         *
         * Fixed on the promotion date (say 4 April): the employee must serve six months in the
         * new level to earn an increment, so the increment date moves to the following 1 January.
         *
         * Fixed on the regular increment date (विकल्प): pay is fixed on 1 July, which IS that
         * year's increment — the employee has already had their increment for the year, so the
         * increment date simply stays 1 July and the next one falls a year later, 1 July next
         * year. Applying the six-month rule here would hand out a second increment in the same
         * year (1 January), which is what the app was doing.
         */
        val optionFixation = input.promotionOption == PromotionOption.NEXT_INCREMENT_DATE &&
            input.scenario in OPTION_SCENARIOS
        val nextIncrMillis = when {
            input.targetCpc == PayCommission.FOURTH || input.targetCpc == PayCommission.FIFTH ->
                DateUtil.anniversaryDate(millis)
            optionFixation -> DateUtil.plusYear(DateUtil.regularIncrementDate(millis, incMonths))
            else -> DateUtil.nextIncrementDate(millis, incMonths)
        }
        return base.copy(
            effectiveDateMr = DateUtil.formatMr(millis),
            nextIncrementDateMr = DateUtil.formatMr(nextIncrMillis),
        )
    }

    /** Scenarios where FR 22 lets the employee choose WHEN pay is fixed. */
    private val OPTION_SCENARIOS = setOf(
        FixationScenario.PROMOTION,
        FixationScenario.KALBADH,
        FixationScenario.ASHWASIT_PRAGATI,
    )

    /** Increment dates of a commission: 7th → 1 Jan & 1 Jul; earlier → 1 Jul only. */
    fun incrementMonthsFor(cpc: PayCommission): List<Int> =
        if (cpc == PayCommission.SEVENTH || cpc == PayCommission.EIGHTH) listOf(0, 6) else listOf(6)

    /**
     * The date the विकल्प fixes pay on: the employee's next REGULAR increment date (1 Jan /
     * 1 Jul) on or after the promotion date.
     *
     * No six-month rule here — that rule governs earning an increment in a newly-held level,
     * whereas this is the increment already due in the post the employee has been serving in.
     * A promotion on 4 April is therefore fixed on 1 July of the same year, not the following
     * January.
     */
    fun regularIncrementDateMillis(millis: Long, incrementMonths: List<Int>): Long =
        DateUtil.regularIncrementDate(millis, incrementMonths)

    /** Public date formatter for the UI (Devanagari दि. DD.MM.YYYY). */
    fun formatDateMr(millis: Long): String = DateUtil.formatMr(millis)

    /** Public next-increment-date formatter, reusable by other fixation tools. */
    fun nextIncrementDateMr(millis: Long, incrementMonths: List<Int>): String =
        DateUtil.formatMr(DateUtil.nextIncrementDate(millis, incrementMonths))

    /** Public next-increment-date in epoch millis (for arrears that start on that date). */
    fun nextIncrementDateMillis(millis: Long, incrementMonths: List<Int>): Long =
        DateUtil.nextIncrementDate(millis, incrementMonths)

    /** Date helpers — Calendar-based so they work on every supported API level. */
    private object DateUtil {
        private const val DEV = "०१२३४५६७८९"

        private fun toDevanagari(s: String): String =
            s.map { if (it in '0'..'9') DEV[it - '0'] else it }.joinToString("")

        /**
         * One year after the given date (same day/month) — the 4th/5th CPC increment date,
         * which falls on the anniversary of the joining / promotion / कालबद्ध पदोन्नती date
         * (not on a uniform 1 July / 1 January).
         */
        fun anniversaryDate(millis: Long): Long =
            java.util.Calendar.getInstance().apply {
                timeInMillis = millis; add(java.util.Calendar.YEAR, 1)
            }.timeInMillis

        /** Same date one year on — the increment date does not move under the विकल्प. */
        fun plusYear(millis: Long): Long =
            java.util.Calendar.getInstance().apply {
                timeInMillis = millis; add(java.util.Calendar.YEAR, 1)
            }.timeInMillis

        /**
         * Next 1 Jan / 1 Jul falling on or after the given date, with NO six-month rule —
         * the ordinary increment already due in the employee's existing post.
         */
        fun regularIncrementDate(millis: Long, incrementMonths: List<Int>): Long {
            val c = java.util.Calendar.getInstance().apply {
                timeInMillis = millis
                set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
            }
            val year = c.get(java.util.Calendar.YEAR)
            fun at(y: Int, month0: Int) = java.util.Calendar.getInstance().apply {
                clear(); set(y, month0, 1)
            }.timeInMillis
            val candidates = (0..2).flatMap { yOff -> incrementMonths.map { at(year + yOff, it) } }
                .sorted()
            return candidates.first { it >= c.timeInMillis }
        }

        /** Format epoch millis as दि. DD.MM.YYYY in Devanagari digits. */
        fun formatMr(millis: Long): String {
            val c = java.util.Calendar.getInstance().apply { timeInMillis = millis }
            val d = c.get(java.util.Calendar.DAY_OF_MONTH)
            val m = c.get(java.util.Calendar.MONTH) + 1
            val y = c.get(java.util.Calendar.YEAR)
            val s = "%02d.%02d.%04d".format(d, m, y)
            return "दि. " + toDevanagari(s)
        }

        /**
         * Next annual-increment date, choosing from the [incrementMonths] (0-based) that
         * apply to the pay commission — e.g. [0, 6] for the 7th CPC (1 Jan & 1 Jul) or [6]
         * for the 6th CPC and earlier (1 Jul only).
         *
         * Applies the 7th-CPC six-month rule: the increment falls on the first 1-Jan/1-Jul
         * that is at least six months after the fixation date. So a fixation dated between
         * 2 January and 30 June lands on 1 January of the NEXT year (not 1 July the same
         * year); a fixation on 1 January lands on 1 July the same year.
         */
        fun nextIncrementDate(millis: Long, incrementMonths: List<Int>): Long {
            val threshold = java.util.Calendar.getInstance().apply {
                timeInMillis = millis; add(java.util.Calendar.MONTH, 6)
            }.timeInMillis
            val c = java.util.Calendar.getInstance().apply { timeInMillis = millis }
            val year = c.get(java.util.Calendar.YEAR)
            fun at(y: Int, month0: Int) = java.util.Calendar.getInstance().apply {
                clear(); set(y, month0, 1)
            }.timeInMillis
            val candidates = (0..2).flatMap { yOff -> incrementMonths.map { at(year + yOff, it) } }.sorted()
            return candidates.first { it >= threshold }
        }
    }

    /**
     * Governing GR / rule references, quoted verbatim from the source Government
     * Resolutions so every result cites a specific शासन निर्णय क्रमांक + दिनांक.
     * Sourced from the app's own GR corpus (वेतन आयोग / आश्वासित प्रगती topics).
     */
    object Gr {
        const val MCSRPR_2019 =
            "महाराष्ट्र नागरी सेवा (सुधारित वेतन) नियम, २०१९ (MCSRPR-२०१९) — ७ वा वेतन आयोग, दि. ०१.०१.२०१६ पासून."
        const val MCSR_PAY_1981 =
            "महाराष्ट्र नागरी सेवा (वेतन) नियम, १९८१ — मूलभूत नियम FR २२(I)(a)(१): पदोन्नतीवेळी एक वेतनवाढ."
        const val ASP_7TH_2019 =
            "शा.नि. वित्त विभाग, क्र. वेतन-१११९/प्र.क्र.३/२०१९/सेवा-३, दि. ०२.०३.२०१९ — " +
            "सातव्या वेतन आयोगातील तीन लाभांची (१०/२०/३० वर्षे) सुधारित सेवांतर्गत आश्वासित प्रगती योजना, " +
            "दि. ०१.०१.२०१६ पासून; वेतनस्तर एस-२० पर्यंत लागू."
        const val ASP_DRIVER_2016 =
            "शा.नि. वित्त विभाग, क्र. याचिका-१०१२/प्र.क्र.७४/सेवा-३, दि. ०३.०३.२०१६ — " +
            "एकाकी वाहनचालकांची आश्वासित प्रगती वेतनश्रेणी रु.३२००-४९०० ऐवजी रु.४०००-१००-६००० " +
            "(मा. उच्च/सर्वोच्च न्यायालय आदेशानुसार)."
        const val ASP_EKAKI_2014 =
            "शा.नि. वित्त विभाग, क्र. आप्रयो-१०१४/प्र.क्र.२१/सेवा-३, दि. ०६.०९.२०१४ व शुद्धिपत्रक दि. १०.०२.२०१५ — " +
            "एकाकी पदांसाठी आश्वासित प्रगती योजनेची सुधारित ग्रेड पे रचना."
        const val KALBADH =
            "कालबद्ध पदोन्नती योजना — १२ व २४ वर्षे सेवेनंतर दोन लाभ. वेतननिश्चिती मूलभूत नियम FR २२ नुसार " +
            "एक वेतनवाढ देऊन वरिष्ठ वेतनश्रेणीत/स्तरात केली जाते. ही योजना पुढे आश्वासित प्रगती योजनेने " +
            "अधिक्रमित झाली; लागू अटींसाठी संबंधित शासन निर्णय पहा."
        const val EX_SERVICEMAN =
            "केंद्रीय नागरी सेवा (पुनर्नियुक्त निवृत्तिवेतनधारकांची वेतननिश्चिती) आदेश, १९८६ व त्यावर आधारित " +
            "महाराष्ट्र शासनाचे आदेश (मूलभूत नियम FR २२-B / ७ वा वेतन आयोग) — पुनर्नियुक्तीवेळी प्रारंभिक वेतन " +
            "नवीन (नागरी) पदाच्या वेतनस्तराच्या किमान टप्प्यावर निश्चित केले जाते. अराजपत्रित (PBOR) माजी " +
            "सैनिकांचे संपूर्ण सैनिकी निवृत्तीवेतन दुर्लक्षित केले जाते (वेतनातून वजा होत नाही) व निवृत्तीवेतन " +
            "स्वतंत्रपणे चालू राहते; राजपत्रित (कमिशन्ड) अधिकाऱ्यांच्या बाबतीत शेवटचे वेतन संरक्षित करून " +
            "निवृत्तीवेतन वेतनातून वजा केले जाते. अचूकतेसाठी लागू शासन निर्णय, सेवा वर्ग व निवृत्तीचे वय तपासा."
    }

    /**
     * एकाकी (isolated) posts grouped by department. These posts have no promotional chain, so
     * their assured-progression scale is set by a post-specific GR, not a formula. Only figures
     * a GR fixes by name are quoted; every other isolated post carries the general एकाकी आश्वासित
     * प्रगती framework (शा.नि. दि.०६.०९.२०१४) and a "पदाचा शा.नि. तपासा" instruction, so no scale
     * is invented. key = "विभाग::पद".
     */
    data class EkakiPost(
        val deptMr: String,
        val postMr: String,
        val scaleMr: String,
        val grRef: String,
    ) {
        val key: String get() = "$deptMr::$postMr"
    }

    val EKAKI_POSTS: List<EkakiPost> = listOf(
        EkakiPost(
            "सर्व विभाग (सामान्य)", "वाहनचालक (Driver)",
            "आश्वासित प्रगती वेतनश्रेणी रु. ४०००-१००-६००० (५ वा वे.आ. सुधारित श्रेणी)",
            Gr.ASP_DRIVER_2016,
        ),
        EkakiPost(
            "सर्व विभाग (सामान्य)", "इतर एकाकी पद (सामान्य)",
            "एकाकी पदांसाठी सुधारित ग्रेड पे रचना लागू — नेमकी श्रेणी पदाच्या शासन निर्णयाने ठरते; पदाचा शा.नि. तपासा.",
            Gr.ASP_EKAKI_2014,
        ),
        EkakiPost(
            "सार्वजनिक बांधकाम / जलसंपदा", "आरेखक / स्थापत्य अभि. सहाय्यक (एकाकी)",
            "एकाकी पदाची आश्वासित प्रगती — सुधारित ग्रेड पे रचना (पदाचा शा.नि. तपासा).",
            Gr.ASP_EKAKI_2014,
        ),
        EkakiPost(
            "आरोग्य / वैद्यकीय शिक्षण", "प्रयोगशाळा तंत्रज्ञ / एक्स-रे तंत्रज्ञ (एकाकी)",
            "एकाकी पदाची आश्वासित प्रगती — सुधारित ग्रेड पे रचना (पदाचा शा.नि. तपासा).",
            Gr.ASP_EKAKI_2014,
        ),
        EkakiPost(
            "ग्रंथालय (सर्व विभाग)", "ग्रंथपाल / ग्रंथालय सहाय्यक (एकाकी)",
            "एकाकी पदाची आश्वासित प्रगती — सुधारित ग्रेड पे रचना (पदाचा शा.नि. तपासा).",
            Gr.ASP_EKAKI_2014,
        ),
    )

    fun ekakiPostByKey(key: String?): EkakiPost? = key?.let { k -> EKAKI_POSTS.firstOrNull { it.key == k } }

    // ── 6th CPC (Pay Band + Grade Pay) ───────────────────────────────────────
    // Annual increment = 3% of (Band Pay + Grade Pay), rounded UP to next ₹10,
    // added to the Band Pay. Promotion/MACP = one increment + the higher Grade Pay.

    private fun roundUp10(x: Double): Int = (ceil(x / 10.0) * 10).toInt()

    private fun calculateSixth(input: PayFixationInput): PayFixationOutput = when (input.scenario) {
        FixationScenario.EX_SERVICEMAN -> calculateExServiceman(input) // offered only in 7th CPC
        FixationScenario.TRANSITION -> calculateTransition(input)   // 5→6 (×1.86 + GP)
        FixationScenario.ANNUAL_INCREMENT -> {
            val band = input.basicPay; val gp = input.gradePay
            val incr = roundUp10(0.03 * (band + gp))
            val newBand = band + incr
            PayFixationOutput(
                titleMr = "६ वा वेतन आयोग — वार्षिक वेतनवाढ",
                newBasicPay = newBand + gp,
                resultLabelMr = "वाढीनंतरचे वेतन (बँड + ग्रेड पे)",
                steps = listOf(
                    "पे बँड वेतन" to fmt(band),
                    "ग्रेड पे" to fmt(gp),
                    "वेतनवाढ ३% (बँड+ग्रेड पे), ₹१० ला पूर्णांकित" to fmt(incr),
                    "नवीन पे बँड वेतन" to fmt(newBand),
                    "एकूण मूळ वेतन (बँड + ग्रेड पे)" to fmt(newBand + gp),
                ),
                ruleMr = "महाराष्ट्र नागरी सेवा (सुधारित वेतन) नियम, २००९ (६ वा वेतन आयोग): " +
                    "वार्षिक वेतनवाढ = (पे बँड + ग्रेड पे) च्या ३%, नजीकच्या ₹१० ला पूर्णांकित; दि. १ जुलै रोजी.",
            )
        }
        FixationScenario.PROMOTION, FixationScenario.MACP, FixationScenario.ASHWASIT_PRAGATI,
        FixationScenario.KALBADH -> {
            val band = input.basicPay; val gp = input.gradePay; val newGp = input.newGradePay
            val incr = roundUp10(0.03 * (band + gp))
            val newBand = band + incr
            val isMacp = input.scenario == FixationScenario.MACP
            val rule = if (isMacp)
                "MACP योजना (६ वा वेतन आयोग): १०/२०/३० वर्षांनंतर लगतचा वरचा ग्रेड पे; एक वेतनवाढ देऊन वेतन निश्चिती."
            else "FR २२(I)(a)(1) / म.ना.से.(सुधारित वेतन) नियम २००९: पदोन्नतीवेळी एक वेतनवाढ (३%) देऊन " +
                    "वरिष्ठ पदाचा ग्रेड पे जोडला जातो. कर्मचाऱ्यास वेतननिश्चितीचा दिनांक — पदोन्नती दिनांक वा " +
                    "दि. १ जुलै वेतनवाढ दिनांक — निवडण्याचा विकल्प."
            // 1-July option (NEXT_INCREMENT_DATE): on promotion, pay = band + new grade pay
            // (no increment); on 1 July the increment is added and pay is re-fixed.
            if (!isMacp && input.promotionOption == PromotionOption.NEXT_INCREMENT_DATE) {
                val onPromotion = band + newGp
                // Two increments on 1 July, both computed on the OLD grade pay: the regular
                // annual increment, then the promotion increment; the new grade pay follows.
                val incr2 = roundUp10(0.03 * (newBand + gp))
                val bandAfterBoth = newBand + incr2
                val refixed = bandAfterBoth + newGp
                PayFixationOutput(
                    titleMr = "६ वा वेतन आयोग — पदोन्नती/लाभ वेतन निश्चिती (दि. १ जुलै विकल्प)",
                    newBasicPay = refixed,
                    interimBasicPay = onPromotion,
                    resultLabelMr = "दि. १ जुलै रोजी पुनर्निश्चित वेतन",
                    steps = listOf(
                        "पे बँड वेतन" to fmt(band),
                        "सध्याचा ग्रेड पे" to fmt(gp),
                        "पदोन्नती दिनांकाचे वेतन (वाढीशिवाय): बँड + नवीन ग्रेड पे" to fmt(onPromotion),
                        "१) दि. १ जुलै — नियमित वेतनवाढ ३% (बँड+ग्रेड पे)" to fmt(incr),
                        "   त्यानंतरचे पे बँड वेतन" to fmt(newBand),
                        "२) पदोन्नती वेतनवाढ ३% (FR २२)" to fmt(incr2),
                        "   दोन्ही वाढींनंतरचे पे बँड वेतन" to fmt(bandAfterBoth),
                        "दि. १ जुलै पुनर्निश्चित वेतन (बँड + नवीन ग्रेड पे)" to fmt(refixed),
                    ),
                    warningMr = if (newGp <= 0) "कृपया नवीन ग्रेड पे भरा." else
                        "विकल्प: पदोन्नती दिनांकास ${fmt(onPromotion)} वेतन; दि. १ जुलै रोजी पुनर्निश्चिती होऊन ${fmt(refixed)}.",
                    ruleMr = rule,
                )
            } else {
                PayFixationOutput(
                    titleMr = if (isMacp) "६ वा वेतन आयोग — MACP वेतन निश्चिती"
                              else "६ वा वेतन आयोग — पदोन्नती/लाभ वेतन निश्चिती",
                    newBasicPay = newBand + newGp,
                    resultLabelMr = "निश्चित वेतन (नवीन बँड + नवीन ग्रेड पे)",
                    steps = listOf(
                        "पे बँड वेतन" to fmt(band),
                        "सध्याचा ग्रेड पे" to fmt(gp),
                        "एक वेतनवाढ ३% (बँड+ग्रेड पे)" to fmt(incr),
                        "नवीन पे बँड वेतन" to fmt(newBand),
                        "नवीन ग्रेड पे" to fmt(newGp),
                        "एकूण निश्चित वेतन" to fmt(newBand + newGp),
                    ),
                    warningMr = if (newGp <= 0) "कृपया नवीन ग्रेड पे भरा." else null,
                    ruleMr = rule,
                )
            }
        }
        FixationScenario.REVERSION -> {
            val band = input.basicPay; val gp = input.gradePay; val lowerGp = input.newGradePay
            PayFixationOutput(
                titleMr = "६ वा वेतन आयोग — पदावनती वेतन निश्चिती",
                newBasicPay = band + lowerGp,
                resultLabelMr = "पदावनतीनंतरचे वेतन (बँड + कनिष्ठ ग्रेड पे)",
                steps = listOf(
                    "सध्याचे पे बँड वेतन" to fmt(band),
                    "सध्याचा ग्रेड पे" to fmt(gp),
                    "पदावनतीनंतरचा (कनिष्ठ) ग्रेड पे" to fmt(lowerGp),
                    "पदावनतीनंतरचे एकूण वेतन" to fmt(band + lowerGp),
                ),
                warningMr = if (lowerGp <= 0) "कृपया कनिष्ठ पदाचा ग्रेड पे भरा." else
                    "टीप: पदावनतीच्या स्वरूपानुसार (प्रशासकीय / शिस्तभंगात्मक / स्वेच्छेने) वेतननिश्चिती बदलते. " +
                    "येथे कनिष्ठ ग्रेड पे लावून सूचक निश्चिती दाखवली आहे; सेवा इतिहास व नियम पाहून पडताळणी करा.",
                ruleMr = "मूलभूत नियम FR २२/२८ व म.ना.से.(वेतन) नियम — पदावनतीवेळी कनिष्ठ पदाच्या ग्रेड पे मध्ये " +
                    "वेतन निश्चित; प्रकरणपरत्वे पूर्वीचा टप्पा किंवा त्यापेक्षा कमी.",
            )
        }
        FixationScenario.INITIAL_DR -> {
            val band = input.basicPay; val gp = input.gradePay
            PayFixationOutput(
                titleMr = "६ वा वेतन आयोग — नवीन नियुक्ती प्रारंभिक वेतन",
                newBasicPay = band + gp,
                resultLabelMr = "प्रारंभिक मूळ वेतन (बँड + ग्रेड पे)",
                steps = listOf(
                    "पे बँड किमान वेतन" to fmt(band),
                    "ग्रेड पे" to fmt(gp),
                    "एकूण प्रारंभिक वेतन" to fmt(band + gp),
                ),
                ruleMr = "६ वा वेतन आयोग: नवीन नियुक्तीचे वेतन = संबंधित पे बँडचे किमान वेतन + ग्रेड पे.",
            )
        }
    }

    // ── 5th CPC (scale-based) ────────────────────────────────────────────────
    // 5th CPC increment is a fixed amount per pay-scale, so the employee supplies
    // their scale's increment (and the higher scale's min/increment for promotion).

    private fun calculateScaleBased(input: PayFixationInput): PayFixationOutput {
        val pre = if (input.targetCpc == PayCommission.FOURTH) "४ था वेतन आयोग" else "५ वा वेतन आयोग"
        return when (input.scenario) {
        FixationScenario.EX_SERVICEMAN -> calculateExServiceman(input) // offered only in 7th CPC
        FixationScenario.TRANSITION -> calculateTransition(input)   // 4→5 (5th only)
        FixationScenario.ANNUAL_INCREMENT -> {
            val newBasic = input.basicPay + input.incrementAmount
            PayFixationOutput(
                titleMr = "$pre — वार्षिक वेतनवाढ",
                newBasicPay = newBasic,
                resultLabelMr = "वाढीनंतरचे मूळ वेतन",
                steps = listOf(
                    "सध्याचे मूळ वेतन" to fmt(input.basicPay),
                    "वेतनश्रेणीतील वेतनवाढ रक्कम" to fmt(input.incrementAmount),
                    "नवीन मूळ वेतन" to fmt(newBasic),
                ),
                warningMr = if (input.incrementAmount <= 0) "कृपया तुमच्या वेतनश्रेणीतील वार्षिक वेतनवाढीची रक्कम भरा." else null,
                ruleMr = "$pre: प्रत्येक वेतनश्रेणीस ठराविक वेतनवाढ रक्कम असते; ती मूळ वेतनात जोडली जाते.",
            )
        }
        FixationScenario.PROMOTION, FixationScenario.MACP, FixationScenario.ASHWASIT_PRAGATI,
        FixationScenario.KALBADH -> {
            val afterIncr = input.basicPay + input.incrementAmount      // one increment in present scale
            val newBasic = when {
                input.newScaleMin <= 0 -> afterIncr
                afterIncr < input.newScaleMin -> input.newScaleMin
                input.newScaleIncrement > 0 -> {
                    val steps = ceil((afterIncr - input.newScaleMin).toDouble() / input.newScaleIncrement).toInt()
                    input.newScaleMin + steps * input.newScaleIncrement
                }
                else -> afterIncr
            }
            PayFixationOutput(
                titleMr = if (input.scenario == FixationScenario.MACP)
                    "$pre — MACP वेतन निश्चिती" else "$pre — पदोन्नती वेतन निश्चिती",
                newBasicPay = newBasic,
                resultLabelMr = "वरिष्ठ वेतनश्रेणीतील निश्चित वेतन",
                steps = listOf(
                    "सध्याचे मूळ वेतन" to fmt(input.basicPay),
                    "सध्याच्या श्रेणीत एक वेतनवाढ" to fmt(afterIncr),
                    "वरिष्ठ श्रेणी किमान वेतन" to fmt(input.newScaleMin),
                    "वरिष्ठ श्रेणीतील निश्चित टप्पा" to fmt(newBasic),
                ),
                warningMr = if (input.newScaleMin <= 0)
                    "अचूक निश्चितीसाठी वरिष्ठ वेतनश्रेणीचे किमान वेतन व वेतनवाढ रक्कम भरा." else null,
                ruleMr = "$pre (FR २२): पदोन्नतीवेळी सध्याच्या श्रेणीत एक वेतनवाढ देऊन " +
                    "वरिष्ठ श्रेणीत समान किंवा लगतच्या वरच्या टप्प्यावर वेतन निश्चित केले जाते.",
            )
        }
        FixationScenario.INITIAL_DR -> PayFixationOutput(
            titleMr = "$pre — नवीन नियुक्ती",
            newBasicPay = input.newScaleMin.takeIf { it > 0 } ?: input.basicPay,
            resultLabelMr = "प्रारंभिक मूळ वेतन (श्रेणी किमान)",
            steps = listOf("वेतनश्रेणी किमान वेतन" to fmt(input.newScaleMin.takeIf { it > 0 } ?: input.basicPay)),
            ruleMr = "$pre: नवीन नियुक्तीचे वेतन संबंधित वेतनश्रेणीच्या किमान टप्प्यावर निश्चित.",
        )
        FixationScenario.REVERSION -> PayFixationOutput(
            titleMr = "$pre — पदावनती वेतन निश्चिती",
            newBasicPay = input.newScaleMin.takeIf { it > 0 } ?: input.basicPay,
            resultLabelMr = "कनिष्ठ वेतनश्रेणीतील निश्चित वेतन",
            steps = listOf(
                "सध्याचे मूळ वेतन" to fmt(input.basicPay),
                "कनिष्ठ श्रेणीतील टप्पा" to fmt(input.newScaleMin.takeIf { it > 0 } ?: input.basicPay),
            ),
            warningMr = "पदावनतीवेळी कनिष्ठ वेतनश्रेणीतील योग्य टप्प्यावर वेतन निश्चित; " +
                "सेवा इतिहास व नियम पाहून पडताळणी करा.",
            ruleMr = "$pre (FR २२/२८): पदावनतीवेळी कनिष्ठ श्रेणीत वेतन निश्चिती.",
        )
        }
    }

    /** Transition from one CPC to the next using rationalisation factor. */
    private fun calculateTransition(input: PayFixationInput): PayFixationOutput {
        val (fromCpc, toCpc, factor, steps, warning) = when (input.fromCpc) {
            PayCommission.FOURTH -> Quintet(
                "४ था",
                "५ वा",
                3.57,
                "१.१.१९९६ पासून (कमिशन प्रसिद्धी)",
                null,
            )
            PayCommission.FIFTH -> Quintet(
                "५ वा",
                "६ वा",
                1.86,
                "१.१.२००६ पासून + ग्रेड पे जोडावा",
                "टीप: ६ व्या वेतन आयोगात ग्रेड पे ही स्वतंत्र रक्कम म्हणून जोडली जाते.",
            )
            PayCommission.SIXTH -> Quintet(
                "६ वा",
                "७ वा",
                2.57,
                "१.१.२०१६ पासून (MCSRPR-२०१९)",
                "गुणक: (मूळ वेतन + ग्रेड पे) × २.५७",
            )
            PayCommission.SEVENTH -> Quintet(
                "७ वा",
                "८ वा",
                2.86,
                "अंदाजे - केंद्र शासनाने जानेवारी २०२५ मध्ये जाहीर केले",
                "टीप: ८ व्या वेतन आयोगाची अंतिम घोषणा अद्याप झालेली नाही. हा अंदाज २.८६ या प्रस्तावित गुणकावर आधारित आहे.",
            )
            PayCommission.EIGHTH -> return PayFixationOutput(
                titleMr = "८ व्या वेतन आयोगाची पुढील संक्रमण माहिती अद्याप उपलब्ध नाही",
                newBasicPay = 0,
                resultLabelMr = "—",
                steps = emptyList(),
                warningMr = "८ व्या वेतन आयोगाची अंमलबजावणी सध्या सुरू नाही.",
            )
        }

        // 5→6 special case: (basic + gradePay) × 1.86 + gradePay (Maharashtra approach)
        // Actually, for 5→6 fixation in Maharashtra:
        //   new_basic_pay_band = (old_basic) × 1.86, rounded to nearest ₹10
        //   new_pay = new_basic_pay_band + grade_pay
        // But for simplicity, we treat "basicPay" input here as the 5th CPC basic
        // and gradePay as the grade pay to add for 6th CPC display.

        val rawNew = if (input.fromCpc == PayCommission.FIFTH) {
            // 5→6: multiply basic by 1.86, add grade pay for total emolument
            // (Grade Pay is shown separately in 6th CPC)
            val payBand = (input.basicPay * 1.86).toInt()
            val newBasic = payBand + input.gradePay
            newBasic
        } else {
            val raw = input.basicPay * factor
            /*
             * ६ व्या → ७ व्या आयोगाचे रूपांतर: नजीकच्या ₹१०० ला पूर्णांकित.
             *
             * इथे पूर्वी ceil() होते, तर टीप व पडद्यावरील मजकूर दोन्ही "नजीकच्या"
             * असे सांगत होते. उदा. पे बँड + ग्रेड पे ₹१३,७७५ → raw ₹३५,४०१.७५;
             * ceil ने ₹३५,५०० होऊन ते ₹३५,४०० या कप्प्यात बसत नाही, म्हणून
             * fitToLevel पुढच्या कप्प्यात — ₹३६,५०० — नेते. म्हणजे दरमहा ₹१,१००
             * जास्त, आणि तीच चूक पुढे प्रत्येक वेतनवाढ, निवृत्तिवेतन व उपदानात उतरते.
             */
            (Math.round(raw / 100.0) * 100).toInt()
        }

        // For 6→7, fit into pay matrix at appropriate level if level info given.
        val fittedNew = if (input.fromCpc == PayCommission.SIXTH && input.currentLevel >= 1) {
            PayMatrix.fitToLevel(rawNew, input.currentLevel)
        } else rawNew

        val stepsList = mutableListOf<Pair<String, String>>()
        if (input.fromCpc == PayCommission.FIFTH) {
            val payBand = (input.basicPay * 1.86).toInt()
            stepsList += "$fromCpc वेतन आयोग मूळ वेतन" to fmt(input.basicPay)
            stepsList += "× १.८६ (पे बँडमध्ये)" to fmt(payBand)
            stepsList += "+ ग्रेड पे" to fmt(input.gradePay)
            stepsList += "$toCpc वेतन आयोग एकूण मूळ वेतन" to fmt(fittedNew)
        } else {
            stepsList += "$fromCpc वेतन आयोग मूळ वेतन" to fmt(input.basicPay)
            stepsList += "× $factor गुणक" to fmt((input.basicPay * factor).toInt())
            stepsList += "नजीकच्या ₹१०० ला पूर्णांकित" to fmt(rawNew)
            if (input.fromCpc == PayCommission.SIXTH && input.currentLevel >= 1) {
                stepsList += "स्तर S-${input.currentLevel} मधील योग्य सेल" to fmt(fittedNew)
            }
        }

        return PayFixationOutput(
            titleMr = "$fromCpc → $toCpc वेतन आयोग संक्रमण",
            newBasicPay = fittedNew,
            resultLabelMr = "$toCpc वेतन आयोग नवीन मूळ वेतन",
            steps = stepsList,
            warningMr = warning ?: steps,
        )
    }

    /** Annual increment within 7th CPC pay matrix. */
    private fun calculateAnnualIncrement(input: PayFixationInput): PayFixationOutput {
        val newBasic = PayMatrix.nextIncrement(input.basicPay)
        return PayFixationOutput(
            titleMr = "वार्षिक वेतनवाढ (दि. १ जुलै)",
            newBasicPay = newBasic,
            resultLabelMr = "वाढीनंतरचे मूळ वेतन",
            steps = listOf(
                "सध्याचे मूळ वेतन" to fmt(input.basicPay),
                "वेतनवाढ ३ %" to fmt((input.basicPay * 0.03).toInt()),
                "नजीकच्या ₹१०० ला पूर्णांकित" to fmt(newBasic),
            ),
            warningMr = "७ व्या वेतन आयोगानुसार ३% वार्षिक वेतनवाढ नजीकच्या ₹१०० ला पूर्णांकित केली जाते.",
            ruleMr = Gr.MCSRPR_2019 + " वार्षिक वेतनवाढ मूळ वेतनाच्या ३%, नजीकच्या ₹१०० ला पूर्णांकित; " +
                "दि. १ जानेवारी व १ जुलै असे दोन वेतनवाढ दिनांक.",
        )
    }

    /** Promotion fixation per FR 22(I)(a)(1) — with date-of-fixation option. */
    private fun calculatePromotion(input: PayFixationInput): PayFixationOutput {
        val rule = Gr.MCSR_PAY_1981 + " कनिष्ठ पदात एक वेतनवाढ देऊन वरिष्ठ स्तरात त्या किंवा लगतच्या " +
            "वरच्या सेलमध्ये वेतन निश्चित. कर्मचाऱ्यास वेतन निश्चितीचा दिनांक (पदोन्नती दिनांक वा दि. १ जुलै) " +
            "निवडण्याचा विकल्प.\n" + Gr.MCSRPR_2019
        val startingPay = PayMatrix.startingPay(input.nextLevel)

        return when (input.promotionOption) {
            PromotionOption.ON_PROMOTION -> {
                val afterIncrement = PayMatrix.nextIncrement(input.basicPay)
                val newBasic = PayMatrix.fitToLevel(afterIncrement, input.nextLevel)
                PayFixationOutput(
                    titleMr = "पदोन्नती वेतन निश्चिती — पदोन्नती दिनांकास (S-${input.currentLevel} → S-${input.nextLevel})",
                    newBasicPay = newBasic,
                    resultLabelMr = "पदोन्नती दिनांकाचे नवीन मूळ वेतन",
                    steps = listOf(
                        "सध्याचे मूळ वेतन (S-${input.currentLevel})" to fmt(input.basicPay),
                        "एक वेतनवाढ (३%) — कनिष्ठ स्तरात" to fmt(afterIncrement),
                        "S-${input.nextLevel} स्तरातील प्रारंभिक वेतन" to fmt(startingPay),
                        "S-${input.nextLevel} मधील योग्य सेल (निश्चित वेतन)" to fmt(newBasic),
                    ),
                    warningMr = "वेतन पदोन्नतीच्या दिनांकापासूनच निश्चित. पुढील वार्षिक वेतनवाढ वर दर्शवलेल्या " +
                        "दिनांकास — सहा महिन्यांच्या नियमानुसार दि. १ जानेवारी किंवा दि. १ जुलै.",
                    ruleMr = rule,
                )
            }
            PromotionOption.NEXT_INCREMENT_DATE -> {
                // On promotion: placed in higher level at same/next-above cell (no increment yet).
                val onPromotion = PayMatrix.fitToLevel(input.basicPay, input.nextLevel)
                /*
                 * On the regular increment date the employee draws TWO increments, both worked
                 * out in the LOWER post before he is placed in the higher level:
                 *   1. his ordinary annual increment, which fell due on that date anyway, and
                 *   2. the FR 22 promotion increment.
                 * Granting only the annual one — as this did — understates the fixed pay by a
                 * full increment, which is the whole reason an employee weighs this option.
                 */
                val annualIncrement = PayMatrix.nextIncrement(input.basicPay)
                val afterBothIncrements = PayMatrix.nextIncrement(annualIncrement)
                val refixed = PayMatrix.fitToLevel(afterBothIncrements, input.nextLevel)
                PayFixationOutput(
                    titleMr = "पदोन्नती वेतन निश्चिती — पुढील वेतनवाढ दिनांकास (S-${input.currentLevel} → S-${input.nextLevel})",
                    newBasicPay = refixed,
                    interimBasicPay = onPromotion,
                    resultLabelMr = "पुढील वेतनवाढ दिनांकाचे निश्चित वेतन",
                    steps = listOf(
                        "सध्याचे मूळ वेतन (S-${input.currentLevel})" to fmt(input.basicPay),
                        "पदोन्नती दिनांकाचे वेतन (वाढीशिवाय, S-${input.nextLevel})" to fmt(onPromotion),
                        "१) नियमित वार्षिक वेतनवाढ — कनिष्ठ पदात" to fmt(annualIncrement),
                        "२) पदोन्नती वेतनवाढ (FR २२) — कनिष्ठ पदात" to fmt(afterBothIncrements),
                        "S-${input.nextLevel} स्तरात पुनर्निश्चिती" to fmt(refixed),
                    ),
                    warningMr = "पर्याय निवडल्यास: पदोन्नती दिनांकास " + fmt(onPromotion) +
                        " वेतन मिळते; नियमित वेतनवाढ दिनांकास कनिष्ठ पदात दोन वेतनवाढी " +
                        "(नियमित + पदोन्नती) मिळून पुनर्निश्चिती होऊन " + fmt(refixed) +
                        " होते. हा पर्याय पदोन्नतीनंतर १ महिन्याच्या आत द्यावा लागतो.",
                    ruleMr = rule,
                )
            }
        }
    }

    /**
     * पदावनती (Reversion) — pay steps DOWN into a lower level. On reversion the pay is fixed
     * in the lower level at the stage the employee is entitled to; the common administrative
     * case places pay at the cell ≤ current pay (FR 22/28). The exact figure depends on the
     * nature of reversion and service history, so the result is flagged for verification.
     */
    private fun calculateReversion(input: PayFixationInput): PayFixationOutput {
        val lowerLevel = input.nextLevel.coerceIn(PayMatrix.MIN_LEVEL, input.currentLevel)
        val newBasic = PayMatrix.fitDownToLevel(input.basicPay, lowerLevel)
        return PayFixationOutput(
            titleMr = "पदावनती वेतन निश्चिती (S-${input.currentLevel} → S-$lowerLevel)",
            newBasicPay = newBasic,
            resultLabelMr = "पदावनतीनंतरचे मूळ वेतन (कनिष्ठ स्तर)",
            steps = listOf(
                "सध्याचे मूळ वेतन (S-${input.currentLevel})" to fmt(input.basicPay),
                "पदावनतीनंतरचा वेतनस्तर" to "S-$lowerLevel",
                "कनिष्ठ स्तरातील लगतचा (≤) टप्पा" to fmt(newBasic),
            ),
            warningMr = "टीप: पदावनतीच्या स्वरूपानुसार (प्रशासकीय / शिस्तभंगात्मक / स्वेच्छेने) वेतननिश्चिती बदलते. " +
                "येथे कनिष्ठ स्तरातील सध्याच्या वेतनाइतका किंवा त्यापेक्षा कमी लगतचा टप्पा दाखवला आहे; " +
                "सेवा इतिहास व संबंधित नियम पाहून पडताळणी करा.",
            ruleMr = Gr.MCSR_PAY_1981 + " पदावनतीवेळी (FR २२/२८) कनिष्ठ वेतनस्तरात वेतन निश्चित केले जाते.",
        )
    }

    /** MACP: same as promotion fixation but pay band remains same in Maharashtra MACP. */
    private fun calculateMacp(input: PayFixationInput): PayFixationOutput {
        val afterIncrement = PayMatrix.nextIncrement(input.basicPay)
        val newBasic = PayMatrix.fitToLevel(afterIncrement, input.nextLevel)
        return PayFixationOutput(
            titleMr = "MACP वेतन निश्चिती (S-${input.currentLevel} → S-${input.nextLevel})",
            newBasicPay = newBasic,
            resultLabelMr = "MACP नंतरचे नवीन मूळ वेतन",
            steps = listOf(
                "सध्याचे मूळ वेतन (S-${input.currentLevel})" to fmt(input.basicPay),
                "एक वेतनवाढ (३%)" to fmt(afterIncrement),
                "S-${input.nextLevel} स्तरातील योग्य सेल" to fmt(newBasic),
            ),
            warningMr = "टीप: राज्य कर्मचाऱ्यांसाठी 'आश्वासित प्रगती योजना' हा स्वतंत्र पर्याय वापरा. " +
                "MACP ही केंद्र शासनाची योजना आहे; वेतन निश्चिती पदोन्नतीप्रमाणे एक वेतनवाढ देऊन होते.",
            ruleMr = Gr.MCSR_PAY_1981 + " (MACP केंद्र योजना — १०/२०/३० वर्षे).",
        )
    }

    /**
     * कालबद्ध पदोन्नती योजना (Time-Bound Promotion) — two benefits after 12 and 24 years
     * of service (tier 1/2). Pay is fixed like a promotion — one increment in the present
     * level, then placement in the next level's cell (FR 22) — honouring the same
     * date-of-fixation option. Superseded for later service by the आश्वासित प्रगती योजना.
     */
    private fun calculateKalbadh(input: PayFixationInput): PayFixationOutput {
        val years = input.benefitTier.coerceIn(1, 2) * 12
        val tierMr = "${input.benefitTier.coerceIn(1, 2)} रा लाभ ($years वर्षे सेवा)"
        val nextLevel = input.nextLevel.coerceIn((input.currentLevel + 1), PayMatrix.MAX_LEVEL)
        val afterIncrement = PayMatrix.nextIncrement(input.basicPay)
        val onBenefit = PayMatrix.fitToLevel(afterIncrement, nextLevel)

        val (newBasic, steps, optionNote) = when (input.promotionOption) {
            PromotionOption.ON_PROMOTION -> Triple(
                onBenefit,
                listOf(
                    "सध्याचे मूळ वेतन (S-${input.currentLevel})" to fmt(input.basicPay),
                    "एक वेतनवाढ (३%)" to fmt(afterIncrement),
                    "लाभाचा वेतनस्तर S-$nextLevel मधील सेल" to fmt(onBenefit),
                ),
                "लाभ मंजुरीच्या दिनांकापासून वेतन निश्चित.",
            )
            PromotionOption.NEXT_INCREMENT_DATE -> {
                val onDate = PayMatrix.fitToLevel(input.basicPay, nextLevel)
                // Two increments fall due together in the lower post on that date: the ordinary
                // annual one, then the FR 22 benefit. Only then is pay placed in the higher level.
                val afterBoth = PayMatrix.nextIncrement(afterIncrement)
                val refixed = PayMatrix.fitToLevel(afterBoth, nextLevel)
                Triple(
                    refixed,
                    listOf(
                        "सध्याचे मूळ वेतन (S-${input.currentLevel})" to fmt(input.basicPay),
                        "लाभ दिनांकाचे वेतन (वाढीशिवाय, S-$nextLevel)" to fmt(onDate),
                        "१) नियमित वार्षिक वेतनवाढ — कनिष्ठ पदात" to fmt(afterIncrement),
                        "२) लाभाची वेतनवाढ (FR २२) — कनिष्ठ पदात" to fmt(afterBoth),
                        "S-$nextLevel मध्ये पुनर्निश्चिती" to fmt(refixed),
                    ),
                    "विकल्प: लाभ दिनांकास ${fmt(onDate)}; नियमित वेतनवाढ दिनांकास दोन वेतनवाढी " +
                        "(नियमित + लाभ) मिळून पुनर्निश्चिती होऊन ${fmt(refixed)}.",
                )
            }
        }

        return PayFixationOutput(
            titleMr = "कालबद्ध पदोन्नती योजना — $tierMr",
            newBasicPay = newBasic,
            // Under the विकल्प, the लाभ date itself carries no increment — that arrives
            // only on the increment date, so arrears run at two rates.
            interimBasicPay = if (input.promotionOption == PromotionOption.NEXT_INCREMENT_DATE)
                PayMatrix.fitToLevel(input.basicPay, nextLevel) else null,
            resultLabelMr = "कालबद्ध पदोन्नती लाभानंतरचे मूळ वेतन",
            steps = steps,
            warningMr = "दोन लाभांची योजना (१२ व २४ वर्षे). $optionNote " +
                "ही योजना पुढे आश्वासित प्रगती योजनेने अधिक्रमित झाली आहे.",
            ruleMr = Gr.KALBADH + "\n" + Gr.MCSR_PAY_1981,
        )
    }

    /**
     * आश्वासित प्रगती योजना (7th CPC three-tier, GR दि.02.03.2019).
     *
     * Three benefits are admissible after 10 / 20 / 30 years of regular service, up to pay
     * level S-20. Crucially the three benefits are a shared ceiling: every financial
     * upgradation ALREADY availed under the earlier कालबद्ध पदोन्नती योजना (12 / 24 years) or
     * the earlier ASP, AND every functional promotion, is counted against it. So an employee
     * who took the 12- and 24-year कालबद्ध benefits on the 4th/5th/6th CPC has used tiers 1 & 2
     * and is now eligible only for the 3rd (30-year) benefit; two functional promotions leave
     * only one benefit; three promotions leave none ("दोन पदोन्नती → एक लाभ; तीन → लाभ नाही").
     *
     * The next admissible tier is therefore (priorBenefits + priorPromotions + 1). Pay is then
     * fixed exactly like a promotion — one increment in the present level, then placement in the
     * next level's cell (FR 22) — with the same date-of-fixation option.
     *
     * Isolated (एकाकी) posts have no next level, so their assured scale comes from a
     * post-specific GR; we cite it and avoid inventing a cell that doesn't exist.
     */
    private fun calculateAshwasit(input: PayFixationInput): PayFixationOutput {
        // Prior कालबद्ध/ASP benefits and functional promotions both count against the 3-benefit cap.
        val priorBenefits = input.priorBenefits.coerceIn(0, 3)
        val priorPromotions = input.priorPromotions.coerceIn(0, 3)
        val counted = priorBenefits + priorPromotions
        val eligibleTier = counted + 1
        val years = eligibleTier * 10
        val tierMr = "$eligibleTier रा लाभ ($years वर्षे सेवा)"

        // The adjustment breakdown, prepended to every result so the counting is auditable.
        val adjustmentSteps = listOf(
            "पूर्वीचे कालबद्ध/आश्वासित लाभ (१२/२४ वर्षे)" to "$priorBenefits",
            "पूर्वीच्या कार्यात्मक पदोन्नती" to "$priorPromotions",
            "एकूण गणले लाभ (३ पैकी)" to "${counted.coerceAtMost(3)} / ३",
            "अनुज्ञेय पुढील लाभ" to "$eligibleTier रा लाभ ($years वर्षे)",
        )

        // Three benefits already counted → no further ASP benefit is admissible.
        if (counted >= 3) {
            return PayFixationOutput(
                titleMr = "आश्वासित प्रगती योजना — पुढील लाभ अनुज्ञेय नाही",
                newBasicPay = input.basicPay,
                resultLabelMr = "वेतन अपरिवर्तित (तीनही लाभ गणले)",
                steps = adjustmentSteps,
                warningMr = "कालबद्ध/आश्वासित लाभ ($priorBenefits) व कार्यात्मक पदोन्नती ($priorPromotions) " +
                    "मिळून तीन किंवा अधिक लाभ गणले गेल्याने पुढील आश्वासित प्रगती लाभ अनुज्ञेय नाही. " +
                    "(दोन पदोन्नती झाल्यास फक्त एकच लाभ; तीन पदोन्नती झाल्यास लाभ नाही.)",
                ruleMr = Gr.ASP_7TH_2019 + "\n" + Gr.MCSR_PAY_1981,
            )
        }

        // Eligibility ceiling: scheme applies only up to level S-20.
        if (input.currentLevel > 20) {
            return PayFixationOutput(
                titleMr = "आश्वासित प्रगती योजना — अपात्र",
                newBasicPay = input.basicPay,
                resultLabelMr = "वेतन अपरिवर्तित",
                steps = adjustmentSteps + ("सध्याचा वेतनस्तर" to "S-${input.currentLevel}"),
                warningMr = "वेतनस्तर एस-२१ व त्यावरील अधिकाऱ्यांना ही योजना लागू नाही (शा.नि. दि.०२.०३.२०१९).",
                ruleMr = Gr.ASP_7TH_2019,
            )
        }

        // Isolated post: scale is GR-fixed, not computed. Shown विभागनिहाय — the officer picks the
        // department + isolated post and its GR-backed assured scale is quoted (no formula).
        if (input.postType == PostType.EKAKI) {
            val picked = ekakiPostByKey(input.isolatedPostKey) ?: EKAKI_POSTS.first()
            return PayFixationOutput(
                titleMr = "आश्वासित प्रगती योजना — एकाकी पद ($tierMr)",
                newBasicPay = input.basicPay,
                resultLabelMr = "एकाकी पदाची आश्वासित वेतनश्रेणी",
                steps = adjustmentSteps + listOf(
                    "विभाग" to picked.deptMr,
                    "एकाकी पद" to picked.postMr,
                    "सेवा कालावधी" to "$years वर्षे",
                    "आश्वासित वेतनश्रेणी" to picked.scaleMr,
                ),
                warningMr = "एकाकी पदांना पदोन्नती साखळी नसल्याने वेतनश्रेणी संबंधित पदाच्या शासन निर्णयाने " +
                    "ठरते (सूत्राने नव्हे). वरील यादीत नसलेल्या एकाकी पदांसाठी आपल्या विभागाचा / पदाचा शा.नि. तपासा.",
                ruleMr = picked.grRef,
            )
        }

        // Regular post: fix like a promotion into the next level, honouring the option.
        val nextLevel = input.nextLevel.coerceIn((input.currentLevel + 1), PayMatrix.MAX_LEVEL)
        val afterIncrement = PayMatrix.nextIncrement(input.basicPay)
        val onBenefit = PayMatrix.fitToLevel(afterIncrement, nextLevel)

        val (newBasic, steps, optionNote) = when (input.promotionOption) {
            PromotionOption.ON_PROMOTION -> Triple(
                onBenefit,
                listOf(
                    "सध्याचे मूळ वेतन (S-${input.currentLevel})" to fmt(input.basicPay),
                    "एक वेतनवाढ (३%)" to fmt(afterIncrement),
                    "लाभाचा वेतनस्तर S-$nextLevel मधील सेल" to fmt(onBenefit),
                ),
                "लाभ मंजुरीच्या दिनांकापासून वेतन निश्चित.",
            )
            PromotionOption.NEXT_INCREMENT_DATE -> {
                val onDate = PayMatrix.fitToLevel(input.basicPay, nextLevel)
                // Two increments fall due together in the lower post on that date: the ordinary
                // annual one, then the FR 22 benefit. Only then is pay placed in the higher level.
                val afterBoth = PayMatrix.nextIncrement(afterIncrement)
                val refixed = PayMatrix.fitToLevel(afterBoth, nextLevel)
                Triple(
                    refixed,
                    listOf(
                        "सध्याचे मूळ वेतन (S-${input.currentLevel})" to fmt(input.basicPay),
                        "लाभ दिनांकाचे वेतन (वाढीशिवाय, S-$nextLevel)" to fmt(onDate),
                        "१) नियमित वार्षिक वेतनवाढ — कनिष्ठ पदात" to fmt(afterIncrement),
                        "२) लाभाची वेतनवाढ (FR २२) — कनिष्ठ पदात" to fmt(afterBoth),
                        "S-$nextLevel मध्ये पुनर्निश्चिती" to fmt(refixed),
                    ),
                    "विकल्प: लाभ दिनांकास ${fmt(onDate)}; नियमित वेतनवाढ दिनांकास दोन वेतनवाढी " +
                        "(नियमित + लाभ) मिळून पुनर्निश्चिती होऊन ${fmt(refixed)}.",
                )
            }
        }

        return PayFixationOutput(
            titleMr = "आश्वासित प्रगती योजना — $tierMr",
            newBasicPay = newBasic,
            // Under the विकल्प, the लाभ date itself carries no increment — that arrives
            // only on the increment date, so arrears run at two rates.
            interimBasicPay = if (input.promotionOption == PromotionOption.NEXT_INCREMENT_DATE)
                PayMatrix.fitToLevel(input.basicPay, nextLevel) else null,
            resultLabelMr = "आश्वासित प्रगती लाभानंतरचे मूळ वेतन",
            steps = adjustmentSteps + steps +
                ("${input.employeeClass.labelMr} — अनुज्ञेय लाभ क्रमांक" to "$eligibleTier / ३"),
            warningMr = "तीन लाभांची योजना (१०/२०/३० वर्षे), एस-२० पर्यंत. पूर्वीचे कालबद्ध/आश्वासित लाभ " +
                "व कार्यात्मक पदोन्नती वजा करून हा $eligibleTier रा लाभ ($years वर्षे) निश्चित केला आहे. " +
                "$optionNote दोन कार्यात्मक पदोन्नती झाल्यास फक्त एकच लाभ; तीन पदोन्नती झाल्यास लाभ नाही.",
            ruleMr = Gr.ASP_7TH_2019 + "\n" + Gr.MCSR_PAY_1981,
        )
    }

    /** Initial pay for direct recruit. */
    private fun calculateInitialDR(input: PayFixationInput): PayFixationOutput {
        val starting = PayMatrix.startingPay(input.currentLevel)
        return PayFixationOutput(
            titleMr = "नवीन नियुक्ती - प्रारंभिक वेतन (S-${input.currentLevel})",
            newBasicPay = starting,
            resultLabelMr = "प्रारंभिक मूळ वेतन (Index १)",
            steps = listOf(
                "नियुक्ती स्तर" to "S-${input.currentLevel}",
                "Index १ चे वेतन" to fmt(starting),
            ),
            warningMr = "नवीन नियुक्तीसाठी सामान्यतः पे मॅट्रिक्सच्या Index १ वर वेतन निश्चित होते. परिविक्षाधीन कालावधीनंतर निर्धारित वाढी मिळतात.",
            ruleMr = Gr.MCSRPR_2019 + " नवीन (सरळसेवा) नियुक्तीचे वेतन संबंधित वेतनस्तराच्या " +
                "Index-१ (प्रारंभिक सेल) वर निश्चित.",
        )
    }

    /**
     * माजी सैनिक पुनर्नियुक्ती वेतन निश्चिती — an ex-serviceman re-employed in a civil post
     * (clerk / watchman / police constable / any post in any department).
     *
     * The re-employed post's pay level is [PayFixationInput.currentLevel], the last military
     * basic drawn is [PayFixationInput.basicPay] and the monthly military pension is
     * [PayFixationInput.pensionAmount]. Fixation follows the re-employed-pensioner rules:
     *   • PBOR (अराजपत्रित)      — pay fixed at the MINIMUM of the civil scale; the entire
     *                              military pension is IGNORED (not deducted); pension continues
     *                              separately. If last military pay exceeds that minimum, the
     *                              protected stage is shown as an admissible alternative.
     *   • Commissioned (राजपत्रित) — last pay PROTECTED (fitted into the civil scale) and the
     *                              pension is DEDUCTED from the pay so fixed.
     */
    private fun calculateExServiceman(input: PayFixationInput): PayFixationOutput {
        val level = input.currentLevel.coerceIn(PayMatrix.MIN_LEVEL, PayMatrix.MAX_LEVEL)
        val minCell = PayMatrix.startingPay(level)
        val lastBasic = input.basicPay
        val pension = input.pensionAmount
        val protectedStage = PayMatrix.fitToLevel(lastBasic, level)   // cell ≥ last drawn
        val isOfficer = input.exRank == ExRank.COMMISSIONED

        return if (isOfficer) {
            val netFromPost = (protectedStage - pension).coerceAtLeast(0)
            PayFixationOutput(
                titleMr = "माजी सैनिक पुनर्नियुक्ती — राजपत्रित अधिकारी (S-$level)",
                newBasicPay = protectedStage,
                resultLabelMr = "पुनर्नियुक्तीनंतरचे निश्चित वेतन (वेतन संरक्षण)",
                steps = listOf(
                    "पदाचा प्रकार" to "राजपत्रित (कमिशन्ड) अधिकारी",
                    "शेवटचे सैनिकी मूळ वेतन" to fmt(lastBasic),
                    "नवीन पदाचा वेतनस्तर — किमान टप्पा" to fmt(minCell),
                    "वेतन संरक्षण — S-$level मधील निश्चित टप्पा" to fmt(protectedStage),
                    "वजा: मासिक सैनिकी निवृत्तीवेतन" to fmt(pension),
                    "पदावरील निव्वळ देय वेतन" to fmt(netFromPost),
                ),
                warningMr = "राजपत्रित अधिकाऱ्याच्या पुनर्नियुक्तीत शेवटचे वेतन संरक्षित करून निवृत्तीवेतन " +
                    "वेतनातून वजा केले जाते. निव्वळ देय = निश्चित वेतन − निवृत्तीवेतन. महागाई भत्ता निश्चित " +
                    "वेतनावर मिळतो. लागू शासन निर्णय व अटी तपासा.",
                ruleMr = Gr.EX_SERVICEMAN,
            )
        } else {
            PayFixationOutput(
                titleMr = "माजी सैनिक पुनर्नियुक्ती — अराजपत्रित (PBOR) (S-$level)",
                newBasicPay = minCell,
                resultLabelMr = "पुनर्नियुक्तीनंतरचे प्रारंभिक वेतन (किमान टप्प्यावर)",
                steps = buildList {
                    add("पदाचा प्रकार" to "अराजपत्रित (जवान / नाईक / हवालदार)")
                    add("शेवटचे सैनिकी मूळ वेतन" to fmt(lastBasic))
                    add("नवीन पदाचा वेतनस्तर — किमान टप्पा" to fmt(minCell))
                    add("निश्चित प्रारंभिक वेतन (किमान टप्प्यावर)" to fmt(minCell))
                    add("मासिक सैनिकी निवृत्तीवेतन (दुर्लक्षित — वजा नाही)" to fmt(pension))
                    if (lastBasic > minCell) {
                        add("वेतन संरक्षण टप्पा (लागू असल्यास — पर्याय)" to fmt(protectedStage))
                    }
                },
                warningMr = "अराजपत्रित (PBOR) माजी सैनिकाचे प्रारंभिक वेतन नवीन पदाच्या किमान टप्प्यावर " +
                    "निश्चित; संपूर्ण सैनिकी निवृत्तीवेतन दुर्लक्षित (वेतनातून वजा होत नाही) व निवृत्तीवेतन " +
                    "स्वतंत्रपणे चालू राहते. शेवटचे सैनिकी वेतन किमान टप्प्यापेक्षा जास्त असल्यास, अटींनुसार " +
                    "वेतन संरक्षणाचा पर्याय (वरील टप्पा) लागू होऊ शकतो.",
                ruleMr = Gr.EX_SERVICEMAN,
            )
        }
    }

    private fun fmt(amount: Int): String =
        "₹" + java.text.NumberFormat.getNumberInstance(java.util.Locale("en", "IN"))
            .format(amount.toLong())

    private data class Quintet(
        val from: String,
        val to: String,
        val factor: Double,
        val effective: String,
        val warning: String?,
    )
}
