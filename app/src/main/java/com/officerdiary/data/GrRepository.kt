package com.officerdiary.data

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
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
            val topics = snapshot.documents.mapNotNull { doc ->
                val labelMr = doc.getString("labelMr") ?: return@mapNotNull null
                val grCount = (doc.getLong("grCount") ?: 0L).toInt()
                Topic(
                    id = doc.id,
                    folder = doc.getString("folder") ?: "",
                    labelMr = labelMr,
                    labelEn = doc.getString("labelEn") ?: "",
                    pdfs = List(grCount) { TopicPdf("", "", 0) },
                )
            }.sortedWith(topicOrder)
            cachedTopics = topics
            topics
        } catch (_: Exception) {
            val local = try { TopicRepository.load(context) } catch (_: Exception) { null }
            (local?.topics ?: emptyList()).sortedWith(topicOrder)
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
    suspend fun getAllGrs(context: Context): List<GrEntry> {
        cachedAllGrs?.let { return it }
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

        // Warm the per-topic GR cache as well
        list.groupBy { it.topicId }.forEach { (tid, entries) ->
            cachedGrs[tid] = entries.map { it.gr }.sortedBy { it.name }
        }
        cachedAllGrs = list
        return list
    }

    // ── GRs ─────────────────────────────────────────────────────────────────

    suspend fun getGrs(topicId: String): List<RemoteGr> {
        cachedGrs[topicId]?.let { return it }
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
            cachedGrs[topicId] = grs
            grs
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getCachedGrs(topicId: String): List<RemoteGr> = cachedGrs[topicId] ?: emptyList()
}
