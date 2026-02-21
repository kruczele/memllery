package com.gallery.meme.util

import android.content.Context
import android.os.Environment
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class AppPreferences(
    /** Number of characters required before search fires. */
    val minSearchChars: Int = 2,
    /** Whether fuzzy matching is enabled. */
    val fuzzyEnabled: Boolean = true,
    /**
     * Fuzzy match threshold 0–100.
     * 100 = exact substring only, lower = more permissive.
     * Maps to a normalized score internally (threshold / 100f).
     */
    val fuzzyThreshold: Int = 65,
    /** Absolute path of the folder to scan for images. */
    val scanFolder: String = defaultScanFolder(),
)

fun defaultScanFolder(): String =
    File(
        Environment.getExternalStorageDirectory(),
        "MemeGallery"
    ).absolutePath

class PreferencesManager(private val context: Context) {

    private object Keys {
        val MIN_SEARCH_CHARS  = intPreferencesKey("min_search_chars")
        val FUZZY_ENABLED     = booleanPreferencesKey("fuzzy_enabled")
        val FUZZY_THRESHOLD   = intPreferencesKey("fuzzy_threshold")
        val SCAN_FOLDER       = stringPreferencesKey("scan_folder")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            minSearchChars = prefs[Keys.MIN_SEARCH_CHARS] ?: 2,
            fuzzyEnabled   = prefs[Keys.FUZZY_ENABLED]    ?: true,
            fuzzyThreshold = prefs[Keys.FUZZY_THRESHOLD]  ?: 65,
            scanFolder     = prefs[Keys.SCAN_FOLDER]      ?: defaultScanFolder(),
        )
    }

    suspend fun setMinSearchChars(value: Int) {
        context.dataStore.edit { it[Keys.MIN_SEARCH_CHARS] = value.coerceIn(1, 10) }
    }

    suspend fun setFuzzyEnabled(value: Boolean) {
        context.dataStore.edit { it[Keys.FUZZY_ENABLED] = value }
    }

    suspend fun setFuzzyThreshold(value: Int) {
        context.dataStore.edit { it[Keys.FUZZY_THRESHOLD] = value.coerceIn(0, 100) }
    }

    suspend fun setScanFolder(path: String) {
        context.dataStore.edit { it[Keys.SCAN_FOLDER] = path }
    }
}
