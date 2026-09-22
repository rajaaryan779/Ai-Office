package com.officerdiary.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * उपदान (gratuity), रजा रोखीकरण व महागाई भत्ता — the retirement-side money.
 *
 * The six-monthly rounding rule and the ₹२० लाख ceiling are the two places a mistake is both
 * easy to make and expensive for the employee, so both are pinned at their boundaries.
 */
class RetirementBenefitsTest {

    // ═══ सेवानिवृत्ती उपदान ═══════════════════════════════════════════════════

    @Test
    fun `retirement gratuity is one quarter of emoluments per six-monthly period`() {
        // 50,000 basic, no DA, 33 years = 66 periods -> 50,000 × 0.25 × 66 = 8,25,000
        val out = GratuityCalculator.compute(
            GratuityType.RETIREMENT, basic = 50_000L, daPct = 0.0,
            completedYears = 33, completedMonths = 0,
        )
        assertEquals(66, out.sixMonthlyPeriods)
        assertEquals(825_000L, out.payableGratuity)
        assertFalse(out.cappedAtCeiling)
    }

    @Test
    fun `dearness allowance is included in the emoluments`() {
        val out = GratuityCalculator.compute(
            GratuityType.RETIREMENT, basic = 50_000L, daPct = 50.0,
            completedYears = 10, completedMonths = 0,
        )
        assertEquals(25_000L, out.da)
        assertEquals(75_000L, out.emolument)
    }

    // ── नियम ११६: सहामाही मोजणी — ३ महिने व अधिक = पूर्ण सहामाही ─────────────

    @Test
    fun `a leftover of three months counts as a full six-monthly period`() {
        val out = GratuityCalculator.compute(
            GratuityType.RETIREMENT, basic = 50_000L, daPct = 0.0,
            completedYears = 10, completedMonths = 3,      // 123 months
        )
        assertEquals(21, out.sixMonthlyPeriods)
    }

    @Test
    fun `a leftover under three months is ignored`() {
        val out = GratuityCalculator.compute(
            GratuityType.RETIREMENT, basic = 50_000L, daPct = 0.0,
            completedYears = 10, completedMonths = 2,      // 122 months
        )
        assertEquals(20, out.sixMonthlyPeriods)
    }

    @Test
    fun `six-monthly periods are capped at sixty-six for thirty-three years`() {
        val out = GratuityCalculator.compute(
            GratuityType.RETIREMENT, basic = 50_000L, daPct = 0.0,
            completedYears = 40, completedMonths = 0,      // 80 raw periods
        )
        assertEquals("service beyond 33 years must not add to gratuity", 66, out.sixMonthlyPeriods)
    }

    // ── कमाल मर्यादा ₹२०,००,००० ─────────────────────────────────────────────

    @Test
    fun `gratuity is capped at twenty lakh`() {
        val out = GratuityCalculator.compute(
            GratuityType.RETIREMENT, basic = 200_000L, daPct = 0.0,
            completedYears = 33, completedMonths = 0,      // raw 33,00,000
        )
        assertTrue(out.rawGratuity > 2_000_000L)
        assertTrue(out.cappedAtCeiling)
        assertEquals(2_000_000L, out.payableGratuity)
    }

    @Test
    fun `gratuity under the ceiling is paid in full`() {
        val out = GratuityCalculator.compute(
            GratuityType.RETIREMENT, basic = 50_000L, daPct = 0.0,
            completedYears = 20, completedMonths = 0,
        )
        assertFalse(out.cappedAtCeiling)
        assertEquals(out.rawGratuity, out.payableGratuity)
    }

    @Test
    fun `payable gratuity never exceeds the ceiling at any length of service`() {
        for (years in 0..40) {
            val out = GratuityCalculator.compute(
                GratuityType.RETIREMENT, basic = 150_000L, daPct = 60.0,
                completedYears = years, completedMonths = 0,
            )
            assertTrue("ceiling breached at $years years", out.payableGratuity <= 2_000_000L)
        }
    }

    // ═══ मृत्यू उपदान — सेवाकालानुसार टप्पे ═══════════════════════════════════

    private fun death(years: Int, months: Int = 0) = GratuityCalculator.compute(
        GratuityType.DEATH, basic = 50_000L, daPct = 0.0,
        completedYears = years, completedMonths = months,
    )

    @Test
    fun `death gratuity under one year is twice the emoluments`() {
        assertEquals(100_000L, death(years = 0, months = 11).payableGratuity)
    }

    @Test
    fun `death gratuity from one to five years is six times the emoluments`() {
        assertEquals(300_000L, death(years = 1).payableGratuity)
        assertEquals(300_000L, death(years = 4, months = 11).payableGratuity)
    }

    @Test
    fun `death gratuity from five to eleven years is twelve times the emoluments`() {
        assertEquals(600_000L, death(years = 5).payableGratuity)
        assertEquals(600_000L, death(years = 10, months = 11).payableGratuity)
    }

    @Test
    fun `death gratuity from eleven to twenty years is twenty times the emoluments`() {
        assertEquals(1_000_000L, death(years = 11).payableGratuity)
        assertEquals(1_000_000L, death(years = 19, months = 11).payableGratuity)
    }

    @Test
    fun `death gratuity at twenty years switches to the six-monthly formula`() {
        // 20 years = 40 periods -> 0.5 × 40 = 20 × emoluments, still under the 33 × cap.
        assertEquals(1_000_000L, death(years = 20).payableGratuity)
    }

    @Test
    fun `death gratuity never exceeds thirty-three times the emoluments`() {
        val out = GratuityCalculator.compute(
            GratuityType.DEATH, basic = 40_000L, daPct = 0.0,
            completedYears = 40, completedMonths = 0,
        )
        assertTrue(out.rawGratuity <= 40_000L * 33)
    }

    @Test
    fun `death gratuity never falls as service lengthens`() {
        var previous = 0L
        for (months in 0..(40 * 12)) {
            val out = GratuityCalculator.compute(
                GratuityType.DEATH, basic = 30_000L, daPct = 0.0,
                completedYears = months / 12, completedMonths = months % 12,
            )
            assertTrue(
                "death gratuity dropped at $months months of service",
                out.payableGratuity >= previous,
            )
            previous = out.payableGratuity
        }
    }

    // ═══ रजा रोखीकरण ═════════════════════════════════════════════════════════

    @Test
    fun `leave encashment is emoluments over thirty per day`() {
        // (50,000 + 50% DA) = 75,000; 75,000 / 30 × 300 = 7,50,000
        val out = LeaveEncashment.compute(basic = 50_000L, daPct = 50.0, elDays = 300)
        assertEquals(75_000L, out.emolument)
        assertEquals(2_500L, out.perDay)
        assertEquals(750_000L, out.encashment)
    }

    @Test
    fun `earned leave is capped at three hundred days`() {
        val out = LeaveEncashment.compute(basic = 50_000L, daPct = 0.0, elDays = 400)
        assertTrue(out.capped)
        assertEquals(LeaveEncashment.MAX_EL_DAYS, out.elDaysAllowed)
        assertEquals(400, out.elDaysEntered)

        val atCap = LeaveEncashment.compute(basic = 50_000L, daPct = 0.0, elDays = 300)
        assertEquals(atCap.encashment, out.encashment)
    }

    @Test
    fun `exactly three hundred days is not flagged as capped`() {
        val out = LeaveEncashment.compute(basic = 50_000L, daPct = 0.0, elDays = 300)
        assertFalse(out.capped)
    }

    @Test
    fun `negative leave days are floored at zero`() {
        val out = LeaveEncashment.compute(basic = 50_000L, daPct = 0.0, elDays = -20)
        assertEquals(0, out.elDaysAllowed)
        assertEquals(0L, out.encashment)
    }

    // ═══ महागाई भत्ता ════════════════════════════════════════════════════════

    @Test
    fun `dearness allowance is a percentage of basic pay`() {
        val out = DaCalculator.compute(basic = 50_000L, ratePct = 58.0)
        assertEquals(29_000L, out.monthlyDa)
        assertEquals(348_000L, out.annualDa)
        assertEquals(79_000L, out.totalEmolument)
    }

    @Test
    fun `annual dearness allowance is twelve monthly instalments`() {
        val out = DaCalculator.compute(basic = 37_400L, ratePct = 55.0)
        assertEquals(out.monthlyDa * 12, out.annualDa)
    }

    @Test
    fun `the dearness allowance rate table is chronological and rising`() {
        val rates = DaCalculator.RATES
        assertTrue("DA rate table is empty", rates.isNotEmpty())
        for (i in 1 until rates.size) {
            assertTrue(
                "DA rate fell from ${rates[i - 1].percent} to ${rates[i].percent}",
                rates[i].percent >= rates[i - 1].percent,
            )
        }
        rates.forEach { assertTrue(it.effectiveLabelMr.isNotBlank()) }
    }

    @Test
    fun `zero basic pay yields zero allowance`() {
        val out = DaCalculator.compute(basic = 0L, ratePct = 58.0)
        assertEquals(0L, out.monthlyDa)
        assertEquals(0L, out.totalEmolument)
    }
}
