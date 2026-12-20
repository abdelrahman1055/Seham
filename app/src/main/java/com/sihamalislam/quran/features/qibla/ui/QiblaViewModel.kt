package com.sihamalislam.quran.features.qibla.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sihamalislam.quran.core.design.util.VibratorHelper
import com.sihamalislam.quran.features.prayer.data.EgyptianCitiesCatalog
import com.sihamalislam.quran.features.prayer.data.PrayerPreferencesRepository
import com.sihamalislam.quran.features.qibla.domain.MagneticDeclination
import com.sihamalislam.quran.features.qibla.domain.QiblaCalculator
import com.sihamalislam.quran.features.qibla.sensor.CompassSensorState
import com.sihamalislam.quran.features.qibla.sensor.QiblaCompassSensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class QiblaUiState(
    val cityName: String = "القاهرة",
    val latitude: Double = EgyptianCitiesCatalog.defaultCity.latitude,
    val longitude: Double = EgyptianCitiesCatalog.defaultCity.longitude,
    val qiblaBearing: Double = 135.8,
    val distanceKm: Double = 1290.0,
    val currentHeading: Float = 0f,
    val deviation: Double = 0.0,
    val isFacingQibla: Boolean = false,
    val isSensorAvailable: Boolean = true,
    val isCalibrationNeeded: Boolean = false,
    val sensorAccuracy: Int = 3,
    val declinationDegrees: Double = 0.0
)

class QiblaViewModel(
    private val preferencesRepository: PrayerPreferencesRepository,
    private val sensorManager: QiblaCompassSensorManager,
    private val appContext: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(QiblaUiState())
    val uiState: StateFlow<QiblaUiState> = _uiState.asStateFlow()

    private var wasFacingQibla = false

    init {
        // 1. Observe location from preferences
        viewModelScope.launch {
            preferencesRepository.preferences.collectLatest { prefs ->
                val (lat, lng, name) = if (prefs.useGps && prefs.customLatitude != null && prefs.customLongitude != null) {
                    Triple(prefs.customLatitude, prefs.customLongitude, prefs.customCityName ?: "موقعي الحالي")
                } else {
                    val city = EgyptianCitiesCatalog.findCityById(prefs.selectedCityId)
                    Triple(city.latitude, city.longitude, city.arabicName)
                }

                val bearing = QiblaCalculator.calculateQiblaBearing(lat, lng)
                val dist = QiblaCalculator.distanceToKaabaKm(lat, lng)
                val declination = MagneticDeclination.forLocation(lat, lng)

                _uiState.value = _uiState.value.copy(
                    cityName = name,
                    latitude = lat,
                    longitude = lng,
                    qiblaBearing = bearing,
                    distanceKm = dist,
                    declinationDegrees = declination
                )
                recalculateDeviation()
            }
        }

        // 2. Observe compass sensor
        if (!sensorManager.hasCompassSensor) {
            _uiState.value = _uiState.value.copy(isSensorAvailable = false)
        } else {
            viewModelScope.launch {
                sensorManager.observeCompass().collectLatest { state ->
                    when (state) {
                        is CompassSensorState.Unavailable -> {
                            _uiState.value = _uiState.value.copy(isSensorAvailable = false)
                        }
                        is CompassSensorState.Active -> {
                            _uiState.value = _uiState.value.copy(
                                isSensorAvailable = true,
                                currentHeading = state.headingDegrees,
                                sensorAccuracy = state.accuracy,
                                isCalibrationNeeded = state.isCalibrationNeeded
                            )
                            recalculateDeviation()
                        }
                    }
                }
            }
        }
    }

    private fun recalculateDeviation() {
        val bearing = _uiState.value.qiblaBearing
        // البوصلة تعطي الشمال المغناطيسي، والقبلة محسوبة عن الشمال الحقيقي.
        val trueHeading = QiblaCalculator.applyDeclination(
            magneticHeading = _uiState.value.currentHeading.toDouble(),
            declinationDegrees = _uiState.value.declinationDegrees
        )
        val dev = QiblaCalculator.calculateDeviation(bearing, trueHeading)
        val facing = QiblaCalculator.isFacingQibla(dev, toleranceDegrees = 4.0)

        if (facing && !wasFacingQibla) {
            // Trigger haptic vibration once upon aligning with Kaaba
            VibratorHelper.vibrateCycleComplete(appContext)
        }
        wasFacingQibla = facing

        _uiState.value = _uiState.value.copy(
            deviation = dev,
            isFacingQibla = facing
        )
    }

    class Factory(
        private val preferencesRepository: PrayerPreferencesRepository,
        private val sensorManager: QiblaCompassSensorManager,
        private val appContext: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QiblaViewModel(preferencesRepository, sensorManager, appContext) as T
        }
    }
}
