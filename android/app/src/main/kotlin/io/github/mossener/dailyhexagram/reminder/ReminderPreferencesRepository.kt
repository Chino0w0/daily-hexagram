package io.github.mossener.dailyhexagram.reminder

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.reminderDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "reminder_preferences",
)

open class ReminderPreferencesRepository(
    private val dataStore: DataStore<Preferences>,
) {
    constructor(context: Context) : this(context.applicationContext.reminderDataStore)

    open val preferencesFlow: Flow<ReminderPreferences> = dataStore.data.map { prefs ->
        val morningHour = (prefs[KEY_MORNING_HOUR] ?: ReminderPreferences.DEFAULT_MORNING_HOUR).coerceIn(0, 23)
        val morningMinute = (prefs[KEY_MORNING_MINUTE] ?: ReminderPreferences.DEFAULT_MORNING_MINUTE).coerceIn(0, 59)
        val eveningHour = (prefs[KEY_EVENING_HOUR] ?: ReminderPreferences.DEFAULT_EVENING_HOUR).coerceIn(0, 23)
        val eveningMinute = (prefs[KEY_EVENING_MINUTE] ?: ReminderPreferences.DEFAULT_EVENING_MINUTE).coerceIn(0, 59)

        ReminderPreferences(
            morningEnabled = prefs[KEY_MORNING_ENABLED] ?: false,
            morningHour = morningHour,
            morningMinute = morningMinute,
            eveningEnabled = prefs[KEY_EVENING_ENABLED] ?: false,
            eveningHour = eveningHour,
            eveningMinute = eveningMinute,
        )
    }

    open suspend fun currentPreferences(): ReminderPreferences = preferencesFlow.first()

    open suspend fun setMorningEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_MORNING_ENABLED] = enabled
        }
    }

    open suspend fun setMorningTime(hour: Int, minute: Int) {
        require(hour in 0..23) { "hour must be 0..23, got $hour" }
        require(minute in 0..59) { "minute must be 0..59, got $minute" }
        dataStore.edit { prefs ->
            prefs[KEY_MORNING_HOUR] = hour
            prefs[KEY_MORNING_MINUTE] = minute
        }
    }

    open suspend fun setEveningEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_EVENING_ENABLED] = enabled
        }
    }

    open suspend fun setEveningTime(hour: Int, minute: Int) {
        require(hour in 0..23) { "hour must be 0..23, got $hour" }
        require(minute in 0..59) { "minute must be 0..59, got $minute" }
        dataStore.edit { prefs ->
            prefs[KEY_EVENING_HOUR] = hour
            prefs[KEY_EVENING_MINUTE] = minute
        }
    }

    companion object {
        private val KEY_MORNING_ENABLED = booleanPreferencesKey("morning_enabled")
        private val KEY_MORNING_HOUR = intPreferencesKey("morning_hour")
        private val KEY_MORNING_MINUTE = intPreferencesKey("morning_minute")
        private val KEY_EVENING_ENABLED = booleanPreferencesKey("evening_enabled")
        private val KEY_EVENING_HOUR = intPreferencesKey("evening_hour")
        private val KEY_EVENING_MINUTE = intPreferencesKey("evening_minute")
    }
}
