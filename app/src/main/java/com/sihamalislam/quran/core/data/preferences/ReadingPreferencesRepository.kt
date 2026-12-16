package com.sihamalislam.quran.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sihamalislam.quran.core.domain.model.AppLanguage
import com.sihamalislam.quran.core.domain.model.DailyWirdHistoryEntry
import com.sihamalislam.quran.core.domain.model.ReadingDisplayMode
import com.sihamalislam.quran.core.domain.model.ReadingFontSizePreset
import com.sihamalislam.quran.core.domain.model.ReadingPosition
import com.sihamalislam.quran.core.domain.model.ReadingPreferences
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import com.sihamalislam.quran.core.domain.model.RecentReadingPosition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.readingPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "siham_reading_preferences"
)

class ReadingPreferencesRepository(
    private val context: Context,
    private val todayEpochDayProvider: () -> Long = { LocalDate.now().toEpochDay() }
) {

    private object Keys {
        val LAST_SURAH = intPreferencesKey("last_surah")
        val LAST_AYAH = intPreferencesKey("last_ayah")
        val LAST_SCROLL_OFFSET = intPreferencesKey("last_scroll_offset")
        val LAST_UPDATED = longPreferencesKey("last_updated")
        val RECENT_POSITIONS = stringPreferencesKey("recent_positions")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_SPACING = floatPreferencesKey("line_spacing")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DISPLAY_MODE = stringPreferencesKey("display_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val WIRD_TARGET_PAGES = intPreferencesKey("wird_target_pages")
        val WIRD_COMPLETED_PAGES = intPreferencesKey("wird_completed_pages")
        val LAST_WIRD_EPOCH_DAY = longPreferencesKey("last_wird_epoch_day")
        val WIRD_HISTORY = stringPreferencesKey("wird_history")
        val MEMORIZED_SURAHS = intPreferencesKey("memorized_surahs_count")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val MEM_REMINDER_ENABLED = booleanPreferencesKey("mem_reminder_enabled")
        val MEM_REMINDER_HOUR = intPreferencesKey("mem_reminder_hour")
        val MEM_REMINDER_MINUTE = intPreferencesKey("mem_reminder_minute")
        val TAP_TO_PLAY_AYAH = booleanPreferencesKey("tap_to_play_ayah")
    }

    val preferences: Flow<ReadingPreferences> = context.readingPrefsDataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE]
        val displayName = prefs[Keys.DISPLAY_MODE]
        val langName = prefs[Keys.APP_LANGUAGE]
        val today = todayEpochDayProvider()
        val storedDay = prefs[Keys.LAST_WIRD_EPOCH_DAY] ?: 0L
        val rawCompleted = (prefs[Keys.WIRD_COMPLETED_PAGES] ?: 0).coerceAtLeast(0)
        val rawTarget = (prefs[Keys.WIRD_TARGET_PAGES] ?: 4).coerceAtLeast(1)
        val existingHistory = decodeWirdHistory(prefs[Keys.WIRD_HISTORY])

        val isNewDay = storedDay > 0L && storedDay != today
        val effectiveCompleted = if (isNewDay) 0 else rawCompleted
        val effectiveHistory = if (isNewDay && rawCompleted > 0) {
            mergeWirdHistory(
                existing = existingHistory,
                entry = DailyWirdHistoryEntry(
                    dateEpochDay = storedDay,
                    completedPages = rawCompleted,
                    targetPages = rawTarget
                )
            )
        } else {
            existingHistory
        }

        ReadingPreferences(
            position = ReadingPosition(
                surahNumber = (prefs[Keys.LAST_SURAH] ?: 1).coerceIn(1, 114),
                ayahNumber = (prefs[Keys.LAST_AYAH] ?: 1).coerceAtLeast(1),
                scrollOffset = (prefs[Keys.LAST_SCROLL_OFFSET] ?: 0).coerceAtLeast(0),
                updatedAtMillis = prefs[Keys.LAST_UPDATED] ?: 0L
            ),
            recentPositions = decodeRecentPositions(prefs[Keys.RECENT_POSITIONS]),
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: ReadingFontSizePreset.MEDIUM.sizeSp)
                .coerceIn(18f, 42f),
            lineSpacingMultiplier = (prefs[Keys.LINE_SPACING] ?: 1.9f).coerceIn(1.4f, 2.6f),
            themeMode = ReadingThemeMode.entries.firstOrNull { it.name == themeName }
                ?: ReadingThemeMode.SYSTEM,
            displayMode = ReadingDisplayMode.entries.firstOrNull { it.name == displayName }
                ?: ReadingDisplayMode.MODERN,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            dailyWirdTargetPages = rawTarget,
            dailyWirdCompletedPages = effectiveCompleted,
            lastWirdEpochDay = if (isNewDay || storedDay == 0L) today else storedDay,
            wirdHistory = effectiveHistory,
            memorizedSurahsCount = (prefs[Keys.MEMORIZED_SURAHS] ?: 0).coerceIn(0, 114),
            appLanguage = AppLanguage.entries
                .firstOrNull { it.name == langName }
                ?: AppLanguage.ARABIC_EG,
            memorizationReminderEnabled = prefs[Keys.MEM_REMINDER_ENABLED] ?: false,
            memorizationReminderHour = (prefs[Keys.MEM_REMINDER_HOUR] ?: 20).coerceIn(0, 23),
            memorizationReminderMinute = (prefs[Keys.MEM_REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            tapToPlayAyahEnabled = prefs[Keys.TAP_TO_PLAY_AYAH] ?: true
        )
    }

    suspend fun saveReadingPosition(
        surahNumber: Int,
        ayahNumber: Int,
        scrollOffset: Int = 0,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val safeAyah = ayahNumber.coerceAtLeast(1)
        val safeOffset = scrollOffset.coerceAtLeast(0)
        val safeTimestamp = timestampMillis.coerceAtLeast(1L)

        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.LAST_SURAH] = safeSurah
            prefs[Keys.LAST_AYAH] = safeAyah
            prefs[Keys.LAST_SCROLL_OFFSET] = safeOffset
            prefs[Keys.LAST_UPDATED] = safeTimestamp

            val existing = decodeRecentPositions(prefs[Keys.RECENT_POSITIONS])
            val updatedRecent = buildList {
                add(
                    RecentReadingPosition(
                        surahNumber = safeSurah,
                        ayahNumber = safeAyah,
                        updatedAtMillis = safeTimestamp
                    )
                )
                for (item in existing) {
                    if (item.surahNumber != safeSurah && size < MAX_RECENT_POSITIONS) {
                        add(item)
                    }
                }
            }
            prefs[Keys.RECENT_POSITIONS] = encodeRecentPositions(updatedRecent)
        }
    }

    suspend fun clearReadingPositions() {
        context.readingPrefsDataStore.edit { prefs ->
            prefs.remove(Keys.LAST_SURAH)
            prefs.remove(Keys.LAST_AYAH)
            prefs.remove(Keys.LAST_SCROLL_OFFSET)
            prefs.remove(Keys.LAST_UPDATED)
            prefs.remove(Keys.RECENT_POSITIONS)
        }
    }

    suspend fun setFontSizeSp(sizeSp: Float) {
        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(18f, 42f)
        }
    }

    suspend fun setFontSizePreset(preset: ReadingFontSizePreset) {
        setFontSizeSp(preset.sizeSp)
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

    suspend fun setAppLanguage(language: AppLanguage) {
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

    suspend fun setTapToPlayAyahEnabled(enabled: Boolean) {
        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.TAP_TO_PLAY_AYAH] = enabled
        }
    }

    /**
     * Checks local calendar day ([todayEpochDayProvider]).
     * If a new day has started since [Keys.LAST_WIRD_EPOCH_DAY], archives the previous day's
     * progress into [Keys.WIRD_HISTORY] and resets today's completed count to 0.
     * Reopening on the same local day leaves the counter untouched.
     */
    suspend fun syncDailyWirdDateIfNeeded() {
        val today = todayEpochDayProvider()
        context.readingPrefsDataStore.edit { prefs ->
            rolloverDailyWirdIfNeeded(prefs, today)
        }
    }

    suspend fun incrementDailyWirdPage() {
        val today = todayEpochDayProvider()
        context.readingPrefsDataStore.edit { prefs ->
            rolloverDailyWirdIfNeeded(prefs, today)
            val current = (prefs[Keys.WIRD_COMPLETED_PAGES] ?: 0).coerceAtLeast(0)
            val target = (prefs[Keys.WIRD_TARGET_PAGES] ?: 4).coerceAtLeast(1)
            prefs[Keys.WIRD_COMPLETED_PAGES] = (current + 1).coerceAtMost(target)
            prefs[Keys.LAST_WIRD_EPOCH_DAY] = today
        }
    }

    suspend fun setDailyWirdTargetPages(targetPages: Int) {
        val today = todayEpochDayProvider()
        val safeTarget = targetPages.coerceIn(1, 30)
        context.readingPrefsDataStore.edit { prefs ->
            rolloverDailyWirdIfNeeded(prefs, today)
            prefs[Keys.WIRD_TARGET_PAGES] = safeTarget
            val completed = (prefs[Keys.WIRD_COMPLETED_PAGES] ?: 0).coerceAtMost(safeTarget)
            prefs[Keys.WIRD_COMPLETED_PAGES] = completed
        }
    }

    suspend fun resetDailyWird() {
        val today = todayEpochDayProvider()
        context.readingPrefsDataStore.edit { prefs ->
            prefs[Keys.WIRD_COMPLETED_PAGES] = 0
            prefs[Keys.LAST_WIRD_EPOCH_DAY] = today
        }
    }

    private fun rolloverDailyWirdIfNeeded(prefs: MutablePreferences, todayEpochDay: Long) {
        val storedDay = prefs[Keys.LAST_WIRD_EPOCH_DAY] ?: 0L
        if (storedDay == todayEpochDay) return

        val currentCompleted = (prefs[Keys.WIRD_COMPLETED_PAGES] ?: 0).coerceAtLeast(0)
        val currentTarget = (prefs[Keys.WIRD_TARGET_PAGES] ?: 4).coerceAtLeast(1)

        if (storedDay == 0L) {
            // First time recording local date: keep today's count if already incremented before upgrade.
            prefs[Keys.LAST_WIRD_EPOCH_DAY] = todayEpochDay
            return
        }

        if (currentCompleted > 0) {
            val existing = decodeWirdHistory(prefs[Keys.WIRD_HISTORY])
            val updated = mergeWirdHistory(
                existing = existing,
                entry = DailyWirdHistoryEntry(
                    dateEpochDay = storedDay,
                    completedPages = currentCompleted,
                    targetPages = currentTarget
                )
            )
            prefs[Keys.WIRD_HISTORY] = encodeWirdHistory(updated)
        }
        prefs[Keys.WIRD_COMPLETED_PAGES] = 0
        prefs[Keys.LAST_WIRD_EPOCH_DAY] = todayEpochDay
    }

    companion object {
        const val MAX_RECENT_POSITIONS = 5
        const val MAX_WIRD_HISTORY_DAYS = 60

        internal fun encodeRecentPositions(list: List<RecentReadingPosition>): String =
            list.take(MAX_RECENT_POSITIONS)
                .joinToString(separator = "|") { "${it.surahNumber}:${it.ayahNumber}:${it.updatedAtMillis}" }

        internal fun decodeRecentPositions(raw: String?): List<RecentReadingPosition> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split("|")
                .mapNotNull { entry ->
                    val parts = entry.split(":")
                    if (parts.size != 3) return@mapNotNull null
                    val surah = parts[0].toIntOrNull()?.coerceIn(1, 114) ?: return@mapNotNull null
                    val ayah = parts[1].toIntOrNull()?.coerceAtLeast(1) ?: return@mapNotNull null
                    val ts = parts[2].toLongOrNull()?.coerceAtLeast(1L) ?: return@mapNotNull null
                    RecentReadingPosition(
                        surahNumber = surah,
                        ayahNumber = ayah,
                        updatedAtMillis = ts
                    )
                }
                .take(MAX_RECENT_POSITIONS)
        }

        internal fun mergeWirdHistory(
            existing: List<DailyWirdHistoryEntry>,
            entry: DailyWirdHistoryEntry
        ): List<DailyWirdHistoryEntry> {
            return (listOf(entry) + existing.filter { it.dateEpochDay != entry.dateEpochDay })
                .sortedByDescending { it.dateEpochDay }
                .take(MAX_WIRD_HISTORY_DAYS)
        }

        internal fun encodeWirdHistory(entries: List<DailyWirdHistoryEntry>): String =
            entries.take(MAX_WIRD_HISTORY_DAYS)
                .joinToString(separator = "|") { "${it.dateEpochDay}:${it.completedPages}:${it.targetPages}" }

        internal fun decodeWirdHistory(raw: String?): List<DailyWirdHistoryEntry> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split("|")
                .mapNotNull { token ->
                    val parts = token.split(":")
                    if (parts.size != 3) return@mapNotNull null
                    val epochDay = parts[0].toLongOrNull() ?: return@mapNotNull null
                    val completed = parts[1].toIntOrNull()?.coerceAtLeast(0) ?: return@mapNotNull null
                    val target = parts[2].toIntOrNull()?.coerceAtLeast(1) ?: return@mapNotNull null
                    DailyWirdHistoryEntry(
                        dateEpochDay = epochDay,
                        completedPages = completed,
                        targetPages = target
                    )
                }
                .sortedByDescending { it.dateEpochDay }
                .take(MAX_WIRD_HISTORY_DAYS)
        }
    }
}
