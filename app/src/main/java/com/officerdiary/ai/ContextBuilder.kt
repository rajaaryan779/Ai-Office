package com.officerdiary.ai

import android.content.Context
import com.officerdiary.data.GrEntry
import com.officerdiary.data.GrRepository
import com.officerdiary.data.PayReckonerRepository
import com.officerdiary.data.ReckonerPostEntry
import com.officerdiary.data.RemoteGr
import com.officerdiary.data.Topic
import com.officerdiary.data.TopicPdf
import com.officerdiary.data.TopicRepository
import com.officerdiary.tools.FixationReckoner
import com.officerdiary.tools.GovDocType
import com.officerdiary.tools.McsrLeaveRules
import com.officerdiary.tools.VittiyaAdhikar
import kotlin.math.ln

data class TopicHit(
    val topic: Topic,
    val matchedPdfs: List<TopicPdf>,
    val score: Int,
)

data class GrHit(
    val entry: GrEntry,
    val score: Int,
)

/** A GR whose actual text we fetched — the only thing the AI is allowed to answer from. */
data class GrSource(
    val hit: GrHit,
    val text: String,
) {
    val gr: RemoteGr get() = hit.entry.gr

    /**
     * GR चे मराठी नाव — साठवलेले नाव इंग्रजीत असले तरी.
     *
     * संग्रहातील काही GR ची नावे इंग्रजीत नोंदवलेली आहेत; ती नावे संदर्भात दिली की मॉडेल तीच
     * उद्धृत करते आणि उत्तरात व "संदर्भ शा.नि." यादीत शासन निर्णय इंग्रजीत दिसतो. येथे GR चा
     * मजकूर आधीच उतरवलेला असल्याने त्यातील "विषय :" ओळ हेच खरे मराठी नाव म्हणून वापरले जाते.
     */
    val nameMr: String get() = GovDocType.displayNameMr(gr.name, text)

    /** प्रदर्शनासाठी मराठी नाव धारण करणारी प्रत — उघडण्याचा मार्ग (storagePath) तसाच राहतो. */
    fun grWithMarathiName(): RemoteGr = gr.copy(name = nameMr)
}

object ContextBuilder {

    /**
     * The top GR is treated as *the* answer source when it outscores the runner-up by
     * this factor — i.e. the question named a specific GR/topic, so anything else is noise.
     */
    private const val DOMINANCE_RATIO = 1.4

    /** Nemotron 3 Ultra has a 1M-token window, so a GR can go in whole rather than clipped. */
    private const val GR_TEXT_BUDGET = 40_000

    private val STOPWORDS_MR = setOf(
        "व", "आणि", "किंवा", "तर", "आहे", "आहेत", "नाही", "मला", "तुला", "त्याला",
        "मी", "तू", "तो", "ती", "ते", "का", "कसे", "कधी", "कुठे", "काय", "हे", "ही",
        "हा", "त्या", "च", "ची", "चे", "चा", "ला", "ने", "मध्ये", "वर", "साठी",
        // generic administrative filler — appear in almost every topic, so they
        // dilute matching rather than help narrow the relevant topic/GR.
        "बाबत", "विषयी", "संबंधित", "संदर्भ", "कर्मचारी", "अधिकारी", "शासकीय",
        "शासन", "द्या", "सांगा", "माहितीबद्दल", "बद्दल", "कृपया", "नियमानुसार",
    )
    private val STOPWORDS_EN = setOf(
        "is", "the", "of", "to", "in", "and", "or", "a", "an", "what", "when",
        "where", "how", "why", "for", "on", "at", "by", "with", "as",
    )

    fun pickTopHits(context: Context, question: String, maxTopics: Int = 5): List<TopicHit> {
        val tokens = tokenize(question)
        if (tokens.isEmpty()) return emptyList()
        // Prefer Firestore-cached topics; fall back to bundled JSON
        val remoteTopics = GrRepository.getCachedTopics()
        val topics = if (remoteTopics.isNotEmpty()) remoteTopics
                     else TopicRepository.load(context).topics

        val hits = topics.map { t ->
            val haystackTopic = buildString {
                append(' '); append(t.labelMr.lowercase()); append(' ')
                append(t.labelEn.lowercase()); append(' ')
                append(t.folder.lowercase())
            }
            val topicMatchCount = tokens.count { tok -> tokenMatches(haystackTopic, tok) }

            val matchedPdfs = t.pdfs.filter { p ->
                val name = p.name.lowercase()
                tokens.any { tok -> tokenMatches(name, tok) }
            }

            val score = topicMatchCount * 4 + matchedPdfs.size * 2 +
                if (topicMatchCount > 0 && matchedPdfs.isNotEmpty()) 3 else 0

            TopicHit(t, matchedPdfs, score)
        }
            .filter { it.score > 0 }
            .sortedByDescending { it.score }
            .take(maxTopics)

        return hits
    }

    /**
     * Search EVERY GR (by name + keywords + its topic) for the question's tokens,
     * scored with TF-IDF weighting so that rare, discriminative terms (e.g. a
     * specific topic name) outweigh common ones (e.g. "लेखा", "वेतन").
     */
    fun pickTopGrs(allGrs: List<GrEntry>, question: String, maxGrs: Int = 8): List<GrHit> {
        val tokens = tokenize(question)
        if (tokens.isEmpty() || allGrs.isEmpty()) return emptyList()
        val n = allGrs.size.toDouble()
        // Pre-lowercase the three haystacks per GR once.
        val docs = allGrs.map { e ->
            Triple(e.gr.name.lowercase(), e.gr.keywords.lowercase(), e.topicLabelMr.lowercase())
        }
        // IDF per token: log(N / document-frequency).
        val idf = tokens.associateWith { tok ->
            var df = 0
            for ((nm, kw, tp) in docs) {
                if (tokenMatches(nm, tok) || tokenMatches(kw, tok) || tokenMatches(tp, tok)) df++
            }
            ln(n / df.coerceAtLeast(1)) + 0.5
        }
        return allGrs.mapIndexed { i, e ->
            val (name, kw, topic) = docs[i]
            var score = 0.0
            for (tok in tokens) {
                val w = idf[tok] ?: 0.5
                if (tokenMatches(name, tok)) score += 5 * w
                if (tokenMatches(kw, tok)) score += 3 * w
                if (tokenMatches(topic, tok)) score += 4 * w
            }
            GrHit(e, (score * 10).toInt())
        }
            .filter { it.score > 0 }
            .sortedByDescending { it.score }
            .take(maxGrs)
    }

    /**
     * Narrows the fetched GRs down to the ones the answer must come from.
     *
     * When the best match clearly outranks the next one, the question is about that ONE GR —
     * return only it, so the model reads inside that GR and answers from nothing else.
     * When the scores are close we can't tell which GR the user meant, so a few stay in.
     */
    fun focusSources(sources: List<GrSource>, maxAmbiguous: Int = 3): List<GrSource> {
        if (sources.size <= 1) return sources
        val ranked = sources.sortedByDescending { it.hit.score }
        val top = ranked[0].hit.score
        val next = ranked[1].hit.score
        return if (next <= 0 || top >= next * DOMINANCE_RATIO) listOf(ranked[0])
               else ranked.take(maxAmbiguous)
    }

    /**
     * Context for a question that maps to GR(s) whose text we have: ONLY that text.
     * No topic map, no other GR names, no reference books — nothing the model could
     * answer from instead of the GR itself.
     */
    fun buildGrTextSnippet(sources: List<GrSource>): String = buildString {
        append(
            if (sources.size == 1)
                "खालील एकाच शासन निर्णयाचा (GR) प्रत्यक्ष मजकूर दिला आहे. हाच तुमचा एकमेव स्रोत आहे —\n" +
                "याच मजकुरात प्रश्नाचे उत्तर शोधा आणि त्यातूनच उत्तर द्या.\n\n"
            else
                "खालील शासन निर्णयांचा (GR) प्रत्यक्ष मजकूर दिला आहे. हेच तुमचे एकमेव स्रोत आहेत —\n" +
                "याच मजकुरात प्रश्नाचे उत्तर शोधा आणि त्यातूनच उत्तर द्या.\n\n"
        )
        sources.forEach { s ->
            // नाव मराठीत — इंग्रजी नाव संदर्भात गेले की मॉडेल तेच उत्तरात उद्धृत करते.
            append("════ 【GR: ").append(s.nameMr).append("】 ════\n")
            append(s.text.take(GR_TEXT_BUDGET)).append('\n')
            append("════════════════════════════════════════════\n\n")
        }
        append(
            "(उत्तर वरील मजकुरातच असले पाहिजे. या मजकुरात उत्तर नसेल, तर फक्त एवढेच सांगा: " +
            "\"या प्रश्नाचे नेमके उत्तर उपलब्ध GR मजकुरात आढळले नाही.\" — स्वतःहून कोणतीही माहिती जोडू नका.)"
        )
    }

    /**
     * Context for a GR pulled from the FULL official corpus (~१,६९,००० शा.नि., see
     * [com.officerdiary.data.ArchiveGrRepository]) rather than the curated in-app set.
     *
     * The GR's own Marathi text is the only source, exactly as with a curated GR.
     *
     * The corpus index is in English (title + department), and handing that index to the model
     * was why GR names came back in English: given an English title, the model cited it
     * verbatim. No English reaches the model now — the document's विषय and क्रमांक are read out
     * of its own Marathi body instead, which is where they belong. When the OCR is poor enough
     * that neither line is found, the header is simply omitted and the body stands on its own.
     */
    fun buildArchiveGrSnippet(dateMr: String, text: String): String = buildString {
        // The corpus holds परिपत्रक and अधिसूचना as well as शासन निर्णय, so the document is
        // named by what it actually declares itself to be — the model then refers to it
        // correctly rather than calling every circular a GR.
        val kind = GovDocType.of(text) ?: GovDocType.GENERIC
        val subjectMr = GovDocType.subjectOf(text)
        val numberMr = GovDocType.numberOf(text)

        append("खालील ").append(kind).append("चा प्रत्यक्ष मराठी मजकूर दिला आहे. हाच तुमचा एकमेव स्रोत आहे —\n")
        append("याच मजकुरात प्रश्नाचे उत्तर शोधा आणि त्यातूनच उत्तर द्या.\n\n")
        append("════ 【").append(kind)
        if (dateMr.isNotBlank()) append(" — दि. ").append(dateMr)
        append("】 ════\n")
        if (numberMr != null) append("क्रमांक : ").append(numberMr).append('\n')
        if (subjectMr != null) append("विषय : ").append(subjectMr).append('\n')
        if (numberMr != null || subjectMr != null) append('\n')
        append(text.take(GR_TEXT_BUDGET)).append('\n')
        append("════════════════════════════════════════════\n\n")
        append(
            "(उत्तर वरील मजकुरातच असले पाहिजे. या मजकुरात उत्तर नसेल, तर फक्त एवढेच सांगा: " +
            "\"या प्रश्नाचे नेमके उत्तर उपलब्ध GR मजकुरात आढळले नाही.\" — स्वतःहून कोणतीही माहिती जोडू नका. " +
            "दस्तऐवजाचा उल्लेख करताना वरील मराठी विषय व क्रमांकच वापरा; इंग्रजी नाव देऊ नका.)"
        )
    }

    /** A compact map of EVERY topic available in the app — grounds the AI on its scope. */
    fun buildTopicsOverview(topicNames: List<String>): String {
        if (topicNames.isEmpty()) return ""
        val names = topicNames.filter { it.isNotBlank() }.distinct().sorted()
        return buildString {
            append("अ‍ॅपमध्ये सध्या उपलब्ध सर्व विषय (एकूण ${names.size}):\n")
            names.forEach { append("• ").append(it).append('\n') }
            append('\n')
        }
    }

    fun buildContextSnippet(
        topicHits: List<TopicHit>,
        grHits: List<GrHit> = emptyList(),
        allTopicNames: List<String> = emptyList(),
        grTexts: List<Pair<RemoteGr, String>> = emptyList(),
    ): String {
        val sb = StringBuilder()
        // Always give the AI the full topic map so it can route any question.
        if (allTopicNames.isNotEmpty()) {
            sb.append(buildTopicsOverview(allTopicNames))
        }
        // Actual GR text (the most important context) — answer FROM this.
        if (grTexts.isNotEmpty()) {
            sb.append("════ संबंधित GR चा प्रत्यक्ष मजकूर (याच मजकुरातूनच उत्तर द्या) ════\n")
            grTexts.forEach { (gr, text) ->
                sb.append("\n【GR: ").append(gr.name).append("】\n")
                sb.append(text.take(6000)).append('\n')
            }
            sb.append("════════════════════════════════════════════\n")
            sb.append("(वरील मजकुरात उत्तर असेल तरच द्या; नसेल तर 'उपलब्ध GR मजकुरात आढळले नाही' सांगा.)\n\n")
        }
        if (topicHits.isEmpty() && grHits.isEmpty()) {
            sb.append("या प्रश्नाशी संबंधित कोणताही GR अ‍ॅपमध्ये सापडला नाही. ")
            sb.append("कृपया वापरकर्त्याला फक्त एवढेच सांगा: \"हा विषय / प्रश्न सध्या अ‍ॅपमध्ये उपलब्ध नाही.\" ")
            sb.append("स्वतःहून कोणतेही सामान्य उत्तर, सल्ला किंवा माहिती देऊ नका.")
            return sb.toString()
        }
        // GR names matched but their full text isn't loaded — do NOT let the model improvise.
        if (grTexts.isEmpty()) {
            sb.append("(टीप: वरील प्रश्नाशी संबंधित GR चा प्रत्यक्ष मजकूर उपलब्ध नाही. ")
            sb.append("स्वतः तपशील तयार करू नका — खाली दिलेले संबंधित GR उघडून पाहण्यास सुचवा.)\n\n")
        }
        // GR-level matches grouped by topic — the actual content "inside" each topic.
        if (grHits.isNotEmpty()) {
            sb.append("अ‍ॅपमधील विषयांतर्गत सापडलेले संबंधित शासन निर्णय (GR):\n")
            grHits.groupBy { it.entry.topicLabelMr }.forEach { (topic, hits) ->
                sb.append("• विषय: ").append(topic.ifBlank { "—" }).append('\n')
                hits.take(10).forEach { h ->
                    sb.append("   - शा.नि.: ").append(h.entry.gr.name)
                    val kw = h.entry.gr.keywords
                    if (kw.isNotBlank()) sb.append("  [कीवर्ड: ").append(kw.take(150)).append("]")
                    sb.append('\n')
                }
            }
            sb.append('\n')
        }
        topicHits.forEachIndexed { i, hit ->
            sb.append("\n${i + 1}. विषय: ").append(hit.topic.labelMr).append('\n')
            val pdfs = when {
                hit.matchedPdfs.isNotEmpty() -> hit.matchedPdfs
                hit.topic.pdfs.isNotEmpty() -> hit.topic.pdfs.take(3)
                else -> GrRepository.getCachedGrs(hit.topic.id).take(3).map { it.toTopicPdf() }
            }
            if (pdfs.isNotEmpty()) {
                sb.append("   संबंधित शा.नि.:\n")
                pdfs.take(5).forEach { p -> sb.append("   - ").append(p.name).append('\n') }
            }
        }
        return sb.toString()
    }

    // ──────────────────────────────────────────────────────────────────────────
    //  Department pay data + fixation rules  (RPS-2019 reckoner)
    //  Lets the AI answer "what is the pay level / grade pay of <post>?" and
    //  "what are the fixation rules?" from the same official data the reckoner uses.
    // ──────────────────────────────────────────────────────────────────────────

    data class ReckonerMatch(val deptName: String, val post: ReckonerPostEntry, val score: Int)

    /** Keywords that mark a pay / fixation question (so rules are always attached). */
    private val FIXATION_KEYWORDS = setOf(
        "वेतन", "निश्चिती", "निश्चीती", "वेतननिश्चिती", "स्तर", "वेतनस्तर", "श्रेणी", "ग्रेड",
        "पदोन्नती", "आश्वासित", "कालबद्ध", "आयोग", "मॅट्रिक्स", "वेतनवाढ", "बँड", "फिटमेंट",
        "संक्रमण", "पद", "पगार",
        "pay", "fixation", "level", "grade", "promotion", "matrix", "increment",
        "scale", "band", "cpc", "payband", "fitment", "salary",
    )

    fun isFixationQuery(question: String): Boolean =
        tokenize(question).any { it in FIXATION_KEYWORDS }

    /**
     * Marathi post-name → English keyword, since the schedule's designations are printed in
     * English. Matched by prefix, so an inflected token (शिपाईचा, तलाठ्याचे) still resolves.
     */
    private val POST_ALIASES: Map<String, String> = mapOf(
        "शिपाई" to "peon", "परिचर" to "peon", "सफाई" to "sweeper", "सफाईगार" to "sweeper",
        "वाहनचालक" to "driver", "चालक" to "driver", "तलाठी" to "talathi", "तलाठ" to "talathi",
        "कोतवाल" to "kotwal", "लिपिक" to "clerk", "कारकून" to "clerk", "टंकलेखक" to "typist",
        "लघुलेखक" to "steno", "स्टेनो" to "steno", "आचारी" to "cook", "चौकीदार" to "watchman",
        "तहसीलदार" to "tahsildar", "नायब" to "naib", "मंडळ" to "circle", "सहायक" to "assistant",
        "सहाय्यक" to "assistant", "अधीक्षक" to "superintendent", "लेखापाल" to "accountant",
        "लेखाधिकारी" to "accounts", "कोषागार" to "treasury", "अभियंता" to "engineer",
        "कनिष्ठ" to "junior", "वरिष्ठ" to "senior", "परिचारिका" to "nurse", "अधिपरिचारिका" to "nurse",
        "वैद्यकीय" to "medical", "डॉक्टर" to "medical", "शिक्षक" to "teacher",
        "मुख्याध्यापक" to "head master", "प्राध्यापक" to "professor", "ग्रामसेवक" to "gram",
        "ग्रामविकास" to "gram", "वनरक्षक" to "forest guard", "वनपाल" to "forester",
        "माळी" to "mali", "सुतार" to "carpenter", "गवंडी" to "mason", "संचालक" to "director",
        "उपसंचालक" to "deputy director", "सचिव" to "secretary", "आयुक्त" to "commissioner",
        "निरीक्षक" to "inspector", "अनुरेखक" to "tracer", "आरेखक" to "draughtsman",
    )

    private fun expandAliases(tokens: List<String>): List<String> {
        if (tokens.isEmpty()) return tokens
        val out = LinkedHashSet(tokens)
        for (t in tokens) for ((mr, en) in POST_ALIASES) if (t.startsWith(mr)) out.add(en)
        return out.toList()
    }

    /**
     * Posts whose designation matches the question, across every department. Designation
     * matches are the strong signal; a department-name match only nudges the ranking.
     * Deduped by (designation, level) and capped so the context stays compact.
     */
    fun pickReckonerPosts(context: Context, question: String, max: Int = 12): List<ReckonerMatch> {
        val tokens = expandAliases(tokenize(question))
        if (tokens.isEmpty()) return emptyList()
        val depts = PayReckonerRepository.load(context)
        val hits = ArrayList<ReckonerMatch>()
        for (d in depts) {
            val deptHay = d.name.lowercase()
            val deptScore = tokens.count { tokenMatches(deptHay, it) }
            for (p in d.posts) {
                val desgScore = tokens.count { tokenMatches(p.designation.lowercase(), it) }
                if (desgScore == 0) continue          // must match the post name itself
                hits.add(ReckonerMatch(d.name, p, desgScore * 4 + deptScore))
            }
        }
        val best = LinkedHashMap<String, ReckonerMatch>()
        for (m in hits.sortedByDescending { it.score }) {
            val key = m.post.designation.lowercase() + "|" + m.post.level7th
            if (key !in best) best[key] = m
        }
        return best.values.sortedByDescending { it.score }.take(max)
    }

    /** Compact fixation rules + types + occasions, for the AI context. */
    fun buildRulesSnippet(): String = buildString {
        append("════ वेतन निश्चिती नियम (वेतन आयोगनिहाय) ════\n")
        FixationReckoner.CPC_RULES.forEach { r ->
            append(r.cpcMr).append(" — ").append(r.effectiveMr).append('\n')
            r.points.forEach { append("   • ").append(it).append('\n') }
        }
        append("\nवेतन निश्चितीचे प्रकार:\n")
        FixationReckoner.TYPES.forEach { append("   • ").append(it.nameMr).append(" — ").append(it.ruleMr).append('\n') }
        append("\nवेतन निश्चिती केव्हा (प्रसंग):\n")
        FixationReckoner.OCCASIONS.forEach { append("   • ").append(it.nameMr).append(" — ").append(it.detailMr).append('\n') }
        append('\n')
    }

    /**
     * The official-data context block for a question: matching posts (department, 6th-CPC
     * grade pay + pay band, 7th-CPC level + entry pay) and — when the question is about
     * pay/fixation — the fixation rules. Empty string when nothing relevant is found.
     */
    /**
     * ॲपमध्ये साठवलेला अधिकृत नियम-मजकूर — Firestore मधील GR संग्रहाव्यतिरिक्त.
     *
     * महाराष्ट्र नागरी सेवा (रजा) नियम, १९८१ (दि. २८.०१.२०२५ पर्यंत सुधारित) व वित्तीय अधिकार
     * नियम पुस्तिका, उपविभाग एक (शा.नि. दि. ११.०८.२०२६). प्रश्नाशी जुळणारे नियमच संदर्भात
     * दिले जातात, त्यामुळे संदर्भ आटोपशीर राहतो.
     */
    fun buildInAppRulesSnippet(question: String): String {
        val toks = tokenize(question).filter { it.length >= 3 }
        if (toks.isEmpty()) return ""

        fun score(vararg fields: String): Int =
            toks.count { t -> fields.any { it.contains(t, ignoreCase = true) } }

        val leaveHits = McsrLeaveRules.RULES
            .map { it to score(it.no, it.titleMr, it.bodyMr.take(1200)) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(3)

        val vaHits = VittiyaAdhikar.SUBDIV_ONE
            .map { r ->
                r to score(r.srNo, r.ruleNo, r.titleMr,
                    r.authorities.joinToString(" ") { it.authorityMr + " " + it.limitMr })
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(4)

        if (leaveHits.isEmpty() && vaHits.isEmpty()) return ""

        return buildString {
            if (leaveHits.isNotEmpty()) {
                append("════ महाराष्ट्र नागरी सेवा (रजा) नियम, १९८१ ")
                append("(दि. २८.०१.२०२५ पर्यंत सुधारित) ════\n")
                leaveHits.forEach { (r, _) ->
                    append("【नियम ").append(r.no).append(" — ").append(r.titleMr).append("】\n")
                    append(r.bodyMr.take(GR_TEXT_BUDGET / 2)).append("\n\n")
                }
                append("════════════════════════════════════════════\n\n")
            }
            if (vaHits.isNotEmpty()) {
                append("════ वित्तीय अधिकार — मुंबई वित्तीय नियम, १९५९ (उपविभाग एक) ════\n")
                append("आधार: ").append(VittiyaAdhikar.GR_2026).append('\n')
                append("(या शासन निर्णयाच्या परिच्छेद १३ अन्वये यापूर्वीचे सर्व वित्तीय अधिकार " +
                    "प्रदान आदेश निष्प्रभावित झाले आहेत.)\n")
                vaHits.forEach { (r, _) ->
                    append("【अ.क्र. ").append(r.srNo).append(" · नियम ").append(r.ruleNo)
                    append("】 ").append(r.titleMr).append('\n')
                    r.authorities.forEach { a ->
                        append("   - ").append(a.authorityMr).append(" : ")
                            .append(a.limitMr).append('\n')
                    }
                    if (r.noteMr.isNotBlank()) append("   अट: ").append(r.noteMr).append('\n')
                }
                append("════════════════════════════════════════════\n\n")
            }
        }
    }

    fun buildDataContext(context: Context, question: String): String {
        val matches = pickReckonerPosts(context, question)
        val fixationQuery = isFixationQuery(question)
        /*
         * A designation match alone is NOT enough to treat this as a pay question.
         *
         * Designations are matched on substrings, and the schedule holds 6,045 of them, so
         * ordinary words collide constantly: "land" sits inside Land Acquisition Officer and
         * "group" inside several cadres. On that basis a question about the Land Titling Act
         * was answered from the pay table and the GR corpus was never consulted at all —
         * the assistant replied "उपलब्ध नाही" about a GR it was holding.
         *
         * So pay data now requires actual pay intent, with one exception: a bare post name
         * ("तलाठी?") is a pay question even though it names no pay term.
         */
        val postNameOnly = matches.isNotEmpty() && tokenize(question).size <= 3
        if (!fixationQuery && !postNameOnly) return ""
        if (matches.isEmpty() && !fixationQuery) return ""
        return buildString {
            if (matches.isNotEmpty()) {
                append("════ पदनिहाय वेतन माहिती — अधिकृत RPS-२०१९ अनुसूची (महाराष्ट्र) ════\n")
                matches.forEach { m ->
                    val entry = PayReckonerRepository.entryPay(m.post.level7th)
                    append("• ").append(m.post.designation)
                    append("  —  विभाग: ").append(m.deptName).append('\n')
                    append("   ६ वा वेतन आयोग: ग्रेड पे ₹").append(m.post.gradePay6th)
                    append("  (पे बँड ").append(m.post.payBand6th).append(")\n")
                    append("   ७ वा वेतन आयोग: वेतनस्तर S-").append(m.post.level7th)
                    if (entry > 0) append(", प्रारंभिक वेतन ₹").append(entry)
                    append('\n')
                }
                append('\n')
            }
            if (fixationQuery) append(buildRulesSnippet())
            append("(वरील माहिती अधिकृत RPS-२०१९ अनुसूची व वेतन निश्चिती नियमांवर आधारित आहे. " +
                "याच आधारे अचूक उत्तर द्या; स्वतःहून आकडे तयार करू नका. " +
                // पदनामे मूळ अनुसूचीत इंग्रजीत छापलेली आहेत; ती जुळवणीसाठी तशीच ठेवली आहेत,
                // पण उत्तरात मात्र मराठीच दिसले पाहिजे.
                "पदनाम मूळ अनुसूचीत इंग्रजीत छापलेले असले, तरी उत्तरात ते **मराठीतच** लिहा " +
                "(उदा. Junior Clerk → कनिष्ठ लिपिक, Talathi → तलाठी). आकडे, वेतनस्तर व " +
                "ग्रेड पे मात्र जसेच्या तसे ठेवा.)\n")
        }
    }

    // Marathi ordinal words → digit (वेतन आयोग, etc.). Both forms kept for matching.
    private val ORDINALS = mapOf(
        "पहिला" to "1", "पहिले" to "1", "पहिली" to "1", "पहिल्या" to "1",
        "दुसरा" to "2", "दुसरे" to "2", "दुसरी" to "2", "दुसऱ्या" to "2",
        "तिसरा" to "3", "तिसरे" to "3", "तिसऱ्या" to "3",
        "चौथा" to "4", "चौथे" to "4", "चौथ्या" to "4",
        "पाचवा" to "5", "पाचवे" to "5", "पाचव्या" to "5",
        "सहावा" to "6", "सहावे" to "6", "सहाव्या" to "6",
        "सातवा" to "7", "सातवे" to "7", "सातव्या" to "7",
        "आठवा" to "8", "नववा" to "9", "दहावा" to "10",
    )
    private const val DEV_DIGITS = "०१२३४५६७८९"

    private fun devToAscii(s: String): String = buildString {
        for (c in s) {
            val i = DEV_DIGITS.indexOf(c)
            append(if (i >= 0) ('0' + i) else c)
        }
    }

    /** Token match: digits use number boundaries (so "7" hits "7 वा", not "2017"). */
    fun tokenMatches(haystack: String, tok: String): Boolean =
        if (tok.all { it.isDigit() })
            Regex("(?<![0-9])" + Regex.escape(tok) + "(?![0-9])").containsMatchIn(haystack)
        else
            haystack.contains(tok)

    private fun tokenize(q: String): List<String> {
        val raw = devToAscii(q.lowercase())
            .split(Regex("[\\s,.;:?!()\\[\\]{}\"'/\\\\-]+"))
            .filter { it.isNotBlank() }
        val out = mutableListOf<String>()
        for (t in raw) {
            // English ordinal (7th, 3rd) → digit
            val base = Regex("^(\\d+)(st|nd|rd|th)$").find(t)?.groupValues?.get(1) ?: t
            val isNum = base.all { it.isDigit() }
            if (!(base.length >= 2 || isNum)) continue
            if (STOPWORDS_MR.contains(base) || STOPWORDS_EN.contains(base)) continue
            out.add(base)
            ORDINALS[base]?.let { out.add(it) }   // सातवा → also add "7"
        }
        return out.distinct()
    }
}
