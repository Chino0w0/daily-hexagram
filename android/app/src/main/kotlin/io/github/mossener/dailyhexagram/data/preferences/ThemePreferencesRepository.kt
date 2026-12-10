package io.github.mossener.dailyhexagram.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "xuan_theme_preferences",
)

/**
 * User-selectable appearance mode.
 */
enum class ThemeMode(
    val storageValue: String,
    val label: String,
) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "宣纸浅色"),
    DARK("dark", "夜墨深色"),
    ;

    companion object {
        fun fromStorageValue(raw: String?): ThemeMode =
            entries.firstOrNull { it.storageValue == raw } ?: SYSTEM
    }
}

/**
 * Persists [ThemeMode] using Jetpack DataStore Preferences.
 */
class ThemePreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) {
    constructor(context: Context) : this(context.applicationContext.themeDataStore)

    val themeMode: Flow<ThemeMode> = dataStore.data.map { prefs ->
        ThemeMode.fromStorageValue(prefs[KEY_THEME_MODE])
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.storageValue
        }
    }

    companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    }
}
