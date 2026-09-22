package com.officerdiary.tools

import kotlin.math.roundToLong

/**
 * UGC Career Advancement Scheme (CAS) progression for college / university teachers
 * (UGC Regulations 2018, 7th CPC Academic Pay Levels — adopted by Maharashtra).
 *
 * Assistant Professor enters at Academic Level 10 (AGP 6000). Placement to the next level
 * depends on qualification and years of service:
 *   • Ph.D (at joining or within 4 years) → AL-11 after 4 years.
 *   • M.Phil (within 5 years)             → AL-11 after 5 years.
 *   • Neither (within 6 years)            → AL-11 after 6 years.
 * Then AL-11 → AL-12 after 5 years; AL-12 → AL-13A (Associate Professor) after 3 years,
 * ONLY if Ph.D has been obtained; AL-13A → AL-14 (Professor) after a further 3 years.
 *
 * On top of the timeline this also computes the actual PAY FIXATION at each stage — the basic
 * grows by annual increments (3 %, rounded to ₹100) while in a level, and on promotion one
 * increment is given and the pay is placed in the higher academic level's cell (FR-22 / CAS) —
 * reusing [UgcFixation]. DA and HRA (at the supplied rates) give the monthly emoluments, and the
 * वेतन फरक (difference) column shows the monthly increase at each promotion.
 *
 * Figures are indicative — verify against the applicable UGC / State GR and service conditions.
 */

enum class UgcQualPath(val labelMr: String, val yearsToAl11: Int) {
    PHD("पीएच.डी. (नियुक्तीवेळी किंवा ४ वर्षांत)", 4),
    MPHIL("एम.फिल. (५ वर्षांत)", 5),
    NONE("पदवी नाही (६ वर्षांत)", 6),
}

data class CasStage(
    val designationMr: String,
    val academicLevel: String,   // AL-10, AL-11, AL-12, AL-13A, AL-14
    val agp: Int,                // Academic Grade Pay
    val entryPay: Int,           // level's Cell-1 entry pay
    val dateMr: String,          // eligibility date (or "—" when not admissible)
    val noteMr: String,
    val eligible: Boolean = true,
    // Pay fixation at this stage:
    val fixedBasic: Int = 0,     // fixed basic in this level
    val preFixBasic: Int = 0,    // basic just before the CAS increment (0 at the entry stage)
    val da: Long = 0,            // DA on the fixed basic
    val hra: Long = 0,           // HRA on the fixed basic
    val total: Long = 0,         // basic + DA + HRA (monthly emoluments)
    val diff: Long = 0,          // monthly increase over the previous stage
    val dateMillis: Long = 0,    // eligibility date in epoch millis (0 when not admissible)
)

object UgcCasProgression {

    /** 7th CPC UGC academic-level entry pays (notified). */
    const val AL10 = 57_700
    const val AL11 = 68_900
    const val AL12 = 79_800
    const val AL13A = 1_31_400
    const val AL14 = 1_44_200

    const val RULE =
        "UGC विनियम २०१८ — सेवांतर्गत करिअर उन्नयन योजना (CAS). सहायक प्राध्यापक AL-10 (AGP ६०००) पासून " +
        "प्रारंभ; पीएच.डी./एम.फिल.नुसार ४/५/६ वर्षांनी AL-11 (AGP ७०००), नंतर ५ वर्षांनी AL-12 (AGP ८०००), " +
        "पीएच.डी. असल्यास ३ वर्षांनी AL-13A सहयोगी प्राध्यापक (AGP ९०००) व नंतर ३ वर्षांनी AL-14 प्राध्यापक " +
        "(AGP १००००). पदोन्नतीवेळी FR २२ नुसार एक वेतनवाढ देऊन वरिष्ठ स्तरात वेतन निश्चित; वार्षिक वेतनवाढ ३%, " +
        "₹१०० ला पूर्णांकित. अचूकतेसाठी लागू UGC / राज्य शासन निर्णय व सेवा अटी तपासा."

    private fun plusYears(millis: Long, years: Int): Long =
        java.util.Calendar.getInstance().apply {
            timeInMillis = millis
            add(java.util.Calendar.YEAR, years)
        }.timeInMillis

    /**
     * Climb from [fromBasic]: apply [years] annual increments in the present level, then one CAS
     * increment and place the pay in academic level [toIdx]. Returns (basic before CAS increment,
     * fixed basic in the new level).
     */
    private fun climb(fromBasic: Int, years: Int, toIdx: Int): Pair<Int, Int> {
        var b = fromBasic
        repeat(years) { b = UgcFixation.nextIncrement(b) }
        val fixed = UgcFixation.fitToLevel(UgcFixation.nextIncrement(b), toIdx)
        return b to fixed
    }

    private fun stage(
        desig: String, level: String, agp: Int, entryPay: Int, dateMr: String, note: String,
        eligible: Boolean, fixedBasic: Int, preFix: Int, daPct: Double, hraPct: Double, dateMillis: Long,
    ): CasStage {
        val da = if (eligible) (fixedBasic * daPct / 100.0).roundToLong() else 0L
        val hra = if (eligible) (fixedBasic * hraPct / 100.0).roundToLong() else 0L
        val total = if (eligible) fixedBasic + da + hra else 0L
        return CasStage(desig, level, agp, entryPay, dateMr, note, eligible, fixedBasic, preFix, da, hra, total, 0L, dateMillis)
    }

    fun compute(
        joinMillis: Long,
        path: UgcQualPath,
        gotPhd: Boolean,
        startingBasic: Int = 0,
        daPct: Double = 0.0,
        hraPct: Double = 0.0,
    ): List<CasStage> {
        val hasPhd = path == UgcQualPath.PHD || gotPhd
        val al11Date = plusYears(joinMillis, path.yearsToAl11)
        val al12Date = plusYears(al11Date, 5)
        val al13aDate = plusYears(al12Date, 3)
        val al14Date = plusYears(al13aDate, 3)

        // Pay-fixation ladder.
        val basic10 = if (startingBasic > 0) startingBasic else AL10
        val (pre11, fixed11) = climb(basic10, path.yearsToAl11, 1)
        val (pre12, fixed12) = climb(fixed11, 5, 2)
        val (pre13, fixed13) = climb(fixed12, 3, 3)
        val (pre14, fixed14) = climb(fixed13, 3, 4)

        val raw = ArrayList<CasStage>()
        raw += stage("सहायक प्राध्यापक (Assistant Professor)", "AL-10", 6000, AL10,
            PayFixation.formatDateMr(joinMillis), "नियुक्तीवेळचा प्रारंभिक स्तर.", true, basic10, 0, daPct, hraPct, joinMillis)
        raw += stage("सहायक प्राध्यापक (Assistant Professor)", "AL-11", 7000, AL11,
            PayFixation.formatDateMr(al11Date), "${path.yearsToAl11} वर्षे सेवेनंतर (${path.labelMr}).",
            true, fixed11, pre11, daPct, hraPct, al11Date)
        raw += stage("सहायक प्राध्यापक — वरिष्ठ (Assistant Professor)", "AL-12", 8000, AL12,
            PayFixation.formatDateMr(al12Date), "AL-11 वर ५ वर्षे सेवेनंतर.", true, fixed12, pre12, daPct, hraPct, al12Date)
        if (hasPhd) {
            raw += stage("सहयोगी प्राध्यापक (Associate Professor)", "AL-13A", 9000, AL13A,
                PayFixation.formatDateMr(al13aDate), "AL-12 वर ३ वर्षे सेवेनंतर (पीएच.डी. आवश्यक).",
                true, fixed13, pre13, daPct, hraPct, al13aDate)
            raw += stage("प्राध्यापक (Professor)", "AL-14", 10000, AL14,
                PayFixation.formatDateMr(al14Date), "AL-13A वर ३ वर्षे सेवेनंतर.", true, fixed14, pre14, daPct, hraPct, al14Date)
        } else {
            raw += stage("सहयोगी प्राध्यापक (Associate Professor)", "AL-13A", 9000, AL13A,
                "—",
                "पीएच.डी. न मिळाल्याने सहयोगी प्राध्यापक पदोन्नती व AGP ९०००/- (AL-13A) अनुज्ञेय नाही. " +
                    "पीएच.डी. मिळाल्यावर AL-12 वरील ३ वर्षे पूर्ण झाल्यास लाभ मिळेल.",
                false, 0, 0, daPct, hraPct, 0L)
        }

        // वेतन फरक — monthly increase over the previous eligible stage.
        var prevTotal = 0L
        val out = ArrayList<CasStage>(raw.size)
        raw.forEachIndexed { i, s ->
            if (!s.eligible) { out += s.copy(diff = 0L); return@forEachIndexed }
            val d = if (i == 0) 0L else s.total - prevTotal
            prevTotal = s.total
            out += s.copy(diff = d)
        }
        return out
    }
}
