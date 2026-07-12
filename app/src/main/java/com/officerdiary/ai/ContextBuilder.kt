package com.officerdiary.ai

import android.content.Context
import com.officerdiary.data.Book
import com.officerdiary.data.BookRepository
import com.officerdiary.data.GrEntry
import com.officerdiary.data.GrRepository
import com.officerdiary.data.RemoteGr
import com.officerdiary.data.Topic
import com.officerdiary.data.TopicPdf
import com.officerdiary.data.TopicRepository
import kotlin.math.ln

data class TopicHit(
    val topic: Topic,
    val matchedPdfs: List<TopicPdf>,
    val score: Int,
)

data class BookHit(
    val book: Book,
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

    fun pickTopBooks(context: Context, question: String, maxBooks: Int = 3): List<BookHit> {
        val tokens = tokenize(question)
        if (tokens.isEmpty()) return emptyList()
        return BookRepository.load(context).map { b ->
            val haystack = (b.titleMr + " " + b.titleEn + " " + b.tags.joinToString(" ")).lowercase()
            val score = tokens.count { tok -> tokenMatches(haystack, tok) }
            BookHit(b, score)
        }
            .filter { it.score > 0 }
            .sortedByDescending { it.score }
            .take(maxBooks)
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
            append("════ 【GR: ").append(s.gr.name).append("】 ════\n")
            append(s.text.take(GR_TEXT_BUDGET)).append('\n')
            append("════════════════════════════════════════════\n\n")
        }
        append(
            "(उत्तर वरील मजकुरातच असले पाहिजे. या मजकुरात उत्तर नसेल, तर फक्त एवढेच सांगा: " +
            "\"या प्रश्नाचे नेमके उत्तर उपलब्ध GR मजकुरात आढळले नाही.\" — स्वतःहून कोणतीही माहिती जोडू नका.)"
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
        bookHits: List<BookHit> = emptyList(),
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
        if (topicHits.isEmpty() && bookHits.isEmpty() && grHits.isEmpty()) {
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
        if (bookHits.isNotEmpty()) {
            sb.append("\nसंबंधित संदर्भ ग्रंथ (DAT महाकोष):\n")
            bookHits.forEach { bh ->
                sb.append(" - ").append(bh.book.titleMr).append(" (").append(bh.book.titleEn).append(")\n")
            }
        }
        return sb.toString()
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
