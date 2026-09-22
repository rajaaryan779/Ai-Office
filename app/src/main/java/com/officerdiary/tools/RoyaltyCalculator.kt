package com.officerdiary.tools

import kotlin.math.roundToLong

/**
 * Royalty (स्वामित्वधन) calculator for audit of construction minor minerals.
 *
 * Used when auditing works to verify that royalty on minor minerals — खडी/गिट्टी,
 * मुरूम, रेती, वाळू, दगड — has been correctly recovered. Royalty is computed as
 *   quantity × per-unit rate,  (+ optional District Mineral Foundation / other cess %)
 * and compared against what was actually recovered to surface any shortfall.
 *
 * IMPORTANT: royalty rates are fixed by the Revenue/Mining department and are
 * district-specific and revised periodically. The rates below are indicative sample
 * values ONLY and are fully editable — the auditor must set the rate from the current
 * शासन निर्णय / district schedule (आपल्या जिल्ह्याचा दर तपासा).
 */

/** unit in which a mineral's quantity/rate is expressed. */
enum class RoyaltyUnit(val labelMr: String) {
    BRASS("ब्रास"),        // 1 brass = 100 cu.ft ≈ 2.83 m³
    METRIC_TONNE("मे.टन"), // metric tonne
}

data class RoyaltyMaterial(
    val id: String,
    val nameMr: String,
    val unit: RoyaltyUnit,
    val sampleRate: Long,   // indicative ₹/unit — MUST be verified/edited
)

data class RoyaltyOutput(
    val quantity: Double,
    val rate: Long,
    val royalty: Long,
    val leadKm: Double,      // lead = horizontal distance material is carried
    val leadRate: Long,      // ₹ per unit per km (DSR lead/carriage rate)
    val leadCharge: Long,    // quantity × leadRate × leadKm
    val cessPct: Double,
    val cess: Long,
    val totalDue: Long,
    val recovered: Long,
    val shortfall: Long,     // totalDue − recovered (0 if none/over-recovered shown negative)
)

object RoyaltyCalculator {

    const val RULE =
        "महाराष्ट्र गौण खनिज उत्खनन (विकास व विनियमन) नियम — गौण खनिजांवर स्वामित्वधन (royalty) व " +
        "जिल्हा खनिज प्रतिष्ठान (DMF) अधिभार वसूल केला जातो. साहित्याचा वितरित दर = स्वामित्वधन + " +
        "लीड (वाहतूक) आकार, जो क्षितिज अंतरावर (लीड कि.मी.) व जिल्हा दरसूची (DSR) नुसार ठरतो. " +
        "DSR दर शहर/जिल्हानिहाय व वेळोवेळी बदलतात — प्रत्यक्ष दर संबंधित जिल्हा DSR नुसार तपासावेत. " +
        "१ ब्रास = १०० घनफूट ≈ २.८३ घनमीटर."

    /** Common construction minor minerals with INDICATIVE (editable, verify) sample rates. */
    val MATERIALS: List<RoyaltyMaterial> = listOf(
        RoyaltyMaterial("khadi", "खडी / गिट्टी (Crushed stone)", RoyaltyUnit.BRASS, 400),
        RoyaltyMaterial("murum", "मुरूम (Murum)", RoyaltyUnit.BRASS, 200),
        RoyaltyMaterial("reti", "रेती (नैसर्गिक वाळू / River sand)", RoyaltyUnit.BRASS, 600),
        RoyaltyMaterial("valu", "वाळू (Sand)", RoyaltyUnit.BRASS, 600),
        RoyaltyMaterial("dagad", "दगड / बोल्डर (Boulder)", RoyaltyUnit.BRASS, 300),
        RoyaltyMaterial("mati", "माती (Ordinary earth)", RoyaltyUnit.BRASS, 100),
    )

    fun compute(
        quantity: Double,
        rate: Long,
        leadKm: Double = 0.0,
        leadRate: Long = 0L,
        cessPct: Double = 0.0,
        recovered: Long = 0L,
    ): RoyaltyOutput {
        val royalty = (quantity * rate).roundToLong()
        // Lead (carriage) charge = quantity × per-unit-per-km lead rate × lead distance.
        val leadCharge = (quantity * leadRate * leadKm).roundToLong()
        val subtotal = royalty + leadCharge
        val cess = (subtotal * cessPct / 100.0).roundToLong()
        val total = subtotal + cess
        return RoyaltyOutput(
            quantity = quantity,
            rate = rate,
            royalty = royalty,
            leadKm = leadKm,
            leadRate = leadRate,
            leadCharge = leadCharge,
            cessPct = cessPct,
            cess = cess,
            totalDue = total,
            recovered = recovered,
            shortfall = total - recovered,
        )
    }
}
