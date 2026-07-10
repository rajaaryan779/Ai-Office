package com.officerdiary.tools

import kotlin.math.max

enum class Regime { NEW, OLD }

enum class FinancialYear(val labelMr: String, val labelAyEn: String) {
    FY_2024_25("आर्थिक वर्ष २०२४-२५", "AY 2025-26"),
    FY_2025_26("आर्थिक वर्ष २०२५-२६", "AY 2026-27"),
}

data class TaxInput(
    val grossAnnual: Double,
    val regime: Regime,
    val fy: FinancialYear,
    // Old regime only
    val section80C: Double = 0.0,
    val section80D: Double = 0.0,
    val hraExemption: Double = 0.0,
    val homeLoanInterest24b: Double = 0.0,
    val otherDeductions: Double = 0.0,
)

data class TaxSlabResult(
    val rangeLabel: String,
    val taxableInThisSlab: Double,
    val rate: Double,
    val tax: Double,
)

data class TaxOutput(
    val regimeLabelMr: String,
    val fyLabelMr: String,
    val standardDeduction: Double,
    val totalDeductions: Double,
    val taxableIncome: Double,
    val baseTax: Double,
    val rebate87A: Double,
    val taxAfterRebate: Double,
    val cess: Double,
    val totalTax: Double,
    val netAnnual: Double,
    val netMonthly: Double,
    val monthlyTds: Double,
    val effectiveRatePct: Double,
    val slabs: List<TaxSlabResult>,
)

private data class Slab(val limit: Double, val rate: Double, val labelMr: String)

object TaxCalculator {

    private val NEW_25_26 = listOf(
        Slab(400_000.0, 0.00, "₹० – ₹४,००,०००"),
        Slab(800_000.0, 0.05, "₹४,००,००१ – ₹८,००,०००"),
        Slab(1_200_000.0, 0.10, "₹८,००,००१ – ₹१२,००,०००"),
        Slab(1_600_000.0, 0.15, "₹१२,००,००१ – ₹१६,००,०००"),
        Slab(2_000_000.0, 0.20, "₹१६,००,००१ – ₹२०,००,०००"),
        Slab(2_400_000.0, 0.25, "₹२०,००,००१ – ₹२४,००,०००"),
        Slab(Double.MAX_VALUE, 0.30, "₹२४,००,००० पेक्षा जास्त"),
    )

    private val NEW_24_25 = listOf(
        Slab(300_000.0, 0.00, "₹० – ₹३,००,०००"),
        Slab(700_000.0, 0.05, "₹३,००,००१ – ₹७,००,०००"),
        Slab(1_000_000.0, 0.10, "₹७,००,००१ – ₹१०,००,०००"),
        Slab(1_200_000.0, 0.15, "₹१०,००,००१ – ₹१२,००,०००"),
        Slab(1_500_000.0, 0.20, "₹१२,००,००१ – ₹१५,००,०००"),
        Slab(Double.MAX_VALUE, 0.30, "₹१५,००,००० पेक्षा जास्त"),
    )

    private val OLD_COMMON = listOf(
        Slab(250_000.0, 0.00, "₹० – ₹२,५०,०००"),
        Slab(500_000.0, 0.05, "₹२,५०,००१ – ₹५,००,०००"),
        Slab(1_000_000.0, 0.20, "₹५,००,००१ – ₹१०,००,०००"),
        Slab(Double.MAX_VALUE, 0.30, "₹१०,००,००० पेक्षा जास्त"),
    )

    fun calculate(input: TaxInput): TaxOutput {
        val stdDeduction = when (input.regime) {
            Regime.NEW -> 75_000.0
            Regime.OLD -> 50_000.0
        }

        val regimeDeductions = when (input.regime) {
            Regime.NEW -> 0.0
            Regime.OLD -> {
                val c80C = input.section80C.coerceIn(0.0, 150_000.0)
                val c80D = input.section80D.coerceIn(0.0, 100_000.0)
                val hra = input.hraExemption.coerceAtLeast(0.0)
                val homeLoan = input.homeLoanInterest24b.coerceIn(0.0, 200_000.0)
                val other = input.otherDeductions.coerceAtLeast(0.0)
                c80C + c80D + hra + homeLoan + other
            }
        }
        val totalDeductions = stdDeduction + regimeDeductions
        val taxable = max(0.0, input.grossAnnual - totalDeductions)

        val slabs = when (input.regime) {
            Regime.NEW -> when (input.fy) {
                FinancialYear.FY_2024_25 -> NEW_24_25
                FinancialYear.FY_2025_26 -> NEW_25_26
            }
            Regime.OLD -> OLD_COMMON
        }

        val slabResults = mutableListOf<TaxSlabResult>()
        var remaining = taxable
        var lastUpper = 0.0
        var baseTax = 0.0
        for (slab in slabs) {
            if (remaining <= 0) break
            val slabSpan = slab.limit - lastUpper
            val taxedHere = minOf(slabSpan, remaining)
            val taxThisSlab = taxedHere * slab.rate
            if (taxedHere > 0) {
                slabResults += TaxSlabResult(slab.labelMr, taxedHere, slab.rate, taxThisSlab)
            }
            baseTax += taxThisSlab
            remaining -= taxedHere
            lastUpper = slab.limit
            if (slab.limit == Double.MAX_VALUE) break
        }

        val rebate = computeRebate87A(taxable, baseTax, input)
        val taxAfterRebate = max(0.0, baseTax - rebate)
        val cess = taxAfterRebate * 0.04
        val totalTax = taxAfterRebate + cess
        val netAnnual = input.grossAnnual - totalTax
        val netMonthly = netAnnual / 12.0
        val monthlyTds = totalTax / 12.0
        val effectiveRate = if (input.grossAnnual > 0) (totalTax / input.grossAnnual) * 100.0 else 0.0

        val regimeLabel = when (input.regime) {
            Regime.NEW -> "नवीन कर पद्धत"
            Regime.OLD -> "जुनी कर पद्धत"
        }

        return TaxOutput(
            regimeLabelMr = regimeLabel,
            fyLabelMr = input.fy.labelMr,
            standardDeduction = stdDeduction,
            totalDeductions = totalDeductions,
            taxableIncome = taxable,
            baseTax = baseTax,
            rebate87A = rebate,
            taxAfterRebate = taxAfterRebate,
            cess = cess,
            totalTax = totalTax,
            netAnnual = netAnnual,
            netMonthly = netMonthly,
            monthlyTds = monthlyTds,
            effectiveRatePct = effectiveRate,
            slabs = slabResults,
        )
    }

    private fun computeRebate87A(taxable: Double, baseTax: Double, input: TaxInput): Double {
        // 87A rebate: tax becomes zero if taxable income is within the threshold.
        // Old regime: ₹5L threshold, max rebate ₹12,500
        // New regime FY 2024-25: ₹7L threshold, max rebate ₹25,000
        // New regime FY 2025-26: ₹12L threshold, full waiver of slab tax up to that income
        return when (input.regime) {
            Regime.OLD -> if (taxable <= 500_000.0) minOf(baseTax, 12_500.0) else 0.0
            Regime.NEW -> when (input.fy) {
                FinancialYear.FY_2024_25 -> if (taxable <= 700_000.0) minOf(baseTax, 25_000.0) else 0.0
                FinancialYear.FY_2025_26 -> if (taxable <= 1_200_000.0) baseTax else 0.0
            }
        }
    }
}
