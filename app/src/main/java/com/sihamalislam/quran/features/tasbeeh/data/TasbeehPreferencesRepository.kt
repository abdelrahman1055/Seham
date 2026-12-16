package com.sihamalislam.quran.features.tasbeeh.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sihamalislam.quran.features.tasbeeh.domain.model.DefaultTasbeehPresets
import com.sihamalislam.quran.features.tasbeeh.domain.model.TasbeehPreset
import com.sihamalislam.quran.features.tasbeeh.domain.model.TasbeehUiState
import com.sihamalislam.quran.features.tasbeeh.domain.model.VibrationFeedbackMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tasbeehDataStore: DataStore<Preferences> by preferencesDataStore(name = "siham_tasbeeh_prefs")

class TasbeehPreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_PRESET_ID = stringPreferencesKey("tasbeeh_selected_preset_id")
        val CURRENT_COUNT = intPreferencesKey("tasbeeh_current_count")
        val TARGET_COUNT = intPreferencesKey("tasbeeh_target_count")
        val COMPLETED_CYCLES = intPreferencesKey("tasbeeh_completed_cycles")
        val VIBRATION_MODE = stringPreferencesKey("tasbeeh_vibration_mode")
        fun lifetimeKey(presetId: String) = intPreferencesKey("tasbeeh_lifetime_$presetId")
    }

    val stateFlow: Flow<TasbeehUiState> = context.tasbeehDataStore.data.map { prefs ->
        val presetId = prefs[Keys.SELECTED_PRESET_ID] ?: DefaultTasbeehPresets.presets[0].id
        val preset = DefaultTasbeehPresets.presets.find { it.id == presetId } ?: DefaultTasbeehPresets.presets[0]

        val currentCount = prefs[Keys.CURRENT_COUNT] ?: 0
        val targetCount = prefs[Keys.TARGET_COUNT] ?: preset.defaultTarget
        val completedCycles = prefs[Keys.COMPLETED_CYCLES] ?: 0

        val modeStr = prefs[Keys.VIBRATION_MODE] ?: VibrationFeedbackMode.ON_EACH_TAP.name
        val vibrationMode = runCatching { VibrationFeedbackMode.valueOf(modeStr) }
            .getOrDefault(VibrationFeedbackMode.ON_EACH_TAP)

        val lifetimeKey = Keys.lifetimeKey(preset.id)
        val lifetime = prefs[lifetimeKey] ?: 0

        TasbeehUiState(
            selectedPreset = preset,
            currentCycleCount = currentCount,
            targetCycleCount = targetCount,
            totalLifetimeCount = lifetime,
            completedCycles = completedCycles,
            vibrationMode = vibrationMode
        )
    }

    suspend fun increment(): Boolean {
        var cycleCompleted = false
        context.tasbeehDataStore.edit { prefs ->
            val presetId = prefs[Keys.SELECTED_PRESET_ID] ?: DefaultTasbeehPresets.presets[0].id
            val preset = DefaultTasbeehPresets.presets.find { it.id == presetId } ?: DefaultTasbeehPresets.presets[0]
            val target = prefs[Keys.TARGET_COUNT] ?: preset.defaultTarget

            val current = prefs[Keys.CURRENT_COUNT] ?: 0
            val next = current + 1

            val lifetimeKey = Keys.lifetimeKey(preset.id)
            val lifetime = prefs[lifetimeKey] ?: 0
            prefs[lifetimeKey] = lifetime + 1

            if (next >= target) {
                cycleCompleted = true
                prefs[Keys.CURRENT_COUNT] = 0
                val cycles = prefs[Keys.COMPLETED_CYCLES] ?: 0
                prefs[Keys.COMPLETED_CYCLES] = cycles + 1
            } else {
                prefs[Keys.CURRENT_COUNT] = next
            }
        }
        return cycleCompleted
    }

    suspend fun resetCurrent() {
        context.tasbeehDataStore.edit { prefs ->
            prefs[Keys.CURRENT_COUNT] = 0
        }
    }

    suspend fun resetAll(presetId: String) {
        context.tasbeehDataStore.edit { prefs ->
            prefs[Keys.CURRENT_COUNT] = 0
            prefs[Keys.COMPLETED_CYCLES] = 0
            prefs[Keys.lifetimeKey(presetId)] = 0
        }
    }

    suspend fun selectPreset(preset: TasbeehPreset) {
        context.tasbeehDataStore.edit { prefs ->
            prefs[Keys.SELECTED_PRESET_ID] = preset.id
            prefs[Keys.CURRENT_COUNT] = 0
            prefs[Keys.TARGET_COUNT] = preset.defaultTarget
        }
    }

    suspend fun setTarget(target: Int) {
        context.tasbeehDataStore.edit { prefs ->
            prefs[Keys.TARGET_COUNT] = target
        }
    }

    suspend fun setVibrationMode(mode: VibrationFeedbackMode) {
        context.tasbeehDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_MODE] = mode.name
        }
    }
}
