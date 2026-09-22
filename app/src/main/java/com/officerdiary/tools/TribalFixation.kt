package com.officerdiary.tools

import kotlin.math.ceil

/**
 * आदिवासी / अनुसूचित क्षेत्र एकस्तर वरिष्ठ वेतननिश्चिती —
 * one-step senior pay fixation for employees posted in tribal / scheduled areas.
 *
 * Benefit: as a posting incentive, the employee's pay is fixed one step up — in the
 * pay scale/level of the immediate higher (promotional) post. It is not a promotion:
 * the post and duties stay the same; only the pay is fixed at the higher post's scale.
 *
 * Fixation is always FR 22 promotion-style ([TribalMethod.NOTIONAL_INCREMENT]): grant ONE
 * notional (काल्पनिक) increment first, then place the pay in the higher scale. The earlier
 * "वेतनवाढीशिवाय" alternative has been withdrawn from the tool.
 *
 *   7th CPC : place the (notionally incremented) basic at the equal-or-next-above cell of
 *             the next higher level (upper post).
 *   6th CPC : add the notional increment to the pay-in-pay-band (if any), then substitute
 *             the higher post's grade pay.
 */

enum class TribalCpc(val labelMr: String) {
    SEVENTH("७ वा वेतन आयोग (पे मॅट्रिक्स)"),
    SIXTH("६ वा वेतन आयोग (पे बँड + ग्रेड पे)"),
}

/**
 * एकस्तर वेतननिश्चितीची पद्धत.
 *
 * पूर्वी "वेतनवाढीशिवाय (फक्त वरिष्ठ वेतनश्रेणी)" हा दुसरा पर्यायही होता; तो काढून टाकला आहे.
 * त्यामुळे निश्चिती नेहमी एक काल्पनिक वेतनवाढ देऊनच होते.
 */
enum class TribalMethod(val labelMr: String) {
    NOTIONAL_INCREMENT("एक काल्पनिक वेतनवाढ देऊन"),
}

data class TribalInput(
    val cpc: TribalCpc,
    val basicPay: Int,            // 7th: current basic (matrix cell); 6th: pay in pay band
    val currentLevel: Int = 1,    // 7th: S-level of present post
    val higherLevel: Int = 2,     // 7th: S-level of upper post
    val gradePay: Int = 0,        // 6th: current grade pay
    val higherGradePay: Int = 0,  // 6th: upper post grade pay
    val method: TribalMethod = TribalMethod.NOTIONAL_INCREMENT,
    val effectiveDateMillis: Long? = null,
)

data class TribalOutput(
    val titleMr: String,
    val newBasicPay: Int,
    val resultLabelMr: String,
    val steps: List<Pair<String, String>>,
    val warningMr: String?,
    val ruleMr: String,
    val effectiveDateMr: String? = null,
    val nextIncrementDateMr: String? = null,
)

object TribalFixation {

    /**
     * Governing GR: Maharashtra shasan nirnay dated 06.08.2002 granting one-step senior
     * pay-scale fixation to employees posted in tribal / scheduled (आदिवासी उपयोजना) areas.
     */
    const val RULE =
        "शासन निर्णय दि. ०६.०८.२००२ — आदिवासी उपयोजना / अनुसूचित क्षेत्रात कार्यरत कर्मचाऱ्यांना " +
        "प्रोत्साहन म्हणून एकस्तर वरिष्ठ पदाच्या वेतनश्रेणीत वेतननिश्चितीचा लाभ. वेतननिश्चिती मूलभूत " +
        "नियम FR २२ च्या धर्तीवर."

    /** Rule note when the एकस्तर fixation is done WITH one notional (काल्पनिक) increment. */
    const val RULE_NOTIONAL =
        "एकस्तर वेतननिश्चिती — मूलभूत नियम FR २२(I)(a)(१) च्या धर्तीवर सध्याच्या स्तरात एक काल्पनिक " +
        "वेतनवाढ देऊन वरिष्ठ पदाच्या वेतनस्तरात/श्रेणीत समान किंवा लगतच्या वरच्या टप्प्यावर वेतन निश्चित. " +
        "अचूकतेसाठी संबंधित शासन निर्णय व अटी तपासा."

    /** Rule note when the pay is placed in the higher scale WITHOUT any increment. */
    const val RULE_NO_INCREMENT =
        "एकस्तर वेतननिश्चिती — पदोन्नती/काल्पनिक वेतनवाढ न देता फक्त वरिष्ठ पदाच्या वेतनश्रेणीत वेतन निश्चित."

    private fun roundUp10(x: Double): Int = (ceil(x / 10.0) * 10).toInt()

    fun calculate(input: TribalInput): TribalOutput {
        val base = when (input.cpc) {
            TribalCpc.SEVENTH -> seventh(input)
            TribalCpc.SIXTH -> sixth(input)
        }
        val millis = input.effectiveDateMillis ?: return base
        val incrementMonths = if (input.cpc == TribalCpc.SEVENTH) listOf(0, 6) else listOf(6)
        return base.copy(
            effectiveDateMr = PayFixation.formatDateMr(millis),
            nextIncrementDateMr = PayFixation.nextIncrementDateMr(millis, incrementMonths),
        )
    }

    private fun seventh(input: TribalInput): TribalOutput {
        val higher = input.higherLevel.coerceIn(input.currentLevel + 1, PayMatrix.MAX_LEVEL)
        val notional = input.method == TribalMethod.NOTIONAL_INCREMENT
        // NOTIONAL_INCREMENT: grant one काल्पनिक increment (3%) in the present level first, then
        // place that pay in the higher level.
        val afterIncrement = if (notional) PayMatrix.nextIncrement(input.basicPay) else input.basicPay
        val fixed = PayMatrix.fitToLevel(afterIncrement, higher)
        return TribalOutput(
            titleMr = "आदिवासी क्षेत्र एकस्तर वेतननिश्चिती (S-${input.currentLevel} → S-$higher)",
            newBasicPay = fixed,
            resultLabelMr = if (notional) "एकस्तर निश्चित वेतन (एक काल्पनिक वेतनवाढ देऊन)"
                            else "एकस्तर वरिष्ठ पदातील निश्चित वेतन (वाढीशिवाय)",
            steps = buildList {
                add("सध्याचे मूळ वेतन (S-${input.currentLevel})" to fmt(input.basicPay))
                if (notional) add("एक काल्पनिक वेतनवाढ (३%) — सध्याच्या स्तरात" to fmt(afterIncrement))
                add("वरिष्ठ पदाचा वेतनस्तर" to "S-$higher")
                add("S-$higher प्रारंभिक वेतन" to fmt(PayMatrix.startingPay(higher)))
                add(
                    (if (notional) "S-$higher मधील समान/लगतचा वरचा सेल (काल्पनिक वाढीसह)"
                     else "S-$higher मधील समान/लगतचा वरचा सेल (वाढीशिवाय)") to fmt(fixed)
                )
            },
            warningMr = if (notional)
                "सध्याच्या स्तरात एक काल्पनिक वेतनवाढ देऊन एकस्तर वरिष्ठ पदाच्या वेतनश्रेणीत वेतननिश्चिती. " +
                    "पद तेच राहते; फक्त वेतन एक स्तर वर निश्चित होते."
            else "पदोन्नती वेतनवाढ (३%) न देता एकस्तर वरिष्ठ पदाच्या वेतनश्रेणीत वेतननिश्चिती. " +
                    "पद तेच राहते; फक्त वेतन एक स्तर वर निश्चित होते.",
            ruleMr = if (notional) RULE + "\n" + RULE_NOTIONAL else RULE + "\n" + RULE_NO_INCREMENT,
        )
    }

    private fun sixth(input: TribalInput): TribalOutput {
        val notional = input.method == TribalMethod.NOTIONAL_INCREMENT
        // NOTIONAL_INCREMENT: add one काल्पनिक increment (3% of band + grade pay, rounded up to ₹10)
        // to the pay-in-pay-band, then substitute the higher grade pay.
        val incr = if (notional) roundUp10(0.03 * (input.basicPay + input.gradePay)) else 0
        val newBand = input.basicPay + incr
        val newTotal = newBand + input.higherGradePay
        return TribalOutput(
            titleMr = "आदिवासी क्षेत्र एकस्तर वेतननिश्चिती (६ वा वेतन आयोग)",
            newBasicPay = newTotal,
            resultLabelMr = if (notional) "एकस्तर निश्चित वेतन (काल्पनिक वाढ + वरिष्ठ ग्रेड पे)"
                            else "एकस्तर वरिष्ठ ग्रेड पे सह निश्चित वेतन",
            steps = buildList {
                add("पे बँड वेतन" to fmt(input.basicPay))
                add("सध्याचा ग्रेड पे" to fmt(input.gradePay))
                if (notional) {
                    add("एक काल्पनिक वेतनवाढ ३% (बँड+ग्रेड पे), ₹१० ला पूर्णांकित" to fmt(incr))
                    add("नवीन पे बँड वेतन" to fmt(newBand))
                }
                add("वरिष्ठ पदाचा ग्रेड पे (एकस्तर)" to fmt(input.higherGradePay))
                add("निश्चित वेतन (पे बँड + वरिष्ठ ग्रेड पे)" to fmt(newTotal))
            },
            warningMr = if (input.higherGradePay <= 0) "कृपया वरिष्ठ पदाचा ग्रेड पे भरा."
            else if (notional) "पे बँड वेतनात एक काल्पनिक वेतनवाढ जोडून वरिष्ठ पदाचा ग्रेड पे लावला जातो."
            else "पे बँड वेतन तेच ठेवून वरिष्ठ पदाचा ग्रेड पे लावला जातो (एक वेतनवाढ न देता).",
            ruleMr = if (notional) RULE + "\n" + RULE_NOTIONAL else RULE + "\n" + RULE_NO_INCREMENT,
        )
    }

    private fun fmt(amount: Int): String =
        "₹" + java.text.NumberFormat.getNumberInstance(java.util.Locale("en", "IN"))
            .format(amount.toLong())
}
