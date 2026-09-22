package com.officerdiary.tools

/**
 * One-shot hand-off from the "प्रशासकीय विभाग निहाय वेतन निश्चिती" reckoner to the full Pay
 * Fixation tool. The reckoner sets [pending] with the selected post's 7th-CPC level (and its
 * department / post labels), then navigates to the fixation screen, which consumes it once to
 * pre-fill the level, basic pay and post — so every fixation type (promotion / कालबद्ध /
 * आश्वासित प्रगती / पदावनती / नवीन नियुक्ती, with option fixation) can be run for that post.
 */
object FixationPrefill {

    data class Data(
        val level7th: Int,
        val gradePay6th: Int,
        val payBand6th: String,
        val deptMr: String,
        val postMr: String,
    )

    @Volatile
    var pending: Data? = null

    /** Read-and-clear: returns the pending hand-off exactly once. */
    fun consume(): Data? {
        val d = pending
        pending = null
        return d
    }
}
