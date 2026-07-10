package com.officerdiary.tools

import kotlin.math.roundToLong

/**
 * GPF interest calculator (General Provident Fund — भविष्य निर्वाह निधी).
 *
 * Maharashtra govt GPF interest follows the central rate. Currently 7.1% p.a.,
 * compounded annually. Monthly subscriptions earn interest from the month of
 * deposit per the standard GPF calculation:
 *   Interest for the year = (Opening balance × rate)
 *                         + sum over months of (monthly contribution × rate × months_remaining / 12)
 *
 * This calculator shows month-by-month accrual and the year-end balance.
 */

data class GpfMonthRow(
    val monthMr: String,
    val monthIndex: Int,
    val openingBalance: Long,
    val contribution: Long,
    val interestAccrued: Long,
    val closingBalance: Long,
)

data class GpfOutput(
    val openingBalance: Long,
    val monthlyContribution: Long,
    val ratePct: Double,
    val totalContribution: Long,
    val totalInterest: Long,
    val closingBalance: Long,
    val rows: List<GpfMonthRow>,
)

object GpfCalculator {

    const val DEFAULT_RATE = 7.1

    private val MONTHS_MR = listOf(
        "एप्रिल", "मे", "जून", "जुलै", "ऑगस्ट", "सप्टेंबर",
        "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर", "जानेवारी", "फेब्रुवारी", "मार्च",
    )

    fun compute(opening: Long, monthly: Long, ratePct: Double): GpfOutput {
        val rate = ratePct / 100.0
        val rows = mutableListOf<GpfMonthRow>()
        var running = opening
        var totalContrib = 0L
        var totalInterest = 0L
        for (i in 0 until 12) {
            // Interest on opening balance for full year, but accrued monthly:
            // here we use the standard GPF formula where each month's deposit
            // earns interest for the remaining months of the FY.
            val monthsRemaining = 12 - i
            val openingPart = (opening * rate / 12.0).roundToLong()
            val contribPart = (monthly * rate * monthsRemaining / 12.0).roundToLong()
            val interestThisMonth = openingPart + contribPart
            val before = running
            running += monthly
            rows += GpfMonthRow(
                monthMr = MONTHS_MR[i],
                monthIndex = i + 1,
                openingBalance = before,
                contribution = monthly,
                interestAccrued = interestThisMonth,
                closingBalance = running,
            )
            totalContrib += monthly
            totalInterest += interestThisMonth
        }
        val closing = opening + totalContrib + totalInterest
        return GpfOutput(
            openingBalance = opening,
            monthlyContribution = monthly,
            ratePct = ratePct,
            totalContribution = totalContrib,
            totalInterest = totalInterest,
            closingBalance = closing,
            rows = rows,
        )
    }
}
