package com.officerdiary.tools

import kotlin.math.ceil

/**
 * UGC 7th-CPC pay fixation for aided (अशासकीय) degree-college teachers.
 *
 * College teachers on UGC pay are NOT on the Maharashtra state pay matrix (S-1…S-31); they are
 * on the UGC Academic Pay Levels 10–15 (UGC Regulations 2018 / MHRD 7th-CPC pay matrix, adopted
 * by Maharashtra). Promotions are through the Career Advancement Scheme (CAS): one increment in
 * the present level, then placement in the next academic level's cell (the same FR-22 mechanism).
 *
 * The annual increment rule (3 %, rounded to the NEAREST ₹100) is identical to the state matrix,
 * so the cell columns are generated the same way. Entry (Cell-1) pays are the notified values;
 * verify against the UGC Regulations 2018 / संबंधित शासन निर्णय for the exact case.
 */

data class UgcLevel(val key: String, val labelMr: String, val entryPay: Int)

object UgcFixation {

    /** Academic Pay Levels 10–15 with their notified entry (Cell-1) pay. */
    val LEVELS: List<UgcLevel> = listOf(
        UgcLevel("10", "स्तर १० — सहायक प्राध्यापक (प्रवेश)", 57_700),
        UgcLevel("11", "स्तर ११ — सहायक प्राध्यापक", 68_900),
        UgcLevel("12", "स्तर १२ — सहायक प्राध्यापक (निवड श्रेणी)", 79_800),
        UgcLevel("13A", "स्तर १३A — सहयोगी प्राध्यापक", 1_31_400),
        UgcLevel("14", "स्तर १४ — प्राध्यापक", 1_44_200),
        UgcLevel("15", "स्तर १५ — वरिष्ठ प्राध्यापक", 1_82_200),
    )

    private const val COLUMNS = 40

    const val RULE =
        "UGC (वेतन) नियमावली २०१८ व केंद्र शासन ७ वा वेतन आयोग वेतन मॅट्रिक्स (राज्य शासनाने स्वीकृत) — " +
        "प्राध्यापकांची वेतननिश्चिती शैक्षणिक वेतनस्तर १० ते १५ मध्ये; CAS पदोन्नतीवेळी मूलभूत नियम FR २२ " +
        "नुसार एक वेतनवाढ देऊन वरिष्ठ स्तरात वेतन निश्चित. वार्षिक वेतनवाढ ३%, नजीकच्या ₹१०० ला पूर्णांकित. " +
        "अचूकतेसाठी लागू शासन निर्णय पडताळा."

    /**
     * ३% वार्षिक वेतनवाढ, नजीकच्या ₹१०० ला पूर्णांकित — राज्य मॅट्रिक्सप्रमाणेच.
     * पूर्वी ceil() होते; पहा PayMatrix.nextIncrement मधील तपशीलवार टीप.
     */
    fun nextIncrement(basic: Int): Int = (Math.round(basic * 1.03 / 100.0) * 100).toInt()

    fun startingPay(idx: Int): Int = LEVELS.getOrNull(idx)?.entryPay ?: 0

    fun cellsForLevel(idx: Int): List<Int> {
        val start = startingPay(idx)
        if (start <= 0) return emptyList()
        val cells = mutableListOf(start)
        var cur = start
        repeat(COLUMNS - 1) { cur = nextIncrement(cur); cells += cur }
        return cells
    }

    /** Lowest cell in [idx] ≥ [pay]; last cell if pay exceeds the column. */
    fun fitToLevel(pay: Int, idx: Int): Int {
        val cells = cellsForLevel(idx)
        if (cells.isEmpty()) return pay
        return cells.firstOrNull { it >= pay } ?: cells.last()
    }

    /** Highest cell in [idx] ≤ [pay] (पदावनती); first cell if pay is below the column. */
    fun fitDownToLevel(pay: Int, idx: Int): Int {
        val cells = cellsForLevel(idx)
        if (cells.isEmpty()) return pay
        return cells.lastOrNull { it <= pay } ?: cells.first()
    }

    enum class Occasion(val labelMr: String) {
        INITIAL("नवीन नियुक्ती"),
        INCREMENT("वार्षिक वेतनवाढ"),
        CAS_PROMOTION("CAS पदोन्नती"),
        REVERSION("पदावनती"),
    }

    data class Result(
        val titleMr: String,
        val newBasic: Int,
        val resultLabelMr: String,
        val steps: List<Pair<String, String>>,
        val warningMr: String? = null,
    )

    /**
     * @param currentIdx index into [LEVELS] of the present academic level.
     * @param nextIdx    index of the target level (CAS promotion / reversion); ignored otherwise.
     * @param basic      present basic pay.
     */
    fun calculate(occasion: Occasion, currentIdx: Int, nextIdx: Int, basic: Int): Result {
        val cur = LEVELS.getOrNull(currentIdx)
        return when (occasion) {
            Occasion.INITIAL -> {
                val start = startingPay(currentIdx)
                Result(
                    titleMr = "UGC नवीन नियुक्ती — ${cur?.labelMr ?: ""}",
                    newBasic = start,
                    resultLabelMr = "प्रारंभिक मूळ वेतन (Cell-1)",
                    steps = listOf(
                        "शैक्षणिक वेतनस्तर" to (cur?.key ?: "-"),
                        "प्रारंभिक (Cell-1) वेतन" to fmt(start),
                    ),
                    warningMr = "नवीन नियुक्तीचे वेतन संबंधित शैक्षणिक वेतनस्तराच्या प्रारंभिक टप्प्यावर निश्चित.",
                )
            }
            Occasion.INCREMENT -> {
                val newBasic = nextIncrement(basic)
                Result(
                    titleMr = "UGC वार्षिक वेतनवाढ — ${cur?.labelMr ?: ""}",
                    newBasic = newBasic,
                    resultLabelMr = "वाढीनंतरचे मूळ वेतन",
                    steps = listOf(
                        "सध्याचे मूळ वेतन" to fmt(basic),
                        "वेतनवाढ ३% (₹१०० ला पूर्णांकित)" to fmt(newBasic - basic),
                        "नवीन मूळ वेतन" to fmt(newBasic),
                    ),
                    warningMr = "वार्षिक वेतनवाढ दि. १ जुलै रोजी; ३%, नजीकच्या ₹१०० ला पूर्णांकित.",
                )
            }
            Occasion.CAS_PROMOTION -> {
                val next = LEVELS.getOrNull(nextIdx)
                val afterIncrement = nextIncrement(basic)
                val newBasic = fitToLevel(afterIncrement, nextIdx)
                Result(
                    titleMr = "UGC CAS पदोन्नती — ${cur?.key ?: ""} → ${next?.key ?: ""}",
                    newBasic = newBasic,
                    resultLabelMr = "CAS पदोन्नतीनंतरचे निश्चित वेतन",
                    steps = listOf(
                        "सध्याचे मूळ वेतन (स्तर ${cur?.key ?: "-"})" to fmt(basic),
                        "एक वेतनवाढ (३%) — सध्याच्या स्तरात" to fmt(afterIncrement),
                        "स्तर ${next?.key ?: "-"} प्रारंभिक वेतन" to fmt(startingPay(nextIdx)),
                        "स्तर ${next?.key ?: "-"} मधील निश्चित सेल" to fmt(newBasic),
                    ),
                    warningMr = "CAS अंतर्गत एक वेतनवाढ देऊन वरिष्ठ शैक्षणिक स्तरातील समान/लगतच्या वरच्या " +
                        "सेलवर वेतन निश्चित (FR २२).",
                )
            }
            Occasion.REVERSION -> {
                val next = LEVELS.getOrNull(nextIdx)
                val newBasic = fitDownToLevel(basic, nextIdx)
                Result(
                    titleMr = "UGC पदावनती — ${cur?.key ?: ""} → ${next?.key ?: ""}",
                    newBasic = newBasic,
                    resultLabelMr = "पदावनतीनंतरचे मूळ वेतन (कनिष्ठ स्तर)",
                    steps = listOf(
                        "सध्याचे मूळ वेतन (स्तर ${cur?.key ?: "-"})" to fmt(basic),
                        "कनिष्ठ स्तर" to (next?.key ?: "-"),
                        "कनिष्ठ स्तरातील लगतचा (≤) टप्पा" to fmt(newBasic),
                    ),
                    warningMr = "पदावनतीच्या स्वरूपानुसार वेतननिश्चिती बदलते; सेवा इतिहास व नियम पाहून पडताळणी करा.",
                )
            }
        }
    }

    private fun fmt(amount: Int): String =
        "₹" + java.text.NumberFormat.getNumberInstance(java.util.Locale("en", "IN")).format(amount.toLong())
}
