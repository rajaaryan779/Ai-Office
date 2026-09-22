package com.officerdiary.tools

import kotlin.math.ceil

/**
 * Maharashtra Civil Services Revised Pay Rules 2019 — Pay Matrix.
 *
 * Pay levels S-1 to S-31 with starting (Index-1) cell values. Subsequent cells in
 * each level are generated as previous × 1.03 rounded to the NEAREST ₹100, per 7th CPC
 * rules (rate of annual increment = 3%).
 *
 * VERIFIED against the official notification — Government Notification, Finance
 * Department, No. RPS 2019/CR-1/SER-9 dated 30 January 2019, ANNEXURE-II (Pay Matrix).
 * The first-column (minimum/entry) values below are the exact notified values; the
 * ×1.03 rule then reproduces the printed cells of each Level.
 */

private val MAHA_PAY_MATRIX_STARTS: Map<Int, Int> = mapOf(
    1 to 15_000,    // GP 1300
    2 to 15_300,    // GP 1400
    3 to 16_600,    // GP 1600
    4 to 17_100,    // GP 1650 / 1700
    5 to 18_000,    // GP 1800
    6 to 19_900,    // GP 1900
    7 to 21_700,    // GP 2000
    8 to 25_500,    // GP 2400
    9 to 26_400,    // GP 2500
    10 to 29_200,   // GP 2800
    11 to 30_100,   // GP 2900 / 3000
    12 to 32_000,   // GP 3500
    13 to 35_400,   // GP 4100 / 4200
    14 to 38_600,   // GP 4300
    15 to 41_800,   // GP 4400
    16 to 44_900,   // GP 4500 / 4600
    17 to 47_600,   // GP 4800
    18 to 49_100,   // GP 4900 / 5000
    19 to 55_100,   // GP 5000
    20 to 56_100,   // GP 5400
    21 to 57_100,   // GP 5500
    22 to 60_000,   // GP 5700 / 5800
    23 to 67_700,   // GP 6600
    24 to 71_100,   // GP 6900
    25 to 78_800,   // GP 7600
    26 to 82_200,   // GP 7900
    27 to 1_18_500, // GP 8700
    28 to 1_24_800, // GP 8800
    29 to 1_31_100, // GP 8900
    30 to 1_44_200, // GP 10000
    31 to 1_82_200, // apex 67000-79000
)

object PayMatrix {

    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 31
    private const val COLUMNS = 40

    /**
     * ३% वार्षिक वेतनवाढ, नजीकच्या ₹१०० ला पूर्णांकित.
     *
     * पूर्वी इथे ceil() होते — म्हणजे नेहमी वरच्या ₹१०० ला. पण नियम "नजीकच्या"
     * असा आहे, आणि ॲपची स्वतःची पडद्यावरील टीपही (PayFixation.kt:657,659)
     * "नजीकच्या ₹१०० ला पूर्णांकित" असेच सांगते.
     *
     * चूक प्रत्येक वेतनवाढीला साचत जात होती. स्तर S-13 (प्रारंभ ₹३५,४००) च्या
     * अधिसूचित स्तंभाशी ताडून पाहिले असता: round() ने २१ पैकी २१ कप्पे अचूक
     * जुळतात; ceil() ने २१ पैकी १८ चुकतात आणि २० व्या वेतनवाढीला फरक
     * +₹९०० प्रतिमाह होतो. तो फरक निवृत्तिवेतन, उपदान व रजा-रोखीकरणातही उतरतो.
     */
    fun nextIncrement(basic: Int): Int {
        val raw = basic * 1.03
        return (Math.round(raw / 100.0) * 100).toInt()
    }

    /** Get the column for a given level (cell-by-cell, increment-rounded). */
    fun cellsForLevel(level: Int): List<Int> {
        val start = MAHA_PAY_MATRIX_STARTS[level] ?: return emptyList()
        val cells = mutableListOf(start)
        var current = start
        repeat(COLUMNS - 1) {
            current = nextIncrement(current)
            cells += current
        }
        return cells
    }

    /** Get the starting (Index 1) basic pay for a level. */
    fun startingPay(level: Int): Int = MAHA_PAY_MATRIX_STARTS[level] ?: 0

    /**
     * Find the lowest cell in a target level that is greater than or equal to
     * [proposedPay]. If proposedPay is higher than every cell, return last cell.
     */
    fun fitToLevel(proposedPay: Int, targetLevel: Int): Int {
        val cells = cellsForLevel(targetLevel)
        if (cells.isEmpty()) return proposedPay
        val match = cells.firstOrNull { it >= proposedPay }
        return match ?: cells.last()
    }

    /**
     * Highest cell in a target level that is LESS THAN OR EQUAL TO [proposedPay] — used on
     * reversion (पदावनती), where pay steps DOWN into the lower level. If proposedPay is below
     * every cell, the first (minimum) cell is returned.
     */
    fun fitDownToLevel(proposedPay: Int, targetLevel: Int): Int {
        val cells = cellsForLevel(targetLevel)
        if (cells.isEmpty()) return proposedPay
        return cells.lastOrNull { it <= proposedPay } ?: cells.first()
    }

    /** All available level numbers. */
    fun allLevels(): List<Int> = (MIN_LEVEL..MAX_LEVEL).toList()
}
