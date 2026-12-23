package com.sihamalislam.quran.features.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sihamalislam.quran.core.data.repository.QuranRepository
import com.sihamalislam.quran.core.domain.model.JuzInfo
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.QuranSearchResult
import com.sihamalislam.quran.core.domain.model.Surah
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SearchResultState {
    data object Idle : SearchResultState
    data object Loading : SearchResultState
    data class Empty(val query: String) : SearchResultState
    data class Success(val query: String, val results: List<QuranSearchResult>) : SearchResultState
}

data class SearchUiState(
    val integrityState: QuranIntegrityState = QuranIntegrityState.Loading,
    val query: String = "",
    val selectedSurahNumber: Int? = null,
    val selectedJuzNumber: Int? = null,
    val surahs: List<Surah> = emptyList(),
    val juzs: List<JuzInfo> = emptyList(),
    val resultState: SearchResultState = SearchResultState.Idle
)

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val quranRepository: QuranRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val surahFilterFlow = MutableStateFlow<Int?>(null)
    private val juzFilterFlow = MutableStateFlow<Int?>(null)

    private val searchResultsFlow = combine(
        // 300 ms after the last keystroke, so a burst of typing runs one search instead of
        // one per letter. flatMapLatest below cancels the search that is still running when a
        // newer query arrives, so an old result can never land after a new one.
        queryFlow.debounce { if (it.isBlank()) 0L else SEARCH_DEBOUNCE_MS },
        surahFilterFlow,
        juzFilterFlow,
        quranRepository.integrityState
    ) { q, surahFilter, juzFilter, integrity ->
        SearchParams(q, surahFilter, juzFilter, integrity)
    }.flatMapLatest { params ->
        flow {
            val trimmed = params.query.trim()
            if (params.integrity !is QuranIntegrityState.Verified || trimmed.isEmpty()) {
                emit(SearchResultState.Idle)
                return@flow
            }
            emit(SearchResultState.Loading)
            val results = quranRepository.searchAyahs(
                rawQuery = trimmed,
                surahFilter = params.surahFilter,
                juzFilter = params.juzFilter
            )
            if (results.isEmpty()) {
                emit(SearchResultState.Empty(trimmed))
            } else {
                emit(SearchResultState.Success(trimmed, results))
            }
        }
    }

    val uiState: StateFlow<SearchUiState> = combine(
        quranRepository.integrityState,
        queryFlow,
        surahFilterFlow,
        juzFilterFlow,
        quranRepository.observeSurahs(),
        quranRepository.observeJuzIndex(),
        searchResultsFlow
    ) { values ->
        val integrity = values[0] as QuranIntegrityState
        val query = values[1] as String
        val surahFilter = values[2] as Int?
        val juzFilter = values[3] as Int?
        @Suppress("UNCHECKED_CAST")
        val surahs = values[4] as List<Surah>
        @Suppress("UNCHECKED_CAST")
        val juzs = values[5] as List<JuzInfo>
        val resultState = values[6] as SearchResultState

        SearchUiState(
            integrityState = integrity,
            query = query,
            selectedSurahNumber = surahFilter,
            selectedJuzNumber = juzFilter,
            surahs = surahs,
            juzs = juzs,
            resultState = resultState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SearchUiState(integrityState = quranRepository.integrityState.value)
    )

    init {
        viewModelScope.launch {
            if (quranRepository.integrityState.value !is QuranIntegrityState.Verified) {
                quranRepository.initializeAndVerify()
            }
        }
    }

    fun updateQuery(newQuery: String) {
        queryFlow.value = newQuery
    }

    fun selectSurahFilter(surahNumber: Int?) {
        surahFilterFlow.value = surahNumber
    }

    fun selectJuzFilter(juzNumber: Int?) {
        juzFilterFlow.value = juzNumber
    }

    fun clearFilters() {
        surahFilterFlow.value = null
        juzFilterFlow.value = null
    }

    fun retryIntegrityCheck() {
        viewModelScope.launch {
            quranRepository.initializeAndVerify(forceFullReverify = true)
        }
    }

    private data class SearchParams(
        val query: String,
        val surahFilter: Int?,
        val juzFilter: Int?,
        val integrity: QuranIntegrityState
    )

    class Factory(
        private val quranRepository: QuranRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SearchViewModel(quranRepository) as T
        }
    }

    companion object {
        /** How long typing must pause before the query runs. */
        const val SEARCH_DEBOUNCE_MS = 300L
    }
}
