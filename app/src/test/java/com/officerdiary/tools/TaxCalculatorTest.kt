package com.officerdiary.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * आयकर गणक — slab arithmetic, 87A rebate boundaries and the deduction caps.
 *
 * The figures here are worked by hand from the Finance Act slabs encoded in
 * [TaxCalculator]; if a slab or a cap is edited, these fail loudly rather than
 * quietly changing what the app tells an employee their TDS is.
 */
class TaxCalculatorTest {

    private fun new2526(gross: Double, nps1B: Double = 0.0, npsEmployer: Double = 0.0) =
        TaxCalculator.calculate(
            TaxInput(
                grossAnnual = gross,
                regime = Regime.NEW,
                fy = FinancialYear.FY_2025_26,
                npsEmployee80CCD1B = nps1B,
                npsEmployer80CCD2 = npsEmployer,
            )
        )

    private fun old(gross: Double, c80C: Double = 0.0, c80D: Double = 0.0) =
        TaxCalculator.calculate(
            TaxInput(
                grossAnnual = gross,
                regime = Regime.OLD,
                fy = FinancialYear.FY_2025_26,
                section80C = c80C,
                section80D = c80D,
            )
        )

    // ── प्रमाणित वजावट (standard deduction) ──────────────────────────────────

    @Test
    fun `standard deduction is 75000 new regime and 50000 old regime`() {
        assertEquals(75_000.0, new2526(1_000_000.0).standardDeduction, 0.01)
        assertEquals(50_000.0, old(1_000_000.0).standardDeduction, 0.01)
    }

    // ── स्लॅब गणित ───────────────────────────────────────────────────────────

    @Test
    fun `new regime 2025-26 slab tax is computed marginally not on the whole income`() {
        // Gross 20,75,000 - 75,000 std = 20,00,000 taxable.
        //   0-4L    @0%  = 0
        //   4-8L    @5%  = 20,000
        //   8-12L   @10% = 40,000
        //   12-16L  @15% = 60,000
        //   16-20L  @20% = 80,000
        //                = 2,00,000
        val out = new2526(2_075_000.0)
        assertEquals(2_000_000.0, out.taxableIncome, 0.01)
        assertEquals(200_000.0, out.baseTax, 0.01)
    }

    @Test
    fun `cess is four percent of tax after rebate`() {
        val out = new2526(2_075_000.0)
        assertEquals(out.taxAfterRebate * 0.04, out.cess, 0.01)
        assertEquals(out.taxAfterRebate + out.cess, out.totalTax, 0.01)
    }

    @Test
    fun `old regime slab tax at ten lakh taxable`() {
        // Gross 10,50,000 - 50,000 std = 10,00,000 taxable.
        //   0-2.5L  @0%  = 0
        //   2.5-5L  @5%  = 12,500
        //   5-10L   @20% = 1,00,000
        //                = 1,12,500
        val out = old(1_050_000.0)
        assertEquals(1_000_000.0, out.taxableIncome, 0.01)
        assertEquals(112_500.0, out.baseTax, 0.01)
    }

    @Test
    fun `slab breakdown sums to the base tax`() {
        for (gross in listOf(500_000.0, 900_000.0, 1_500_000.0, 3_000_000.0)) {
            val out = new2526(gross)
            assertEquals(
                "slab rows do not reconcile with baseTax at gross=$gross",
                out.baseTax,
                out.slabs.sumOf { it.tax },
                0.01,
            )
        }
    }

    // ── कलम ८७अ सवलत ────────────────────────────────────────────────────────

    @Test
    fun `new regime 2025-26 pays no tax at twelve lakh taxable`() {
        val out = new2526(1_275_000.0)      // 12,75,000 - 75,000 = 12,00,000
        assertEquals(1_200_000.0, out.taxableIncome, 0.01)
        assertEquals("87A should wipe out tax at the 12L threshold", 0.0, out.totalTax, 0.01)
    }

    @Test
    fun `new regime tax appears once taxable income crosses twelve lakh`() {
        val out = new2526(1_400_000.0)      // 14,00,000 - 75,000 = 13,25,000 taxable
        assertTrue("tax should be payable above the 87A threshold", out.totalTax > 0.0)
    }

    // ── सीमांत सवलत — कलम ११५बीएसी(१अ) परंतुक ───────────────────────────────

    @Test
    fun `marginal relief caps tax at the income above the twelve lakh threshold`() {
        // Taxable 12,50,000. Slab tax = 20,000 + 40,000 + 15% of 50,000 = 67,500.
        // Income above the threshold is 50,000, so tax before cess is capped at 50,000.
        val out = new2526(1_325_000.0)
        assertEquals(1_250_000.0, out.taxableIncome, 0.01)
        assertEquals(67_500.0, out.baseTax, 0.01)
        assertEquals(17_500.0, out.rebate87A, 0.01)
        assertEquals(50_000.0, out.taxAfterRebate, 0.01)
    }

    @Test
    fun `marginal relief phases out once slab tax falls below the excess income`() {
        // Taxable 13,00,000: slab tax = 20,000 + 40,000 + 15% of 1,00,000 = 75,000,
        // which is below the 1,00,000 excess — relief no longer bites.
        val out = new2526(1_375_000.0)
        assertEquals(1_300_000.0, out.taxableIncome, 0.01)
        assertEquals(75_000.0, out.baseTax, 0.01)
        assertEquals(0.0, out.rebate87A, 0.01)
        assertEquals(75_000.0, out.taxAfterRebate, 0.01)
    }

    @Test
    fun `one rupee above the threshold costs about one rupee of tax`() {
        // Without marginal relief this jumped from ₹0 to roughly ₹62,400.
        val atThreshold = new2526(1_275_000.0)
        val justAbove = new2526(1_275_001.0)
        assertEquals(0.0, atThreshold.totalTax, 0.01)
        assertTrue(
            "87A cliff is back — ₹1 more income cost ₹${justAbove.totalTax} of tax",
            justAbove.totalTax < 2.0,
        )
    }

    @Test
    fun `marginal relief applies in FY 2024-25 at the seven lakh threshold`() {
        // Taxable 7,10,000: slab tax = 20,000 + 10% of 10,000 = 21,000; excess = 10,000.
        val out = TaxCalculator.calculate(
            TaxInput(
                grossAnnual = 785_000.0,     // less 75,000 standard deduction
                regime = Regime.NEW,
                fy = FinancialYear.FY_2024_25,
            )
        )
        assertEquals(710_000.0, out.taxableIncome, 0.01)
        assertEquals(21_000.0, out.baseTax, 0.01)
        assertEquals(10_000.0, out.taxAfterRebate, 0.01)
    }

    @Test
    fun `marginal relief holds net pay flat across the relief band rather than dropping it`() {
        // Relief is computed on tax BEFORE cess (the statutory position), so the property it
        // actually guarantees is that income net of slab tax never falls as gross rises.
        for (fy in FinancialYear.entries) {
            var previous = Double.NEGATIVE_INFINITY
            for (gross in 100_000..3_000_000 step 5_000) {
                val out = TaxCalculator.calculate(
                    TaxInput(
                        grossAnnual = gross.toDouble(),
                        regime = Regime.NEW,
                        fy = fy,
                    )
                )
                val netBeforeCess = gross.toDouble() - out.taxAfterRebate
                assertTrue(
                    "$fy: income net of slab tax fell when gross rose to $gross",
                    netBeforeCess >= previous - 0.01,
                )
                previous = netBeforeCess
            }
        }
    }

    @Test
    fun `the only dip left in take-home pay is the cess on the relief band`() {
        // Cess rides on top of the relieved tax, so a residual dip of at most 4% of the
        // excess survives. It must stay bounded and tiny — never the old 62,000 cliff.
        for (fy in FinancialYear.entries) {
            var previousNet = Double.NEGATIVE_INFINITY
            var worstDip = 0.0
            for (gross in 100_000..3_000_000 step 5_000) {
                val net = TaxCalculator.calculate(
                    TaxInput(
                        grossAnnual = gross.toDouble(),
                        regime = Regime.NEW,
                        fy = fy,
                    )
                ).netAnnual
                if (previousNet > Double.NEGATIVE_INFINITY && net < previousNet) {
                    worstDip = maxOf(worstDip, previousNet - net)
                }
                previousNet = net
            }
            assertTrue(
                "$fy: take-home pay dipped by ₹$worstDip — the 87A cliff is back",
                worstDip <= 2_600.0,
            )
        }
    }

    @Test
    fun `old regime pays no tax at five lakh taxable`() {
        val out = old(550_000.0)            // 5,50,000 - 50,000 = 5,00,000
        assertEquals(500_000.0, out.taxableIncome, 0.01)
        assertEquals(0.0, out.totalTax, 0.01)
    }

    // ── NPS वजावटी ───────────────────────────────────────────────────────────

    @Test
    fun `employee NPS 80CCD1B is allowed only in the old regime`() {
        assertEquals(0.0, new2526(1_500_000.0, nps1B = 50_000.0).npsEmployeeDeduction, 0.01)

        val oldOut = TaxCalculator.calculate(
            TaxInput(
                grossAnnual = 1_500_000.0,
                regime = Regime.OLD,
                fy = FinancialYear.FY_2025_26,
                npsEmployee80CCD1B = 50_000.0,
            )
        )
        assertEquals(50_000.0, oldOut.npsEmployeeDeduction, 0.01)
    }

    @Test
    fun `employee NPS 80CCD1B is capped at fifty thousand`() {
        val out = TaxCalculator.calculate(
            TaxInput(
                grossAnnual = 1_500_000.0,
                regime = Regime.OLD,
                fy = FinancialYear.FY_2025_26,
                npsEmployee80CCD1B = 200_000.0,
            )
        )
        assertEquals(50_000.0, out.npsEmployeeDeduction, 0.01)
    }

    @Test
    fun `employer NPS 80CCD2 is allowed in both regimes`() {
        assertEquals(120_000.0, new2526(1_500_000.0, npsEmployer = 120_000.0).npsEmployerDeduction, 0.01)

        val oldOut = TaxCalculator.calculate(
            TaxInput(
                grossAnnual = 1_500_000.0,
                regime = Regime.OLD,
                fy = FinancialYear.FY_2025_26,
                npsEmployer80CCD2 = 120_000.0,
            )
        )
        assertEquals(120_000.0, oldOut.npsEmployerDeduction, 0.01)
    }

    @Test
    fun `section 80C is capped at one and a half lakh`() {
        val capped = old(1_500_000.0, c80C = 500_000.0)
        val atCap = old(1_500_000.0, c80C = 150_000.0)
        assertEquals(atCap.taxableIncome, capped.taxableIncome, 0.01)
    }

    @Test
    fun `section 80D is capped at one lakh`() {
        val capped = old(1_500_000.0, c80D = 400_000.0)
        val atCap = old(1_500_000.0, c80D = 100_000.0)
        assertEquals(atCap.taxableIncome, capped.taxableIncome, 0.01)
    }

    // ── सीमा स्थिती (edge cases) ─────────────────────────────────────────────

    @Test
    fun `zero income yields zero tax and no divide-by-zero in the effective rate`() {
        val out = new2526(0.0)
        assertEquals(0.0, out.taxableIncome, 0.01)
        assertEquals(0.0, out.totalTax, 0.01)
        assertEquals(0.0, out.effectiveRatePct, 0.01)
    }

    @Test
    fun `income below the standard deduction never yields negative taxable income`() {
        val out = new2526(40_000.0)
        assertEquals(0.0, out.taxableIncome, 0.01)
        assertEquals(0.0, out.totalTax, 0.01)
    }

    @Test
    fun `the marginal rate on slab tax never exceeds one hundred percent`() {
        // An extra rupee of gross must never cost more than a rupee of slab tax, at any
        // income. This is the property marginal relief guarantees; cess then rides on top
        // of the relieved figure, which the take-home-dip test bounds separately.
        var previousGross = 0.0
        var previousTax = 0.0
        for (gross in 100_000..4_000_000 step 25_000) {
            val out = new2526(gross.toDouble())
            val extraGross = gross - previousGross
            val extraTax = out.taxAfterRebate - previousTax
            assertTrue(
                "slab tax rose by ₹$extraTax when gross rose by ₹$extraGross at $gross",
                extraTax <= extraGross + 0.01,
            )
            previousGross = gross.toDouble()
            previousTax = out.taxAfterRebate
        }
    }

    @Test
    fun `monthly figures are the annual figures over twelve`() {
        val out = new2526(1_800_000.0)
        assertEquals(out.totalTax / 12.0, out.monthlyTds, 0.01)
        assertEquals(out.netAnnual / 12.0, out.netMonthly, 0.01)
    }
}
