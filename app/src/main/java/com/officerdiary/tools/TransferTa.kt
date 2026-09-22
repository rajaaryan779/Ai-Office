package com.officerdiary.tools

import kotlin.math.roundToLong

/**
 * Transfer Travelling Allowance (बदली प्रवास भत्ता) — Maharashtra Civil Services
 * (Travelling Allowance) Rules, on the 7th CPC pattern.
 *
 * A transfer TA bill has three components:
 *   1. Composite Transfer Grant (CTG / एकत्रित बदली अनुदान)
 *        = one month's Basic Pay when the transfer involves a change of station AND
 *          the distance is 20 km or more;
 *        = 1/3 of one month's Basic Pay for a transfer within the same city / < 20 km
 *          that still involves a change of residence.
 *   2. Travel fare for self and family by the entitled class (entered from bills).
 *   3. Transportation of personal effects, subject to the pay-level entitlement
 *      (entered from bills; the kg ceiling by level is shown as guidance).
 *
 * The same three components apply to a retirement settlement TA (सेवानिवृत्ती बदली भत्ता)
 * to the home town / chosen place of settlement.
 *
 * CTG is computed here; fares and personal-effects cost are entered by the user from
 * actual bills. Per-km and per-kg rates vary by GR — verify the current schedule.
 */

enum class TransferType(val labelMr: String) {
    IN_SERVICE("सेवेतील बदली"),
    RETIREMENT("सेवानिवृत्ती स्थलांतर"),
}

data class TransferTaInput(
    val type: TransferType,
    val basicPay: Long,
    val fullCtg: Boolean,          // true: ≥20 km & change of station → full month; false: 1/3
    val fareSelfFamily: Long,      // total rail/bus/air fare for self + family (from bills)
    val personalEffectsCost: Long, // transportation of personal effects (from bills)
)

data class TransferTaOutput(
    val ctg: Long,
    val fareSelfFamily: Long,
    val personalEffectsCost: Long,
    val total: Long,
    val ctgBasisMr: String,
)

object TransferTa {

    const val RULE =
        "म.ना.से. (प्रवास भत्ता) नियम — एकत्रित बदली अनुदान (CTG) ६ व्या वेतन आयोगाच्या मूळ वेतनावर " +
        "(पे बँड + ग्रेड पे) आधारित: बदली दुसऱ्या ठिकाणी व अंतर २० कि.मी. वा अधिक असल्यास एक महिन्याचे " +
        "मूळ वेतन (पे बँड + ग्रेड पे); त्याच शहरात / २० कि.मी. पेक्षा कमी अंतरात निवासस्थान बदलल्यास त्याच्या १/३. " +
        "सोबत स्वतः व कुटुंबाचे प्रवास भाडे व सामानाची वाहतूक (पात्रतेनुसार). प्रत्यक्ष दर चालू शासन निर्णयानुसार तपासावेत."

    /** Personal-effects (luggage) ceiling by 7th-CPC pay level — shown as guidance. */
    fun personalEffectsEntitlementMr(level: Int): String = when {
        level >= 12 -> "स्तर १२ व वरील: ६,००० कि.ग्रॅ. (पूर्ण ट्रक / एक कंटेनर)"
        level in 6..11 -> "स्तर ६–११: ६,००० कि.ग्रॅ."
        level == 5 -> "स्तर ५: ३,००० कि.ग्रॅ."
        else -> "स्तर ४ व खालील: १,५०० कि.ग्रॅ."
    }

    fun compute(input: TransferTaInput): TransferTaOutput {
        val ctg = if (input.fullCtg) input.basicPay else (input.basicPay / 3.0).roundToLong()
        val basis = if (input.fullCtg)
            "एक महिन्याचे मूळ वेतन — पे बँड+ग्रेड पे (≥२० कि.मी. व ठिकाणबदल)"
        else "मूळ वेतनाच्या (पे बँड+ग्रेड पे) १/३ (त्याच शहरात / <२० कि.मी.)"
        return TransferTaOutput(
            ctg = ctg,
            fareSelfFamily = input.fareSelfFamily,
            personalEffectsCost = input.personalEffectsCost,
            total = ctg + input.fareSelfFamily + input.personalEffectsCost,
            ctgBasisMr = basis,
        )
    }
}
