package com.officerdiary.data

import android.content.Context

/** One administrative department in the bundled GR directory. */
data class GrDept(
    val nameMr: String,
    val file: String,
    val count: Int,
)

/**
 * One शासन निर्णय in the directory. Only the code and the title are stored — the date and
 * the PDF address both follow from the code, so keeping them would trip the asset size for
 * no gain (the code begins with YYYYMMDD).
 */
data class GrItem(
    val code: String,
    val title: String,
) {
    val year: Int
        get() = if (code.length >= 4) code.take(4).toIntOrNull() ?: 0 else 0

    val dateMr: String
        get() = if (code.length >= 8 && code.take(8).all { it.isDigit() })
            "दि. ${code.substring(6, 8)}.${code.substring(4, 6)}.${code.substring(0, 4)}"
        else ""

    val pdfUrl: String
        get() = "https://archive.org/download/in.gov.maharashtra.gr.$code/$code.pdf"
}

/**
 * The bundled, offline directory of every Maharashtra शासन निर्णय — ~१,६९,००० GRs across
 * 36 administrative departments, shipped inside the app as `assets/gr/`.
 *
 * Only code + title are bundled (~24 MB of text, a fraction of that once packed into the
 * APK); nothing is fetched to browse or search. The GR's PDF and its Marathi text are
 * pulled online only when the user actually opens or asks about a particular GR — see
 * [ArchiveGrRepository]. That keeps browsing instant and offline while the app stays small.
 *
 * A department is read from its own file the first time it is opened (the largest is about
 * 14,000 rows ≈ 1.5 MB) and then cached, so the whole directory is never held in memory.
 */
object GrDirectoryRepository {

    private const val DIR = "gr"

    @Volatile private var cachedDepts: List<GrDept>? = null
    // मुख्य धागा व IO धागे दोन्ही यात लिहितात. साध्या HashMap मध्ये
    // एकाच वेळी लिहिल्यास रचना बिघडून get() अनंत फेऱ्यात अडकू शकते
    // (ANR). म्हणून ConcurrentHashMap.
    private val cachedItems = java.util.concurrent.ConcurrentHashMap<String, List<GrItem>>()

    /** All departments, largest first. */
    fun departments(context: Context): List<GrDept> {
        cachedDepts?.let { return it }
        val list = try {
            context.assets.open("$DIR/departments.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.mapNotNull { line ->
                    val p = line.split('\t')
                    if (p.size >= 3) GrDept(p[0], p[1], p[2].toIntOrNull() ?: 0) else null
                }.toList()
            }
        } catch (_: Throwable) {
            emptyList()
        }
        cachedDepts = list
        return list
    }

    /** Every GR of one department, newest first. */
    fun items(context: Context, dept: GrDept): List<GrItem> {
        cachedItems[dept.file]?.let { return it }
        val list = try {
            context.assets.open("$DIR/${dept.file}").bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.mapNotNull { line ->
                    val i = line.indexOf('\t')
                    if (i > 0) GrItem(line.substring(0, i), line.substring(i + 1)) else null
                }.toList()
            }
        } catch (_: Throwable) {
            emptyList()
        }
        cachedItems[dept.file] = list
        return list
    }

    /** Distinct years present in a department, newest first — drives the year filter. */
    fun years(items: List<GrItem>): List<Int> =
        items.mapTo(LinkedHashSet()) { it.year }.filter { it > 0 }.sortedDescending()

    /**
     * The GRs of a department most likely to answer a question, best first.
     *
     * Retrieval for the assistant when a department is chosen: the titles are already on the
     * device, so this runs offline and instantly over a few thousand rows instead of querying
     * the whole corpus online. A GR matching more of the search terms ranks higher; ties break
     * towards the newer GR, which is usually the operative one.
     */
    fun rank(items: List<GrItem>, terms: List<String>, max: Int = 5): List<GrItem> {
        if (terms.isEmpty()) return emptyList()
        val lower = terms.map { it.lowercase() }
        return items.asSequence()
            .map { item ->
                val hay = item.title.lowercase()
                item to lower.count { hay.contains(it) }
            }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<GrItem, Int>> { it.second }
                .thenByDescending { it.first.code })
            .take(max)
            .map { it.first }
            .toList()
    }

    /**
     * The same ranking, but across EVERY department — used when no department is chosen.
     *
     * Retrieval used to ask archive.org to run this search, which meant a flaky network call
     * decided whether the assistant found anything at all; one failed request looked exactly
     * like "no such GR". Every title is already on the device, so the search belongs here.
     *
     * Files are streamed and deliberately not cached: holding all 36 (~24 MB of text) would be
     * a heavy price for a phone, while reading them costs a second or two on a query that is
     * about to wait far longer for the model.
     */
    fun rankAll(context: Context, terms: List<String>, max: Int = 5): List<GrItem> {
        if (terms.isEmpty()) return emptyList()
        val lower = terms.map { it.lowercase() }
        // With several search words, demand at least two hits: a single common word like
        // "land" matches thousands of titles and tells us nothing.
        val minHits = if (lower.size >= 3) 2 else 1
        var pool = ArrayList<Pair<GrItem, Int>>()
        for (d in departments(context)) {
            try {
                context.assets.open("$DIR/${d.file}").bufferedReader(Charsets.UTF_8).useLines { lines ->
                    for (line in lines) {
                        val i = line.indexOf('\t')
                        if (i <= 0) continue
                        val title = line.substring(i + 1)
                        val hay = title.lowercase()
                        val hits = lower.count { hay.contains(it) }
                        if (hits >= minHits) pool.add(GrItem(line.substring(0, i), title) to hits)
                    }
                }
            } catch (_: Throwable) {
                // A department that cannot be read simply contributes nothing.
            }
            if (pool.size > 2000) pool = ArrayList(trim(pool, 200))
        }
        return trim(pool, max).map { it.first }
    }

    private fun trim(pool: List<Pair<GrItem, Int>>, n: Int): List<Pair<GrItem, Int>> =
        pool.sortedWith(
            compareByDescending<Pair<GrItem, Int>> { it.second }.thenByDescending { it.first.code }
        ).take(n)

    /**
     * Title search within a department, plus an optional year. All query words must appear,
     * so adding words narrows rather than widens — the useful behaviour when a department
     * holds fourteen thousand GRs.
     */
    fun filter(items: List<GrItem>, query: String, year: Int?): List<GrItem> {
        val words = query.trim().lowercase()
            .split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty() && year == null) return items
        return items.filter { item ->
            (year == null || item.year == year) &&
                (words.isEmpty() || words.all { w -> item.title.lowercase().contains(w) })
        }
    }
}
