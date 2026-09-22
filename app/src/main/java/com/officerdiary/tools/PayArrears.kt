package com.officerdiary.tools

import kotlin.math.roundToLong

/**
 * Pay-fixation arrears — month-wise "due vs drawn" (देय / प्राप्त) difference statement.
 *
 * When pay is re-fixed with a back-date (promotion, आश्वासित प्रगती, annual increment),
 * the employee is owed arrears for the intervening months. Each month shows, for both the
 * DUE (newly-fixed) and DRAWN (old) side: Basic, DA, HRA and Total; then the difference of
 * each; then a 10% NPS deduction on the (Basic + DA) difference; then blank Voucher-No. and
 * Date columns for the paying clerk to fill.
 *
 * DA and HRA are percentages of Basic and applied at the same rate to both sides, so the
 * arrears period should sit within a single DA/HRA regime; for a longer period spanning a
 * revision, run one statement per slab.
 */
object PayArrears {

    private val MONTHS_MR = listOf(
        "जानेवारी", "फेब्रुवारी", "मार्च", "एप्रिल", "मे", "जून",
        "जुलै", "ऑगस्ट", "सप्टेंबर", "ऑक्टोबर", "नोव्हेंबर", "डिसेंबर",
    )
    private const val DEV = "०१२३४५६७८९"
    private fun dev(s: String): String =
        s.map { if (it in '0'..'9') DEV[it - '0'] else it }.joinToString("")

    /** NPS employee contribution rate applied to the (Basic + DA) difference. */
    private const val NPS_RATE = 0.10

    /** One month row of the difference statement. */
    data class DiffRow(
        val monthLabel: String,
        /** Days of this month actually inside the arrears period, and days the month has. */
        val days: Int = 0,
        val daysInMonth: Int = 0,
        /** Actual calendar span of this row inside the period (for DD.MM.YYYY display). */
        val startMillis: Long? = null,
        val endMillis: Long? = null,
        // देय (due) side
        val dueBasic: Long, val dueDa: Long, val dueHra: Long, val dueTotal: Long,
        // प्राप्त (drawn) side
        val drawnBasic: Long, val drawnDa: Long, val drawnHra: Long, val drawnTotal: Long,
        // फरक (difference)
        val diffBasic: Long, val diffDa: Long, val diffHra: Long, val diffTotal: Long,
        // 10% NPS on (diffBasic + diffDa)
        val nps: Long,
    )

    data class Statement(
        val oldBasic: Long,
        val newBasic: Long,
        val daPct: Double,
        val hraPct: Double,
        val months: Int,
        val perMonthDiffTotal: Long,
        val perMonthNps: Long,
        val totalDiffBasic: Long,
        val totalDiffDa: Long,
        val totalDiffHra: Long,
        val totalDiffTotal: Long,
        val totalNps: Long,
        val netPayable: Long,      // total difference − total NPS
        val rows: List<DiffRow>,
        /** Days actually paid for — less than the calendar span when the ends are partial. */
        val totalDays: Int = 0,
    )

    /**
     * Difference statement for an exact **From → To** period, with part-months paid by the day.
     *
     * The month-count version below charges every month in the span as a whole month, so a
     * promotion on the 20th silently pays the employee for the preceding nineteen days too,
     * and a period ending mid-month over-pays the tail. Arrears are settled on days, so each
     * end month here earns only the days that fall inside the period: 15.03 → 10.07 is
     * 17/31 of March, three whole months, then 10/31 of July.
     *
     * Only the end months are ever partial; whole months in between are untouched, so the
     * common case still produces exact, familiar figures.
     */
    fun statementForRange(
        oldBasic: Long,
        newBasic: Long,
        daPct: Double,
        hraPct: Double,
        fromMillis: Long,
        toMillis: Long,
        /**
         * Whether the 10% NPS contribution is deducted from the arrears.
         *
         * False for 4th- and 5th-CPC fixations: the contributory scheme (DCPS/NPS) applies
         * only to employees appointed on or after 01.11.2005, so arrears for periods governed
         * by those commissions cannot carry it. Deducting it there understates what is owed.
         */
        npsApplicable: Boolean = true,
        /**
         * Optional second rate period, for the विकल्प where pay is re-fixed on the regular
         * increment date. From this date the new pay becomes [stage2NewBasic]; before it, the
         * employee draws [newBasic] — the higher level *without* the increment.
         *
         * Increment dates always fall on the 1st of a month (1 Jan / 1 Jul), so the switch
         * never splits a month and each row belongs wholly to one rate.
         */
        stage2FromMillis: Long? = null,
        stage2NewBasic: Long = newBasic,
    ): Statement {
        fun da(basic: Long) = (basic * daPct / 100.0).roundToLong()
        fun hra(basic: Long) = (basic * hraPct / 100.0).roundToLong()
        fun part(full: Long, days: Int, inMonth: Int): Long =
            if (days >= inMonth || inMonth <= 0) full
            else (full.toDouble() * days / inMonth).roundToLong()

        val from = midnight(fromMillis)
        val to = midnight(toMillis)

        val fullDueBasic = newBasic;  val fullDueDa = da(newBasic);  val fullDueHra = hra(newBasic)
        val fullDrBasic = oldBasic;   val fullDrDa = da(oldBasic);   val fullDrHra = hra(oldBasic)

        val rows = ArrayList<DiffRow>()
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
            // Real calendar span of this row (for DD.MM.YYYY display) — actual days, not the 30-cap.
            fun dateAt(dd: Int) = java.util.Calendar.getInstance().apply { clear(); set(y, m, dd) }.timeInMillis
            val rowStart = dateAt(periodFirst)
            val rowEnd = dateAt(periodLast)
            if (days > 0) {
                // Which rate this month falls under: before the re-fixation date the employee
                // is in the higher level but without the increment.
                val nb = if (stage2FromMillis != null && cur.timeInMillis >= stage2FromMillis)
                    stage2NewBasic else newBasic
                val dueBasic = part(nb, days, inMonth)
                val dueDa = part(da(nb), days, inMonth)
                val dueHra = part(hra(nb), days, inMonth)
                val drBasic = part(fullDrBasic, days, inMonth)
                val drDa = part(fullDrDa, days, inMonth)
                val drHra = part(fullDrHra, days, inMonth)
                val dBasic = dueBasic - drBasic
                val dDa = dueDa - drDa
                val dHra = dueHra - drHra
                rows.add(
                    DiffRow(
                        monthLabel = MONTHS_MR[m] + " " + dev(y.toString()),
                        days = days, daysInMonth = inMonth,
                        startMillis = rowStart, endMillis = rowEnd,
                        dueBasic = dueBasic, dueDa = dueDa, dueHra = dueHra,
                        dueTotal = dueBasic + dueDa + dueHra,
                        drawnBasic = drBasic, drawnDa = drDa, drawnHra = drHra,
                        drawnTotal = drBasic + drDa + drHra,
                        diffBasic = dBasic, diffDa = dDa, diffHra = dHra,
                        diffTotal = dBasic + dDa + dHra,
                        nps = if (npsApplicable) ((dBasic + dDa) * NPS_RATE).roundToLong() else 0L,
                    )
                )
            }
            cur.add(java.util.Calendar.MONTH, 1)
        }

        val totalDiffTotal = rows.sumOf { it.diffTotal }
        val totalNps = rows.sumOf { it.nps }
        val fullDiffTotal = (fullDueBasic + fullDueDa + fullDueHra) -
            (fullDrBasic + fullDrDa + fullDrHra)
        return Statement(
            oldBasic = oldBasic,
            newBasic = newBasic,
            daPct = daPct,
            hraPct = hraPct,
            months = rows.size,
            perMonthDiffTotal = fullDiffTotal,
            perMonthNps = if (npsApplicable)
                (((fullDueBasic + fullDueDa) - (fullDrBasic + fullDrDa)) * NPS_RATE).roundToLong() else 0L,
            totalDiffBasic = rows.sumOf { it.diffBasic },
            totalDiffDa = rows.sumOf { it.diffDa },
            totalDiffHra = rows.sumOf { it.diffHra },
            totalDiffTotal = totalDiffTotal,
            totalNps = totalNps,
            netPayable = totalDiffTotal - totalNps,
            rows = rows,
            totalDays = rows.sumOf { it.days },
        )
    }

    private fun midnight(ms: Long): java.util.Calendar =
        java.util.Calendar.getInstance().apply {
            timeInMillis = ms
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }

    /**
     * @param startMillis  first arrears month (employee-entered effective date); when
     *                     null, months are labelled महिना १, २, … instead of calendar months.
     */
    fun statement(
        oldBasic: Long,
        newBasic: Long,
        daPct: Double,
        hraPct: Double,
        months: Int,
        startMillis: Long?,
    ): Statement {
        fun da(basic: Long) = (basic * daPct / 100.0).roundToLong()
        fun hra(basic: Long) = (basic * hraPct / 100.0).roundToLong()

        val dueBasic = newBasic;  val dueDa = da(newBasic);  val dueHra = hra(newBasic)
        val dueTotal = dueBasic + dueDa + dueHra
        val drawnBasic = oldBasic; val drawnDa = da(oldBasic); val drawnHra = hra(oldBasic)
        val drawnTotal = drawnBasic + drawnDa + drawnHra

        val diffBasic = dueBasic - drawnBasic
        val diffDa = dueDa - drawnDa
        val diffHra = dueHra - drawnHra
        val diffTotal = dueTotal - drawnTotal
        val nps = ((diffBasic + diffDa) * NPS_RATE).roundToLong()

        val rows = (0 until months).map { i ->
            DiffRow(
                monthLabel = monthLabel(startMillis, i),
                dueBasic = dueBasic, dueDa = dueDa, dueHra = dueHra, dueTotal = dueTotal,
                drawnBasic = drawnBasic, drawnDa = drawnDa, drawnHra = drawnHra, drawnTotal = drawnTotal,
                diffBasic = diffBasic, diffDa = diffDa, diffHra = diffHra, diffTotal = diffTotal,
                nps = nps,
            )
        }
        return Statement(
            oldBasic = oldBasic,
            newBasic = newBasic,
            daPct = daPct,
            hraPct = hraPct,
            months = months,
            perMonthDiffTotal = diffTotal,
            perMonthNps = nps,
            totalDiffBasic = diffBasic * months,
            totalDiffDa = diffDa * months,
            totalDiffHra = diffHra * months,
            totalDiffTotal = diffTotal * months,
            totalNps = nps * months,
            netPayable = (diffTotal - nps) * months,
            rows = rows,
        )
    }

    /**
     * Whole calendar months spanned by a From→To date range, counting both the start
     * and end month (inclusive) — e.g. 01.03.2023 → 28.02.2024 = 12 months. Used by the
     * difference statement's "पासून दिनांक → पर्यंत दिनांक" range instead of a raw month count.
     */
    fun monthsBetween(fromMillis: Long, toMillis: Long): Int {
        val a = java.util.Calendar.getInstance().apply { timeInMillis = fromMillis }
        val b = java.util.Calendar.getInstance().apply { timeInMillis = toMillis }
        val months = (b.get(java.util.Calendar.YEAR) - a.get(java.util.Calendar.YEAR)) * 12 +
            (b.get(java.util.Calendar.MONTH) - a.get(java.util.Calendar.MONTH)) + 1
        return months.coerceAtLeast(1)
    }

    private fun monthLabel(startMillis: Long?, offset: Int): String {
        if (startMillis == null) return "महिना " + dev((offset + 1).toString())
        val c = java.util.Calendar.getInstance().apply { timeInMillis = startMillis }
        c.add(java.util.Calendar.MONTH, offset)
        val m = c.get(java.util.Calendar.MONTH)
        val y = c.get(java.util.Calendar.YEAR)
        return MONTHS_MR[m] + " " + dev(y.toString())
    }
}
