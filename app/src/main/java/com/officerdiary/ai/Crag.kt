package com.officerdiary.ai

/**
 * Corrective RAG — the self-check the assistant was missing.
 *
 * Until now a GR was picked by matching its **English title**, and whatever came back was fed
 * to the model unread. Two real failures followed from that: a question about the Land Titling
 * Act answered "उपलब्ध नाही" although the GR existed, and a leave-encashment question matched a
 * niche GR about केंद्रप्रमुख rather than the general rule. Nothing in the pipeline ever asked
 * *"does this document actually answer the question?"*
 *
 * This does, in two steps, both on-device and free:
 *
 *  1. [score] / [verdictOf] — grade the GR on its **Marathi body**, not its title. The body is
 *     the same language as the question, which makes it a far stronger signal than the English
 *     title we were ranking on. A poor grade means the caller should try the next candidate
 *     instead of answering from the wrong GR.
 *
 *  2. [refine] — decompose the GR into passages, keep only those bearing on the question, and
 *     recompose them in document order. A GR ran up to 40,000 characters into the prompt, nearly
 *     all of it boilerplate; this cuts it to the relevant strips, which sharpens the grounding
 *     and, as a welcome side effect, spends far fewer tokens per question.
 */
object Crag {

    enum class Verdict { RELEVANT, AMBIGUOUS, IRRELEVANT }

    /** Characters of refined GR text worth sending; the rest is noise. */
    const val REFINE_BUDGET = 8_000

    private const val RELEVANT_AT = 0.45
    private const val AMBIGUOUS_AT = 0.20

    /**
     * Deliberately generous: rejecting a good GR is worse than passing a mediocre one, because
     * a rejection ends as "उपलब्ध नाही" while a mediocre GR still lets the model find the answer
     * — and the model has its own instruction to refuse when the text does not contain it.
     */
    fun verdictOf(score: Double): Verdict = when {
        score >= RELEVANT_AT -> Verdict.RELEVANT
        score >= AMBIGUOUS_AT -> Verdict.AMBIGUOUS
        else -> Verdict.IRRELEVANT
    }

    private val STOPWORDS = setOf(
        "आहे", "आहेत", "नाही", "काय", "कसे", "कधी", "कुठे", "किती", "कोण", "कोणता", "कोणते",
        "बाबत", "विषयी", "संबंधित", "संदर्भ", "मला", "माझा", "माझी", "तुम्ही", "सांगा", "द्या",
        "बद्दल", "कृपया", "नियमानुसार", "शासन", "निर्णय", "शासकीय", "मध्ये", "साठी", "नुसार",
        "and", "the", "for", "with", "what", "when", "which", "about", "regarding", "please",
    )

    /** Content words of the question — what the GR has to be talking about. */
    fun terms(question: String): List<String> =
        question.lowercase()
            .split(Regex("[\\s,.;:?!()\\[\\]{}\"'/\\\\-]+"))
            .filter { it.length >= 3 && it !in STOPWORDS }
            .distinct()

    private val LATIN = Regex("^[a-z0-9]+$")

    /**
     * Is the term present in the text? The two scripts need opposite rules.
     *
     * Latin terms match **whole words only**. Substring matching is far too loose here: a
     * three-letter word like "act" occurs inside countless others, and in testing that alone
     * scored an entirely unrelated GR at 0.75 — a false positive that would have sent the
     * model to the wrong document, the very failure this class exists to prevent.
     *
     * Devanagari stays substring-based, and progressively stems the term, because Marathi
     * inflects heavily: रजा / रजेचा / रजेबाबत must all count as the same word.
     */
    private fun present(text: String, term: String): Boolean {
        if (LATIN.matches(term)) {
            return Regex("(?<![a-z0-9])" + Regex.escape(term) + "(?![a-z0-9])")
                .containsMatchIn(text)
        }
        if (text.contains(term)) return true
        var stem = term
        while (stem.length > 4) {
            stem = stem.dropLast(1)
            if (text.contains(stem)) return true
        }
        return false
    }

    /**
     * Share of the question's content words the GR actually mentions, 0..1.
     *
     * Graded against the Marathi body **and** the English title together, because the question
     * may arrive in either language: a Marathi question lands in the body (the strong signal),
     * while an English one can only ever land in the title, the sole English text we hold about
     * a GR. Scoring against the body alone would reject every English question outright.
     */
    fun score(question: String, text: String, titleEn: String = ""): Double {
        val t = terms(question)
        if (t.isEmpty()) return 0.0
        val hay = (text + "\n" + titleEn).lowercase()
        if (hay.isBlank()) return 0.0
        return t.count { present(hay, it) }.toDouble() / t.size
    }

    /**
     * Keep the parts of the GR that bear on the question.
     *
     * The opening passage is always kept whatever it scores: it carries the GR's identity —
     * subject, department, शासन निर्णय क्रमांक, date — which the model needs in order to cite
     * the document properly. The rest are chosen by score, then restored to document order so
     * the extract still reads as a document rather than a bag of fragments.
     */
    fun refine(question: String, text: String, budget: Int = REFINE_BUDGET): String {
        if (text.length <= budget) return text
        val passages = split(text)
        if (passages.size <= 1) return text.take(budget)

        val t = terms(question)
        val ranked = passages.mapIndexed { i, p ->
            val body = p.lowercase()
            Triple(i, p, t.count { present(body, it) })
        }.sortedWith(compareByDescending<Triple<Int, String, Int>> { it.third }.thenBy { it.first })

        val chosen = sortedSetOf(0)                    // header always survives
        var used = passages[0].length
        for ((i, p, hits) in ranked) {
            if (i == 0 || hits == 0) continue
            if (used + p.length > budget) continue
            chosen.add(i); used += p.length
        }
        // Too little survived to be a useful extract — typically an English question, whose
        // words cannot match this Marathi text at all. Refining on a signal that does not
        // exist would starve the model, so fall back to the opening of the GR untouched.
        if (used < budget / 4) return text.take(budget)
        return chosen.joinToString("\n…\n") { passages[it] }
    }

    /** Break the GR into passages a few hundred characters long, preferring blank-line breaks. */
    private fun split(text: String): List<String> {
        val raw = text.split(Regex("\n\\s*\n")).filter { it.isNotBlank() }
        val out = ArrayList<String>()
        val buf = StringBuilder()
        for (p in raw) {
            if (buf.isNotEmpty() && buf.length + p.length > 700) {
                out.add(buf.toString()); buf.setLength(0)
            }
            if (p.length > 1400) {                     // no blank lines: cut into windows
                p.chunked(700).forEach { out.add(it) }
            } else {
                if (buf.isNotEmpty()) buf.append('\n')
                buf.append(p)
            }
        }
        if (buf.isNotEmpty()) out.add(buf.toString())
        return out
    }
}
