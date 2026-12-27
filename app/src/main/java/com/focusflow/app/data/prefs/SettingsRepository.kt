package com.focusflow.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class AppSettings(
    val calendarSyncEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val storedRestMinutes: Int = 0,
    val storedAlarmIntervalMinutes: Int = 15,
    val defaultTotalMinutes: Int = 60,
    val soundEnabled: Boolean = true,
    val focusVibrationPatternId: String = "focus_default",
    val restVibrationPatternId: String = "rest_default",
    val finishVibrationPatternId: String = "double",
    val focusSoundId: String = "focus_start",
    val restSoundId: String = "rest_start",
    val finishSoundId: String = "gentle",
    val focusRingtoneUri: String? = null,
    val restRingtoneUri: String? = null,
    val finishRingtoneUri: String? = null,
    val darkMode: Int = 0,
    val fontSizeScale: Float = 1.0f,
    val useFullScreenAlarm: Boolean = false,
)

class SettingsRepository(private val context: Context) {
    companion object {
        val CALENDAR_SYNC_ENABLED = booleanPreferencesKey("calendar_sync_enabled")
        val BLOCKS_PER_HOUR = intPreferencesKey("blocks_per_hour")
        val REST_MINUTES = intPreferencesKey("rest_minutes")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val ALARM_INTERVAL_MINUTES = intPreferencesKey("alarm_interval_minutes")
        val DEFAULT_TOTAL_MINUTES = intPreferencesKey("default_total_minutes")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val FOCUS_VIBRATION_PATTERN_ID = stringPreferencesKey("focus_vibration_pattern_id")
        val REST_VIBRATION_PATTERN_ID = stringPreferencesKey("rest_vibration_pattern_id")
        val FINISH_VIBRATION_PATTERN_ID = stringPreferencesKey("finish_vibration_pattern_id")
        val FOCUS_SOUND_ID = stringPreferencesKey("focus_sound_id")
        val REST_SOUND_ID = stringPreferencesKey("rest_sound_id")
        val FINISH_SOUND_ID = stringPreferencesKey("finish_sound_id")
        val FOCUS_RINGTONE_URI = stringPreferencesKey("focus_ringtone_uri")
        val REST_RINGTONE_URI = stringPreferencesKey("rest_ringtone_uri")
        val FINISH_RINGTONE_URI = stringPreferencesKey("finish_ringtone_uri")
        val DARK_MODE = intPreferencesKey("dark_mode") // 0: System, 1: Light, 2: Dark
        val FONT_SIZE_SCALE = floatPreferencesKey("font_size_scale") // 0.85f: Small, 1.0f: Medium, 1.15f: Large
        val USE_FULL_SCREEN_ALARM = booleanPreferencesKey("use_full_screen_alarm")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { preferences ->
        AppSettings(
            calendarSyncEnabled = preferences[CALENDAR_SYNC_ENABLED] ?: false,
            vibrationEnabled = preferences[VIBRATION_ENABLED] ?: true,
            storedRestMinutes = preferences[REST_MINUTES] ?: 0,
            storedAlarmIntervalMinutes = preferences[ALARM_INTERVAL_MINUTES] ?: 15,
            defaultTotalMinutes = preferences[DEFAULT_TOTAL_MINUTES] ?: 60,
            soundEnabled = preferences[SOUND_ENABLED] ?: true,
            focusVibrationPatternId = preferences[FOCUS_VIBRATION_PATTERN_ID] ?: "focus_default",
            restVibrationPatternId = preferences[REST_VIBRATION_PATTERN_ID] ?: "rest_default",
            finishVibrationPatternId = preferences[FINISH_VIBRATION_PATTERN_ID] ?: "double",
            focusSoundId = preferences[FOCUS_SOUND_ID] ?: "focus_start",
            restSoundId = preferences[REST_SOUND_ID] ?: "rest_start",
            finishSoundId = preferences[FINISH_SOUND_ID] ?: "gentle",
            focusRingtoneUri = preferences[FOCUS_RINGTONE_URI],
            restRingtoneUri = preferences[REST_RINGTONE_URI],
            finishRingtoneUri = preferences[FINISH_RINGTONE_URI],
            darkMode = preferences[DARK_MODE] ?: 0,
            fontSizeScale = preferences[FONT_SIZE_SCALE] ?: 1.0f,
            useFullScreenAlarm = preferences[USE_FULL_SCREEN_ALARM] ?: false,
        )
    }

    suspend fun save(value: AppSettings) {
        context.dataStore.edit { preferences ->
            preferences[CALENDAR_SYNC_ENABLED] = value.calendarSyncEnabled
            preferences[VIBRATION_ENABLED] = value.vibrationEnabled
            preferences[REST_MINUTES] = value.storedRestMinutes
            preferences[ALARM_INTERVAL_MINUTES] = value.storedAlarmIntervalMinutes
            preferences[DEFAULT_TOTAL_MINUTES] = value.defaultTotalMinutes
            preferences[SOUND_ENABLED] = value.soundEnabled
            preferences[FOCUS_VIBRATION_PATTERN_ID] = value.focusVibrationPatternId
            preferences[REST_VIBRATION_PATTERN_ID] = value.restVibrationPatternId
            preferences[FINISH_VIBRATION_PATTERN_ID] = value.finishVibrationPatternId
            preferences[FOCUS_SOUND_ID] = value.focusSoundId
            preferences[REST_SOUND_ID] = value.restSoundId
            preferences[FINISH_SOUND_ID] = value.finishSoundId
            if (value.focusRingtoneUri == null) preferences.remove(FOCUS_RINGTONE_URI) else preferences[FOCUS_RINGTONE_URI] = value.focusRingtoneUri
            if (value.restRingtoneUri == null) preferences.remove(REST_RINGTONE_URI) else preferences[REST_RINGTONE_URI] = value.restRingtoneUri
            if (value.finishRingtoneUri == null) preferences.remove(FINISH_RINGTONE_URI) else preferences[FINISH_RINGTONE_URI] = value.finishRingtoneUri
            preferences[DARK_MODE] = value.darkMode
            preferences[FONT_SIZE_SCALE] = value.fontSizeScale
            preferences[USE_FULL_SCREEN_ALARM] = value.useFullScreenAlarm
        }
    }

    suspend fun setFocusRingtoneUri(uri: String?) {
        context.dataStore.edit { preferences ->
            if (uri == null) preferences.remove(FOCUS_RINGTONE_URI)
            else preferences[FOCUS_RINGTONE_URI] = uri
        }
    }

    suspend fun setRestRingtoneUri(uri: String?) {
        context.dataStore.edit { preferences ->
            if (uri == null) preferences.remove(REST_RINGTONE_URI)
            else preferences[REST_RINGTONE_URI] = uri
        }
    }

    suspend fun setFinishRingtoneUri(uri: String?) {
        context.dataStore.edit { preferences ->
            if (uri == null) preferences.remove(FINISH_RINGTONE_URI)
            else preferences[FINISH_RINGTONE_URI] = uri
        }
    }

    suspend fun setDarkMode(mode: Int) {
        context.dataStore.edit { preferences ->
            preferences[DARK_MODE] = mode
        }
    }

    suspend fun setFontSizeScale(scale: Float) {
        context.dataStore.edit { preferences ->
            preferences[FONT_SIZE_SCALE] = scale
        }
    }

}
