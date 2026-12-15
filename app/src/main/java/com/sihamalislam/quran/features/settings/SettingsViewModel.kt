package com.sihamalislam.quran.features.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sihamalislam.quran.core.data.preferences.ReadingPreferencesRepository
import com.sihamalislam.quran.core.domain.model.AppLanguage
import com.sihamalislam.quran.core.domain.model.ReadingFontSizePreset
import com.sihamalislam.quran.core.domain.model.ReadingPreferences
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import com.sihamalislam.quran.features.audio.data.AudioPreferences
import com.sihamalislam.quran.features.audio.data.AudioPreferencesRepository
import com.sihamalislam.quran.features.audio.player.QuranAudioController
import com.sihamalislam.quran.features.memorization.notification.MemorizationReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val appContext: Context,
    private val preferencesRepository: ReadingPreferencesRepository,
    audioPreferencesRepository: AudioPreferencesRepository,
    private val audioController: QuranAudioController
) : ViewModel() {

    val preferences: StateFlow<ReadingPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ReadingPreferences()
        )

    val audioPreferences: StateFlow<AudioPreferences> = audioPreferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AudioPreferences()
        )

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setAppLanguage(language)
        }
    }

    fun setThemeMode(mode: ReadingThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setFontSizePreset(preset: ReadingFontSizePreset) {
        viewModelScope.launch {
            preferencesRepository.setFontSizePreset(preset)
        }
    }

    fun selectReciter(reciterId: String) {
        audioController.selectReciter(reciterId)
    }

    fun setTapToPlayAyahEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setTapToPlayAyahEnabled(enabled)
        }
    }

    fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            val safeHour = hour.coerceIn(0, 23)
            val safeMinute = minute.coerceIn(0, 59)
            preferencesRepository.setMemorizationReminder(enabled, safeHour, safeMinute)
            MemorizationReminderScheduler.updateSchedule(
                context = appContext,
                enabled = enabled,
                hour = safeHour,
                minute = safeMinute
            )
        }
    }

    class Factory(
        private val appContext: Context,
        private val preferencesRepository: ReadingPreferencesRepository,
        private val audioPreferencesRepository: AudioPreferencesRepository,
        private val audioController: QuranAudioController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                appContext = appContext.applicationContext,
                preferencesRepository = preferencesRepository,
                audioPreferencesRepository = audioPreferencesRepository,
                audioController = audioController
            ) as T
        }
    }
}
