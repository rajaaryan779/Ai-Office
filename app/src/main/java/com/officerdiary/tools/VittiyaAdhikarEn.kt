package com.officerdiary.tools

/**
 * English rendering of the उपविभाग एक (मुंबई वित्तीय नियम, १९५९) table.
 *
 * The Marathi in [VittiyaAdhikar] is the transcription of the शासन निर्णय itself and is the
 * authoritative text. What follows is a working English translation supplied for convenience —
 * it is deliberately kept in a separate layer so the two are never confused. Where a dispute
 * arises the Marathi GR text governs.
 */
object VaEn {

    /** मुंबई वित्तीय नियम, १९५९ — subject of each rule under which powers are delegated. */
    val RULE_NAMES: Map<String, String> = mapOf(
        "२" to "Declaration of an officer as “Head of Office”",
        "३९(ब)" to "Payment of long-pending claims of pay, allowances and increments",
        "४०" to "Payment of claims due from Government other than those of Government servants",
        "५१" to "Security deposit from staff entrusted with cash, stores, stamps or other property",
        "९३" to "Refund of amounts not accepted after auction in cases of sale",
        "११४" to "Demolition of a Government building or structure",
        "११५" to "Hiring of premises for an office and payment of rent",
        "१३४" to "Grant of House Building Advance",
        "१३६, १३७ व १३९" to "Grant of conveyance, computer and cycle advances",
        "१४२-अ" to "Pay advance and travelling advance to a transferred Government servant",
        "१४२ क" to "Travelling allowance advance for tour; expenditure on meetings convened at Mumbai",
        "१४२ जे" to "Grant of festival advance to non-gazetted Government servants",
        "१४२ के" to "Advance to the family of a Government servant who died while in service",
        "१४६" to "Write-off of losses of stores and dead stock, and of theft cases",
        "१४९" to "Sanction of recurring grants-in-aid to institutions",
    )

    private val AUTHORITIES: Map<String, String> = mapOf(
        "प्रशासनिक विभाग" to "Administrative Department",
        "विभाग प्रमुख" to "Head of Department",
        "प्रादेशिक कार्यालय प्रमुख" to "Head of Regional Office",
        "कार्यालय प्रमुख" to "Head of Office",
        "लिलावास अंतिम मान्यता देण्यास सक्षम असलेला प्राधिकारी"
            to "The authority competent to accord final approval to the auction",
        "निवृत्तीवेतन मंजूर करण्यास सक्षम प्राधिकारी"
            to "The authority competent to sanction pension",
        "अशी बैठक आयोजित करणारा विभाग" to "The department convening the meeting",
        "—" to "—",
    )

    fun authority(mr: String): String = AUTHORITIES[mr] ?: mr

    /** Devanagari digits -> Latin, so ₹१.२५ लक्ष reads ₹1.25 lakh. */
    private fun latinDigits(s: String): String = buildString {
        for (ch in s) append(if (ch in '०'..'९') ('0' + (ch - '०')) else ch)
    }

    /** Renders a sanctioned-limit phrase in English, keeping the figure intact. */
    fun limit(mr: String): String {
        val t = latinDigits(mr)
            .replace("लक्ष", "lakh")
            .replace("लाखांच्या पुस्तकी मूल्यापर्यंत", "lakh of book value")
            .replace("कोटी", "crore")
            .replace("/-", "")
        return when {
            t == "पूर्ण अधिकार" -> "Full powers"
            t == "प्रत्येक प्रकरणी पूर्ण अधिकार" -> "Full powers in each case"
            t == "—" -> "—"
            t.startsWith("प्रत्येक प्रकरणी") ->
                "Up to " + t.removePrefix("प्रत्येक प्रकरणी").replace("पर्यंत", "").trim() +
                    " in each case"
            else -> t.replace("पर्यंत", "").replace("प्रति महा", "per month").trim()
        }
    }

    /** अ.क्र. -> English statement of the financial power. */
    val POWERS: Map<String, String> = mapOf(
        "३" to "To declare an officer as “Head of Office”.",
        "४" to "To sanction payment of arrears of pay, allowances or increments of Government " +
            "servants that have remained pending for administrative reasons for more than one " +
            "year but not more than six years.",
        "५" to "To sanction payment of claims of pay, allowances or increments pending for " +
            "administrative reasons for more than six years but not time-barred under the law " +
            "of limitation, and such claims of persons not in Government service.",
        "६" to "To sanction payment of claims due from Government other than claims of " +
            "Government servants.",
        "७" to "To fix the amount of security to be furnished by an employee entrusted with the " +
            "custody of cash, stores, stamps or other Government property.",
        "८" to "To sanction refund of amounts that were not accepted after the auction in cases " +
            "of sale.",
        "९" to "To demolish a Government building or structure.",
        "१०" to "To sanction hiring of premises for an office and payment of the rent thereof.",
        "११" to "To sanction House Building Advance to Government officers and employees.",
        "१२" to "To sanction an advance for purchase of a motor car, jeep, station wagon, " +
            "motorcycle, scooter, moped or a mechanically propelled two or three wheeler.",
        "१३" to "To sanction an advance to Government officers and employees for purchase of a " +
            "computer, laptop or tablet computer.",
        "१४" to "To sanction an advance to Class-IV Government employees for purchase of a cycle.",
        "१५" to "To sanction pay advance and travelling advance to a transferred Government servant.",
        "१६" to "To sanction travelling allowance advance to gazetted officers and non-gazetted " +
            "Government servants proceeding on tour.",
        "१७" to "This power has been deleted.",
        "१८" to "To sanction expenditure on meetings convened at Mumbai by the Hon'ble Minister " +
            "and by Mantralaya administrative departments.",
        "१९" to "To sanction festival advance to non-gazetted Government servants.",
        "२०" to "To sanction an advance to the family of a Government servant who died while in " +
            "service.",
        "२१" to "To write off irrecoverable losses of stores and dead stock.",
        "२२" to "To write off unserviceable articles from the dead stock inventory.",
        "२३" to "To write off theft cases classified as “untraced” and “A” category pending cases.",
        "२४" to "To write off theft cases in which the investigation has been completed.",
        "२५" to "To write off cases classified as “untraced” and “A” category pending cases.",
        "२५ (अ)" to "To write off cases in which the Government servant(s) concerned has/have " +
            "been held guilty.",
        "२५ (ब)" to "To write off losses arising from causes other than those at serial numbers " +
            "25 and 25(a) above.",
        "२६" to "To write off irrecoverable decretal amounts.",
        "२७" to "To sanction recurring grants-in-aid to institutions.",
    )

    /** अ.क्र. -> English rendering of the condition note, where one is recorded. */
    val NOTES: Map<String, String> = mapOf(
        "३" to "The officer must be a gazetted officer in independent charge of an office; these " +
            "powers are limited to financial matters only.",
        "४" to "Compliance with Rule 39 of the Bombay Financial Rules, 1959 and Rule 151 of the " +
            "Maharashtra Treasury Rules, 1968 is required.",
        "६" to "Claims above ₹5,000 not presented to the treasury within one year of falling due, " +
            "and claims up to ₹5,000 not presented within three years of falling due.",
        "९" to "A written certificate from the Superintending Engineer, PWD that the building is " +
            "dangerous or beyond repair is required.",
        "१०" to "All amounts are exclusive of all taxes.",
        "११" to "A “certificate of availability of funds” from the Administrative Department is " +
            "required, and the rules and procedure in Appendix-26 must be followed.",
        "१७" to "Because it has been merged into the item against serial number 16 of this same " +
            "sub-division.",
    )

    /** Source of every entry in this table. */
    const val GR_SOURCE_EN =
        "Government Resolution, Finance Department, No. VIAPRA-2013/CR-30/2013/Regulation, " +
            "Part-2, dated 17 April 2015 — Financial Powers Rule Book, 1978, Part One, " +
            "Sub-division One (Bombay Financial Rules, 1959)."

    const val GR_GROWTH_EN =
        "Government Resolution, Finance Department, No. VIAPRA-2015/CR-20/2015/Regulation, " +
            "dated 19 January 2016 — a natural increase of 5% per year on the financial limits " +
            "of the listed entries, with effect from financial year 2016-17."
}
