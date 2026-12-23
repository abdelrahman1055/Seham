package com.sihamalislam.quran.features.prayer.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sihamalislam.quran.features.prayer.domain.model.AsrJuristicMethod
import com.sihamalislam.quran.features.prayer.domain.model.CalculationMethod
import com.sihamalislam.quran.features.prayer.domain.model.PrayerAlertMode
import com.sihamalislam.quran.features.prayer.domain.model.PrayerPreferences
import com.sihamalislam.quran.features.prayer.domain.model.PrayerOffsets
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.prayerPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "siham_prayer_preferences"
)

/**
 * حفظ وقراءة تفضيلات مواقيت الصلاة والقبلة والتنبيهات: المدينة، طريقة الحساب، مذهب العصر،
 * تعديل التقويم الهجري، موقع GPS، وتنبيهات الصلوات الخمس.
 */
class PrayerPreferencesRepository(private val context: Context) {

    private object Keys {
        val SELECTED_CITY_ID = stringPreferencesKey("selected_city_id")
        val CALCULATION_METHOD = stringPreferencesKey("calculation_method")
        val ASR_JURISTIC_METHOD = stringPreferencesKey("asr_juristic_method")
        val HIJRI_DAY_OFFSET = intPreferencesKey("hijri_day_offset")
        val USE_GPS = booleanPreferencesKey("use_gps")
        val CUSTOM_LATITUDE = doublePreferencesKey("custom_latitude")
        val CUSTOM_LONGITUDE = doublePreferencesKey("custom_longitude")
        val CUSTOM_CITY_NAME = stringPreferencesKey("custom_city_name")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("prayer_notifications_enabled")
        val NOTIFY_FAJR = booleanPreferencesKey("prayer_notify_fajr")
        val NOTIFY_DHUHR = booleanPreferencesKey("prayer_notify_dhuhr")
        val NOTIFY_ASR = booleanPreferencesKey("prayer_notify_asr")
        val NOTIFY_MAGHRIB = booleanPreferencesKey("prayer_notify_maghrib")
        val NOTIFY_ISHA = booleanPreferencesKey("prayer_notify_isha")
        val SILENT_PRAYERS = stringPreferencesKey("prayer_silent_prayers")
        val OFFSET_FAJR = intPreferencesKey("prayer_offset_fajr")
        val OFFSET_DHUHR = intPreferencesKey("prayer_offset_dhuhr")
        val OFFSET_ASR = intPreferencesKey("prayer_offset_asr")
        val OFFSET_MAGHRIB = intPreferencesKey("prayer_offset_maghrib")
        val OFFSET_ISHA = intPreferencesKey("prayer_offset_isha")
        val ADHAN_SOUND_ID = stringPreferencesKey("adhan_sound_id")
        val CUSTOM_ADHAN_FILE = stringPreferencesKey("custom_adhan_file")
        val CUSTOM_ADHAN_NAME = stringPreferencesKey("custom_adhan_name")
        val AUTO_NIGHT_MODE = booleanPreferencesKey("auto_night_mode")
    }

    val preferences: Flow<PrayerPreferences> = context.prayerPreferencesDataStore.data.map { prefs ->
        val methodName = prefs[Keys.CALCULATION_METHOD]
        val asrName = prefs[Keys.ASR_JURISTIC_METHOD]

        PrayerPreferences(
            selectedCityId = prefs[Keys.SELECTED_CITY_ID] ?: PrayerPreferences.DEFAULT_CITY_ID,
            calculationMethod = CalculationMethod.entries.firstOrNull { it.name == methodName }
                ?: CalculationMethod.EGYPTIAN,
            asrJuristicMethod = AsrJuristicMethod.entries.firstOrNull { it.name == asrName }
                ?: AsrJuristicMethod.STANDARD,
            hijriDayOffset = (prefs[Keys.HIJRI_DAY_OFFSET] ?: 0).coerceIn(MIN_HIJRI_OFFSET, MAX_HIJRI_OFFSET),
            useGps = prefs[Keys.USE_GPS] ?: false,
            customLatitude = prefs[Keys.CUSTOM_LATITUDE],
            customLongitude = prefs[Keys.CUSTOM_LONGITUDE],
            customCityName = prefs[Keys.CUSTOM_CITY_NAME],
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            notifyFajr = prefs[Keys.NOTIFY_FAJR] ?: true,
            notifyDhuhr = prefs[Keys.NOTIFY_DHUHR] ?: true,
            notifyAsr = prefs[Keys.NOTIFY_ASR] ?: true,
            notifyMaghrib = prefs[Keys.NOTIFY_MAGHRIB] ?: true,
            notifyIsha = prefs[Keys.NOTIFY_ISHA] ?: true,
            silentPrayers = (prefs[Keys.SILENT_PRAYERS] ?: "")
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet(),
            offsets = PrayerOffsets(
                fajr = PrayerOffsets.clamp(prefs[Keys.OFFSET_FAJR] ?: 0),
                dhuhr = PrayerOffsets.clamp(prefs[Keys.OFFSET_DHUHR] ?: 0),
                asr = PrayerOffsets.clamp(prefs[Keys.OFFSET_ASR] ?: 0),
                maghrib = PrayerOffsets.clamp(prefs[Keys.OFFSET_MAGHRIB] ?: 0),
                isha = PrayerOffsets.clamp(prefs[Keys.OFFSET_ISHA] ?: 0)
            ),
            adhanSoundId = prefs[Keys.ADHAN_SOUND_ID] ?: "mecca",
            customAdhanFileName = prefs[Keys.CUSTOM_ADHAN_FILE],
            customAdhanDisplayName = prefs[Keys.CUSTOM_ADHAN_NAME],
            autoNightMode = prefs[Keys.AUTO_NIGHT_MODE] ?: true
        )
    }

    /** اختيار مدينة من القائمة يوقف استخدام موقع GPS. */
    suspend fun selectCity(cityId: String) {
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs[Keys.SELECTED_CITY_ID] = cityId
            prefs[Keys.USE_GPS] = false
        }
    }

    suspend fun setCalculationMethod(method: CalculationMethod) {
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs[Keys.CALCULATION_METHOD] = method.name
        }
    }

    suspend fun setAsrMethod(method: AsrJuristicMethod) {
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs[Keys.ASR_JURISTIC_METHOD] = method.name
        }
    }

    suspend fun setHijriOffset(offset: Int) {
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs[Keys.HIJRI_DAY_OFFSET] = offset.coerceIn(MIN_HIJRI_OFFSET, MAX_HIJRI_OFFSET)
        }
    }

    /** حفظ موقع GPS الحالي واستخدامه بدلاً من المدن المختارة. */
    suspend fun setGpsLocation(lat: Double, lng: Double, cityName: String) {
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs[Keys.USE_GPS] = true
            prefs[Keys.CUSTOM_LATITUDE] = lat
            prefs[Keys.CUSTOM_LONGITUDE] = lng
            prefs[Keys.CUSTOM_CITY_NAME] = cityName
        }
    }

    /** الرجوع إلى المدينة المختارة من القائمة وإلغاء الاعتماد على GPS. */
    suspend fun clearGpsLocation() {
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs[Keys.USE_GPS] = false
            prefs.remove(Keys.CUSTOM_LATITUDE)
            prefs.remove(Keys.CUSTOM_LONGITUDE)
            prefs.remove(Keys.CUSTOM_CITY_NAME)
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setPrayerNotificationEnabled(prayer: PrayerType, enabled: Boolean) {
        setPrayerAlertMode(
            prayer = prayer,
            mode = if (enabled) PrayerAlertMode.ADHAN else PrayerAlertMode.OFF
        )
    }

    /**
     * يضبط تنبيه صلاة واحدة: أذان، أو تنبيه صامت، أو بلا تنبيه.
     * يكتب في نفس مفاتيح التفضيلات التي تقرأها شاشة المواقيت والإعدادات.
     */
    suspend fun setPrayerAlertMode(prayer: PrayerType, mode: PrayerAlertMode) {
        val notifyKey = notifyKeyFor(prayer) ?: return
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs[notifyKey] = mode != PrayerAlertMode.OFF
            val silent = (prefs[Keys.SILENT_PRAYERS] ?: "")
                .split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            if (mode == PrayerAlertMode.SILENT_NOTIFICATION) {
                silent.add(prayer.name)
            } else {
                silent.remove(prayer.name)
            }
            prefs[Keys.SILENT_PRAYERS] = silent.joinToString(",")
        }
    }

    private fun notifyKeyFor(prayer: PrayerType): Preferences.Key<Boolean>? = when (prayer) {
        PrayerType.FAJR -> Keys.NOTIFY_FAJR
        PrayerType.DHUHR -> Keys.NOTIFY_DHUHR
        PrayerType.ASR -> Keys.NOTIFY_ASR
        PrayerType.MAGHRIB -> Keys.NOTIFY_MAGHRIB
        PrayerType.ISHA -> Keys.NOTIFY_ISHA
        PrayerType.SUNRISE -> null
    }

    /** تعديل يدوي بالدقائق لصلاة واحدة، محصور في المدى المسموح. */
    suspend fun setPrayerOffset(prayer: PrayerType, minutes: Int) {
        val key = when (prayer) {
            PrayerType.FAJR -> Keys.OFFSET_FAJR
            PrayerType.DHUHR -> Keys.OFFSET_DHUHR
            PrayerType.ASR -> Keys.OFFSET_ASR
            PrayerType.MAGHRIB -> Keys.OFFSET_MAGHRIB
            PrayerType.ISHA -> Keys.OFFSET_ISHA
            PrayerType.SUNRISE -> return
        }
        val value = PrayerOffsets.clamp(minutes)
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs[key] = value
        }
    }

    suspend fun resetPrayerOffsets() {
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs.remove(Keys.OFFSET_FAJR)
            prefs.remove(Keys.OFFSET_DHUHR)
            prefs.remove(Keys.OFFSET_ASR)
            prefs.remove(Keys.OFFSET_MAGHRIB)
            prefs.remove(Keys.OFFSET_ISHA)
        }
    }

    /** يحفظ اسم ملف الأذان اللي اختاره المستخدم من جهازه مع اسمه المعروض. */
    suspend fun setCustomAdhan(fileName: String, displayName: String) {
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_ADHAN_FILE] = fileName
            prefs[Keys.CUSTOM_ADHAN_NAME] = displayName
        }
    }

    suspend fun clearCustomAdhan() {
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_ADHAN_FILE)
            prefs.remove(Keys.CUSTOM_ADHAN_NAME)
            if (prefs[Keys.ADHAN_SOUND_ID] == "custom") {
                prefs[Keys.ADHAN_SOUND_ID] = "mecca"
            }
        }
    }

    suspend fun setAdhanSoundId(soundId: String) {
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs[Keys.ADHAN_SOUND_ID] = soundId
        }
    }

    /** تشغيل أو إيقاف الوضع الليلي التلقائي بعد المغرب. */
    suspend fun setAutoNightMode(enabled: Boolean) {
        context.prayerPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTO_NIGHT_MODE] = enabled
        }
    }

    private companion object {
        const val MIN_HIJRI_OFFSET = -2
        const val MAX_HIJRI_OFFSET = 2
    }
}
