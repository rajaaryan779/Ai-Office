package com.officerdiary.tools

import kotlin.math.roundToLong

/**
 * GIS — Maharashtra State Government Employees' Group Insurance Scheme (समूह विमा योजना, 1982).
 *
 * Class-wise monthly subscription & insurance cover (per the current GIS GR,
 * Directorate of Accounts & Treasuries / mahakosh):
 *   Class I  (Group A): ₹960/mo  → cover ₹9,60,000
 *   Class II (Group B): ₹480/mo  → cover ₹4,80,000
 *   Class III(Group C): ₹240/mo  → cover ₹2,40,000
 *   Class IV (Group D): ₹60/mo   → cover ₹60,000
 * Each subscription is split 30% Insurance Fund + 70% Savings Fund. The Savings
 * Fund accumulates with interest (compounded monthly) and is paid on retirement.
 *
 * A career is modelled as periods in each class from Class IV up to Class I
 * (joining → retirement). The savings balance carries forward across promotions,
 * and the insurance cover is that of the highest class reached.
 */

enum class GisClass(
    val labelMr: String,
    val subscription: Int,   // monthly GIS subscription (₹)
    val cover: Int,          // insurance cover (₹)
) {
    IV("वर्ग ४ (गट ड)", 60, 60_000),
    III("वर्ग ३ (गट क)", 240, 2_40_000),
    II("वर्ग २ (गट ब)", 480, 4_80_000),
    I("वर्ग १ (गट अ)", 960, 9_60_000),
}

data class GisClassPeriod(val cls: GisClass, val years: Int)

data class GisPhaseRow(
    val clsLabelMr: String,
    val years: Int,
    val monthlySavings: Long,
    val contributed: Long,
    val balanceEnd: Long,
)

data class GisOutput(
    val ratePct: Double,
    val totalYears: Int,
    val totalContributed: Long,
    val totalInterest: Long,
    val maturity: Long,
    val insuranceCover: Long,
    val phases: List<GisPhaseRow>,
)

object GisCalculator {

    const val DEFAULT_RATE = 7.5      // savings-fund interest p.a. (editable per GR)
    const val SAVINGS_PCT = 70.0      // savings portion of subscription

    /** Accumulate the savings fund across class periods (IV → I), in order given. */
    fun compute(periods: List<GisClassPeriod>, ratePct: Double): GisOutput {
        val i = ratePct / 1200.0
        var balance = 0.0
        var contributed = 0.0
        var totalYears = 0
        var cover = 0L
        val phases = mutableListOf<GisPhaseRow>()
        for (p in periods) {
            if (p.years <= 0) continue
            val monthlySavings = p.cls.subscription * SAVINGS_PCT / 100.0
            var phaseContrib = 0.0
            repeat(p.years * 12) {
                balance = balance * (1 + i) + monthlySavings
                contributed += monthlySavings
                phaseContrib += monthlySavings
            }
            totalYears += p.years
            cover = p.cls.cover.toLong()    // highest class reached so far
            phases += GisPhaseRow(
                clsLabelMr = p.cls.labelMr,
                years = p.years,
                monthlySavings = monthlySavings.roundToLong(),
                contributed = phaseContrib.roundToLong(),
                balanceEnd = balance.roundToLong(),
            )
        }
        val maturity = balance.roundToLong()
        return GisOutput(
            ratePct = ratePct,
            totalYears = totalYears,
            totalContributed = contributed.roundToLong(),
            totalInterest = (balance - contributed).roundToLong(),
            maturity = maturity,
            insuranceCover = cover,
            phases = phases,
        )
    }
}
