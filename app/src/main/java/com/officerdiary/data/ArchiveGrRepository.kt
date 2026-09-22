package com.officerdiary.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * The FULL official Maharashtra GR corpus — ~१,६९,००० शासन निर्णय of every administrative
 * department — reached online instead of being bundled in the app.
 *
 * The app ships a small curated GR set (with text in Firestore) that answers most questions.
 * This repository is the fallback for everything else: it searches the whole corpus, then
 * pulls the **Marathi text** of the single best-matching GR so the assistant can read that
 * GR and answer from it — exactly like it does for a curated GR, just with far wider reach.
 *
 * Nothing is stored on the device: only the matched GR's text is fetched, at question time.
 *
 * Source: the `maharashtragr` collection on archive.org, a mirror of gr.maharashtra.gov.in
 * maintained by the Orgpedia Foundation. Each GR keeps its original code (which encodes the
 * date), so the PDF and the OCR'd Marathi text are addressable directly by that code.
 * The government's own site is not used at run time — it blocks direct requests (hot-link
 * protected) and is frequently unreachable, so it cannot back a reliable in-app lookup.
 *
 * NOTE ON MATCHING: the corpus index is in ENGLISH (titles + department), while questions
 * come in Marathi. [TERMS] maps this app's service-matter vocabulary to the English words the
 * index actually holds. That covers the common subjects well but is not exhaustive — an
 * unmapped Marathi word simply won't narrow the search, so the assistant falls back to
 * "उपलब्ध नाही" rather than guessing.
 */
object ArchiveGrRepository {

    private const val COLLECTION = "maharashtragr"

    /** Nemotron has a very large window, so a whole GR can go in rather than be clipped. */
    private const val TEXT_BUDGET = 40_000

    data class ArchiveGr(
        val code: String,
        val titleEn: String,
        val departmentEn: String,
    ) {
        /** दि. DD.MM.YYYY — the GR code begins with YYYYMMDD. */
        val dateMr: String
            get() = if (code.length >= 8 && code.take(8).all { it.isDigit() })
                "दि. ${code.substring(6, 8)}.${code.substring(4, 6)}.${code.substring(0, 4)}"
            else ""

        val pdfUrl: String
            get() = "https://archive.org/download/in.gov.maharashtra.gr.$code/$code.pdf"

        val textUrl: String
            get() = "https://archive.org/download/in.gov.maharashtra.gr.$code/${code}_djvu.txt"
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Marathi → English for the subjects this app deals with. The corpus is indexed in
     * English, so a Marathi question has to be translated before it can be searched.
     * Matched by prefix so inflected forms (रजेचा, पदोन्नतीचे) still resolve.
     */
    private val TERMS: Map<String, String> = mapOf(
        "वेतननिश्चिती" to "pay fixation", "निश्चिती" to "fixation", "वेतनश्रेणी" to "pay scale",
        "वेतनवाढ" to "increment", "वेतन" to "pay", "पगार" to "pay", "मॅट्रिक्स" to "matrix",
        "आयोग" to "commission", "ग्रेड" to "grade", "स्तर" to "level", "थकबाकी" to "arrears",
        "पदोन्नती" to "promotion", "पदावनती" to "reversion", "कालबद्ध" to "time bound",
        "आश्वासित" to "assured progression", "प्रगती" to "progression", "एकस्तर" to "one level",
        "निवृत्तीवेतन" to "pension", "निवृत्ती" to "retirement", "सेवानिवृत्ती" to "retirement",
        "कुटुंब" to "family", "उपदान" to "gratuity", "अंशराशीकरण" to "commutation",
        "भविष्य" to "provident fund", "निर्वाह" to "provident fund", "भनिनि" to "provident fund",
        "गटविमा" to "group insurance", "विमा" to "insurance",
        "रजा" to "leave", "अर्जित" to "earned leave", "रोखीकरण" to "encashment",
        "प्रसूती" to "maternity leave", "वैद्यकीय" to "medical", "देयक" to "bill",
        "महागाई" to "dearness allowance", "भत्ता" to "allowance", "घरभाडे" to "house rent",
        "प्रवास" to "travelling allowance", "बदली" to "transfer",
        "अतिप्रदान" to "excess payment", "वसुली" to "recovery", "वसूली" to "recovery",
        "परतावा" to "refund", "अनुदान" to "grant", "कोषागार" to "treasury",
        "अर्थसंकल्प" to "budget", "आयकर" to "income tax", "खरेदी" to "procurement",
        "अनुकंपा" to "compassionate appointment", "नियुक्ती" to "appointment",
        "सेवाज्येष्ठता" to "seniority", "जेष्ठता" to "seniority", "परिविक्षा" to "probation",
        "स्थायित्व" to "confirmation", "राजीनामा" to "resignation", "निलंबन" to "suspension",
        "चौकशी" to "enquiry", "शिस्त" to "discipline", "अपील" to "appeal",
        "आरक्षण" to "reservation", "बिंदुनामावली" to "roster", "दिव्यांग" to "disability",
        "महिला" to "women", "बालसंगोपन" to "child care", "मानीव" to "deemed date",
        "मानिव" to "deemed date", "सेवापुस्तक" to "service book", "स्वग्राम" to "home town",
    )

    /**
     * English search terms for a Marathi (or English) question. Marathi words are mapped
     * through [TERMS]; ASCII words are kept as-is so an English question still works.
     */
    fun englishTerms(question: String): List<String> {
        val out = LinkedHashSet<String>()
        val words = question.lowercase()
            .split(Regex("[\\s,.;:?!()\\[\\]{}\"'/\\\\-]+"))
            .filter { it.isNotBlank() }
        for (w in words) {
            if (w.all { it.code < 128 }) {                    // already English
                if (w.length >= 4) out.add(w)
            } else {
                for ((mr, en) in TERMS) if (w.startsWith(mr)) out.add(en)
            }
        }
        return out.toList().take(4)
    }

    /**
     * Best-matching GRs from the whole corpus. Tries a precise AND of the terms first and
     * widens to OR when that finds nothing, so a slightly-off question still returns
     * something to read rather than nothing at all.
     */
    suspend fun search(question: String, rows: Int = 5): List<ArchiveGr> =
        withContext(Dispatchers.IO) {
            val terms = englishTerms(question)
            if (terms.isEmpty()) return@withContext emptyList()
            val strict = runCatching { query(terms.joinToString(" AND ") { "\"$it\"" }, rows) }
                .getOrDefault(emptyList())
            if (strict.isNotEmpty()) return@withContext strict
            runCatching { query(terms.joinToString(" OR ") { "\"$it\"" }, rows) }
                .getOrDefault(emptyList())
        }

    private fun query(expr: String, rows: Int): List<ArchiveGr> {
        val q = URLEncoder.encode("collection:$COLLECTION AND ($expr)", "UTF-8")
        val url = "https://archive.org/advancedsearch.php?q=$q" +
            "&fl%5B%5D=unique_code&fl%5B%5D=department&fl%5B%5D=description" +
            "&rows=$rows&page=1&output=json"
        val req = Request.Builder().url(url)
            .addHeader("User-Agent", "AiOffice/1.0 (Maharashtra employee guide)")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val docs = JSONObject(resp.body?.string().orEmpty())
                .optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
            val out = ArrayList<ArchiveGr>(docs.length())
            for (i in 0 until docs.length()) {
                val d = docs.optJSONObject(i) ?: continue
                val code = flatten(d.opt("unique_code"))
                if (code.isBlank()) continue
                out.add(
                    ArchiveGr(
                        code = code,
                        titleEn = parseTitle(flatten(d.opt("description"))),
                        departmentEn = flatten(d.opt("department")),
                    )
                )
            }
            return out
        }
    }

    /**
     * The best GR that we can actually READ: searches the corpus, then walks the candidates
     * in rank order and returns the first whose Marathi text comes back. A GR added very
     * recently may not have its OCR sidecar built yet, so stopping at the top hit alone
     * would give up while a perfectly good second match was available.
     */
    suspend fun searchAndRead(question: String, maxTried: Int = 3): Pair<ArchiveGr, String>? {
        for (gr in search(question).take(maxTried)) {
            val text = fetchText(gr)
            if (!text.isNullOrBlank()) return gr to text
        }
        return null
    }

    /** Marathi text of one specific GR, addressed by its code (used by the directory). */
    suspend fun readByCode(code: String): String? = fetchText(ArchiveGr(code, "", ""))

    /**
     * The GR's actual Marathi text (OCR sidecar). Null when it genuinely can't be reached.
     *
     * Retried, because archive.org intermittently answers a perfectly good item with 502 Bad
     * Gateway. A single attempt made the assistant say "उपलब्ध नाही" for GRs that were sitting
     * right there — the failure looked like "no such GR" when it was really one flaky request,
     * and the same fetch succeeded moments later on retry.
     */
    suspend fun fetchText(gr: ArchiveGr): String? = withContext(Dispatchers.IO) {
        repeat(3) { attempt ->
            val body = runCatching {
                val req = Request.Builder().url(gr.textUrl)
                    .addHeader("User-Agent", "AiOffice/1.0 (Maharashtra employee guide)")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) null
                    else resp.body?.string()?.take(TEXT_BUDGET)?.takeIf { it.isNotBlank() }
                }
            }.getOrNull()
            if (body != null) return@withContext body
            if (attempt < 2) delay(700L * (attempt + 1))
        }
        null
    }

    /** A field may come back as a bare value or a single-element array. */
    private fun flatten(v: Any?): String = when (v) {
        null -> ""
        is org.json.JSONArray -> if (v.length() > 0) v.optString(0) else ""
        else -> v.toString()
    }

    /** archive.org keeps the real title inside the description blob. */
    private fun parseTitle(desc: String): String {
        if (desc.isBlank()) return ""
        Regex("<b>\\s*Title\\s*</b>\\s*:?.*?<td[^>]*>(.*?)</td>", RegexOption.DOT_MATCHES_ALL)
            .find(desc)?.let { return it.groupValues[1].replace(Regex("<[^>]+>"), "").trim() }
        Regex("Title\\s*:\\s*(.*?)\\s*Department\\s*:", RegexOption.DOT_MATCHES_ALL)
            .find(desc)?.let { return it.groupValues[1].trim() }
        return ""
    }
}
