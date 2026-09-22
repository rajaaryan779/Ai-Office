package com.officerdiary.tools

import kotlin.math.roundToLong

/**
 * Dearness Allowance (महागाई भत्ता) calculator.
 *
 * Maharashtra govt rates follow Central DA rates with a small lag:
 *   - From 01.01.2024: 50%
 *   - From 01.07.2024: 53%
 *   - From 01.01.2025: 55%
 *   - From 01.07.2025: 58%
 *   - From 01.01.2026: 60%  (Maharashtra Finance Dept, May 2026)
 *
 * Listed oldest → newest; the screen defaults to the last (current) rate.
 * Update this list when the next notification arrives.
 */

data class DaRate(val effectiveLabelMr: String, val percent: Double)

object DaCalculator {

    val RATES: List<DaRate> = listOf(
        DaRate("०१.०१.२०२४ पासून — ५०%", 50.0),
        DaRate("०१.०७.२०२४ पासून — ५३%", 53.0),
        DaRate("०१.०१.२०२५ पासून — ५५%", 55.0),
        DaRate("०१.०७.२०२५ पासून — ५८%", 58.0),
        DaRate("०१.०१.२०२६ पासून — ६०%", 60.0),
    )

    private val MONTHS_MR = listOf(
        "जानेवारी", "फेब्रुवारी", "मार्च", "एप्रिल", "मे", "जून",
        "जुलै", "ऑगस्ट", "सप्टेंबर", "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर",
    )
    private const val DEV = "०१२३४५६७८९"
    private fun dev(s: String): String =
        s.map { if (it in '0'..'9') DEV[it - '0'] else it }.joinToString("")

    /** NPS employee contribution rate applied to the DA difference. */
    private const val NPS_RATE = 0.10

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

    /** One month row of the महागाई भत्ता फरक विवरणपत्र. */
    data class DaDiffRow(
        val monthLabel: String,
        /** Days of this month inside the arrears period, and days the month has. */
        val days: Int,
        val daysInMonth: Int,
        val daDrawn: Long,     // DA actually drawn at the old rate (प्राप्त)
        val daDue: Long,       // DA due at the revised rate (देय)
        val difference: Long,  // daDue − daDrawn
        val nps: Long,         // 10% of the difference, when the employee is on NPS/DCPS
    )

    data class DaDiffStatement(
        val basic: Long,
        val oldRatePct: Double,
        val newRatePct: Double,
        val months: Int,
        /** Full-month arrears (both ends whole) — the familiar per-month figure. */
        val perMonthDiff: Long,
        val totalDays: Int,
        val totalDrawn: Long,
        val totalDue: Long,
        val totalDifference: Long,
        val totalNps: Long,
        val netPayable: Long,   // total difference − total NPS
        val rows: List<DaDiffRow>,
    )

    /**
     * Month-wise DA-arrears difference statement over an exact **From → To** period, paid by
     * the day.
     *
     * A revised DA rate is notified with retrospective effect; the employee keeps drawing the
     * old rate in the interim and is owed the difference. Each month shows DA drawn (old rate)
     * vs DA due (new rate); the two end months earn only the days that fall inside the period,
     * so a rate effective on the 12th does not silently pay the preceding eleven days. Whole
     * months in between are untouched, so the common case still gives exact, familiar figures.
     *
     * @param npsApplicable  deduct the 10% NPS/DCPS contribution on the DA difference — true
     *                       only for employees appointed on or after 01.11.2005.
     */
    fun differenceStatement(
        basic: Long,
        oldRatePct: Double,
        newRatePct: Double,
        fromMillis: Long,
        toMillis: Long,
        npsApplicable: Boolean = false,
    ): DaDiffStatement {
        fun da(rate: Double) = (basic * rate / 100.0).roundToLong()
        fun part(full: Long, days: Int, inMonth: Int): Long =
            if (days >= inMonth || inMonth <= 0) full
            else (full.toDouble() * days / inMonth).roundToLong()

        val fullDrawn = da(oldRatePct)
        val fullDue = da(newRatePct)

        val from = midnight(fromMillis)
        val to = midnight(toMillis)
        val rows = ArrayList<DaDiffRow>()
        val cur = (from.clone() as java.util.Calendar).apply {
            set(java.util.Calendar.DAY_OF_MONTH, 1)
        }
        while (cur.timeInMillis <= to.timeInMillis) {
            val y = cur.get(java.util.Calendar.YEAR)
            val m = cur.get(java.util.Calendar.MONTH)
            val actualLast = cur.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
            val periodFirst =
                if (y == from.get(java.util.Calendar.YEAR) && m == from.get(java.util.Calendar.MONTH))
                    from.get(java.util.Calendar.DAY_OF_MONTH) else 1
            val periodLast =
                if (y == to.get(java.util.Calendar.YEAR) && m == to.get(java.util.Calendar.MONTH))
                    to.get(java.util.Calendar.DAY_OF_MONTH) else actualLast
            /*
             * ३० दिवसांचा महिना — शासकीय वेतन गणनेतील प्रचलित संकेत.
             *
             * प्रत्येक महिना ३० दिवसांचा मानला जातो, फेब्रुवारीसुद्धा. त्यामुळे:
             *   • पूर्ण महिना (कितीही दिवसांचा) = ३० दिवस = पूर्ण वेतन
             *   • अपूर्ण महिना = प्रत्यक्ष दिवस / ३०
             *
             * अंश व छेद दोन्ही याच संकेतावर आहेत, त्यामुळे गणना सुसंगत राहते.
             * (पूर्वी दोन्ही टोके ३० वर मर्यादित केल्याने ३० व ३१ एकाच दिवसात
             * विलीन होत होती व ३१ तारखेचा दिवस गळत होता — ते दुरुस्त आहे.)
             */
            val inMonth = 30
            // दोन्ही टोके ३० वर मर्यादित केल्यास ३० व ३१ ही एकाच दिवसात विलीन होत होती
            // व अपूर्ण महिन्याच्या ३१ तारखेचा एक दिवस गळत होता. म्हणून आता संपूर्ण
            // कालावधी (span) मोजून त्यावर ३० ची मर्यादा लावली आहे.
            val days = if (periodFirst == 1 && periodLast == actualLast) 30
                else (periodLast - periodFirst + 1).coerceIn(0, 30)
            if (days > 0) {
                val drawn = part(fullDrawn, days, inMonth)
                val due = part(fullDue, days, inMonth)
                val diff = due - drawn
                rows.add(
                    DaDiffRow(
                        monthLabel = MONTHS_MR[m] + " " + dev(y.toString()),
                        days = days, daysInMonth = inMonth,
                        daDrawn = drawn, daDue = due, difference = diff,
                        nps = if (npsApplicable) (diff * NPS_RATE).roundToLong() else 0L,
                    )
                )
            }
            cur.add(java.util.Calendar.MONTH, 1)
        }

        val totalDifference = rows.sumOf { it.difference }
        val totalNps = rows.sumOf { it.nps }
        return DaDiffStatement(
            basic = basic,
            oldRatePct = oldRatePct,
            newRatePct = newRatePct,
            months = rows.size,
            perMonthDiff = fullDue - fullDrawn,
            totalDays = rows.sumOf { it.days },
            totalDrawn = rows.sumOf { it.daDrawn },
            totalDue = rows.sumOf { it.daDue },
            totalDifference = totalDifference,
            totalNps = totalNps,
            netPayable = totalDifference - totalNps,
            rows = rows,
        )
    }

    private fun midnight(ms: Long): java.util.Calendar =
        java.util.Calendar.getInstance().apply {
            timeInMillis = ms
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }

    /**
     * NPS employee contribution = 10% of (Basic Pay + Dearness Allowance).
     * (State-government NPS employer share is 14%; not deducted from the employee.)
     */
    fun npsEmployeeContribution(basic: Long, ratePct: Double): Long {
        val da = (basic * ratePct / 100.0).roundToLong()
        return ((basic + da) * 0.10).roundToLong()
    }
}
