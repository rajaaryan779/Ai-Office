package com.officerdiary.data

import android.content.Context
import org.json.JSONObject

data class Book(
    val id: String,
    val titleMr: String,
    val titleEn: String,
    val url: String,
    val sizeMb: Double,
    val tags: List<String>,
)

object BookRepository {

    @Volatile
    private var cached: List<Book>? = null

    fun load(context: Context): List<Book> {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val json = context.assets.open("books.json").bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val arr = JSONObject(json).getJSONArray("books")
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val tagsArr = o.optJSONArray("tags")
                    val tags = buildList {
                        if (tagsArr != null) for (j in 0 until tagsArr.length()) {
                            add(tagsArr.getString(j))
                        }
                    }
                    add(
                        Book(
                            id = o.getString("id"),
                            titleMr = o.getString("title_mr"),
                            titleEn = o.getString("title_en"),
                            url = o.getString("url"),
                            sizeMb = o.optDouble("size_mb", 0.0),
                            tags = tags,
                        )
                    )
                }
            }
            cached = list
            return list
        }
    }

    fun search(context: Context, query: String): List<Book> {
        if (query.isBlank()) return emptyList()
        val q = query.trim().lowercase()
        return load(context).filter { b ->
            b.titleMr.lowercase().contains(q) ||
                b.titleEn.lowercase().contains(q) ||
                b.tags.any { it.lowercase().contains(q) }
        }
    }
}
