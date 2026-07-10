package com.officerdiary.tools

import kotlin.math.ceil

/**
 * Maharashtra Civil Services Revised Pay Rules 2019 — Pay Matrix.
 *
 * Pay levels S-1 to S-30 with starting cell values. Subsequent cells in each
 * level are generated as previous × 1.03 rounded UP to nearest ₹100, per
 * 7th CPC rules (rate of annual increment = 3%).
 *
 * These starting values are the standard Maharashtra Pay Matrix values
 * (effective 1.1.2016). They may need fine-tuning per the exact M.C.S.R.P.R. 2019
 * notification — keep the values editable in this file as a single source of truth.
 */

private val MAHA_PAY_MATRIX_STARTS: Map<Int, Int> = mapOf(
    1 to 15_000,
    2 to 15_400,
    3 to 15_900,
    4 to 16_800,
    5 to 17_200,
    6 to 17_800,
    7 to 18_800,
    8 to 19_500,
    9 to 21_000,
    10 to 25_500,
    11 to 28_600,
    12 to 35_400,
    13 to 38_600,
    14 to 41_800,
    15 to 47_600,
    16 to 49_100,
    17 to 54_200,
    18 to 56_100,
    19 to 64_000,
    20 to 67_700,
    21 to 78_800,
    22 to 83_900,
    23 to 1_18_500,
    24 to 1_23_100,
    25 to 1_31_100,
    26 to 1_44_200,
    27 to 1_82_200,
    28 to 2_05_400,
    29 to 2_18_200,
    30 to 2_25_000,
)

object PayMatrix {

    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 30
    private const val COLUMNS = 40

    /** Apply 3% annual increment, rounded UP to nearest ₹100. */
    fun nextIncrement(basic: Int): Int {
        val raw = basic * 1.03
        return ceil(raw / 100.0).toInt() * 100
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

    /** All available level numbers. */
    fun allLevels(): List<Int> = (MIN_LEVEL..MAX_LEVEL).toList()
}
