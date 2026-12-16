package com.sihamalislam.quran.features.tasbeeh.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sihamalislam.quran.core.design.util.VibratorHelper
import com.sihamalislam.quran.features.tasbeeh.data.TasbeehPreferencesRepository
import com.sihamalislam.quran.features.tasbeeh.domain.model.TasbeehPreset
import com.sihamalislam.quran.features.tasbeeh.domain.model.TasbeehUiState
import com.sihamalislam.quran.features.tasbeeh.domain.model.VibrationFeedbackMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TasbeehViewModel(
    private val repository: TasbeehPreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<TasbeehUiState> = repository.stateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TasbeehUiState()
    )

    fun onIncrement(context: Context) {
        viewModelScope.launch {
            val cycleCompleted = repository.increment()
            val mode = uiState.value.vibrationMode
            if (cycleCompleted) {
                if (mode != VibrationFeedbackMode.OFF) {
                    VibratorHelper.vibrateCycleComplete(context)
                }
            } else {
                if (mode == VibrationFeedbackMode.ON_EACH_TAP) {
                    VibratorHelper.vibrateTap(context)
                }
            }
        }
    }

    fun onResetCurrent() {
        viewModelScope.launch {
            repository.resetCurrent()
        }
    }

    fun onResetAll() {
        viewModelScope.launch {
            val presetId = uiState.value.selectedPreset.id
            repository.resetAll(presetId)
        }
    }

    fun onSelectPreset(preset: TasbeehPreset) {
        viewModelScope.launch {
            repository.selectPreset(preset)
        }
    }

    fun onSetTarget(target: Int) {
        viewModelScope.launch {
            repository.setTarget(target)
        }
    }

    fun onSetVibrationMode(mode: VibrationFeedbackMode) {
        viewModelScope.launch {
            repository.setVibrationMode(mode)
        }
    }

    class Factory(
        private val repository: TasbeehPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TasbeehViewModel(repository) as T
        }
    }
}
