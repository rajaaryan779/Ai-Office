package com.officerdiary.auth

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userDataStore by preferencesDataStore(
    name = "user_prefs",
    // खराब झालेली संचिका (उदा. लिहिताना वीज गेल्यास) वाचताना IOException येतो.
    // हा साठा लॉगिनपूर्वीच वाचला जातो, त्यामुळे तसे झाल्यास ॲप सुरूच होत
    // नसे व पुन्हा स्थापित करण्याशिवाय मार्ग नव्हता. आता खराब संचिका टाकून
    // रिकाम्याने सुरुवात होते.
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class UserProfile(
    val name: String = "",
    val deptId: String = "",
)

object UserPreferences {

    private val KEY_NAME = stringPreferencesKey("user_name")
    private val KEY_DEPT = stringPreferencesKey("user_dept_id")

    fun profileFlow(context: Context): Flow<UserProfile> =
        context.userDataStore.data.map { prefs ->
            UserProfile(
                name = prefs[KEY_NAME].orEmpty(),
                deptId = prefs[KEY_DEPT].orEmpty(),
            )
        }

    suspend fun save(context: Context, name: String, deptId: String) {
        context.userDataStore.edit { prefs ->
            prefs[KEY_NAME] = name
            prefs[KEY_DEPT] = deptId
        }
    }

    suspend fun clear(context: Context) {
        context.userDataStore.edit { it.clear() }
    }
}
