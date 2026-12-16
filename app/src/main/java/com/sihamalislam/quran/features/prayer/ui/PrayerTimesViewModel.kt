package com.sihamalislam.quran.features.prayer.ui

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sihamalislam.quran.features.prayer.data.EgyptianCitiesCatalog
import com.sihamalislam.quran.features.prayer.data.PrayerPreferencesRepository
import com.sihamalislam.quran.features.prayer.domain.calculator.PrayerTimeCalculator
import com.sihamalislam.quran.features.prayer.domain.model.AsrJuristicMethod
import com.sihamalislam.quran.features.prayer.domain.model.CalculationMethod
import com.sihamalislam.quran.features.prayer.domain.model.City
import com.sihamalislam.quran.features.prayer.domain.model.NextPrayerInfo
import com.sihamalislam.quran.features.prayer.domain.model.PrayerPreferences
import com.sihamalislam.quran.features.prayer.domain.model.PrayerTimes
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

data class PrayerTimesUiState(
    val currentCity: City = EgyptianCitiesCatalog.defaultCity,
    val todayTimes: PrayerTimes? = null,
    val tomorrowTimes: PrayerTimes? = null,
    val nextPrayerInfo: NextPrayerInfo? = null,
    val isGpsActive: Boolean = false,
    val calculationMethod: CalculationMethod = CalculationMethod.EGYPTIAN,
    val asrMethod: AsrJuristicMethod = AsrJuristicMethod.STANDARD,
    val hijriOffset: Int = 0,
    val allCities: List<City> = EgyptianCitiesCatalog.cities
)

class PrayerTimesViewModel(
    private val preferencesRepository: PrayerPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrayerTimesUiState())
    val uiState: StateFlow<PrayerTimesUiState> = _uiState.asStateFlow()

    private var latestPrefs = PrayerPreferences()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collectLatest { prefs ->
                latestPrefs = prefs
                recalculateTimes()
            }
        }

        // Periodic ticker to update remaining time every 10 seconds
        viewModelScope.launch {
            while (isActive) {
                delay(10_000L)
                updateNextPrayer()
            }
        }
    }

    private fun recalculateTimes() {
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)

        val city = if (latestPrefs.useGps && latestPrefs.customLatitude != null && latestPrefs.customLongitude != null) {
            City(
                id = "gps_location",
                arabicName = latestPrefs.customCityName ?: "الموقع الحالي (GPS)",
                country = "تحديد آلي",
                latitude = latestPrefs.customLatitude!!,
                longitude = latestPrefs.customLongitude!!,
                timeZoneId = ZoneId.systemDefault().id
            )
        } else {
            EgyptianCitiesCatalog.findCityById(latestPrefs.selectedCityId)
        }

        val todayTimes = PrayerTimeCalculator.calculate(
            date = today,
            latitude = city.latitude,
            longitude = city.longitude,
            timeZoneId = city.timeZoneId,
            calculationMethod = latestPrefs.calculationMethod,
            asrMethod = latestPrefs.asrJuristicMethod,
            hijriDayOffset = latestPrefs.hijriDayOffset
        )

        val tomorrowTimes = PrayerTimeCalculator.calculate(
            date = tomorrow,
            latitude = city.latitude,
            longitude = city.longitude,
            timeZoneId = city.timeZoneId,
            calculationMethod = latestPrefs.calculationMethod,
            asrMethod = latestPrefs.asrJuristicMethod,
            hijriDayOffset = latestPrefs.hijriDayOffset
        )

        val nextInfo = PrayerTimeCalculator.getNextPrayerInfo(
            currentDateTime = LocalDateTime.now(),
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes
        )

        _uiState.value = _uiState.value.copy(
            currentCity = city,
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes,
            nextPrayerInfo = nextInfo,
            isGpsActive = latestPrefs.useGps,
            calculationMethod = latestPrefs.calculationMethod,
            asrMethod = latestPrefs.asrJuristicMethod,
            hijriOffset = latestPrefs.hijriDayOffset
        )
    }

    private fun updateNextPrayer() {
        val today = _uiState.value.todayTimes ?: return
        val tomorrow = _uiState.value.tomorrowTimes ?: return

        val nextInfo = PrayerTimeCalculator.getNextPrayerInfo(
            currentDateTime = LocalDateTime.now(),
            todayTimes = today,
            tomorrowTimes = tomorrow
        )
        _uiState.value = _uiState.value.copy(nextPrayerInfo = nextInfo)
    }

    fun selectCity(cityId: String) {
        viewModelScope.launch {
            preferencesRepository.selectCity(cityId)
        }
    }

    fun setCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch {
            preferencesRepository.setCalculationMethod(method)
        }
    }

    fun setAsrMethod(method: AsrJuristicMethod) {
        viewModelScope.launch {
            preferencesRepository.setAsrMethod(method)
        }
    }

    fun setHijriOffset(offset: Int) {
        viewModelScope.launch {
            preferencesRepository.setHijriOffset(offset)
        }
    }

    @SuppressLint("MissingPermission")
    fun updateWithGpsLocation(context: Context, onResult: (Boolean, String) -> Unit) {
        runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (lm == null) {
                onResult(false, "خدمة الموقع الجغرافي غير متوفرة")
                return
            }

            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            var bestLocation: Location? = null
            for (p in providers) {
                if (lm.isProviderEnabled(p)) {
                    val loc = lm.getLastKnownLocation(p)
                    if (loc != null && (bestLocation == null || loc.accuracy < bestLocation!!.accuracy)) {
                        bestLocation = loc
                    }
                }
            }

            if (bestLocation != null) {
                viewModelScope.launch {
                    preferencesRepository.setGpsLocation(
                        lat = bestLocation.latitude,
                        lng = bestLocation.longitude,
                        cityName = "موقعي الحالي (GPS)"
                    )
                    onResult(true, "تم تحديد الموقع بنجاح")
                }
            } else {
                onResult(false, "تعذر الحصول على إحداثيات GPS. يمكنك اختيار مدينتك يدوياً.")
            }
        }.onFailure {
            onResult(false, "يرجى منح إذن الوصول إلى الموقع الجغرافي")
        }
    }

    class Factory(
        private val preferencesRepository: PrayerPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PrayerTimesViewModel(preferencesRepository) as T
        }
    }
}
