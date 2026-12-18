package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.StudyThemes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.studySettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "study_tracker_settings"
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val INITIALIZED = booleanPreferencesKey("initialized")
        val DAILY_GOAL_MIN = intPreferencesKey("daily_goal_min")
        val THEME_ID = stringPreferencesKey("theme_id")
        val ACTIVE_SUBJECT_ID = stringPreferencesKey("active_subject_id")
        val IS_SAMPLE = booleanPreferencesKey("is_sample")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val BREAK_SOUND = stringPreferencesKey("break_sound")
        val GOAL_SOUND = stringPreferencesKey("goal_sound")
        val TASK_SOUND = stringPreferencesKey("task_sound")
        val BREAK_REMINDER_ENABLED = booleanPreferencesKey("break_reminder_enabled")
        val BREAK_INTERVAL_MIN = intPreferencesKey("break_interval_min")
        val BREAK_DURATION_MIN = intPreferencesKey("break_duration_min")
        val BREAK_INTERVAL_PRESETS = stringPreferencesKey("break_interval_presets")
        val BREAK_DURATION_PRESETS = stringPreferencesKey("break_duration_presets")
        val TEMPLE_BELL_APPLIED = booleanPreferencesKey("temple_bell_default_applied")
    }

    val settingsFlow: Flow<AppSettings> = context.studySettingsDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_ID] ?: "midnight_blue"
        val validTheme = if (StudyThemes.ALL.any { it.id == rawTheme }) rawTheme else "midnight_blue"
        val intervalPresets = parsePresets(
            prefs[Keys.BREAK_INTERVAL_PRESETS],
            listOf(20, 30, 45, 60)
        )
        val durationPresets = parsePresets(
            prefs[Keys.BREAK_DURATION_PRESETS],
            listOf(5, 10, 15)
        )
        AppSettings(
            dailyGoalMin = (prefs[Keys.DAILY_GOAL_MIN] ?: 240).coerceAtLeast(5),
            themeId = validTheme,
            activeSubjectId = prefs[Keys.ACTIVE_SUBJECT_ID] ?: "subj_math",
            isSample = prefs[Keys.IS_SAMPLE] ?: false,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            breakSound = prefs[Keys.BREAK_SOUND] ?: "temple_bell",
            goalSound = prefs[Keys.GOAL_SOUND] ?: "ascending",
            taskSound = prefs[Keys.TASK_SOUND] ?: "gentle_bell",
            breakReminderEnabled = prefs[Keys.BREAK_REMINDER_ENABLED] ?: true,
            breakIntervalMin = (prefs[Keys.BREAK_INTERVAL_MIN] ?: 60).coerceIn(1, 300),
            breakDurationMin = (prefs[Keys.BREAK_DURATION_MIN] ?: 5).coerceIn(1, 300),
            breakIntervalPresets = intervalPresets,
            breakDurationPresets = durationPresets,
            templeBellDefaultApplied = prefs[Keys.TEMPLE_BELL_APPLIED] ?: true
        )
    }

    suspend fun isInitialized(): Boolean =
        context.studySettingsDataStore.data.first()[Keys.INITIALIZED] ?: false

    suspend fun getCurrentSettings(): AppSettings = settingsFlow.first()

    suspend fun updateSettings(settings: AppSettings) {
        context.studySettingsDataStore.edit { prefs ->
            prefs[Keys.INITIALIZED] = true
            prefs[Keys.DAILY_GOAL_MIN] = settings.dailyGoalMin.coerceAtLeast(5)
            prefs[Keys.THEME_ID] = if (StudyThemes.ALL.any { it.id == settings.themeId }) {
                settings.themeId
            } else {
                "midnight_blue"
            }
            prefs[Keys.ACTIVE_SUBJECT_ID] = settings.activeSubjectId
            prefs[Keys.IS_SAMPLE] = settings.isSample
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.KEEP_SCREEN_AWAKE] = settings.keepScreenAwake
            prefs[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
            prefs[Keys.BREAK_SOUND] = settings.breakSound
            prefs[Keys.GOAL_SOUND] = settings.goalSound
            prefs[Keys.TASK_SOUND] = settings.taskSound
            prefs[Keys.BREAK_REMINDER_ENABLED] = settings.breakReminderEnabled
            prefs[Keys.BREAK_INTERVAL_MIN] = settings.breakIntervalMin.coerceIn(1, 300)
            prefs[Keys.BREAK_DURATION_MIN] = settings.breakDurationMin.coerceIn(1, 300)
            prefs[Keys.BREAK_INTERVAL_PRESETS] = serializePresets(settings.breakIntervalPresets)
            prefs[Keys.BREAK_DURATION_PRESETS] = serializePresets(settings.breakDurationPresets)
            prefs[Keys.TEMPLE_BELL_APPLIED] = settings.templeBellDefaultApplied
        }
    }

    suspend fun edit(transform: (AppSettings) -> AppSettings) {
        val current = getCurrentSettings()
        updateSettings(transform(current))
    }

    private fun parsePresets(raw: String?, fallback: List<Int>): List<Int> {
        if (raw.isNullOrBlank()) return fallback
        val parsed = raw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..300 }
            .distinct()
            .sorted()
            .take(StudyConstants.MAX_BREAK_SNIPPETS)
        return parsed.ifEmpty { fallback }
    }

    private fun serializePresets(list: List<Int>): String =
        list.filter { it in 1..300 }
            .distinct()
            .sorted()
            .take(StudyConstants.MAX_BREAK_SNIPPETS)
            .joinToString(",")
}
