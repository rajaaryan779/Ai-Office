package com.officerdiary.tools

import kotlin.math.roundToLong

/**
 * Dearness Allowance (महागाई भत्ता) calculator.
 *
 * Maharashtra govt rates follow Central DA rates with a small lag. As of
 * the AICPI projection used here:
 *   - From 01.01.2024: 50%
 *   - From 01.07.2024: 53%
 *   - From 01.01.2025: 55%
 *   - From 01.07.2025: 58% (projected — finalised on AICPI)
 *
 * Update these constants when the official notification arrives.
 */

data class DaRate(val effectiveLabelMr: String, val percent: Double)

object DaCalculator {

    val RATES: List<DaRate> = listOf(
        DaRate("०१.०१.२०२४ पासून — ५०%", 50.0),
        DaRate("०१.०७.२०२४ पासून — ५३%", 53.0),
        DaRate("०१.०१.२०२५ पासून — ५५%", 55.0),
        DaRate("०१.०७.२०२५ पासून — ५८% (अंदाजे)", 58.0),
    )

    data class Output(
        val basic: Long,
        val ratePct: Double,
        val monthlyDa: Long,
        val annualDa: Long,
        val totalEmolument: Long,
    )

    fun compute(basic: Long, ratePct: Double): Output {
        val monthly = (basic * ratePct / 100.0).roundToLong()
        val annual = monthly * 12
        return Output(
            basic = basic,
            ratePct = ratePct,
            monthlyDa = monthly,
            annualDa = annual,
            totalEmolument = basic + monthly,
        )
    }

    data class ArrearsOutput(
        val basic: Long,
        val oldRatePct: Double,
        val newRatePct: Double,
        val months: Int,
        val arrearsPerMonth: Long,
        val totalArrears: Long,
    )

    fun computeArrears(basic: Long, oldRatePct: Double, newRatePct: Double, months: Int): ArrearsOutput {
        val perMonth = ((newRatePct - oldRatePct) / 100.0 * basic).roundToLong()
        return ArrearsOutput(
            basic = basic,
            oldRatePct = oldRatePct,
            newRatePct = newRatePct,
            months = months,
            arrearsPerMonth = perMonth,
            totalArrears = perMonth * months,
        )
    }
}
