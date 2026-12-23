package com.sihamalislam.quran.core.design.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import com.sihamalislam.quran.features.prayer.data.EgyptianCitiesCatalog
import com.sihamalislam.quran.features.prayer.domain.calculator.PrayerTimeCalculator
import com.sihamalislam.quran.features.prayer.domain.model.City
import com.sihamalislam.quran.features.prayer.domain.model.PrayerPreferences
import com.sihamalislam.quran.features.prayer.domain.model.PrayerTimes
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * الوضع الليلي التلقائي: يبدأ بعد المغرب وينتهي عند فجر اليوم التالي.
 *
 * المواقيت تُحسب بنفس [PrayerTimeCalculator] المستخدم في الشاشة والويدجت، بنفس المدينة
 * وطريقة الحساب ومذهب العصر والتعديلات اليدوية المحفوظة في تفضيلات المستخدم.
 *
 * القاعدة لا تنازع مفتاح المظهر اليدوي: لا تعمل إلا عندما يكون المظهر على «النظام»،
 * فإن اختار المستخدم فاتحاً أو داكناً أو ليلياً دافئاً بيده بقي اختياره كما هو.
 */
object AutoNightMode {

    /** المدينة الفعّالة: موقع GPS إن كان مفعّلاً، وإلا المدينة المختارة من القائمة. */
    fun cityFor(preferences: PrayerPreferences): City {
        val latitude = preferences.customLatitude
        val longitude = preferences.customLongitude
        return if (preferences.useGps && latitude != null && longitude != null) {
            City(
                id = "gps_location",
                arabicName = preferences.customCityName ?: "الموقع الحالي (GPS)",
                country = "تحديد آلي",
                latitude = latitude,
                longitude = longitude,
                timeZoneId = ZoneId.systemDefault().id
            )
        } else {
            EgyptianCitiesCatalog.findCityById(preferences.selectedCityId)
        }
    }

    fun zoneFor(preferences: PrayerPreferences): ZoneId =
        runCatching { ZoneId.of(cityFor(preferences).timeZoneId) }.getOrDefault(ZoneId.systemDefault())

    private fun timesFor(
        date: LocalDate,
        city: City,
        preferences: PrayerPreferences
    ): PrayerTimes = PrayerTimeCalculator.calculate(
        date = date,
        latitude = city.latitude,
        longitude = city.longitude,
        timeZoneId = city.timeZoneId,
        calculationMethod = preferences.calculationMethod,
        asrMethod = preferences.asrJuristicMethod,
        hijriDayOffset = preferences.hijriDayOffset,
        offsets = preferences.offsets
    )

    /** هل نحن الآن بين المغرب والفجر؟ */
    fun isNight(now: ZonedDateTime, preferences: PrayerPreferences): Boolean {
        val city = cityFor(preferences)
        val today = timesFor(now.toLocalDate(), city, preferences)
        val zone = now.zone
        val fajr = now.toLocalDate().atTime(today.fajr).atZone(zone)
        val maghrib = now.toLocalDate().atTime(today.maghrib).atZone(zone)
        return if (now.isBefore(fajr)) {
            true
        } else {
            !now.isBefore(maghrib)
        }
    }

    fun isNightNow(preferences: PrayerPreferences): Boolean =
        isNight(ZonedDateTime.now(zoneFor(preferences)), preferences)

    /** الوقت المتبقي حتى أقرب تبديل (فجر أو مغرب)، لتستيقظ الشاشة عنده بدل التحديث كل دقيقة. */
    fun millisUntilNextSwitch(now: ZonedDateTime, preferences: PrayerPreferences): Long {
        val city = cityFor(preferences)
        val zone = now.zone
        val date = now.toLocalDate()
        val today = timesFor(date, city, preferences)
        val fajr = date.atTime(today.fajr).atZone(zone)
        val maghrib = date.atTime(today.maghrib).atZone(zone)
        val next = listOf(fajr, maghrib).firstOrNull { it.isAfter(now) } ?: run {
            val tomorrow = timesFor(date.plusDays(1), city, preferences)
            date.plusDays(1).atTime(tomorrow.fajr).atZone(zone)
        }
        return Duration.between(now, next).toMillis().coerceAtLeast(1_000L)
    }
}

/**
 * المظهر الفعّال بعد تطبيق الوضع الليلي التلقائي.
 * إن كان الوضع التلقائي مغلقاً أو كان المستخدم قد اختار مظهراً بيده، يُعاد الاختيار كما هو.
 */
@Composable
fun rememberEffectiveThemeMode(
    themeMode: ReadingThemeMode,
    prayerPreferences: PrayerPreferences
): ReadingThemeMode {
    if (!prayerPreferences.autoNightMode || themeMode != ReadingThemeMode.SYSTEM) {
        return themeMode
    }

    var isNight by remember(prayerPreferences) {
        mutableStateOf(AutoNightMode.isNightNow(prayerPreferences))
    }

    LaunchedEffect(prayerPreferences) {
        while (true) {
            val now = ZonedDateTime.now(AutoNightMode.zoneFor(prayerPreferences))
            isNight = AutoNightMode.isNight(now, prayerPreferences)
            delay(AutoNightMode.millisUntilNextSwitch(now, prayerPreferences))
        }
    }

    return if (isNight) ReadingThemeMode.DARK else themeMode
}
