package com.sihamalislam.quran.features.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sihamalislam.quran.core.data.preferences.ReadingPreferencesRepository
import com.sihamalislam.quran.core.data.repository.QuranRepository
import com.sihamalislam.quran.core.domain.model.Ayah
import com.sihamalislam.quran.core.domain.model.AyahHighlight
import com.sihamalislam.quran.core.domain.model.AyahNote
import com.sihamalislam.quran.core.domain.model.Bookmark
import com.sihamalislam.quran.core.domain.model.HighlightColor
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.ReadingDisplayMode
import com.sihamalislam.quran.core.domain.model.ReadingPreferences
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import com.sihamalislam.quran.core.domain.model.Surah
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    val isFullscreen: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class ModernReaderViewModel(
    initialSurahNumber: Int,
    initialAyahNumber: Int,
    private val quranRepository: QuranRepository,
    private val preferencesRepository: ReadingPreferencesRepository
) : ViewModel() {

    private val currentSurahFlow = MutableStateFlow(initialSurahNumber.coerceIn(1, 114))
    private val targetAyahFlow = MutableStateFlow(initialAyahNumber.coerceAtLeast(1))
    private val selectedAyahNumberFlow = MutableStateFlow<Int?>(null)
    private val isFullscreenFlow = MutableStateFlow(false)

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
        val fullscreen = values[10] as Boolean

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
            preferencesRepository.saveReadingPosition(
                surahNumber = currentSurahFlow.value,
                ayahNumber = targetAyahFlow.value
            )
        }
    }

    fun retryIntegrityCheck() {
        viewModelScope.launch {
            quranRepository.initializeAndVerify()
        }
    }

    fun openSurah(surahNumber: Int, ayahNumber: Int = 1) {
        val clamped = surahNumber.coerceIn(1, 114)
        selectedAyahNumberFlow.value = null
        targetAyahFlow.value = ayahNumber.coerceAtLeast(1)
        currentSurahFlow.value = clamped
        viewModelScope.launch {
            preferencesRepository.saveReadingPosition(clamped, ayahNumber.coerceAtLeast(1))
        }
    }

    fun selectAyah(ayah: Ayah?) {
        selectedAyahNumberFlow.value = ayah?.ayahNumber
        if (ayah != null) {
            saveCurrentPosition(ayah.surahNumber, ayah.ayahNumber)
        }
    }

    fun saveCurrentPosition(surahNumber: Int, ayahNumber: Int, scrollOffset: Int = 0) {
        viewModelScope.launch {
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
        private val preferencesRepository: ReadingPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ModernReaderViewModel(
                initialSurahNumber = initialSurahNumber,
                initialAyahNumber = initialAyahNumber,
                quranRepository = quranRepository,
                preferencesRepository = preferencesRepository
            ) as T
        }
    }
}
