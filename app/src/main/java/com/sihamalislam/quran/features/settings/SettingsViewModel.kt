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
import android.net.Uri
import com.sihamalislam.quran.features.prayer.adhan.AdhanSound
import com.sihamalislam.quran.features.prayer.adhan.CustomAdhanStore
import com.sihamalislam.quran.features.prayer.data.PrayerPreferencesRepository
import com.sihamalislam.quran.features.prayer.domain.model.PrayerPreferences
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import com.sihamalislam.quran.features.prayer.notification.PrayerNotificationScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val appContext: Context,
    private val preferencesRepository: ReadingPreferencesRepository,
    audioPreferencesRepository: AudioPreferencesRepository,
    private val audioController: QuranAudioController,
    private val prayerPreferencesRepository: PrayerPreferencesRepository? = null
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

    val prayerPreferences: StateFlow<PrayerPreferences> = (
        prayerPreferencesRepository?.preferences ?: MutableStateFlow(PrayerPreferences())
        ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PrayerPreferences()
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

    /** تعديل التاريخ الهجري المعروض: -1 متأخر يوم، 0 بدون تعديل، +1 متقدم يوم. */
    fun setHijriOffset(offset: Int) {
        val repo = prayerPreferencesRepository ?: return
        viewModelScope.launch {
            repo.setHijriOffset(offset.coerceIn(-1, 1))
        }
    }

    /** تشغيل أو إيقاف الوضع الليلي التلقائي بين المغرب والفجر. */
    fun setAutoNightMode(enabled: Boolean) {
        val repo = prayerPreferencesRepository ?: return
        viewModelScope.launch {
            repo.setAutoNightMode(enabled)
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

    private var adhanPreviewPlayer: android.media.MediaPlayer? = null

    private val _adhanMessage = MutableStateFlow<String?>(null)
    val adhanMessage: StateFlow<String?> = _adhanMessage

    fun setAdhanSound(sound: AdhanSound) {
        stopAdhanPreview()
        val repo = prayerPreferencesRepository ?: return
        if (sound.isCustom && prayerPreferences.value.customAdhanFileName.isNullOrBlank()) {
            _adhanMessage.value = "اختار ملف من جهازك الأول."
            return
        }
        _adhanMessage.value = null
        viewModelScope.launch {
            repo.setAdhanSoundId(sound.id)
            runCatching { PrayerNotificationScheduler.rescheduleFromPreferences(appContext) }
        }
    }

    /** ينسخ ملف أذان اختاره المستخدم داخل مساحة التطبيق. */
    fun importCustomAdhan(uri: Uri) {
        val repo = prayerPreferencesRepository ?: return
        viewModelScope.launch {
            _adhanMessage.value = "بنسخ الملف..."
            CustomAdhanStore(appContext).import(uri)
                .onSuccess { imported ->
                    repo.setCustomAdhan(imported.fileName, imported.displayName)
                    repo.setAdhanSoundId(AdhanSound.CUSTOM.id)
                    _adhanMessage.value = "تم. الأذان بقى من جهازك: ${imported.displayName}"
                    runCatching { PrayerNotificationScheduler.rescheduleFromPreferences(appContext) }
                }
                .onFailure { error ->
                    _adhanMessage.value = error.message ?: "مش قادر أستخدم الملف ده."
                }
        }
    }

    fun clearCustomAdhan() {
        stopAdhanPreview()
        val repo = prayerPreferencesRepository ?: return
        viewModelScope.launch {
            CustomAdhanStore(appContext).deleteAll()
            repo.clearCustomAdhan()
            _adhanMessage.value = null
            runCatching { PrayerNotificationScheduler.rescheduleFromPreferences(appContext) }
        }
    }

    fun previewAdhan(sound: AdhanSound) {
        stopAdhanPreview()
        val player = when {
            sound.isCustom -> {
                val path = CustomAdhanStore.absolutePath(
                    appContext,
                    prayerPreferences.value.customAdhanFileName
                )
                if (path == null) {
                    _adhanMessage.value = "الملف اللي اخترته مش موجود، اختار واحد تاني."
                    return
                }
                runCatching {
                    android.media.MediaPlayer().apply {
                        setDataSource(path)
                        prepare()
                    }
                }.getOrNull()
            }
            sound.hasAudio -> runCatching { android.media.MediaPlayer.create(appContext, sound.rawResId) }
                .getOrNull()
            else -> null
        } ?: return
        adhanPreviewPlayer = player
        player.setOnCompletionListener { stopAdhanPreview() }
        runCatching { player.start() }
        viewModelScope.launch {
            kotlinx.coroutines.delay(20_000L)
            stopAdhanPreview()
        }
    }

    fun stopAdhanPreview() {
        runCatching {
            adhanPreviewPlayer?.let { player ->
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        adhanPreviewPlayer = null
    }

    override fun onCleared() {
        stopAdhanPreview()
        super.onCleared()
    }

    fun setPrayerNotificationsEnabled(enabled: Boolean) {
        val repo = prayerPreferencesRepository ?: return
        viewModelScope.launch {
            repo.setNotificationsEnabled(enabled)
            runCatching { PrayerNotificationScheduler.rescheduleFromPreferences(appContext) }
        }
    }

    fun setPrayerNotificationEnabled(prayer: PrayerType, enabled: Boolean) {
        val repo = prayerPreferencesRepository ?: return
        viewModelScope.launch {
            repo.setPrayerNotificationEnabled(prayer, enabled)
            runCatching { PrayerNotificationScheduler.rescheduleFromPreferences(appContext) }
        }
    }

    class Factory(
        private val appContext: Context,
        private val preferencesRepository: ReadingPreferencesRepository,
        private val audioPreferencesRepository: AudioPreferencesRepository,
        private val audioController: QuranAudioController,
        private val prayerPreferencesRepository: PrayerPreferencesRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                appContext = appContext.applicationContext,
                preferencesRepository = preferencesRepository,
                audioPreferencesRepository = audioPreferencesRepository,
                audioController = audioController,
                prayerPreferencesRepository = prayerPreferencesRepository
            ) as T
        }
    }
}
