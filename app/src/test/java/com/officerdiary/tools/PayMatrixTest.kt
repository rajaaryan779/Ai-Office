package com.officerdiary.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * पे मॅट्रिक्स — the table every 7th-CPC fixation screen sits on. A regression here silently
 * changes the pay of every employee the app calculates for, so the properties are pinned
 * rather than the screens.
 */
class PayMatrixTest {

    // ── नियम: वार्षिक वेतनवाढ = ३%, पुढील ₹१०० ला पूर्णांकित (वर) ──────────────

    @Test
    fun `increment is three percent rounded up to the next hundred`() {
        // 25500 * 1.03 = 26265 -> 26300
        assertEquals(26_300, PayMatrix.nextIncrement(25_500))
        // 56100 * 1.03 = 57783 -> 57800
        assertEquals(57_800, PayMatrix.nextIncrement(56_100))
        // 15000 * 1.03 = 15450 -> 15500
        assertEquals(15_500, PayMatrix.nextIncrement(15_000))
    }

    @Test
    fun `increment rounds up even when the raw figure is already a round hundred`() {
        // 10000 * 1.03 = 10300 exactly — must stay 10300, not jump to 10400.
        assertEquals(10_300, PayMatrix.nextIncrement(10_000))
    }

    @Test
    fun `increment always moves pay strictly upward`() {
        for (basic in 15_000..200_000 step 700) {
            assertTrue(
                "increment did not raise pay at basic=$basic",
                PayMatrix.nextIncrement(basic) > basic,
            )
        }
    }

    // ── स्तर (levels) ─────────────────────────────────────────────────────────

    @Test
    fun `every level between MIN and MAX has a starting pay`() {
        for (level in PayMatrix.MIN_LEVEL..PayMatrix.MAX_LEVEL) {
            assertTrue(
                "level $level has no starting pay",
                PayMatrix.startingPay(level) > 0,
            )
        }
    }

    @Test
    fun `allLevels covers exactly MIN to MAX`() {
        val levels = PayMatrix.allLevels()
        assertEquals(PayMatrix.MIN_LEVEL, levels.first())
        assertEquals(PayMatrix.MAX_LEVEL, levels.last())
        assertEquals(PayMatrix.MAX_LEVEL - PayMatrix.MIN_LEVEL + 1, levels.size)
    }

    @Test
    fun `starting pay rises with level`() {
        var previous = 0
        for (level in PayMatrix.MIN_LEVEL..PayMatrix.MAX_LEVEL) {
            val start = PayMatrix.startingPay(level)
            assertTrue(
                "level $level starts at $start, not above level ${level - 1} ($previous)",
                start > previous,
            )
            previous = start
        }
    }

    @Test
    fun `unknown level yields zero rather than throwing`() {
        assertEquals(0, PayMatrix.startingPay(0))
        assertEquals(0, PayMatrix.startingPay(PayMatrix.MAX_LEVEL + 1))
        assertTrue(PayMatrix.cellsForLevel(999).isEmpty())
    }

    // ── स्तंभ (cells) ─────────────────────────────────────────────────────────

    @Test
    fun `each level column is strictly increasing and starts at the level minimum`() {
        for (level in PayMatrix.MIN_LEVEL..PayMatrix.MAX_LEVEL) {
            val cells = PayMatrix.cellsForLevel(level)
            assertTrue("level $level has no cells", cells.isNotEmpty())
            assertEquals(
                "level $level column does not start at its minimum",
                PayMatrix.startingPay(level),
                cells.first(),
            )
            for (i in 1 until cells.size) {
                assertTrue(
                    "level $level cell $i (${cells[i]}) is not above cell ${i - 1} (${cells[i - 1]})",
                    cells[i] > cells[i - 1],
                )
            }
        }
    }

    // ── पदोन्नती: fitToLevel (वर) ─────────────────────────────────────────────

    @Test
    fun `fitToLevel returns the lowest cell at or above the proposed pay`() {
        val cells = PayMatrix.cellsForLevel(10)
        val proposed = cells[3] - 1
        val fitted = PayMatrix.fitToLevel(proposed, 10)
        assertEquals(cells[3], fitted)
    }

    @Test
    fun `fitToLevel is exact when the proposed pay is already a cell`() {
        val cells = PayMatrix.cellsForLevel(12)
        assertEquals(cells[5], PayMatrix.fitToLevel(cells[5], 12))
    }

    @Test
    fun `fitToLevel never places an employee below the level minimum`() {
        for (level in PayMatrix.MIN_LEVEL..PayMatrix.MAX_LEVEL) {
            val fitted = PayMatrix.fitToLevel(1, level)
            assertEquals(
                "promotion into level $level did not land on the level minimum",
                PayMatrix.startingPay(level),
                fitted,
            )
        }
    }

    @Test
    fun `fitToLevel caps at the top cell when the proposed pay exceeds the column`() {
        val cells = PayMatrix.cellsForLevel(5)
        assertEquals(cells.last(), PayMatrix.fitToLevel(cells.last() + 50_000, 5))
    }

    // ── पदावनती: fitDownToLevel (खाली) ───────────────────────────────────────

    @Test
    fun `fitDownToLevel returns the highest cell at or below the proposed pay`() {
        val cells = PayMatrix.cellsForLevel(10)
        val proposed = cells[6] + 1
        assertEquals(cells[6], PayMatrix.fitDownToLevel(proposed, 10))
    }

    @Test
    fun `fitDownToLevel falls back to the level minimum when pay is below the column`() {
        val cells = PayMatrix.cellsForLevel(8)
        assertEquals(cells.first(), PayMatrix.fitDownToLevel(1, 8))
    }

    @Test
    fun `fitDownToLevel never exceeds fitToLevel for the same input`() {
        for (level in 1..PayMatrix.MAX_LEVEL) {
            val cells = PayMatrix.cellsForLevel(level)
            val probe = cells[cells.size / 2] + 137
            assertTrue(
                "reversion landed above promotion at level $level",
                PayMatrix.fitDownToLevel(probe, level) <= PayMatrix.fitToLevel(probe, level),
            )
        }
    }
}
