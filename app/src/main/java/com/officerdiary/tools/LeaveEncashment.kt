package com.officerdiary.tools

import kotlin.math.roundToLong

/**
 * रजा रोखीकरण (Leave Encashment) — Maharashtra Civil Services (Leave) Rules, 1981.
 *
 * On retirement, the earned leave (अर्जित रजा) to an employee's credit is encashable:
 *   cash = (last Basic Pay + DA on it) ÷ 30 × number of EL days
 * subject to a maximum of 300 days of earned leave.
 */
object LeaveEncashment {

    const val MAX_EL_DAYS = 300

    const val RULE =
        "महाराष्ट्र नागरी सेवा (रजा) नियम, १९८१ — सेवानिवृत्तीच्या वेळी शिल्लक अर्जित रजेचे रोखीकरण " +
        "(जास्तीत जास्त ३०० दिवस): रोख रक्कम = (शेवटचे मूळ वेतन + महागाई भत्ता) ÷ ३० × रजेचे दिवस."

    data class Output(
        val basic: Long,
        val daPct: Double,
        val da: Long,
        val emolument: Long,       // basic + DA
        val elDaysEntered: Int,
        val elDaysAllowed: Int,    // capped at 300
        val perDay: Long,
        val encashment: Long,
        val capped: Boolean,
    )

    fun compute(basic: Long, daPct: Double, elDays: Int): Output {
        val da = (basic * daPct / 100.0).roundToLong()
        val emolument = basic + da
        val allowed = elDays.coerceIn(0, MAX_EL_DAYS)
        val perDay = (emolument / 30.0).roundToLong()
        val encashment = (emolument.toDouble() * allowed / 30.0).roundToLong()
        return Output(
            basic = basic,
            daPct = daPct,
            da = da,
            emolument = emolument,
            elDaysEntered = elDays,
            elDaysAllowed = allowed,
            perDay = perDay,
            encashment = encashment,
            capped = elDays > MAX_EL_DAYS,
        )
    }
}
