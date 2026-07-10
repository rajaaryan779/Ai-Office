package com.officerdiary.tools

import kotlin.math.ceil

enum class PayCommission(val labelMr: String, val labelEn: String) {
    FOURTH("४ था वेतन आयोग", "4th CPC"),
    FIFTH("५ वा वेतन आयोग", "5th CPC"),
    SIXTH("६ वा वेतन आयोग (पे बँड + ग्रेड पे)", "6th CPC"),
    SEVENTH("७ वा वेतन आयोग (पे मॅट्रिक्स)", "7th CPC"),
    EIGHTH("८ वा वेतन आयोग (अंदाजे)", "8th CPC (estimated)"),
}

enum class FixationScenario(val labelMr: String) {
    TRANSITION("पुढील वेतन आयोग संक्रमण"),
    ANNUAL_INCREMENT("वार्षिक वेतनवाढ"),
    PROMOTION("पदोन्नती वेतन निश्चिती"),
    MACP("MACP (सेवांतर्गत आश्वासित प्रगती)"),
    INITIAL_DR("नवीन नियुक्ती (Direct Recruit)"),
}

/** FR 22(I)(a)(1) gives the employee a choice of when pay is fixed on promotion. */
enum class PromotionOption(val labelMr: String) {
    ON_PROMOTION("पदोन्नती दिनांकास वेतन निश्चिती"),
    NEXT_INCREMENT_DATE("पुढील वेतनवाढ दिनांकास (पर्याय)"),
}

data class PayFixationInput(
    val scenario: FixationScenario,
    val fromCpc: PayCommission = PayCommission.SEVENTH,
    val basicPay: Int = 0,
    val gradePay: Int = 0,         // for 5→6 input (6th CPC has Grade Pay)
    val currentLevel: Int = 1,     // 7th CPC (S1-S30)
    val nextLevel: Int = 2,        // for promotion/MACP
    val promotionOption: PromotionOption = PromotionOption.ON_PROMOTION,
    val targetCpc: PayCommission = PayCommission.SEVENTH,  // which CPC the fixation is in
    val newGradePay: Int = 0,      // 6th CPC promotion/MACP — grade pay of higher post
    val incrementAmount: Int = 0,  // 5th CPC — annual increment amount of employee's scale
    val newScaleMin: Int = 0,      // 5th CPC promotion — minimum of higher scale
    val newScaleIncrement: Int = 0,// 5th CPC promotion — increment of higher scale
)

data class PayFixationOutput(
    val titleMr: String,
    val newBasicPay: Int,
    val resultLabelMr: String,
    val steps: List<Pair<String, String>>,   // (label, value) bullet steps
    val warningMr: String? = null,
    val ruleMr: String? = null,               // specific governing rule citation
)

object PayFixation {

    fun calculate(input: PayFixationInput): PayFixationOutput = when (input.targetCpc) {
        PayCommission.SIXTH -> calculateSixth(input)
        PayCommission.FIFTH, PayCommission.FOURTH -> calculateScaleBased(input)
        else -> when (input.scenario) {
            FixationScenario.TRANSITION -> calculateTransition(input)
            FixationScenario.ANNUAL_INCREMENT -> calculateAnnualIncrement(input)
            FixationScenario.PROMOTION -> calculatePromotion(input)
            FixationScenario.MACP -> calculateMacp(input)
            FixationScenario.INITIAL_DR -> calculateInitialDR(input)
        }
    }

    // ── 6th CPC (Pay Band + Grade Pay) ───────────────────────────────────────
    // Annual increment = 3% of (Band Pay + Grade Pay), rounded UP to next ₹10,
    // added to the Band Pay. Promotion/MACP = one increment + the higher Grade Pay.

    private fun roundUp10(x: Double): Int = (ceil(x / 10.0) * 10).toInt()

    private fun calculateSixth(input: PayFixationInput): PayFixationOutput = when (input.scenario) {
        FixationScenario.TRANSITION -> calculateTransition(input)   // 5→6 (×1.86 + GP)
        FixationScenario.ANNUAL_INCREMENT -> {
            val band = input.basicPay; val gp = input.gradePay
            val incr = roundUp10(0.03 * (band + gp))
            val newBand = band + incr
            PayFixationOutput(
                titleMr = "६ वा वेतन आयोग — वार्षिक वेतनवाढ",
                newBasicPay = newBand + gp,
                resultLabelMr = "वाढीनंतरचे वेतन (बँड + ग्रेड पे)",
                steps = listOf(
                    "पे बँड वेतन" to fmt(band),
                    "ग्रेड पे" to fmt(gp),
                    "वेतनवाढ ३% (बँड+ग्रेड पे), ₹१० ला पूर्णांकित" to fmt(incr),
                    "नवीन पे बँड वेतन" to fmt(newBand),
                    "एकूण मूळ वेतन (बँड + ग्रेड पे)" to fmt(newBand + gp),
                ),
                ruleMr = "महाराष्ट्र नागरी सेवा (सुधारित वेतन) नियम, २००९ (६ वा वेतन आयोग): " +
                    "वार्षिक वेतनवाढ = (पे बँड + ग्रेड पे) च्या ३%, नजीकच्या ₹१० ला पूर्णांकित; दि. १ जुलै रोजी.",
            )
        }
        FixationScenario.PROMOTION, FixationScenario.MACP -> {
            val band = input.basicPay; val gp = input.gradePay; val newGp = input.newGradePay
            val incr = roundUp10(0.03 * (band + gp))
            val newBand = band + incr
            val isMacp = input.scenario == FixationScenario.MACP
            PayFixationOutput(
                titleMr = if (isMacp) "६ वा वेतन आयोग — MACP वेतन निश्चिती"
                          else "६ वा वेतन आयोग — पदोन्नती वेतन निश्चिती",
                newBasicPay = newBand + newGp,
                resultLabelMr = "निश्चित वेतन (नवीन बँड + नवीन ग्रेड पे)",
                steps = listOf(
                    "पे बँड वेतन" to fmt(band),
                    "सध्याचा ग्रेड पे" to fmt(gp),
                    "एक वेतनवाढ ३% (बँड+ग्रेड पे)" to fmt(incr),
                    "नवीन पे बँड वेतन" to fmt(newBand),
                    "नवीन ग्रेड पे" to fmt(newGp),
                    "एकूण निश्चित वेतन" to fmt(newBand + newGp),
                ),
                warningMr = if (newGp <= 0) "कृपया नवीन ग्रेड पे भरा." else null,
                ruleMr = if (isMacp)
                    "MACP योजना (६ वा वेतन आयोग): १०/२०/३० वर्षांनंतर लगतचा वरचा ग्रेड पे; " +
                        "एक वेतनवाढ देऊन वेतन निश्चिती."
                else "FR २२(I)(a)(1) / म.ना.से.(सुधारित वेतन) नियम २००९: पदोन्नतीवेळी एक वेतनवाढ (३%) " +
                        "देऊन वरिष्ठ पदाचा ग्रेड पे जोडला जातो.",
            )
        }
        FixationScenario.INITIAL_DR -> {
            val band = input.basicPay; val gp = input.gradePay
            PayFixationOutput(
                titleMr = "६ वा वेतन आयोग — नवीन नियुक्ती प्रारंभिक वेतन",
                newBasicPay = band + gp,
                resultLabelMr = "प्रारंभिक मूळ वेतन (बँड + ग्रेड पे)",
                steps = listOf(
                    "पे बँड किमान वेतन" to fmt(band),
                    "ग्रेड पे" to fmt(gp),
                    "एकूण प्रारंभिक वेतन" to fmt(band + gp),
                ),
                ruleMr = "६ वा वेतन आयोग: नवीन नियुक्तीचे वेतन = संबंधित पे बँडचे किमान वेतन + ग्रेड पे.",
            )
        }
    }

    // ── 5th CPC (scale-based) ────────────────────────────────────────────────
    // 5th CPC increment is a fixed amount per pay-scale, so the employee supplies
    // their scale's increment (and the higher scale's min/increment for promotion).

    private fun calculateScaleBased(input: PayFixationInput): PayFixationOutput {
        val pre = if (input.targetCpc == PayCommission.FOURTH) "४ था वेतन आयोग" else "५ वा वेतन आयोग"
        return when (input.scenario) {
        FixationScenario.TRANSITION -> calculateTransition(input)   // 4→5 (5th only)
        FixationScenario.ANNUAL_INCREMENT -> {
            val newBasic = input.basicPay + input.incrementAmount
            PayFixationOutput(
                titleMr = "$pre — वार्षिक वेतनवाढ",
                newBasicPay = newBasic,
                resultLabelMr = "वाढीनंतरचे मूळ वेतन",
                steps = listOf(
                    "सध्याचे मूळ वेतन" to fmt(input.basicPay),
                    "वेतनश्रेणीतील वेतनवाढ रक्कम" to fmt(input.incrementAmount),
                    "नवीन मूळ वेतन" to fmt(newBasic),
                ),
                warningMr = if (input.incrementAmount <= 0) "कृपया तुमच्या वेतनश्रेणीतील वार्षिक वेतनवाढीची रक्कम भरा." else null,
                ruleMr = "$pre: प्रत्येक वेतनश्रेणीस ठराविक वेतनवाढ रक्कम असते; ती मूळ वेतनात जोडली जाते.",
            )
        }
        FixationScenario.PROMOTION, FixationScenario.MACP -> {
            val afterIncr = input.basicPay + input.incrementAmount      // one increment in present scale
            val newBasic = when {
                input.newScaleMin <= 0 -> afterIncr
                afterIncr < input.newScaleMin -> input.newScaleMin
                input.newScaleIncrement > 0 -> {
                    val steps = ceil((afterIncr - input.newScaleMin).toDouble() / input.newScaleIncrement).toInt()
                    input.newScaleMin + steps * input.newScaleIncrement
                }
                else -> afterIncr
            }
            PayFixationOutput(
                titleMr = if (input.scenario == FixationScenario.MACP)
                    "$pre — MACP वेतन निश्चिती" else "$pre — पदोन्नती वेतन निश्चिती",
                newBasicPay = newBasic,
                resultLabelMr = "वरिष्ठ वेतनश्रेणीतील निश्चित वेतन",
                steps = listOf(
                    "सध्याचे मूळ वेतन" to fmt(input.basicPay),
                    "सध्याच्या श्रेणीत एक वेतनवाढ" to fmt(afterIncr),
                    "वरिष्ठ श्रेणी किमान वेतन" to fmt(input.newScaleMin),
                    "वरिष्ठ श्रेणीतील निश्चित टप्पा" to fmt(newBasic),
                ),
                warningMr = if (input.newScaleMin <= 0)
                    "अचूक निश्चितीसाठी वरिष्ठ वेतनश्रेणीचे किमान वेतन व वेतनवाढ रक्कम भरा." else null,
                ruleMr = "$pre (FR २२): पदोन्नतीवेळी सध्याच्या श्रेणीत एक वेतनवाढ देऊन " +
                    "वरिष्ठ श्रेणीत समान किंवा लगतच्या वरच्या टप्प्यावर वेतन निश्चित केले जाते.",
            )
        }
        FixationScenario.INITIAL_DR -> PayFixationOutput(
            titleMr = "$pre — नवीन नियुक्ती",
            newBasicPay = input.newScaleMin.takeIf { it > 0 } ?: input.basicPay,
            resultLabelMr = "प्रारंभिक मूळ वेतन (श्रेणी किमान)",
            steps = listOf("वेतनश्रेणी किमान वेतन" to fmt(input.newScaleMin.takeIf { it > 0 } ?: input.basicPay)),
            ruleMr = "$pre: नवीन नियुक्तीचे वेतन संबंधित वेतनश्रेणीच्या किमान टप्प्यावर निश्चित.",
        )
        }
    }

    /** Transition from one CPC to the next using rationalisation factor. */
    private fun calculateTransition(input: PayFixationInput): PayFixationOutput {
        val (fromCpc, toCpc, factor, steps, warning) = when (input.fromCpc) {
            PayCommission.FOURTH -> Quintet(
                "४ था",
                "५ वा",
                3.57,
                "१.१.१९९६ पासून (कमिशन प्रसिद्धी)",
                null,
            )
            PayCommission.FIFTH -> Quintet(
                "५ वा",
                "६ वा",
                1.86,
                "१.१.२००६ पासून + ग्रेड पे जोडावा",
                "टीप: ६ व्या वेतन आयोगात ग्रेड पे ही स्वतंत्र रक्कम म्हणून जोडली जाते.",
            )
            PayCommission.SIXTH -> Quintet(
                "६ वा",
                "७ वा",
                2.57,
                "१.१.२०१६ पासून (MCSRPR-२०१९)",
                "गुणक: (मूळ वेतन + ग्रेड पे) × २.५७",
            )
            PayCommission.SEVENTH -> Quintet(
                "७ वा",
                "८ वा",
                2.86,
                "अंदाजे - केंद्र शासनाने जानेवारी २०२५ मध्ये जाहीर केले",
                "टीप: ८ व्या वेतन आयोगाची अंतिम घोषणा अद्याप झालेली नाही. हा अंदाज २.८६ या प्रस्तावित गुणकावर आधारित आहे.",
            )
            PayCommission.EIGHTH -> return PayFixationOutput(
                titleMr = "८ व्या वेतन आयोगाची पुढील संक्रमण माहिती अद्याप उपलब्ध नाही",
                newBasicPay = 0,
                resultLabelMr = "—",
                steps = emptyList(),
                warningMr = "८ व्या वेतन आयोगाची अंमलबजावणी सध्या सुरू नाही.",
            )
        }

        // 5→6 special case: (basic + gradePay) × 1.86 + gradePay (Maharashtra approach)
        // Actually, for 5→6 fixation in Maharashtra:
        //   new_basic_pay_band = (old_basic) × 1.86, rounded to nearest ₹10
        //   new_pay = new_basic_pay_band + grade_pay
        // But for simplicity, we treat "basicPay" input here as the 5th CPC basic
        // and gradePay as the grade pay to add for 6th CPC display.

        val rawNew = if (input.fromCpc == PayCommission.FIFTH) {
            // 5→6: multiply basic by 1.86, add grade pay for total emolument
            // (Grade Pay is shown separately in 6th CPC)
            val payBand = (input.basicPay * 1.86).toInt()
            val newBasic = payBand + input.gradePay
            newBasic
        } else {
            val raw = input.basicPay * factor
            // Round to nearest ₹100 (for 6→7 transition, "rounded to nearest 100")
            ceil(raw / 100.0).toInt() * 100
        }

        // For 6→7, fit into pay matrix at appropriate level if level info given.
        val fittedNew = if (input.fromCpc == PayCommission.SIXTH && input.currentLevel >= 1) {
            PayMatrix.fitToLevel(rawNew, input.currentLevel)
        } else rawNew

        val stepsList = mutableListOf<Pair<String, String>>()
        if (input.fromCpc == PayCommission.FIFTH) {
            val payBand = (input.basicPay * 1.86).toInt()
            stepsList += "$fromCpc वेतन आयोग मूळ वेतन" to fmt(input.basicPay)
            stepsList += "× १.८६ (पे बँडमध्ये)" to fmt(payBand)
            stepsList += "+ ग्रेड पे" to fmt(input.gradePay)
            stepsList += "$toCpc वेतन आयोग एकूण मूळ वेतन" to fmt(fittedNew)
        } else {
            stepsList += "$fromCpc वेतन आयोग मूळ वेतन" to fmt(input.basicPay)
            stepsList += "× $factor गुणक" to fmt((input.basicPay * factor).toInt())
            stepsList += "नजीकच्या ₹१०० ला पूर्णांकित" to fmt(rawNew)
            if (input.fromCpc == PayCommission.SIXTH && input.currentLevel >= 1) {
                stepsList += "स्तर S-${input.currentLevel} मधील योग्य सेल" to fmt(fittedNew)
            }
        }

        return PayFixationOutput(
            titleMr = "$fromCpc → $toCpc वेतन आयोग संक्रमण",
            newBasicPay = fittedNew,
            resultLabelMr = "$toCpc वेतन आयोग नवीन मूळ वेतन",
            steps = stepsList,
            warningMr = warning ?: steps,
        )
    }

    /** Annual increment within 7th CPC pay matrix. */
    private fun calculateAnnualIncrement(input: PayFixationInput): PayFixationOutput {
        val newBasic = PayMatrix.nextIncrement(input.basicPay)
        return PayFixationOutput(
            titleMr = "वार्षिक वेतनवाढ (दि. १ जुलै)",
            newBasicPay = newBasic,
            resultLabelMr = "वाढीनंतरचे मूळ वेतन",
            steps = listOf(
                "सध्याचे मूळ वेतन" to fmt(input.basicPay),
                "वेतनवाढ ३ %" to fmt((input.basicPay * 0.03).toInt()),
                "नजीकच्या ₹१०० ला पूर्णांकित" to fmt(newBasic),
            ),
            warningMr = "७ व्या वेतन आयोगानुसार ३% वार्षिक वेतनवाढ नजीकच्या ₹१०० ला पूर्णांकित केली जाते.",
            ruleMr = "MCSRPR-२०१९ (७ वा वेतन आयोग): वार्षिक वेतनवाढ दि. १ जुलै रोजी मूळ वेतनाच्या ३%, " +
                "नजीकच्या ₹१०० ला पूर्णांकित. (दि. १ जानेवारी / १ जुलै दोन वेतनवाढ दिनांक.)",
        )
    }

    /** Promotion fixation per FR 22(I)(a)(1) — with date-of-fixation option. */
    private fun calculatePromotion(input: PayFixationInput): PayFixationOutput {
        val rule = "महाराष्ट्र नागरी सेवा (वेतन) नियम — मूलभूत नियम FR २२(I)(a)(1): " +
            "पदोन्नतीवेळी कनिष्ठ पदात एक वेतनवाढ देऊन वरिष्ठ स्तरात त्या किंवा लगतच्या वरच्या " +
            "सेलमध्ये वेतन निश्चित केले जाते. कर्मचाऱ्यास वेतन निश्चितीचा दिनांक निवडण्याचा पर्याय आहे."
        val startingPay = PayMatrix.startingPay(input.nextLevel)

        return when (input.promotionOption) {
            PromotionOption.ON_PROMOTION -> {
                val afterIncrement = PayMatrix.nextIncrement(input.basicPay)
                val newBasic = PayMatrix.fitToLevel(afterIncrement, input.nextLevel)
                PayFixationOutput(
                    titleMr = "पदोन्नती वेतन निश्चिती — पदोन्नती दिनांकास (S-${input.currentLevel} → S-${input.nextLevel})",
                    newBasicPay = newBasic,
                    resultLabelMr = "पदोन्नती दिनांकाचे नवीन मूळ वेतन",
                    steps = listOf(
                        "सध्याचे मूळ वेतन (S-${input.currentLevel})" to fmt(input.basicPay),
                        "एक वेतनवाढ (३%) — कनिष्ठ स्तरात" to fmt(afterIncrement),
                        "S-${input.nextLevel} स्तरातील प्रारंभिक वेतन" to fmt(startingPay),
                        "S-${input.nextLevel} मधील योग्य सेल (निश्चित वेतन)" to fmt(newBasic),
                        "पुढील वेतनवाढ दिनांक" to "दि. १ जुलै",
                    ),
                    warningMr = "वेतन पदोन्नतीच्या दिनांकापासूनच निश्चित. पुढील वार्षिक वेतनवाढ दि. १ जुलै रोजी.",
                    ruleMr = rule,
                )
            }
            PromotionOption.NEXT_INCREMENT_DATE -> {
                // On promotion: placed in higher level at same/next-above cell (no increment yet).
                val onPromotion = PayMatrix.fitToLevel(input.basicPay, input.nextLevel)
                // On date of next increment in lower post: +1 increment in lower, then refix higher.
                val afterIncrement = PayMatrix.nextIncrement(input.basicPay)
                val refixed = PayMatrix.fitToLevel(afterIncrement, input.nextLevel)
                PayFixationOutput(
                    titleMr = "पदोन्नती वेतन निश्चिती — पुढील वेतनवाढ दिनांकास (S-${input.currentLevel} → S-${input.nextLevel})",
                    newBasicPay = refixed,
                    resultLabelMr = "पुढील वेतनवाढ दिनांकाचे निश्चित वेतन",
                    steps = listOf(
                        "सध्याचे मूळ वेतन (S-${input.currentLevel})" to fmt(input.basicPay),
                        "पदोन्नती दिनांकाचे वेतन (वाढीशिवाय, S-${input.nextLevel})" to fmt(onPromotion),
                        "पुढील वेतनवाढ दिनांकास कनिष्ठ स्तरात +१ वाढ" to fmt(afterIncrement),
                        "S-${input.nextLevel} स्तरात पुनर्निश्चिती" to fmt(refixed),
                    ),
                    warningMr = "पर्याय निवडल्यास: पदोन्नती दिनांकास " + fmt(onPromotion) +
                        " वेतन मिळते; पुढील वेतनवाढ दिनांकास (कनिष्ठ पदातील) पुनर्निश्चिती होऊन " +
                        fmt(refixed) + " होते. हा पर्याय पदोन्नतीनंतर १ महिन्याच्या आत द्यावा लागतो.",
                    ruleMr = rule,
                )
            }
        }
    }

    /** MACP: same as promotion fixation but pay band remains same in Maharashtra MACP. */
    private fun calculateMacp(input: PayFixationInput): PayFixationOutput {
        val afterIncrement = PayMatrix.nextIncrement(input.basicPay)
        val newBasic = PayMatrix.fitToLevel(afterIncrement, input.nextLevel)
        return PayFixationOutput(
            titleMr = "MACP वेतन निश्चिती (S-${input.currentLevel} → S-${input.nextLevel})",
            newBasicPay = newBasic,
            resultLabelMr = "MACP नंतरचे नवीन मूळ वेतन",
            steps = listOf(
                "सध्याचे मूळ वेतन (S-${input.currentLevel})" to fmt(input.basicPay),
                "एक वेतनवाढ (३%)" to fmt(afterIncrement),
                "S-${input.nextLevel} स्तरातील योग्य सेल" to fmt(newBasic),
            ),
            warningMr = "MACP (Modified Assured Career Progression): १०/२०/३० वर्षांच्या सेवेनंतर पुढील स्तर मिळतो. वेतन निश्चिती पदोन्नतीप्रमाणेच होते.",
            ruleMr = "MACP योजना (शासन निर्णय, वित्त विभाग): नियमित १०, २० व ३० वर्षांच्या सेवेनंतर " +
                "लगतचा वरचा वेतनस्तर; वेतन निश्चिती FR २२ प्रमाणे एक वेतनवाढ देऊन.",
        )
    }

    /** Initial pay for direct recruit. */
    private fun calculateInitialDR(input: PayFixationInput): PayFixationOutput {
        val starting = PayMatrix.startingPay(input.currentLevel)
        return PayFixationOutput(
            titleMr = "नवीन नियुक्ती - प्रारंभिक वेतन (S-${input.currentLevel})",
            newBasicPay = starting,
            resultLabelMr = "प्रारंभिक मूळ वेतन (Index १)",
            steps = listOf(
                "नियुक्ती स्तर" to "S-${input.currentLevel}",
                "Index १ चे वेतन" to fmt(starting),
            ),
            warningMr = "नवीन नियुक्तीसाठी सामान्यतः पे मॅट्रिक्सच्या Index १ वर वेतन निश्चित होते. परिविक्षाधीन कालावधीनंतर निर्धारित वाढी मिळतात.",
            ruleMr = "MCSRPR-२०१९: नवीन (सरळसेवा) नियुक्तीचे वेतन संबंधित वेतनस्तराच्या " +
                "Index-१ (प्रारंभिक सेल) वर निश्चित केले जाते.",
        )
    }

    private fun fmt(amount: Int): String =
        "₹" + java.text.NumberFormat.getNumberInstance(java.util.Locale("en", "IN"))
            .format(amount.toLong())

    private data class Quintet(
        val from: String,
        val to: String,
        val factor: Double,
        val effective: String,
        val warning: String?,
    )
}
