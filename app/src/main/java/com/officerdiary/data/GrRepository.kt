package com.officerdiary.data

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await

/** A single GR together with the topic it lives under — used for app-wide GR search. */
data class GrEntry(
    val gr: RemoteGr,
    val topicId: String,
    val topicLabelMr: String,
)

object GrRepository {

    private val db get() = FirebaseFirestore.getInstance()

    @Volatile private var cachedTopics: List<Topic>? = null
    @Volatile private var cachedAllGrs: List<GrEntry>? = null
    private val cachedGrs = mutableMapOf<String, List<RemoteGr>>()

    // ── Topics ───────────────────────────────────────────────────────────────

    // Topics pinned to the top in this exact order; everything else follows ascending.
    // Matched by substring against the topic's Marathi label.
    private val TOPIC_PRIORITY = listOf(
        "वेतन आयोग",                  // pay commission
        "परतावा",                     // refund payment
        "विभागीय चौकशी",              // departmental enquiry
        "सर्व प्रकारच्या रजा",         // all types of leaves
        "भनीनि नियम",                 // GPF
        "वेतन योजना (NPS)",           // NPS
        "वित्तीय अधिकार",             // financial powers
        "खरेदी प्रक्रिया",            // purchase process
        "मानिव दिनांक",               // deemed date
        "महाराष्ट्र कोषागार नियम 1968", // Maharashtra Treasury Rules 1968
        "आकस्मिक खर्च",               // Maharashtra Contingency Expenditure 1965
    )

    private fun priorityIndex(label: String): Int {
        val i = TOPIC_PRIORITY.indexOfFirst { label.contains(it) }
        return if (i >= 0) i else Int.MAX_VALUE
    }

    private val topicOrder = compareBy<Topic>({ priorityIndex(it.labelMr) }, { it.labelMr })

    suspend fun getTopics(context: Context): List<Topic> {
        cachedTopics?.let { return it }
        return try {
            val snapshot = db.collection("topics").get().await()
            val remote = snapshot.documents.mapNotNull { doc ->
                val labelMr = doc.getString("labelMr") ?: return@mapNotNull null
                val grCount = (doc.getLong("grCount") ?: 0L).toInt()
                Topic(
                    id = doc.id,
                    folder = doc.getString("folder") ?: "",
                    labelMr = labelMr,
                    labelEn = doc.getString("labelEn") ?: "",
                    pdfs = List(grCount) { TopicPdf("", "", 0) },
                )
            }
            val topics = (remote + LocalTopics.topics).sortedWith(topicOrder)
            cachedTopics = topics
            topics
        } catch (_: Exception) {
            val local = try { TopicRepository.load(context) } catch (_: Exception) { null }
            val fallback = (local?.topics ?: emptyList())
                .filterNot { t -> LocalTopics.topics.any { it.id == t.id } }
            (fallback + LocalTopics.topics).sortedWith(topicOrder)
        }
    }

    fun findTopicById(topicId: String): Topic? =
        cachedTopics?.firstOrNull { it.id == topicId }

    fun getCachedTopics(): List<Topic> = cachedTopics ?: emptyList()

    /**
     * Loads EVERY GR across ALL topics into one searchable, cached list.
     * Tries a single Firestore collectionGroup query first (fast); if that is
     * blocked or empty, falls back to reading each topic's `grs` subcollection.
     */
    /*
     * संपूर्ण GR संच वाचून त्यावर mapNotNull / groupBy / sortedBy चालवले जाते.
     * हे CPU-केंद्रित काम पूर्वी कॉल करणाऱ्याच्या थ्रेडवर (म्हणजे मुख्य थ्रेडवर)
     * होत होते. आता ते IO थ्रेडवर होते.
     */
    suspend fun getAllGrs(context: Context): List<GrEntry> = withContext(Dispatchers.IO) {
        cachedAllGrs?.let { return@withContext it }
        val topics = getTopics(context)
        val labels = topics.associate { it.id to it.labelMr }

        val viaGroup: List<GrEntry>? = try {
            val snap = db.collectionGroup("grs").get().await()
            snap.documents.mapNotNull { doc ->
                val name = doc.getString("name") ?: return@mapNotNull null
                val topicId = doc.reference.parent.parent?.id ?: return@mapNotNull null
                GrEntry(
                    gr = RemoteGr(
                        id = doc.id,
                        name = name,
                        filename = doc.getString("filename") ?: "",
                        storagePath = doc.getString("storagePath") ?: "",
                        downloadUrl = doc.getString("downloadUrl") ?: "",
                        sizeKb = (doc.getLong("sizeKb") ?: 0L).toInt(),
                        keywords = doc.getString("keywords") ?: "",
                        hasText = doc.getBoolean("hasText") ?: false,
                    ),
                    topicId = topicId,
                    topicLabelMr = labels[topicId] ?: "",
                )
            }
        } catch (_: Exception) {
            null
        }

        val list = if (!viaGroup.isNullOrEmpty()) {
            viaGroup
        } else {
            // Fallback: per-topic reads (works even if collectionGroup is disallowed)
            buildList {
                for (t in topics) {
                    getGrs(t.id).forEach { add(GrEntry(it, t.id, t.labelMr)) }
                }
            }
        }

        // Only cache a non-empty result. An empty list here means BOTH the
        // collectionGroup query and every per-topic fallback failed (transient
        // network / offline) — caching that would wedge the AI assistant and
        // search into "no GRs" for the whole session. Leave the cache unset so
        // the next call retries.
        // Bundled topics never come back from Firestore — fold them in so app-wide search and the
        // AI assistant see them too. Filter first so the per-topic fallback path can't duplicate.
        val full = list.filterNot { LocalTopics.isLocal(it.topicId) } + LocalTopics.entries

        if (list.isNotEmpty()) {
            full.groupBy { it.topicId }.forEach { (tid, entries) ->
                cachedGrs[tid] = entries.map { it.gr }.sortedBy { it.name }
            }
            cachedAllGrs = full
        }
        return@withContext full
    }

    // ── GRs ─────────────────────────────────────────────────────────────────

    suspend fun getGrs(topicId: String): List<RemoteGr> {
        LocalTopics.grs[topicId]?.let { return it }
        cachedGrs[topicId]?.let { return it }
        // GRs bundled into a topic that also exists in Firestore are appended to whatever
        // comes back, so they show up even when the network read fails.
        val extras = LocalTopics.extraGrs[topicId].orEmpty()
        return try {
            val snapshot = db.collection("topics").document(topicId)
                .collection("grs").get().await()
            val grs = snapshot.documents.mapNotNull { doc ->
                val name = doc.getString("name") ?: return@mapNotNull null
                RemoteGr(
                    id = doc.id,
                    name = name,
                    filename = doc.getString("filename") ?: "",
                    storagePath = doc.getString("storagePath") ?: "",
                    downloadUrl = doc.getString("downloadUrl") ?: "",
                    sizeKb = (doc.getLong("sizeKb") ?: 0L).toInt(),
                    keywords = doc.getString("keywords") ?: "",
                    hasText = doc.getBoolean("hasText") ?: false,
                )
            }.sortedBy { it.name }
            val merged = extras + grs
            cachedGrs[topicId] = merged
            merged
        } catch (_: Exception) {
            extras
        }
    }

    fun getCachedGrs(topicId: String): List<RemoteGr> = cachedGrs[topicId] ?: emptyList()
}
