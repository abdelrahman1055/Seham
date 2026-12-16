package com.sihamalislam.quran.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sihamalislam.quran.core.data.preferences.ReadingPreferencesRepository
import com.sihamalislam.quran.core.data.repository.QuranRepository
import com.sihamalislam.quran.core.domain.model.Bookmark
import com.sihamalislam.quran.core.domain.model.JuzInfo
import com.sihamalislam.quran.core.domain.model.MemorizationSummary
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.ReadingPreferences
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import com.sihamalislam.quran.core.domain.model.Surah
import com.sihamalislam.quran.features.memorization.data.MemorizationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeIndexTab(val arabicTitle: String) {
    SURAHS("السور"),
    JUZS("الأجزاء"),
    BOOKMARKS("العلامات")
}

data class HomeUiState(
    val integrityState: QuranIntegrityState = QuranIntegrityState.Loading,
    val surahs: List<Surah> = emptyList(),
    val juzIndex: List<JuzInfo> = emptyList(),
    val bookmarks: List<Bookmark> = emptyList(),
    val preferences: ReadingPreferences = ReadingPreferences(),
    val memorizationSummary: MemorizationSummary = MemorizationSummary(),
    val selectedTab: HomeIndexTab = HomeIndexTab.SURAHS,
    val quickFilterQuery: String = ""
) {
    val lastSurahName: String
        get() = surahs.firstOrNull { it.number == preferences.position.surahNumber }?.nameArabic
            ?: "الفاتحة"

    val filteredSurahs: List<Surah>
        get() {
            val q = quickFilterQuery.trim()
            if (q.isEmpty()) return surahs
            return surahs.filter { surah ->
                surah.nameArabic.contains(q) ||
                    surah.number.toString() == q ||
                    surah.transliteration.contains(q, ignoreCase = true)
            }
        }

    val wirdPercentage: Int
        get() {
            val target = preferences.dailyWirdTargetPages.coerceAtLeast(1)
            return ((preferences.dailyWirdCompletedPages.toFloat() / target) * 100f)
                .toInt()
                .coerceIn(0, 100)
        }
}

class HomeViewModel(
    private val quranRepository: QuranRepository,
    private val preferencesRepository: ReadingPreferencesRepository,
    private val memorizationRepository: MemorizationRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(HomeIndexTab.SURAHS)
    private val quickFilterQuery = MutableStateFlow("")

    val uiState: StateFlow<HomeUiState> = combine(
        quranRepository.integrityState,
        quranRepository.observeSurahs(),
        quranRepository.observeJuzIndex(),
        quranRepository.observeAllBookmarks(),
        preferencesRepository.preferences,
        memorizationRepository.observeSummary(),
        selectedTab,
        quickFilterQuery
    ) { values ->
        val integrity = values[0] as QuranIntegrityState
        @Suppress("UNCHECKED_CAST")
        val surahs = values[1] as List<Surah>
        @Suppress("UNCHECKED_CAST")
        val juzs = values[2] as List<JuzInfo>
        @Suppress("UNCHECKED_CAST")
        val bookmarks = values[3] as List<Bookmark>
        val prefs = values[4] as ReadingPreferences
        val memSummary = values[5] as MemorizationSummary
        val tab = values[6] as HomeIndexTab
        val filter = values[7] as String

        HomeUiState(
            integrityState = integrity,
            surahs = surahs,
            juzIndex = juzs,
            bookmarks = bookmarks,
            preferences = prefs,
            memorizationSummary = memSummary,
            selectedTab = tab,
            quickFilterQuery = filter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    init {
        viewModelScope.launch {
            preferencesRepository.syncDailyWirdDateIfNeeded()
        }
        if (quranRepository.integrityState.value !is QuranIntegrityState.Verified) {
            verifyQuranDataset(forceFullReverify = false)
        }
    }

    fun verifyQuranDataset(forceFullReverify: Boolean = false) {
        viewModelScope.launch {
            quranRepository.initializeAndVerify(forceFullReverify = forceFullReverify)
        }
    }

    fun retryIntegrityCheck() {
        verifyQuranDataset(forceFullReverify = true)
    }

    fun selectTab(tab: HomeIndexTab) {
        selectedTab.value = tab
    }

    fun updateQuickFilter(query: String) {
        quickFilterQuery.value = query
    }

    fun incrementDailyWirdPage() {
        viewModelScope.launch {
            preferencesRepository.incrementDailyWirdPage()
        }
    }

    fun setDailyWirdTargetPages(targetPages: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyWirdTargetPages(targetPages)
        }
    }

    fun cycleThemeMode() {
        viewModelScope.launch {
            val current = uiState.value.preferences.themeMode
            val next = when (current) {
                ReadingThemeMode.SYSTEM -> ReadingThemeMode.LIGHT
                ReadingThemeMode.LIGHT -> ReadingThemeMode.DARK
                ReadingThemeMode.DARK -> ReadingThemeMode.WARM_NIGHT
                ReadingThemeMode.WARM_NIGHT -> ReadingThemeMode.SYSTEM
            }
            preferencesRepository.setThemeMode(next)
        }
    }

    class Factory(
        private val quranRepository: QuranRepository,
        private val preferencesRepository: ReadingPreferencesRepository,
        private val memorizationRepository: MemorizationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(quranRepository, preferencesRepository, memorizationRepository) as T
        }
    }
}
