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
import com.sihamalislam.quran.features.prayer.domain.model.PrayerPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.prayerPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "siham_prayer_preferences"
)

/**
 * حفظ وقراءة تفضيلات مواقيت الصلاة والقبلة: المدينة، طريقة الحساب، مذهب العصر،
 * تعديل التقويم الهجري، وموقع GPS إن اختاره المستخدم.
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
            customCityName = prefs[Keys.CUSTOM_CITY_NAME]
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

    private companion object {
        const val MIN_HIJRI_OFFSET = -2
        const val MAX_HIJRI_OFFSET = 2
    }
}
