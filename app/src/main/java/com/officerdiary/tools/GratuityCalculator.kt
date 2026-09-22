package com.officerdiary.tools

import kotlin.math.min
import kotlin.math.roundToLong

/**
 * उपदान (Gratuity) calculator — Maharashtra State Government
 * (Maharashtra Civil Services (Pension) Rules, 1982 — mirrors CCS Pension Rules).
 *
 * Emoluments = last drawn Basic Pay + Dearness Allowance.
 * One "six-monthly period" = 6 months of qualifying service.
 *
 * ── Retirement Gratuity (सेवानिवृत्ती उपदान), Rule 116 ──
 *   = 1/4 × emoluments × completed six-monthly periods
 *   Maximum 16½ × emoluments (i.e. 66 periods / 33 years).
 *
 * ── Death Gratuity (मृत्यू उपदान), Rule 117 ── slab by qualifying service:
 *   < 1 year            : 2 × emoluments
 *   1 to < 5 years      : 6 × emoluments
 *   5 to < 11 years     : 12 × emoluments
 *   11 to < 20 years    : 20 × emoluments
 *   20 years and above  : 1/2 × emoluments × six-monthly periods (max 33 × emoluments)
 *
 * Overall ceiling for both: ₹20,00,000 (current revised limit).
 */
enum class GratuityType(val labelMr: String) {
    RETIREMENT("सेवानिवृत्ती उपदान"),
    DEATH("मृत्यू उपदान"),
}

object GratuityCalculator {

    private const val MAX_HALF_YEARS = 66          // 33 years
    private const val MAX_GRATUITY = 2_000_000L    // ₹20 lakh ceiling

    data class Output(
        val type: GratuityType,
        val basic: Long,
        val daPct: Double,
        val da: Long,
        val emolument: Long,                  // basic + da
        val totalMonths: Int,
        val sixMonthlyPeriods: Int,           // used in the formula (capped)
        val multipleLabelMr: String,          // e.g. "१/४ × सहामाही × ६६" or "१२ × वेतन"
        val rawGratuity: Long,
        val cappedAtCeiling: Boolean,
        val payableGratuity: Long,
        val ruleMr: String,
    )

    fun compute(
        type: GratuityType,
        basic: Long,
        daPct: Double,
        completedYears: Int,
        completedMonths: Int,
    ): Output {
        val da = (basic * daPct / 100.0).roundToLong()
        val emolument = basic + da
        val totalMonths = completedYears * 12 + completedMonths
        // MCS (Pension) Rules 1982, Rule 49(2): qualifying service is reckoned in
        // six-monthly periods, and a fraction of a year of 3 months and above is
        // treated as ONE completed six-monthly period (rounded up); under 3 months
        // is ignored. So: full periods + 1 if the leftover months are >= 3.
        val periods = totalMonths / 6 + if (totalMonths % 6 >= 3) 1 else 0
        val cappedPeriods = min(periods, MAX_HALF_YEARS)

        val raw: Long
        val multipleLabel: String
        val rule: String

        if (type == GratuityType.RETIREMENT) {
            raw = (emolument.toDouble() * 0.25 * cappedPeriods).roundToLong()
            multipleLabel = "१/४ × वेतन × $cappedPeriods सहामाही"
            rule = "म.ना.से. (निवृत्तिवेतन) नियम, १९८२ — नियम ११६: सेवानिवृत्ती उपदान = " +
                "प्रत्येक पूर्ण सहामाही सेवेसाठी वेतनाच्या (मूळ वेतन + महागाई भत्ता) १/४, " +
                "कमाल १६½ पट वेतन. कमाल मर्यादा ₹२०,००,००० (शा.नि. वित्त विभाग, दि. १०.१०.२०२४)."
        } else {
            val years = totalMonths / 12
            when {
                totalMonths < 12 -> {           // < 1 year
                    raw = emolument * 2
                    multipleLabel = "२ × वेतन (१ वर्षाखालील सेवा)"
                }
                years < 5 -> {                  // 1 to < 5 years
                    raw = emolument * 6
                    multipleLabel = "६ × वेतन (१ ते ५ वर्षे)"
                }
                years < 11 -> {                 // 5 to < 11 years
                    raw = emolument * 12
                    multipleLabel = "१२ × वेतन (५ ते ११ वर्षे)"
                }
                years < 20 -> {                 // 11 to < 20 years
                    raw = emolument * 20
                    multipleLabel = "२० × वेतन (११ ते २० वर्षे)"
                }
                else -> {                       // 20 years and above
                    val byPeriods = (emolument.toDouble() * 0.5 * cappedPeriods).roundToLong()
                    raw = min(byPeriods, emolument * 33)     // max 33 × emoluments
                    multipleLabel = "१/२ × वेतन × $cappedPeriods सहामाही (कमाल ३३ पट)"
                }
            }
            rule = "म.ना.से. (निवृत्तिवेतन) नियम, १९८२ — नियम ११७: मृत्यू उपदान सेवा-कालावधीनुसार " +
                "टप्प्याने: <१ वर्ष = २×, १–५ = ६×, ५–११ = १२×, ११–२० = २०×, २०+ = १/२ × सहामाही (कमाल ३३×). " +
                "कमाल मर्यादा ₹२०,००,००० (शा.नि. वित्त विभाग, दि. १०.१०.२०२४)."
        }

        val payable = min(raw, MAX_GRATUITY)
        return Output(
            type = type,
            basic = basic,
            daPct = daPct,
            da = da,
            emolument = emolument,
            totalMonths = totalMonths,
            sixMonthlyPeriods = cappedPeriods,
            multipleLabelMr = multipleLabel,
            rawGratuity = raw,
            cappedAtCeiling = raw > MAX_GRATUITY,
            payableGratuity = payable,
            ruleMr = rule,
        )
    }
}
