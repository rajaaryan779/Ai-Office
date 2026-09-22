package com.officerdiary.tools

import kotlin.math.roundToLong

/**
 * Pension calculator — Maharashtra State Government
 * (Maharashtra Civil Services (Pension) Rules, 1982; 7th CPC / MCSRPR-2019).
 *
 * - Superannuation / Service pension (सेवानिवृत्ती वेतन): 50% of last drawn Basic Pay
 *   (for qualifying service of 10 years or more; the 33-year linkage was removed
 *   from 1.1.2006). Dearness Relief (DR) is added on top at the notified rate.
 * - Family pension (कुटुंब निवृत्तिवेतन):
 *     • Normal   = 30% of last drawn Basic Pay.
 *     • Enhanced = 50% of last drawn Basic Pay, for 7 years from death OR until the
 *       deceased would have attained age 67, whichever is earlier (then normal 30%).
 * - Commutation (वेतन रूपांतर): up to 40% of pension may be commuted for a lump sum
 *   = commuted monthly pension × 12 × commutation factor (age next birthday).
 *   The commuted portion is restored after 15 years.
 *
 * Commutation table: the official Government commutation table (in force from the
 * 6th CPC revision, adopted by Maharashtra) — "commutation value for a pension of
 * ₹1 per annum", by age next birthday.
 */
/** The four retirement/exit scenarios the pension ready-reckoner covers. */
enum class PensionScenario(val labelMr: String) {
    SUPERANNUATION("सेवानिवृत्ती"),
    VOLUNTARY("स्वेच्छानिवृत्ती"),
    RESIGNATION("राजीनामा"),
    DEATH("सेवेत मृत्यू"),
}

/** Governing-rule text and eligibility for each scenario (MCS Pension Rules, 1982). */
object PensionRules {
    const val SUPERANNUATION =
        "म.ना.से. (निवृत्तिवेतन) नियम, १९८२ — किमान १० वर्षे अर्हताकारी सेवेनंतर निवृत्तिवेतन = " +
        "अंतिम मूळ वेतनाच्या ५०%. महागाई सवलत (DR) वेगळी. ४०% पर्यंत अंशराशीकरण; १५ वर्षांनंतर पूर्ववत. " +
        "सोबत सेवोपदान (नियम ११६) व रजा रोखीकरण."
    const val VOLUNTARY =
        "म.ना.से. (निवृत्तिवेतन) नियम, १९८२ — स्वेच्छानिवृत्तीसाठी किमान २० वर्षे अर्हताकारी सेवा आवश्यक. " +
        "५ वर्षांपर्यंत सेवा-वाढ (weightage) मिळते, परंतु ती नियत वयोमानाच्या (५८/६०) सेवेपेक्षा अधिक नसावी. " +
        "निवृत्तिवेतन सेवानिवृत्तीप्रमाणेच अंतिम मूळ वेतनाच्या ५०%."
    const val RESIGNATION =
        "राजीनाम्यामुळे मागील सेवा जप्त (forfeiture of past service) होते — त्यामुळे निवृत्तिवेतन व " +
        "सेवोपदान (DCRG) अनुज्ञेय नाही. फक्त स्वतःची भविष्य निर्वाह निधी (GPF)/NPS शिल्लक व रजा रोखीकरण मिळते. " +
        "(तांत्रिक राजीनामा — नवीन शासकीय पदावर रुजू होण्यासाठी — याला ही जप्ती लागू होत नाही.)"
    const val DEATH =
        "सेवेत मृत्यू झाल्यास कुटुंब निवृत्तिवेतन देय: वाढीव दराने ५०% — मृत्यूपासून ७ वर्षे किंवा मयत " +
        "कर्मचाऱ्याचे वय ६७ पर्यंत (यापैकी जे आधी) — त्यानंतर सामान्य ३०%. कुटुंब निवृत्तिवेतनास किमान सेवेची " +
        "अट नाही. सोबत मृत्यू उपदान (नियम ११७) कुटुंबास देय."

    fun forScenario(s: PensionScenario): String = when (s) {
        PensionScenario.SUPERANNUATION -> SUPERANNUATION
        PensionScenario.VOLUNTARY -> VOLUNTARY
        PensionScenario.RESIGNATION -> RESIGNATION
        PensionScenario.DEATH -> DEATH
    }

    /** Minimum qualifying service (years) for the scenario; null where not applicable. */
    fun minQualifyingYears(s: PensionScenario): Int? = when (s) {
        PensionScenario.SUPERANNUATION -> 10
        PensionScenario.VOLUNTARY -> 20
        PensionScenario.RESIGNATION -> null
        PensionScenario.DEATH -> null
    }
}

object PensionCalculator {

    /** age at next birthday → commutation factor (official Government commutation table). */
    private val COMMUTATION_FACTORS = mapOf(
        50 to 8.808, 51 to 8.768, 52 to 8.724, 53 to 8.678, 54 to 8.627,
        55 to 8.572, 56 to 8.512, 57 to 8.446, 58 to 8.371, 59 to 8.287,
        60 to 8.194, 61 to 8.093, 62 to 7.982, 63 to 7.862, 64 to 7.731,
        65 to 7.591, 66 to 7.431, 67 to 7.262, 68 to 7.083, 69 to 6.897,
        70 to 6.703,
    )

    /** factor for the age at next birthday (after retirement), clamped to the table. */
    fun factorForAge(ageNextBirthday: Int): Double {
        if (ageNextBirthday <= 50) return COMMUTATION_FACTORS[50]!!
        if (ageNextBirthday >= 70) return COMMUTATION_FACTORS[70]!!
        return COMMUTATION_FACTORS[ageNextBirthday] ?: 8.194
    }

    data class Output(
        val lastBasic: Long,
        val daPct: Double,
        val servicePensionMonthly: Long,
        val servicePensionDaMonthly: Long,
        val servicePensionTotalMonthly: Long,
        val familyPensionMonthly: Long,            // normal 30%
        val familyPensionDaMonthly: Long,
        val familyPensionTotalMonthly: Long,
        val familyPensionEnhancedMonthly: Long,    // enhanced 50%
        val familyPensionEnhancedDaMonthly: Long,
        val familyPensionEnhancedTotalMonthly: Long,
        val commutationPct: Double,
        val ageNextBirthday: Int,
        val commutationFactor: Double,
        val commutedAmountMonthly: Long,
        val lumpSumCommutation: Long,
        val reducedPensionMonthly: Long,
        val reducedPensionTotalMonthly: Long,
    )

    fun compute(
        lastBasic: Long,
        daPct: Double,
        commutationPct: Double,
        ageNextBirthday: Int,
    ): Output {
        val sp = (lastBasic * 0.50).roundToLong()          // superannuation pension = 50%
        val fpNormal = (lastBasic * 0.30).roundToLong()    // normal family pension = 30%
        val fpEnhanced = (lastBasic * 0.50).roundToLong()  // enhanced family pension = 50%

        val spDa = (sp * daPct / 100.0).roundToLong()
        val fpDa = (fpNormal * daPct / 100.0).roundToLong()
        val fpEnhDa = (fpEnhanced * daPct / 100.0).roundToLong()

        val cpct = commutationPct.coerceIn(0.0, 40.0)
        val factor = factorForAge(ageNextBirthday)
        val commutedMonthly = (sp * cpct / 100.0).roundToLong()
        val lumpSum = (commutedMonthly * factor * 12).roundToLong()
        val reduced = sp - commutedMonthly
        val reducedDa = (reduced * daPct / 100.0).roundToLong()

        return Output(
            lastBasic = lastBasic,
            daPct = daPct,
            servicePensionMonthly = sp,
            servicePensionDaMonthly = spDa,
            servicePensionTotalMonthly = sp + spDa,
            familyPensionMonthly = fpNormal,
            familyPensionDaMonthly = fpDa,
            familyPensionTotalMonthly = fpNormal + fpDa,
            familyPensionEnhancedMonthly = fpEnhanced,
            familyPensionEnhancedDaMonthly = fpEnhDa,
            familyPensionEnhancedTotalMonthly = fpEnhanced + fpEnhDa,
            commutationPct = cpct,
            ageNextBirthday = ageNextBirthday,
            commutationFactor = factor,
            commutedAmountMonthly = commutedMonthly,
            lumpSumCommutation = lumpSum,
            reducedPensionMonthly = reduced,
            reducedPensionTotalMonthly = reduced + reducedDa,
        )
    }
}
