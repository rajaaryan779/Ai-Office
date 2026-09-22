package com.officerdiary.bookmarks

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

private val Context.bookmarkStore by preferencesDataStore(
    name = "bookmarks",
    // खराब झालेली संचिका (उदा. लिहिताना वीज गेल्यास) वाचताना IOException येतो
    // आणि तो कुठेही पकडला जात नव्हता. आता खराब संचिका टाकून रिकाम्याने
    // सुरुवात होते — वापरकर्त्याला फक्त ही सोय पुन्हा निवडावी लागते.
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

object BookmarkRepository {

    private val KEY = stringPreferencesKey("items")

    fun flow(context: Context): Flow<List<Bookmark>> =
        context.bookmarkStore.data.map { prefs ->
            val raw = prefs[KEY] ?: return@map emptyList()
            runCatching { Bookmark.listFromJson(JSONArray(raw)) }
                .getOrDefault(emptyList())
                .sortedByDescending { it.createdAt }
        }

    suspend fun add(context: Context, bookmark: Bookmark) {
        context.bookmarkStore.edit { prefs ->
            val current = prefs[KEY]?.let { runCatching { Bookmark.listFromJson(JSONArray(it)) }.getOrDefault(emptyList()) }
                ?: emptyList()
            val filtered = current.filterNot { it.id == bookmark.id }
            val next = (listOf(bookmark) + filtered).take(200)
            prefs[KEY] = Bookmark.listToJson(next).toString()
        }
    }

    suspend fun remove(context: Context, id: String) {
        context.bookmarkStore.edit { prefs ->
            val current = prefs[KEY]?.let { runCatching { Bookmark.listFromJson(JSONArray(it)) }.getOrDefault(emptyList()) }
                ?: emptyList()
            val next = current.filterNot { it.id == id }
            prefs[KEY] = Bookmark.listToJson(next).toString()
        }
    }

    suspend fun isSaved(context: Context, id: String): Boolean {
        var found = false
        context.bookmarkStore.data.map { prefs ->
            val raw = prefs[KEY] ?: return@map false
            runCatching { Bookmark.listFromJson(JSONArray(raw)).any { it.id == id } }
                .getOrDefault(false)
        }.collect { found = it; return@collect }
        return found
    }
}
