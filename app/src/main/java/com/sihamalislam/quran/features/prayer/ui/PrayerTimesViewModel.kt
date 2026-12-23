package com.sihamalislam.quran.features.prayer.ui

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sihamalislam.quran.features.prayer.data.EgyptianCitiesCatalog
import com.sihamalislam.quran.features.prayer.data.PrayerPreferencesRepository
import com.sihamalislam.quran.features.prayer.domain.calculator.PrayerTimeCalculator
import android.media.MediaPlayer
import android.net.Uri
import com.sihamalislam.quran.features.prayer.adhan.AdhanSound
import com.sihamalislam.quran.features.prayer.adhan.CustomAdhanStore
import com.sihamalislam.quran.features.prayer.alarm.ExactAlarmPermission
import com.sihamalislam.quran.features.prayer.domain.model.AsrJuristicMethod
import com.sihamalislam.quran.features.prayer.domain.model.CalculationMethod
import com.sihamalislam.quran.features.prayer.domain.model.City
import com.sihamalislam.quran.features.prayer.domain.model.NextPrayerInfo
import com.sihamalislam.quran.features.prayer.domain.model.PrayerAlertMode
import com.sihamalislam.quran.features.prayer.domain.model.PrayerPreferences
import com.sihamalislam.quran.features.prayer.domain.model.PrayerTimes
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import com.sihamalislam.quran.features.prayer.notification.PrayerNotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.resume

data class PrayerTimesUiState(
    val currentCity: City = EgyptianCitiesCatalog.defaultCity,
    val todayTimes: PrayerTimes? = null,
    val tomorrowTimes: PrayerTimes? = null,
    val nextPrayerInfo: NextPrayerInfo? = null,
    val isGpsActive: Boolean = false,
    val isLocatingGps: Boolean = false,
    val calculationMethod: CalculationMethod = CalculationMethod.EGYPTIAN,
    val asrMethod: AsrJuristicMethod = AsrJuristicMethod.STANDARD,
    val hijriOffset: Int = 0,
    val prayerPreferences: PrayerPreferences = PrayerPreferences(),
    val allCities: List<City> = EgyptianCitiesCatalog.cities,
    val canScheduleExactAlarms: Boolean = true,
    val adhanMessage: String? = null
)

class PrayerTimesViewModel(
    private val preferencesRepository: PrayerPreferencesRepository,
    private val appContext: Context? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrayerTimesUiState())
    val uiState: StateFlow<PrayerTimesUiState> = _uiState.asStateFlow()

    private var latestPrefs = PrayerPreferences()
    private var previewPlayer: MediaPlayer? = null
    private var previewJob: Job? = null

    init {
        refreshExactAlarmState()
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
            hijriDayOffset = latestPrefs.hijriDayOffset,
            offsets = latestPrefs.offsets
        )

        val tomorrowTimes = PrayerTimeCalculator.calculate(
            date = tomorrow,
            latitude = city.latitude,
            longitude = city.longitude,
            timeZoneId = city.timeZoneId,
            calculationMethod = latestPrefs.calculationMethod,
            asrMethod = latestPrefs.asrJuristicMethod,
            hijriDayOffset = latestPrefs.hijriDayOffset,
            offsets = latestPrefs.offsets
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
            hijriOffset = latestPrefs.hijriDayOffset,
            prayerPreferences = latestPrefs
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
            rescheduleAlarmsIfContextAvailable()
        }
    }

    fun setCalculationMethod(method: CalculationMethod) {
        viewModelScope.launch {
            preferencesRepository.setCalculationMethod(method)
            rescheduleAlarmsIfContextAvailable()
        }
    }

    fun setAsrMethod(method: AsrJuristicMethod) {
        viewModelScope.launch {
            preferencesRepository.setAsrMethod(method)
            rescheduleAlarmsIfContextAvailable()
        }
    }

    fun setHijriOffset(offset: Int) {
        viewModelScope.launch {
            preferencesRepository.setHijriOffset(offset)
            rescheduleAlarmsIfContextAvailable()
        }
    }

    /** تعديل يدوي بالدقائق لصلاة واحدة، ثم إعادة جدولة التنبيهات. */
    fun setPrayerOffset(prayer: PrayerType, minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setPrayerOffset(prayer, minutes)
            rescheduleAlarmsIfContextAvailable()
        }
    }

    fun resetPrayerOffsets() {
        viewModelScope.launch {
            preferencesRepository.resetPrayerOffsets()
            rescheduleAlarmsIfContextAvailable()
        }
    }

    fun setAdhanSound(sound: AdhanSound) {
        stopAdhanPreview()
        if (sound.isCustom && latestPrefs.customAdhanFileName.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(
                adhanMessage = "اختار ملف من جهازك الأول."
            )
            return
        }
        _uiState.value = _uiState.value.copy(adhanMessage = null)
        viewModelScope.launch {
            preferencesRepository.setAdhanSoundId(sound.id)
            rescheduleAlarmsIfContextAvailable()
        }
    }

    /** ينسخ ملف صوتي اختاره المستخدم داخل مساحة التطبيق ويستخدمه كأذان. */
    fun importCustomAdhan(uri: Uri) {
        val context = appContext ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(adhanMessage = "بنسخ الملف...")
            CustomAdhanStore(context).import(uri)
                .onSuccess { imported ->
                    preferencesRepository.setCustomAdhan(imported.fileName, imported.displayName)
                    preferencesRepository.setAdhanSoundId(AdhanSound.CUSTOM.id)
                    _uiState.value = _uiState.value.copy(
                        adhanMessage = "تم. الأذان بقى من جهازك: ${imported.displayName}"
                    )
                    rescheduleAlarmsIfContextAvailable()
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        adhanMessage = error.message ?: "مش قادر أستخدم الملف ده."
                    )
                }
        }
    }

    fun clearCustomAdhan() {
        stopAdhanPreview()
        val context = appContext ?: return
        viewModelScope.launch {
            CustomAdhanStore(context).deleteAll()
            preferencesRepository.clearCustomAdhan()
            _uiState.value = _uiState.value.copy(adhanMessage = null)
            rescheduleAlarmsIfContextAvailable()
        }
    }

    /** إعادة جدولة التنبيهات بعد تغيير الإذن أو التعديلات. */
    fun reschedulePrayerAlarms() {
        viewModelScope.launch { rescheduleAlarmsIfContextAvailable() }
    }

    /** تحديث حالة إذن المنبه الدقيق، يُنادى عند العودة من شاشة النظام. */
    fun refreshExactAlarmState() {
        val context = appContext ?: return
        _uiState.value = _uiState.value.copy(
            canScheduleExactAlarms = ExactAlarmPermission.canScheduleExactAlarms(context)
        )
    }

    /** يسمع المستخدم التسجيل قبل ما يختاره، ويتوقف تلقائيًا بعد ٢٠ ثانية. */
    fun previewAdhan(sound: AdhanSound) {
        stopAdhanPreview()
        val context = appContext ?: return
        val player = when {
            sound.isCustom -> {
                val path = CustomAdhanStore.absolutePath(context, latestPrefs.customAdhanFileName)
                if (path == null) {
                    _uiState.value = _uiState.value.copy(
                        adhanMessage = "الملف اللي اخترته مش موجود، اختار واحد تاني."
                    )
                    return
                }
                runCatching {
                    MediaPlayer().apply {
                        setDataSource(path)
                        prepare()
                    }
                }.getOrNull()
            }
            sound.hasAudio -> runCatching { MediaPlayer.create(context, sound.rawResId) }.getOrNull()
            else -> null
        } ?: return
        previewPlayer = player
        player.setOnCompletionListener { stopAdhanPreview() }
        runCatching { player.start() }
        previewJob = viewModelScope.launch {
            delay(20_000L)
            stopAdhanPreview()
        }
    }

    fun stopAdhanPreview() {
        previewJob?.cancel()
        previewJob = null
        runCatching {
            previewPlayer?.let { player ->
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        previewPlayer = null
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
            rescheduleAlarmsIfContextAvailable()
        }
    }

    fun setPrayerNotificationEnabled(prayer: PrayerType, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerNotificationEnabled(prayer, enabled)
            rescheduleAlarmsIfContextAvailable()
        }
    }

    /** يضبط تنبيه صلاة واحدة من صف المواقيت: أذان، تنبيه صامت، أو صامت. */
    fun setPrayerAlertMode(prayer: PrayerType, mode: PrayerAlertMode) {
        viewModelScope.launch {
            preferencesRepository.setPrayerAlertMode(prayer, mode)
            rescheduleAlarmsIfContextAvailable()
        }
    }

    private suspend fun rescheduleAlarmsIfContextAvailable() {
        val ctx = appContext ?: return
        runCatching { PrayerNotificationScheduler.rescheduleFromPreferences(ctx) }
    }

    @SuppressLint("MissingPermission")
    fun updateWithGpsLocation(context: Context, onResult: (Boolean, String) -> Unit) {
        val appCtx = context.applicationContext
        val lm = appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            onResult(false, "خدمة الموقع الجغرافي غير متوفرة")
            return
        }

        _uiState.value = _uiState.value.copy(isLocatingGps = true)
        viewModelScope.launch {
            try {
                val activeLocation = requestFreshLocation(appCtx, lm)
                val resolvedLocation = activeLocation ?: findBestLastKnownLocation(lm)

                if (resolvedLocation != null) {
                    val cityName = resolveArabicCityName(
                        context = appCtx,
                        latitude = resolvedLocation.latitude,
                        longitude = resolvedLocation.longitude
                    )
                    preferencesRepository.setGpsLocation(
                        lat = resolvedLocation.latitude,
                        lng = resolvedLocation.longitude,
                        cityName = cityName
                    )
                    runCatching { PrayerNotificationScheduler.rescheduleFromPreferences(appCtx) }
                    onResult(true, "تم تحديد الموقع بنجاح")
                } else {
                    onResult(false, "تعذر الحصول على إحداثيات GPS. يمكنك اختيار مدينتك يدوياً.")
                }
            } catch (_: SecurityException) {
                onResult(false, "يرجى منح إذن الوصول إلى الموقع الجغرافي")
            } catch (_: Exception) {
                onResult(false, "تعذر الحصول على إحداثيات GPS. يمكنك اختيار مدينتك يدوياً.")
            } finally {
                _uiState.value = _uiState.value.copy(isLocatingGps = false)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFreshLocation(context: Context, lm: LocationManager): Location? {
        val enabledProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                runCatching { lm.allProviders.contains(LocationManager.FUSED_PROVIDER) && lm.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)
            ) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }
        if (enabledProviders.isEmpty()) return null

        return withTimeoutOrNull(GPS_TIMEOUT_MS) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                requestCurrentLocationApi30(context, lm, enabledProviders)
            } else {
                requestSingleUpdateLegacy(lm, enabledProviders)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocationApi30(
        context: Context,
        lm: LocationManager,
        providers: List<String>
    ): Location? = coroutineScope {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || providers.isEmpty()) {
            return@coroutineScope null
        }
        val channel = Channel<Location?>(capacity = providers.size)
        val jobs = providers.map { provider ->
            launch {
                val result = withTimeoutOrNull(PER_PROVIDER_TIMEOUT_MS) {
                    awaitGetCurrentLocation(context, lm, provider)
                }
                channel.trySend(result)
            }
        }
        var found: Location? = null
        try {
            for (i in providers.indices) {
                val candidate = channel.receive()
                if (candidate != null) {
                    found = candidate
                    break
                }
            }
        } finally {
            jobs.forEach { it.cancel() }
            channel.close()
        }
        found
    }

    @SuppressLint("MissingPermission")
    private suspend fun awaitGetCurrentLocation(
        context: Context,
        lm: LocationManager,
        provider: String
    ): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                lm.getCurrentLocation(
                    provider,
                    signal,
                    context.mainExecutor
                ) { location ->
                    if (cont.isActive) {
                        cont.resume(location)
                    }
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    private suspend fun requestSingleUpdateLegacy(
        lm: LocationManager,
        providers: List<String>
    ): Location? = suspendCancellableCoroutine { cont ->
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                runCatching { lm.removeUpdates(this) }
                if (cont.isActive) cont.resume(location)
            }

            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        cont.invokeOnCancellation {
            runCatching { lm.removeUpdates(listener) }
        }
        var registeredAny = false
        for (provider in providers) {
            runCatching {
                lm.requestLocationUpdates(
                    provider,
                    0L,
                    0f,
                    listener,
                    Looper.getMainLooper()
                )
                registeredAny = true
            }
        }
        if (!registeredAny && cont.isActive) {
            cont.resume(null)
        }
    }

    @SuppressLint("MissingPermission")
    private fun findBestLastKnownLocation(lm: LocationManager): Location? {
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var bestLocation: Location? = null
        for (p in providers) {
            if (runCatching { lm.isProviderEnabled(p) }.getOrDefault(false)) {
                val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
                if (loc != null && (bestLocation == null || loc.accuracy < bestLocation.accuracy)) {
                    bestLocation = loc
                }
            }
        }
        return bestLocation
    }

    private suspend fun resolveArabicCityName(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String {
        val fallback = "موقعي الحالي (GPS)"
        if (!runCatching { Geocoder.isPresent() }.getOrDefault(false)) return fallback

        val address: Address? = withTimeoutOrNull(GEOCODER_TIMEOUT_MS) {
            runCatching {
                val geocoder = Geocoder(context, Locale("ar"))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(addresses.firstOrNull())
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    }
                } else {
                    withContext(Dispatchers.IO) {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                    }
                }
            }.getOrNull()
        }

        val name = address?.locality
            ?: address?.subAdminArea
            ?: address?.adminArea
            ?: address?.countryName
        return name?.takeIf { it.isNotBlank() } ?: fallback
    }

    override fun onCleared() {
        stopAdhanPreview()
        super.onCleared()
    }

    class Factory(
        private val preferencesRepository: PrayerPreferencesRepository,
        private val appContext: Context? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PrayerTimesViewModel(
                preferencesRepository = preferencesRepository,
                appContext = appContext?.applicationContext
            ) as T
        }
    }

    private companion object {
        const val GPS_TIMEOUT_MS = 8_000L
        const val PER_PROVIDER_TIMEOUT_MS = 4_500L
        const val GEOCODER_TIMEOUT_MS = 3_000L
    }
}
