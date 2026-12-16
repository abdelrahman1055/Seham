package com.sihamalislam.quran.features.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sihamalislam.quran.core.data.preferences.ReadingPreferencesRepository
import com.sihamalislam.quran.core.data.repository.QuranRepository
import com.sihamalislam.quran.core.data.tafsir.TafsirLookupResult
import com.sihamalislam.quran.core.data.tafsir.TafsirRepository
import com.sihamalislam.quran.core.domain.model.Ayah
import com.sihamalislam.quran.core.domain.model.AyahHighlight
import com.sihamalislam.quran.core.domain.model.AyahNote
import com.sihamalislam.quran.core.domain.model.Bookmark
import com.sihamalislam.quran.core.domain.model.HighlightColor
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.ReadingDisplayMode
import com.sihamalislam.quran.core.domain.model.ReadingFontSizePreset
import com.sihamalislam.quran.core.domain.model.ReadingPreferences
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import com.sihamalislam.quran.core.domain.model.Surah
import com.sihamalislam.quran.features.audio.player.AudioPlaybackState
import com.sihamalislam.quran.features.audio.player.QuranAudioController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AyahTafsirState {
    data object Idle : AyahTafsirState
    data object Loading : AyahTafsirState
    data class Available(val text: String) : AyahTafsirState
    data object NotFound : AyahTafsirState
    data class Error(val message: String) : AyahTafsirState
}

data class ReaderUiState(
    val integrityState: QuranIntegrityState = QuranIntegrityState.Loading,
    val currentSurahNumber: Int = 1,
    val targetAyahNumber: Int = 1,
    val surahs: List<Surah> = emptyList(),
    val currentSurah: Surah? = null,
    val ayahs: List<Ayah> = emptyList(),
    val bookmarksForSurah: Set<Int> = emptySet(),
    val notesForSurah: Map<Int, AyahNote> = emptyMap(),
    val highlightsForSurah: Map<Int, AyahHighlight> = emptyMap(),
    val preferences: ReadingPreferences = ReadingPreferences(),
    val selectedAyah: Ayah? = null,
    val tafsirState: AyahTafsirState = AyahTafsirState.Idle,
    val audioPlayback: AudioPlaybackState = AudioPlaybackState(),
    val isFullscreen: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ModernReaderViewModel(
    initialSurahNumber: Int,
    initialAyahNumber: Int,
    private val quranRepository: QuranRepository,
    private val preferencesRepository: ReadingPreferencesRepository,
    private val audioController: QuranAudioController,
    private val tafsirRepository: TafsirRepository
) : ViewModel() {

    private val currentSurahFlow = MutableStateFlow(initialSurahNumber.coerceIn(1, 114))
    private val targetAyahFlow = MutableStateFlow(initialAyahNumber.coerceAtLeast(1))
    private val selectedAyahNumberFlow = MutableStateFlow<Int?>(null)
    private val tafsirStateFlow = MutableStateFlow<AyahTafsirState>(AyahTafsirState.Idle)
    private val isFullscreenFlow = MutableStateFlow(false)
    private var tafsirLoadJob: Job? = null

    private val ayahsFlow = currentSurahFlow.flatMapLatest { surah ->
        quranRepository.observeAyahsForSurah(surah)
    }

    private val bookmarksFlow = currentSurahFlow.flatMapLatest { surah ->
        quranRepository.observeBookmarksForSurah(surah)
    }

    private val notesFlow = currentSurahFlow.flatMapLatest { surah ->
        quranRepository.observeNotesForSurah(surah)
    }

    private val highlightsFlow = currentSurahFlow.flatMapLatest { surah ->
        quranRepository.observeHighlightsForSurah(surah)
    }

    val uiState: StateFlow<ReaderUiState> = combine(
        quranRepository.integrityState,
        currentSurahFlow,
        targetAyahFlow,
        quranRepository.observeSurahs(),
        ayahsFlow,
        bookmarksFlow,
        notesFlow,
        highlightsFlow,
        preferencesRepository.preferences,
        selectedAyahNumberFlow,
        tafsirStateFlow,
        audioController.state,
        isFullscreenFlow
    ) { values ->
        val integrity = values[0] as QuranIntegrityState
        val surahNum = values[1] as Int
        val targetAyah = values[2] as Int
        @Suppress("UNCHECKED_CAST")
        val surahs = values[3] as List<Surah>
        @Suppress("UNCHECKED_CAST")
        val ayahs = values[4] as List<Ayah>
        @Suppress("UNCHECKED_CAST")
        val bookmarks = values[5] as List<Bookmark>
        @Suppress("UNCHECKED_CAST")
        val notes = values[6] as Map<Int, AyahNote>
        @Suppress("UNCHECKED_CAST")
        val highlights = values[7] as Map<Int, AyahHighlight>
        val prefs = values[8] as ReadingPreferences
        val selectedNum = values[9] as Int?
        val tafsirState = values[10] as AyahTafsirState
        val audioState = values[11] as AudioPlaybackState
        val fullscreen = values[12] as Boolean

        ReaderUiState(
            integrityState = integrity,
            currentSurahNumber = surahNum,
            targetAyahNumber = targetAyah,
            surahs = surahs,
            currentSurah = surahs.firstOrNull { it.number == surahNum },
            ayahs = ayahs,
            bookmarksForSurah = bookmarks.map { it.ayahNumber }.toSet(),
            notesForSurah = notes,
            highlightsForSurah = highlights,
            preferences = prefs,
            selectedAyah = selectedNum?.let { num -> ayahs.firstOrNull { it.ayahNumber == num } },
            tafsirState = tafsirState,
            audioPlayback = audioState,
            isFullscreen = fullscreen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReaderUiState(
            currentSurahNumber = initialSurahNumber.coerceIn(1, 114),
            targetAyahNumber = initialAyahNumber.coerceAtLeast(1)
        )
    )

    init {
        viewModelScope.launch {
            if (quranRepository.integrityState.value !is QuranIntegrityState.Verified) {
                quranRepository.initializeAndVerify()
            }
        }
    }

    fun retryIntegrityCheck() {
        viewModelScope.launch {
            quranRepository.initializeAndVerify(forceFullReverify = true)
        }
    }

    fun openSurah(surahNumber: Int, ayahNumber: Int = 1) {
        val clamped = surahNumber.coerceIn(1, 114)
        dismissAyahSheet()
        targetAyahFlow.value = ayahNumber.coerceAtLeast(1)
        currentSurahFlow.value = clamped
    }

    fun onAyahTapped(ayah: Ayah) {
        val snapshot = uiState.value
        if (!snapshot.preferences.tapToPlayAyahEnabled) {
            if (snapshot.selectedAyah?.ayahNumber == ayah.ayahNumber) {
                dismissAyahSheet()
            } else {
                openAyahSheet(ayah)
            }
            return
        }

        val playback = snapshot.audioPlayback
        val isPlayingThisAyah = playback.hasReaderSession &&
            playback.readerActiveSurahNumber == ayah.surahNumber &&
            playback.readerActiveAyahNumber == ayah.ayahNumber &&
            (playback.isPlaying || playback.isBuffering)

        val isPausedOnThisAyah = playback.hasReaderSession &&
            playback.readerPausedSurahNumber == ayah.surahNumber &&
            playback.readerPausedAyahNumber == ayah.ayahNumber &&
            !playback.isPlaying &&
            !playback.isBuffering

        when {
            isPlayingThisAyah -> audioController.pauseReaderPlayback()
            isPausedOnThisAyah -> audioController.resumeReaderPlayback()
            else -> viewModelScope.launch {
                val surah = snapshot.currentSurah
                    ?.takeIf { it.number == ayah.surahNumber }
                    ?: quranRepository.getSurah(ayah.surahNumber)
                    ?: return@launch
                audioController.playReaderSurahFromAyah(surah, ayah.ayahNumber)
            }
        }
    }

    fun onTopPlayClicked() {
        val snapshot = uiState.value
        val playback = snapshot.audioPlayback
        val surahNumber = snapshot.currentSurahNumber

        val isPlayingThisSurah = playback.hasReaderSession &&
            playback.readerActiveSurahNumber == surahNumber &&
            (playback.isPlaying || playback.isBuffering)

        val isPausedInThisSurah = playback.readerPausedSurahNumber == surahNumber &&
            playback.readerPausedAyahNumber != null &&
            !playback.isPlaying &&
            !playback.isBuffering

        when {
            isPlayingThisSurah -> audioController.pauseReaderPlayback()
            isPausedInThisSurah -> audioController.resumeReaderPlayback()
            else -> viewModelScope.launch {
                val surah = snapshot.currentSurah
                    ?.takeIf { it.number == surahNumber }
                    ?: quranRepository.getSurah(surahNumber)
                    ?: return@launch
                audioController.playReaderSurahFromAyah(surah, 1)
            }
        }
    }

    fun onAyahLongPressed(ayah: Ayah) {
        openAyahSheet(ayah)
    }

    fun openAyahSheet(ayah: Ayah) {
        selectedAyahNumberFlow.value = ayah.ayahNumber
        loadTafsirFor(ayah)
    }

    fun retryLoadTafsir() {
        val activeAyah = uiState.value.selectedAyah ?: return
        loadTafsirFor(activeAyah)
    }

    private fun loadTafsirFor(ayah: Ayah) {
        tafsirLoadJob?.cancel()
        tafsirStateFlow.value = AyahTafsirState.Loading
        tafsirLoadJob = viewModelScope.launch {
            val result = tafsirRepository.getTafsir(ayah.surahNumber, ayah.ayahNumber)
            if (selectedAyahNumberFlow.value == ayah.ayahNumber &&
                currentSurahFlow.value == ayah.surahNumber
            ) {
                tafsirStateFlow.value = when (result) {
                    is TafsirLookupResult.Found -> AyahTafsirState.Available(result.text)
                    TafsirLookupResult.NotFound -> AyahTafsirState.NotFound
                    is TafsirLookupResult.Error -> AyahTafsirState.Error(result.message)
                }
            }
        }
    }

    fun dismissAyahSheet() {
        tafsirLoadJob?.cancel()
        selectedAyahNumberFlow.value = null
        tafsirStateFlow.value = AyahTafsirState.Idle
    }

    fun playAyahFromSheet(ayah: Ayah) {
        viewModelScope.launch {
            val surah = uiState.value.currentSurah
                ?.takeIf { it.number == ayah.surahNumber }
                ?: quranRepository.getSurah(ayah.surahNumber)
                ?: return@launch
            audioController.playReaderSurahFromAyah(surah, ayah.ayahNumber)
        }
    }

    fun toggleReaderPlayPause() = audioController.toggleReaderSingleAyahPlayPause()
    fun playNextReaderAyah() = audioController.playNextReaderAyah()
    fun playPreviousReaderAyah() = audioController.playPreviousReaderAyah()
    fun toggleReaderRepeat() = audioController.toggleReaderSingleAyahRepeat()
    fun setPlaybackSpeed(speed: Float) = audioController.setPlaybackSpeed(speed)
    fun dismissReaderPlayer() = audioController.dismissReaderPlayback()
    fun clearAudioError() = audioController.clearErrorMessage()

    fun retryReaderPlayback() {
        val playback = uiState.value.audioPlayback
        val surahNum = playback.readerActiveSurahNumber
            ?: playback.readerPausedSurahNumber
            ?: playback.currentSurahNumber
        val ayahNum = playback.readerActiveAyahNumber
            ?: playback.readerPausedAyahNumber
            ?: playback.currentAyahNumber
        viewModelScope.launch {
            val surah = quranRepository.getSurah(surahNum) ?: return@launch
            audioController.playReaderSurahFromAyah(surah, ayahNum)
        }
    }

    fun saveCurrentPosition(surahNumber: Int, ayahNumber: Int, scrollOffset: Int = 0) {
        viewModelScope.launch(NonCancellable) {
            preferencesRepository.saveReadingPosition(surahNumber, ayahNumber, scrollOffset)
        }
    }

    fun toggleBookmark(ayah: Ayah) {
        val surahName = uiState.value.currentSurah?.nameArabic ?: ayah.surahNumber.toString()
        viewModelScope.launch {
            quranRepository.toggleBookmark(ayah.surahNumber, ayah.ayahNumber, surahName)
        }
    }

    fun setHighlight(ayah: Ayah, color: HighlightColor?) {
        viewModelScope.launch {
            quranRepository.setHighlight(ayah.surahNumber, ayah.ayahNumber, color)
        }
    }

    fun saveNote(ayah: Ayah, noteText: String) {
        viewModelScope.launch {
            quranRepository.saveNote(ayah.surahNumber, ayah.ayahNumber, noteText)
        }
    }

    fun setFontSizeSp(sizeSp: Float) {
        viewModelScope.launch {
            preferencesRepository.setFontSizeSp(sizeSp)
        }
    }

    fun setFontSizePreset(preset: ReadingFontSizePreset) {
        viewModelScope.launch {
            preferencesRepository.setFontSizePreset(preset)
        }
    }

    fun setLineSpacing(multiplier: Float) {
        viewModelScope.launch {
            preferencesRepository.setLineSpacingMultiplier(multiplier)
        }
    }

    fun setThemeMode(mode: ReadingThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setKeepScreenOn(enabled)
        }
    }

    fun setDisplayMode(mode: ReadingDisplayMode) {
        viewModelScope.launch {
            preferencesRepository.setDisplayMode(mode)
        }
    }

    fun toggleFullscreen() {
        isFullscreenFlow.value = !isFullscreenFlow.value
    }

    class Factory(
        private val initialSurahNumber: Int,
        private val initialAyahNumber: Int,
        private val quranRepository: QuranRepository,
        private val preferencesRepository: ReadingPreferencesRepository,
        private val audioController: QuranAudioController,
        private val tafsirRepository: TafsirRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ModernReaderViewModel(
                initialSurahNumber = initialSurahNumber,
                initialAyahNumber = initialAyahNumber,
                quranRepository = quranRepository,
                preferencesRepository = preferencesRepository,
                audioController = audioController,
                tafsirRepository = tafsirRepository
            ) as T
        }
    }
}
