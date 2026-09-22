package com.officerdiary.tools

import kotlin.math.roundToLong

/**
 * GPF (भविष्य निर्वाह निधी) progressive-balance calculator.
 *
 * Ledger method:
 *   पहिला महिना : मागील वर्षाची अखेरची शिल्लक + वर्गणी + परतावा + थकबाकी − त्या महिन्यातील उचल
 *   पुढील ११ महिने: मागील महिन्याची अखेरची शिल्लक + वर्गणी + परतावा + थकबाकी − त्या महिन्यातील उचल
 *
 * Interest is NOT accrued month by month; it is worked out once on the progressive balances:
 *   वार्षिक व्याज = (बारा महिन्यांच्या अखेरच्या शिल्लकांची बेरीज) × व्याजदर ÷ १२
 *
 * "परतावा" here is the repayment installment of an advance (a CREDIT). Money taken out —
 * a refundable advance drawn or a non-refundable withdrawal — is a DEBIT.
 */

data class GpfMonthRow(
    val monthMr: String,
    val monthIndex: Int,
    val openingBalance: Long,
    val contribution: Long,        // वर्गणी + त्या महिन्यातील थकबाकी (credit)
    val refund: Long,              // परतावा हप्ता (credit)
    val refundable: Long,          // परतावा उचल — refundable advance drawn (debit)
    val nonRefundable: Long,       // ना-परतावा उचल (debit)
    val closingBalance: Long,      // progressive balance after this month
)

data class GpfOutput(
    val openingBalance: Long,
    val monthlyContribution: Long,
    val ratePct: Double,
    val totalContribution: Long,          // monthly×12 + arrears
    val monthlySubscriptionAnnual: Long,
    val arrears: Long,
    val annualSubscription: Long,
    val interestBearingSubscription: Long,// ≤ ₹5,00,000
    val capExcess: Long,                  // beyond ₹5,00,000 — credited but earns NO interest
    val capExceeded: Boolean,
    val capReachedMonthMr: String?,
    val refundMonthly: Long,              // परतावा हप्ता दरमहा
    val totalRefund: Long,                // वर्षभरातील एकूण परतावा (credit)
    val sumOfClosings: Long,              // बारा अखेरच्या शिल्लकांची बेरीज
    val interestBaseTotal: Long,          // वरील बेरीज वजा व्याज न मिळणारी रक्कम
    val totalInterest: Long,
    val refundableWithdrawal: Long,
    val nonRefundableWithdrawal: Long,
    val closingBalance: Long,             // शेवटची शिल्लक + व्याज
    val rows: List<GpfMonthRow>,
)

object GpfCalculator {

    const val DEFAULT_RATE = 7.1

    /**
     * Interest is allowed only on subscription up to ₹5,00,000 in a financial year. Anything
     * beyond stays in the progressive balance but earns nothing.
     */
    const val ANNUAL_SUBSCRIPTION_CAP = 500_000L

    private val MONTHS_MR = listOf(
        "एप्रिल", "मे", "जून", "जुलै", "ऑगस्ट", "सप्टेंबर",
        "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर", "जानेवारी", "फेब्रुवारी", "मार्च",
    )

    /** Financial-year month index (0 = April … 11 = March) for an epoch-millis date. */
    fun fyMonthIndex(millis: Long): Int {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = millis }
        return ((cal.get(java.util.Calendar.MONTH) - 3) + 12) % 12
    }

    /**
     * @param opening        मागील वर्षाची अखेरची शिल्लक.
     * @param monthly        मासिक वर्गणी.
     * @param refundMonthly  परतावा हप्ता दरमहा (credit).
     * @param refundable     परतावा उचल (debit) and its FY month.
     * @param nonRefundable  ना-परतावा उचल (debit) and its FY month.
     * @param arrears        थकबाकी lump sum (credit) and its FY month.
     */
    fun compute(
        opening: Long,
        monthly: Long,
        ratePct: Double,
        refundable: Long = 0L,
        nonRefundable: Long = 0L,
        refundableMonthIndex: Int? = null,
        nonRefundableMonthIndex: Int? = null,
        arrears: Long = 0L,
        arrearsMonthIndex: Int? = null,
        refundMonthly: Long = 0L,
    ): GpfOutput {
        val rate = ratePct / 100.0

        val monthlyAnnual = monthly * 12
        val annualSubscription = monthlyAnnual + arrears
        val interestBearingSubscription = annualSubscription.coerceAtMost(ANNUAL_SUBSCRIPTION_CAP)
        val capExcess = (annualSubscription - ANNUAL_SUBSCRIPTION_CAP).coerceAtLeast(0L)
        val arrIdx = (arrearsMonthIndex ?: 6).coerceIn(0, 11)
        val refundIdx = if (refundable > 0) (refundableMonthIndex ?: 6).coerceIn(0, 11) else -1
        val nonRefundIdx = if (nonRefundable > 0) (nonRefundableMonthIndex ?: 6).coerceIn(0, 11) else -1

        val rows = ArrayList<GpfMonthRow>(12)
        var running = opening
        var cumulativeSub = 0L      // cumulative subscription, for the ₹5L interest ceiling
        var excessSoFar = 0L        // part of the balance that earns no interest
        var capReachedMonthMr: String? = null
        var sumOfClosings = 0L
        var interestBaseTotal = 0L
        var totalContrib = 0L
        var totalRefund = 0L

        for (i in 0 until 12) {
            val before = running
            val arrearsThisMonth = if (i == arrIdx) arrears else 0L
            val deposit = monthly + arrearsThisMonth

            // Subscription beyond ₹5,00,000 is credited but never earns interest.
            val room = (ANNUAL_SUBSCRIPTION_CAP - cumulativeSub).coerceAtLeast(0L)
            val excessThisMonth = (deposit - room).coerceAtLeast(0L)
            if (capReachedMonthMr == null && capExcess > 0 &&
                cumulativeSub + deposit >= ANNUAL_SUBSCRIPTION_CAP
            ) {
                capReachedMonthMr = MONTHS_MR[i]
            }
            cumulativeSub += deposit
            excessSoFar += excessThisMonth

            val drawRefundable = if (i == refundIdx) refundable else 0L
            val drawNonRefundable = if (i == nonRefundIdx) nonRefundable else 0L

            running = before + deposit + refundMonthly - drawRefundable - drawNonRefundable
            rows += GpfMonthRow(
                monthMr = MONTHS_MR[i],
                monthIndex = i + 1,
                openingBalance = before,
                contribution = deposit,
                refund = refundMonthly,
                refundable = drawRefundable,
                nonRefundable = drawNonRefundable,
                closingBalance = running,
            )
            sumOfClosings += running
            interestBaseTotal += (running - excessSoFar).coerceAtLeast(0L)
            totalContrib += deposit
            totalRefund += refundMonthly
        }

        // वार्षिक व्याज = अखेरच्या शिल्लकांची बेरीज × दर ÷ १२
        val totalInterest = (interestBaseTotal * rate / 12.0).roundToLong()
        val closing = rows.last().closingBalance + totalInterest

        return GpfOutput(
            openingBalance = opening,
            monthlyContribution = monthly,
            ratePct = ratePct,
            totalContribution = totalContrib,
            monthlySubscriptionAnnual = monthlyAnnual,
            arrears = arrears,
            annualSubscription = annualSubscription,
            interestBearingSubscription = interestBearingSubscription,
            capExcess = capExcess,
            capExceeded = capExcess > 0,
            capReachedMonthMr = capReachedMonthMr,
            refundMonthly = refundMonthly,
            totalRefund = totalRefund,
            sumOfClosings = sumOfClosings,
            interestBaseTotal = interestBaseTotal,
            totalInterest = totalInterest,
            refundableWithdrawal = refundable,
            nonRefundableWithdrawal = nonRefundable,
            closingBalance = closing,
            rows = rows,
        )
    }
}
