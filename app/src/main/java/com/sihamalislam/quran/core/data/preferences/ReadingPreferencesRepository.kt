package com.sihamalislam.quran.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sihamalislam.quran.core.domain.model.ReadingDisplayMode
import com.sihamalislam.quran.core.domain.model.ReadingPosition
import com.sihamalislam.quran.core.domain.model.ReadingPreferences
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.readingPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "siham_reading_preferences"
)

class ReadingPreferencesRepository(private val context: Context) {

    private object Keys {
        val LAST_SURAH = intPreferencesKey("last_surah")
        val LAST_AYAH = intPreferencesKey("last_ayah")
        val LAST_SCROLL_OFFSET = intPreferencesKey("last_scroll_offset")
        val LAST_UPDATED = longPreferencesKey("last_updated")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_SPACING = floatPreferencesKey("line_spacing")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DISPLAY_MODE = stringPreferencesKey("display_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val WIRD_TARGET_PAGES = intPreferencesKey("wird_target_pages")
        val WIRD_COMPLETED_PAGES = intPreferencesKey("wird_completed_pages")
        val MEMORIZED_SURAHS = intPreferencesKey("memorized_surahs_count")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val MEM_REMINDER_ENABLED = booleanPreferencesKey("mem_reminder_enabled")
        val MEM_REMINDER_HOUR = intPreferencesKey("mem_reminder_hour")
        val MEM_REMINDER_MINUTE = intPreferencesKey("mem_reminder_minute")
    }

    val preferences: Flow<ReadingPreferences> = context.readingPrefsDataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE]
        val displayName = prefs[Keys.DISPLAY_MODE]
        val langName = prefs[Keys.APP_LANGUAGE]
        ReadingPreferences(
            position = ReadingPosition(
                surahNumber = (prefs[Keys.LAST_SURAH] ?: 1).coerceIn(1, 114),
                ayahNumber = (prefs[Keys.LAST_AYAH] ?: 1).coerceAtLeast(1),
                scrollOffset = (prefs[Keys.LAST_SCROLL_OFFSET] ?: 0).coerceAtLeast(0),
                updatedAtMillis = prefs[Keys.LAST_UPDATED] ?: 0L
            ),
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 26f).coerceIn(18f, 42f),
            lineSpacingMultiplier = (prefs[Keys.LINE_SPACING] ?: 1.9f).coerceIn(1.4f, 2.6f),
            themeMode = ReadingThemeMode.entries.firstOrNull { it.name == themeName }
                ?: ReadingThemeMode.SYSTEM,
            displayMode = ReadingDisplayMode.entries.firstOrNull { it.name == displayName }
                ?: ReadingDisplayMode.MODERN,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            dailyWirdTargetPages = (prefs[Keys.WIRD_TARGET_PAGES] ?: 4).coerceAtLeast(1),
            dailyWirdCompletedPages = (prefs[Keys.WIRD_COMPLETED_PAGES] ?: 0).coerceAtLeast(0),
            memorizedSurahsCount = (prefs[Keys.MEMORIZED_SURAHS] ?: 0).coerceIn(0, 114),
            appLanguage = com.sihamalislam.quran.core.domain.model.AppLanguage.entries
                .firstOrNull { it.name == langName }
                ?: com.sihamalislam.quran.core.domain.model.AppLanguage.ARABIC_EG,
            memorizationReminderEnabled = prefs[Keys.MEM_REMINDER_ENABLED] ?: false,
            memorizationReminderHour = (prefs[Keys.MEM_REMINDER_HOUR] ?: 20).coerceIn(0, 23),
            memorizationReminderMinute = (prefs[Keys.MEM_REMINDER_MINUTE] ?: 0).coerceIn(0, 59)
        )
    }

    suspend fun saveReadingPosition(surahNumber: Int, ayahNumber: Int, scrollOffset: Int = 0) {
        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.LAST_SURAH] = surahNumber.coerceIn(1, 114)
            prefs[Keys.LAST_AYAH] = ayahNumber.coerceAtLeast(1)
            prefs[Keys.LAST_SCROLL_OFFSET] = scrollOffset.coerceAtLeast(0)
            prefs[Keys.LAST_UPDATED] = System.currentTimeMillis()
        }
    }

    suspend fun setFontSizeSp(sizeSp: Float) {
        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(18f, 42f)
        }
    }

    suspend fun setLineSpacingMultiplier(multiplier: Float) {
        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.LINE_SPACING] = multiplier.coerceIn(1.4f, 2.6f)
        }
    }

    suspend fun setThemeMode(mode: ReadingThemeMode) {
        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setDisplayMode(mode: ReadingDisplayMode) {
        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_MODE] = mode.name
        }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.KEEP_SCREEN_ON] = enabled
        }
    }

    suspend fun setAppLanguage(language: com.sihamalislam.quran.core.domain.model.AppLanguage) {
        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.name
        }
    }

    suspend fun setMemorizationReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.MEM_REMINDER_ENABLED] = enabled
            prefs[Keys.MEM_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.MEM_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun incrementDailyWirdPage() {
        context.readingPrefsDataStore.edit { prefs ->
            val current = prefs[Keys.WIRD_COMPLETED_PAGES] ?: 0
            val target = prefs[Keys.WIRD_TARGET_PAGES] ?: 4
            prefs[Keys.WIRD_COMPLETED_PAGES] = (current + 1).coerceAtMost(target)
        }
    }

    suspend fun resetDailyWird() {
        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.WIRD_COMPLETED_PAGES] = 0
        }
    }
}
