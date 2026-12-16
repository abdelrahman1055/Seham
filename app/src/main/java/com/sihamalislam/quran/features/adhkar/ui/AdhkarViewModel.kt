package com.sihamalislam.quran.features.adhkar.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sihamalislam.quran.core.design.util.VibratorHelper
import com.sihamalislam.quran.features.adhkar.data.AdhkarRepository
import com.sihamalislam.quran.features.adhkar.domain.model.AdhkarCategoryType
import com.sihamalislam.quran.features.adhkar.domain.model.DhikrItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdhkarUiState(
    val selectedCategory: AdhkarCategoryType? = null,
    val searchQuery: String = "",
    val showOnlyFavorites: Boolean = false,
    val allAdhkar: List<DhikrItem> = emptyList(),
    val filteredAdhkar: List<DhikrItem> = emptyList(),
    val searchResults: List<DhikrItem> = emptyList()
)

class AdhkarViewModel(
    private val adhkarRepository: AdhkarRepository
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow<AdhkarCategoryType?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _showOnlyFavorites = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            adhkarRepository.syncDailyResetIfNeeded()
        }
    }

    val uiState: StateFlow<AdhkarUiState> = combine(
        adhkarRepository.observeAll(),
        _selectedCategory,
        _searchQuery,
        _showOnlyFavorites
    ) { allItems, category, query, onlyFavs ->
        val filtered = when {
            onlyFavs -> allItems.filter { it.isFavorite }
            category != null -> allItems.filter { it.categoryType == category }
            else -> allItems
        }

        val searchList = if (query.isNotBlank()) {
            adhkarRepository.searchAdhkar(query)
        } else {
            emptyList()
        }

        AdhkarUiState(
            selectedCategory = category,
            searchQuery = query,
            showOnlyFavorites = onlyFavs,
            allAdhkar = allItems,
            filteredAdhkar = filtered,
            searchResults = searchList
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AdhkarUiState()
    )

    fun selectCategory(category: AdhkarCategoryType?) {
        _selectedCategory.value = category
        _showOnlyFavorites.value = false
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavoritesFilter() {
        _showOnlyFavorites.value = !_showOnlyFavorites.value
        if (_showOnlyFavorites.value) {
            _selectedCategory.value = null
        }
    }

    fun incrementDhikr(dhikrId: String, context: Context) {
        viewModelScope.launch {
            val reachedTarget = adhkarRepository.incrementCount(dhikrId)
            if (reachedTarget) {
                VibratorHelper.vibrateCycleComplete(context)
            } else {
                VibratorHelper.vibrateTap(context)
            }
        }
    }

    fun resetDhikr(dhikrId: String) {
        viewModelScope.launch {
            adhkarRepository.resetDhikr(dhikrId)
        }
    }

    fun resetCategory(category: AdhkarCategoryType) {
        viewModelScope.launch {
            adhkarRepository.resetCategory(category)
        }
    }

    fun resetAllCounters() {
        viewModelScope.launch {
            adhkarRepository.resetAllCounters()
        }
    }

    fun toggleFavorite(dhikrId: String) {
        viewModelScope.launch {
            adhkarRepository.toggleFavorite(dhikrId)
        }
    }

    class Factory(
        private val repository: AdhkarRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdhkarViewModel(repository) as T
        }
    }
}
