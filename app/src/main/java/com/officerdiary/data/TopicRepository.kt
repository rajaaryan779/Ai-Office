package com.officerdiary.data

import android.content.Context
import org.json.JSONObject

object TopicRepository {

    @Volatile
    private var cached: TopicIndex? = null

    fun load(context: Context): TopicIndex {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val json = context.assets.open("topics.json").bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val root = JSONObject(json)
            val topicsArr = root.getJSONArray("topics")
            val topics = buildList {
                for (i in 0 until topicsArr.length()) {
                    val t = topicsArr.getJSONObject(i)
                    val pdfsArr = t.getJSONArray("pdfs")
                    val pdfs = buildList {
                        for (j in 0 until pdfsArr.length()) {
                            val p = pdfsArr.getJSONObject(j)
                            add(
                                TopicPdf(
                                    file = p.getString("file"),
                                    name = p.getString("name"),
                                    sizeKb = p.optInt("size_kb", 0),
                                )
                            )
                        }
                    }
                    add(
                        Topic(
                            id = t.getString("id"),
                            folder = t.getString("folder"),
                            labelMr = t.getString("label_mr"),
                            labelEn = t.getString("label_en"),
                            pdfs = pdfs,
                        )
                    )
                }
            }
            val idx = TopicIndex(
                generatedAt = root.optString("generated_at", ""),
                topicCount = root.optInt("topic_count", topics.size),
                pdfCount = root.optInt("pdf_count", topics.sumOf { it.pdfCount }),
                topics = topics,
            )
            cached = idx
            return idx
        }
    }

    fun search(context: Context, query: String): List<Topic> {
        if (query.isBlank()) return emptyList()
        val q = query.trim().lowercase()
        return load(context).topics.filter { t ->
            t.labelMr.lowercase().contains(q) ||
                t.labelEn.lowercase().contains(q) ||
                t.folder.lowercase().contains(q) ||
                t.pdfs.any { it.name.lowercase().contains(q) }
        }
    }

    fun findById(context: Context, id: String): Topic? =
        load(context).topics.firstOrNull { it.id == id }
}
