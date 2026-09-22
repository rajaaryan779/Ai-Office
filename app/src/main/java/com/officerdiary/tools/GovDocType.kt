package com.officerdiary.tools

/**
 * What kind of government document this actually is.
 *
 * The corpus is published as "Government Resolutions", but it is not only GRs: sampling it
 * turns up शासन परिपत्रक (circulars), अधिसूचना (notifications) and शासन आदेश (orders) mixed in
 * — the MCSRPR-2019 pay rules, for instance, are an अधिसूचना. Calling every one of them a
 * "शासन निर्णय" is simply wrong, and it matters here: an employee quoting a circular as a GR
 * in a file misdescribes their own authority.
 *
 * The type cannot be told from the title — only 7% of titles mention it — but every document
 * states it in its own number line ("शासन परिपत्रक क्रमांक: …"). So it is read from the text,
 * which the app has already downloaded by the time it needs to name the document. Nothing
 * extra is fetched, and no document is labelled on a guess: when the text does not say,
 * [of] returns null and the caller falls back to neutral wording.
 */
object GovDocType {

    /** Document kinds, most specific phrase first so "शासन परिपत्रक" never reads as "परिपत्रक". */
    private val KINDS = listOf(
        "शासन परिपत्रक" to "शासन परिपत्रक",
        "शासन निर्णय" to "शासन निर्णय",
        "शासन आदेश" to "शासन आदेश",
        "शासन पत्र" to "शासन पत्र",
        "अधिसूचना" to "अधिसूचना",
        "परिपत्रक" to "परिपत्रक",
        "अध्यादेश" to "अध्यादेश",
    )

    /**
     * The document's own kind, or null when the text does not declare one.
     *
     * A document's number line is the reliable marker — "शासन परिपत्रक क्रमांक …" — because a
     * circular routinely *mentions* शासन निर्णय while citing older ones. So the number line is
     * matched first, and only if none is found does the opening of the document decide.
     */
    fun of(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val head = text.take(3000)
        // 1) "<kind> क्रमांक / क्र." — the document identifying itself.
        var bestAt = Int.MAX_VALUE
        var best: String? = null
        for ((needle, label) in KINDS) {
            val m = Regex(Regex.escape(needle) + "\\s*(क्रमांक|क्र\\.|क्रं)").find(head)
            if (m != null && m.range.first < bestAt) {
                bestAt = m.range.first; best = label
            }
        }
        if (best != null) return best
        // 2) Otherwise whichever kind is named earliest in the opening.
        for ((needle, label) in KINDS) {
            val i = head.indexOf(needle)
            if (i >= 0 && i < bestAt) { bestAt = i; best = label }
        }
        return best
    }

    /** How to refer to the document when the kind is unknown. */
    const val GENERIC = "शासकीय दस्तऐवज"

    /*
     * ── मराठी शीर्षक मूळ मजकुरातूनच ──────────────────────────────────────────
     *
     * संग्रहातील (archive) दस्तऐवजांची अनुक्रमणिका इंग्रजीत आहे — शीर्षक व विभाग दोन्ही.
     * ते शीर्षक AI ला दिले, तर उत्तरात व पडद्यावर शासन निर्णयाचे नाव इंग्रजीत दिसते.
     * मात्र दस्तऐवजाचा स्वतःचा मजकूर मराठीतच असतो आणि त्यात "विषय :" व "क्रमांक :" या
     * ओळी असतात. त्यामुळे नाव तेथूनच घेतले जाते — इंग्रजी अनुक्रमणिकेची गरजच पडत नाही.
     */

    /** पुढील परिच्छेद सुरू झाल्याची खूण — विषय येथे संपतो. */
    private val SECTION_BREAK = Regex(
        """^(वाचा|संदर्भ|प्रस्तावना|प्रस्ताव|शासन\s*(निर्णय|परिपत्रक|आदेश|पत्र)|महाराष्ट्र\s*शासन|अधिसूचना)"""
    )

    private val SUBJECT_START = Regex("""^\s*विषय\s*[:：\-–—.]""")

    /**
     * दस्तऐवजाचा **मराठी** विषय — त्याच्याच "विषय :" ओळीतून.
     * ओळ न सापडल्यास null; अशा वेळी कॉल करणाऱ्याने शीर्षकाशिवायच काम चालवावे.
     */
    fun subjectOf(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val lines = text.take(8000).lines()
        val start = lines.indexOfFirst { SUBJECT_START.containsMatchIn(it) }
        if (start < 0) return null

        val out = StringBuilder(
            lines[start].substringAfter("विषय")
                .trimStart(' ', '\t', ':', '：', '-', '–', '—', '.')
        )
        // विषय बहुधा दोन-तीन ओळींवर पसरतो; पुढील विभाग सुरू होईपर्यंत जोडत जा.
        for (i in start + 1 until minOf(lines.size, start + 8)) {
            val line = lines[i].trim()
            if (line.isBlank() || SECTION_BREAK.containsMatchIn(line)) break
            out.append(' ').append(line)
        }
        return out.toString()
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimEnd('.', '-', '—', '–')
            .takeIf { it.length >= 4 }
            ?.take(300)
    }

    /** दस्तऐवजाचा क्रमांक — "शासन निर्णय क्रमांक : …" या ओळीतून. */
    fun numberOf(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val m = Regex(
            """(?:शासन\s*(?:निर्णय|परिपत्रक|आदेश|पत्र)|अधिसूचना|परिपत्रक)\s*""" +
                """(?:क्रमांक|क्रं|क्र\.)\s*[:：\-]?\s*([^\n]{4,90})"""
        ).find(text.take(4000)) ?: return null
        return m.groupValues[1]
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimEnd(',', '.', '-', '—', '–')
            .takeIf { it.isNotBlank() }
    }

    /**
     * दस्तऐवजाची ओळख जिथून सुरू होते ती ओळ — शीर्षक येथे संपते.
     *
     * "<काहीतरी> विभाग" व "<काहीतरी> मंत्रालय" या फक्त लहान ओळी असतील तरच शीर्षकाचा शेवट
     * मानल्या जातात; अन्यथा "भूमि अभिलेख विभागातील…" सारखे खरे शीर्षकच कापले जाईल.
     */
    private val DOC_HEADER = Regex(
        """^(महाराष्ट्र\s*शासन|शासन\s*(निर्णय|आदेश|परिपत्रक|पत्र)|अधिसूचना|परिपत्रक|""" +
            """क्रमांक|क्र\.|.{0,30}विभाग\s*$|.{0,30}मंत्रालय)"""
    )

    /**
     * संग्रहातील (archive) दस्तऐवजांचे शीर्षक — मजकुराचा सुरुवातीचा भाग.
     *
     * या संग्रहातील OCR मजकुरात "विषय :" अशी ओळ नसते; दस्तऐवजाचा विषय हा पहिल्या काही ओळींतच
     * लिहिलेला असतो आणि नंतर "महाराष्ट्र शासन", विभागाचे नाव व क्रमांक येतो. म्हणून पहिल्या
     * संरचनात्मक ओळीपर्यंतचा मजकूर हेच शीर्षक धरले जाते.
     */
    private fun leadingTitleOf(text: String): String? {
        val out = StringBuilder()
        for (raw in text.take(6000).lines().take(14)) {
            val line = raw.trim()
            if (line.isBlank()) {
                if (out.isNotEmpty()) break else continue
            }
            if (DOC_HEADER.containsMatchIn(line)) break
            if (out.isNotEmpty()) out.append(' ')
            out.append(line)
            if (out.length > 220) break
        }
        return out.toString()
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimEnd('.', '-', '—', '–')
            .takeIf { it.length >= 8 }
            ?.take(200)
    }

    /**
     * दस्तऐवजाचे मराठी शीर्षक, दोन्ही प्रकारच्या मजकुरांसाठी.
     *
     * ॲपमध्ये जोडलेल्या (curated) शासन निर्णयांत "विषय :" ही ओळ असते; संग्रहातील OCR मजकुरात
     * ती नसते आणि विषय सुरुवातीच्या ओळींतच असतो. म्हणून आधी विषय-ओळ पाहिली जाते, ती नसल्यास
     * सुरुवातीचा भाग घेतला जातो.
     */
    fun titleOf(text: String?): String? {
        if (text.isNullOrBlank()) return null
        subjectOf(text)?.let { return it }
        return leadingTitleOf(text)
    }

    /**
     * ॲपमधील एका GR चे प्रदर्शन-नाव, मराठीत.
     *
     * संग्रहित GR ची काही नावे इंग्रजीत साठवलेली आहेत ("Fire Prevention GR 13.1.09" सारखी).
     * अशा वेळी त्या GR च्या स्वतःच्या मजकुरातील "विषय :" ओळ हेच त्याचे खरे मराठी नाव असते —
     * मजकूर उपलब्ध असेल तर तीच वापरली जाते. मजकूर नसेल आणि साठवलेले नावही इंग्रजीत असेल,
     * तेव्हाच इंग्रजी नाव तसेच राहते; त्यावरचा खरा उपाय म्हणजे ते नाव मूळ नोंदीत मराठी करणे.
     */
    fun displayNameMr(storedName: String, text: String? = null): String {
        titleOf(text)?.let { return it.take(140) }
        return storedName
    }

    /**
     * पडद्यावर व उत्तरात दाखवण्यासाठी दस्तऐवजाचे पूर्ण मराठी नाव:
     * "शासन निर्णय (दि. ०१.०४.२०२५) — विषय…". काहीच न मिळाल्यास [GENERIC].
     */
    fun marathiLabel(text: String?, dateMr: String = ""): String = buildString {
        append(of(text) ?: GENERIC)
        if (dateMr.isNotBlank()) append(" (").append(dateMr).append(")")
        titleOf(text)?.let { append(" — ").append(it.take(120)) }
    }
}
