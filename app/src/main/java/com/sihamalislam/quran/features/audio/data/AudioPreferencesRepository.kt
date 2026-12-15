package com.sihamalislam.quran.features.audio.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sihamalislam.quran.core.domain.model.RepeatModeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.audioPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "siham_audio_preferences"
)

data class AudioPreferences(
    val reciterId: String = RecitersCatalog.reciters.first().id,
    val lastSurahNumber: Int = 1,
    val lastAyahNumber: Int = 1,
    val lastPositionMs: Long = 0L,
    val lastUpdatedMillis: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RepeatModeOption = RepeatModeOption.NONE,
    val rangeStartAyah: Int = 1,
    val rangeEndAyah: Int = 7
) {
    val hasSavedListeningPosition: Boolean
        get() = lastUpdatedMillis > 0L
}

class AudioPreferencesRepository(private val context: Context) {

    private object Keys {
        val RECITER_ID = stringPreferencesKey("audio_reciter_id")
        val LAST_SURAH = intPreferencesKey("audio_last_surah")
        val LAST_AYAH = intPreferencesKey("audio_last_ayah")
        val LAST_POSITION_MS = longPreferencesKey("audio_last_position_ms")
        val LAST_UPDATED_MILLIS = longPreferencesKey("audio_last_updated_millis")
        val PLAYBACK_SPEED = floatPreferencesKey("audio_playback_speed")
        val REPEAT_MODE = stringPreferencesKey("audio_repeat_mode")
        val RANGE_START_AYAH = intPreferencesKey("audio_range_start_ayah")
        val RANGE_END_AYAH = intPreferencesKey("audio_range_end_ayah")
    }

    val preferences: Flow<AudioPreferences> = context.audioPrefsDataStore.data.map { prefs ->
        val repeatName = prefs[Keys.REPEAT_MODE]
        AudioPreferences(
            reciterId = prefs[Keys.RECITER_ID] ?: RecitersCatalog.reciters.first().id,
            lastSurahNumber = (prefs[Keys.LAST_SURAH] ?: 1).coerceIn(1, 114),
            lastAyahNumber = (prefs[Keys.LAST_AYAH] ?: 1).coerceAtLeast(1),
            lastPositionMs = (prefs[Keys.LAST_POSITION_MS] ?: 0L).coerceAtLeast(0L),
            lastUpdatedMillis = prefs[Keys.LAST_UPDATED_MILLIS] ?: 0L,
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            repeatMode = RepeatModeOption.entries.firstOrNull { it.name == repeatName }
                ?: RepeatModeOption.NONE,
            rangeStartAyah = (prefs[Keys.RANGE_START_AYAH] ?: 1).coerceAtLeast(1),
            rangeEndAyah = (prefs[Keys.RANGE_END_AYAH] ?: 7).coerceAtLeast(1)
        )
    }

    suspend fun saveReciter(reciterId: String) {
        context.audioPrefsDataStore.edit { it[Keys.RECITER_ID] = reciterId }
    }

    suspend fun saveListeningPosition(surahNumber: Int, ayahNumber: Int, positionMs: Long) {
        context.audioPrefsDataStore.edit { prefs ->
            prefs[Keys.LAST_SURAH] = surahNumber.coerceIn(1, 114)
            prefs[Keys.LAST_AYAH] = ayahNumber.coerceAtLeast(1)
            prefs[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
            prefs[Keys.LAST_UPDATED_MILLIS] = System.currentTimeMillis()
        }
    }

    suspend fun savePlaybackSpeed(speed: Float) {
        context.audioPrefsDataStore.edit {
            it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f)
        }
    }

    suspend fun saveRepeatConfig(
        mode: RepeatModeOption,
        startAyah: Int,
        endAyah: Int
    ) {
        context.audioPrefsDataStore.edit { prefs ->
            prefs[Keys.REPEAT_MODE] = mode.name
            prefs[Keys.RANGE_START_AYAH] = startAyah.coerceAtLeast(1)
            prefs[Keys.RANGE_END_AYAH] = endAyah.coerceAtLeast(startAyah.coerceAtLeast(1))
        }
    }
}
