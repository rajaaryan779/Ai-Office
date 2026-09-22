package com.officerdiary.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * GST स्रोतकपात (CGST कलम ५१) व आयकर स्रोतकपात — the deduction a DDO actually applies to a
 * contractor's bill. The ₹२,५०,००० threshold is a "more than" test, so the boundary is pinned
 * explicitly: getting it wrong deducts GST on a bill that is exempt.
 */
class GstIncomeTaxTest {

    // ── मर्यादा (threshold) ──────────────────────────────────────────────────

    @Test
    fun `no GST TDS at exactly the two and a half lakh threshold`() {
        val d = GstIncomeTax.compute(GstIncomeTax.GST_THRESHOLD, interState = false, itRatePct = 2.0)
        assertFalse("threshold is 'more than', not 'at least'", d.gstApplicable)
        assertEquals(0L, d.gstTds)
        assertEquals(0L, d.cgst)
        assertEquals(0L, d.sgst)
        assertEquals(0L, d.igst)
    }

    @Test
    fun `GST TDS applies one rupee above the threshold`() {
        val d = GstIncomeTax.compute(
            GstIncomeTax.GST_THRESHOLD + 1, interState = false, itRatePct = 2.0,
        )
        assertTrue(d.gstApplicable)
        assertTrue(d.gstTds > 0L)
    }

    @Test
    fun `GST TDS does not apply below the threshold`() {
        val d = GstIncomeTax.compute(100_000L, interState = false, itRatePct = 2.0)
        assertFalse(d.gstApplicable)
        assertEquals(0L, d.gstTds)
    }

    // ── दर व विभाजन ─────────────────────────────────────────────────────────

    @Test
    fun `intra-state deduction splits two percent into one percent CGST and one percent SGST`() {
        val d = GstIncomeTax.compute(1_000_000L, interState = false, itRatePct = 2.0)
        assertEquals(20_000L, d.gstTds)          // 2% of 10,00,000
        assertEquals(10_000L, d.cgst)
        assertEquals(10_000L, d.sgst)
        assertEquals(0L, d.igst)
        assertEquals("CGST + SGST must equal the total GST TDS", d.gstTds, d.cgst + d.sgst)
    }

    @Test
    fun `inter-state deduction is a single two percent IGST`() {
        val d = GstIncomeTax.compute(1_000_000L, interState = true, itRatePct = 2.0)
        assertEquals(20_000L, d.gstTds)
        assertEquals(20_000L, d.igst)
        assertEquals(0L, d.cgst)
        assertEquals(0L, d.sgst)
    }

    @Test
    fun `the GST rate is two percent`() {
        assertEquals(0.02, GstIncomeTax.GST_RATE, 0.0000001)
    }

    // ── आयकर कपात (194C) ────────────────────────────────────────────────────

    @Test
    fun `income tax TDS at one percent for individuals and HUF`() {
        val d = GstIncomeTax.compute(1_000_000L, interState = false, itRatePct = 1.0)
        assertEquals(10_000L, d.itTds)
    }

    @Test
    fun `income tax TDS at two percent for companies and firms`() {
        val d = GstIncomeTax.compute(1_000_000L, interState = false, itRatePct = 2.0)
        assertEquals(20_000L, d.itTds)
    }

    @Test
    fun `income tax TDS applies even when the bill is below the GST threshold`() {
        // 194C has its own threshold; the GST exemption must not suppress the IT deduction.
        val d = GstIncomeTax.compute(100_000L, interState = false, itRatePct = 2.0)
        assertFalse(d.gstApplicable)
        assertEquals(2_000L, d.itTds)
    }

    // ── निव्वळ देय ──────────────────────────────────────────────────────────

    @Test
    fun `net payable is the bill less both deductions`() {
        val d = GstIncomeTax.compute(1_000_000L, interState = false, itRatePct = 2.0)
        assertEquals(1_000_000L - 20_000L - 20_000L, d.netPayable)
        assertEquals(d.billAmount - d.gstTds - d.itTds, d.netPayable)
    }

    @Test
    fun `net payable stays positive across a realistic range of bills`() {
        for (amount in 10_000L..5_000_000L step 97_000L) {
            val d = GstIncomeTax.compute(amount, interState = false, itRatePct = 2.0)
            assertTrue("net payable went negative at bill=$amount", d.netPayable > 0L)
        }
    }

    @Test
    fun `a zero bill deducts nothing`() {
        val d = GstIncomeTax.compute(0L, interState = false, itRatePct = 2.0)
        assertFalse(d.gstApplicable)
        assertEquals(0L, d.gstTds)
        assertEquals(0L, d.itTds)
        assertEquals(0L, d.netPayable)
    }

    // ── ITR प्रपत्रे ────────────────────────────────────────────────────────

    @Test
    fun `ITR form codes are unique`() {
        val codes = GstIncomeTax.ITR_FORMS.map { it.code }
        assertEquals("duplicate ITR form code", codes.size, codes.distinct().size)
    }

    @Test
    fun `every ITR form carries bilingual guidance`() {
        GstIncomeTax.ITR_FORMS.forEach { form ->
            assertTrue("${form.code} has no Marathi 'who' text", form.whoMr.isNotBlank())
            assertTrue("${form.code} has no English 'who' text", form.whoEn.isNotBlank())
        }
    }

    @Test
    fun `a plain salaried government employee is pointed at ITR-1`() {
        val (code, _) = GstIncomeTax.suggestItr(
            hasBusiness = false,
            presumptive = false,
            capitalGains = false,
            multipleHouses = false,
            foreignAssets = false,
            incomeAbove50L = false,
            directorOrUnlisted = false,
            nonResident = false,
        )
        assertEquals("ITR-1", code)
    }

    @Test
    fun `any ITR-1 blocker pushes the employee to ITR-2`() {
        val blockers = listOf<(Boolean) -> Pair<String, String>>(
            { GstIncomeTax.suggestItr(false, false, it, false, false, false, false, false) },
            { GstIncomeTax.suggestItr(false, false, false, it, false, false, false, false) },
            { GstIncomeTax.suggestItr(false, false, false, false, it, false, false, false) },
            { GstIncomeTax.suggestItr(false, false, false, false, false, it, false, false) },
            { GstIncomeTax.suggestItr(false, false, false, false, false, false, it, false) },
            { GstIncomeTax.suggestItr(false, false, false, false, false, false, false, it) },
        )
        blockers.forEachIndexed { index, suggest ->
            assertEquals("blocker $index did not force ITR-2", "ITR-2", suggest(true).first)
        }
    }

    @Test
    fun `business income yields ITR-3 and presumptive business yields ITR-4`() {
        assertEquals(
            "ITR-3",
            GstIncomeTax.suggestItr(true, false, false, false, false, false, false, false).first,
        )
        assertEquals(
            "ITR-4",
            GstIncomeTax.suggestItr(true, true, false, false, false, false, false, false).first,
        )
    }

    @Test
    fun `presumptive business with a blocker falls back to ITR-3`() {
        assertEquals(
            "ITR-4 has the same eligibility ceilings as ITR-1",
            "ITR-3",
            GstIncomeTax.suggestItr(true, true, true, false, false, false, false, false).first,
        )
    }

    @Test
    fun `every suggestion carries a reason for the officer`() {
        val (_, reason) = GstIncomeTax.suggestItr(
            false, false, false, false, false, false, false, false,
        )
        assertTrue(reason.isNotBlank())
    }
}
