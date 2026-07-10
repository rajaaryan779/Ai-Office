package com.officerdiary.bookmarks

import org.json.JSONArray
import org.json.JSONObject

enum class BookmarkType { PDF, CHAT, WEBSITE }

data class Bookmark(
    val id: String,
    val type: BookmarkType,
    val title: String,
    val subtitle: String = "",
    val body: String = "",
    val target: String = "",
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.name)
        put("title", title)
        put("subtitle", subtitle)
        put("body", body)
        put("target", target)
        put("createdAt", createdAt)
    }

    companion object {
        fun fromJson(o: JSONObject): Bookmark = Bookmark(
            id = o.optString("id"),
            type = runCatching { BookmarkType.valueOf(o.optString("type", "PDF")) }
                .getOrDefault(BookmarkType.PDF),
            title = o.optString("title"),
            subtitle = o.optString("subtitle"),
            body = o.optString("body"),
            target = o.optString("target"),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        )

        fun listFromJson(arr: JSONArray): List<Bookmark> = buildList {
            for (i in 0 until arr.length()) add(fromJson(arr.getJSONObject(i)))
        }

        fun listToJson(items: List<Bookmark>): JSONArray = JSONArray().apply {
            items.forEach { put(it.toJson()) }
        }
    }
}
