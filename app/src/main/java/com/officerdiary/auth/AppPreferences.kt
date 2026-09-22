package com.officerdiary.auth

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appPrefs by preferencesDataStore(
    name = "app_prefs",
    // खराब झालेली संचिका (उदा. लिहिताना वीज गेल्यास) वाचताना IOException येतो.
    // हा साठा लॉगिनपूर्वीच वाचला जातो, त्यामुळे तसे झाल्यास ॲप सुरूच होत
    // नसे व पुन्हा स्थापित करण्याशिवाय मार्ग नव्हता. आता खराब संचिका टाकून
    // रिकाम्याने सुरुवात होते.
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

object AppPreferences {

    private val KEY_DARK_OVERRIDE = booleanPreferencesKey("dark_mode_override")
    private val KEY_DARK_ENABLED = booleanPreferencesKey("dark_mode_enabled")
    private val KEY_DISCLAIMER   = booleanPreferencesKey("disclaimer_accepted")

    fun disclaimerAcceptedFlow(context: Context): Flow<Boolean> =
        context.appPrefs.data.map { it[KEY_DISCLAIMER] ?: false }

    suspend fun acceptDisclaimer(context: Context) {
        context.appPrefs.edit { it[KEY_DISCLAIMER] = true }
    }

    fun themeModeFlow(context: Context): Flow<ThemeMode> =
        context.appPrefs.data.map { prefs ->
            val override = prefs[KEY_DARK_OVERRIDE] ?: false
            if (!override) ThemeMode.SYSTEM
            else if (prefs[KEY_DARK_ENABLED] == true) ThemeMode.DARK
            else ThemeMode.LIGHT
        }

    suspend fun setThemeMode(context: Context, mode: ThemeMode) {
        context.appPrefs.edit { prefs ->
            when (mode) {
                ThemeMode.SYSTEM -> {
                    prefs[KEY_DARK_OVERRIDE] = false
                }
                ThemeMode.LIGHT -> {
                    prefs[KEY_DARK_OVERRIDE] = true
                    prefs[KEY_DARK_ENABLED] = false
                }
                ThemeMode.DARK -> {
                    prefs[KEY_DARK_OVERRIDE] = true
                    prefs[KEY_DARK_ENABLED] = true
                }
            }
        }
    }
}
