package com.sihamalislam.quran.features.prayer.domain.model

import java.time.LocalDate
import java.time.LocalTime

/**
 * المواقيت الستة التي تعرضها شاشة مواقيت الصلاة، بالترتيب الزمني نفسه.
 */
enum class PrayerType(val arabicName: String) {
    FAJR("الفجر"),
    SUNRISE("الشروق"),
    DHUHR("الظهر"),
    ASR("العصر"),
    MAGHRIB("المغرب"),
    ISHA("العشاء");

    companion object {
        /** الصلوات الخمس المفروضة (بدون الشروق) المستخدمة في تنبيهات الأذان. */
        val dailyObligatoryPrayers: List<PrayerType> = listOf(
            FAJR,
            DHUHR,
            ASR,
            MAGHRIB,
            ISHA
        )
    }
}

/**
 * طريقة التنبيه لكل صلاة: أذان بصوت، أو تنبيه صامت، أو بلا تنبيه.
 * الوضع يُشتق من التفضيلات المحفوظة نفسها ([PrayerPreferences.alertModeFor])،
 * فلا توجد نسخة ثانية من الإعدادات.
 */
enum class PrayerAlertMode(val arabicLabel: String) {
    ADHAN("أذان"),
    SILENT_NOTIFICATION("تنبيه صامت"),
    OFF("صامت")
}

/**
 * طرق الحساب الفلكية المعتمدة في التطبيق.
 * كل طريقة تُقابل طريقة حساب في مكتبة adhan، والزوايا تأتي من المكتبة نفسها.
 */
enum class CalculationMethod(val arabicName: String) {
    EGYPTIAN("الهيئة المصرية العامة للمساحة"),
    MUSLIM_WORLD_LEAGUE("رابطة العالم الإسلامي"),
    UMM_AL_QURA("أم القرى (مكة المكرمة)"),
    KARACHI("جامعة العلوم الإسلامية بكراتشي"),
    NORTH_AMERICA("الجمعية الإسلامية لأمريكا الشمالية (ISNA)"),
    DUBAI("هيئة دبي")
}

/**
 * مذهب حساب وقت العصر: الجمهور (الشافعي والمالكي والحنبلي) أو الحنفي.
 */
enum class AsrJuristicMethod(val arabicName: String) {
    STANDARD("الجمهور (الشافعي والمالكي والحنبلي)"),
    HANAFI("الحنفي")
}

/**
 * مدينة أو محافظة لها إحداثياتها ومنطقتها الزمنية.
 * [timeZoneId] هو معرّف IANA، وبه يُحوَّل وقت الصلاة إلى التوقيت المحلي مع مراعاة التوقيت الصيفي.
 */
data class City(
    val id: String,
    val arabicName: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String = DEFAULT_TIME_ZONE_ID
) {
    companion object {
        const val DEFAULT_TIME_ZONE_ID = "Africa/Cairo"
    }
}

/**
 * مواقيت يوم واحد بعد تحويلها إلى التوقيت المحلي للمدينة، مع نصوص التاريخ المعروضة.
 */
data class PrayerTimes(
    val date: LocalDate,
    val fajr: LocalTime,
    val sunrise: LocalTime,
    val dhuhr: LocalTime,
    val asr: LocalTime,
    val maghrib: LocalTime,
    val isha: LocalTime,
    val gregorianDateText: String,
    val hijriDateText: String
) {
    /** المواقيت مرتبة زمنياً، ومنها الشروق لأنه معروض في الشاشة. */
    val orderedTimes: List<Pair<PrayerType, LocalTime>>
        get() = listOf(
            PrayerType.FAJR to fajr,
            PrayerType.SUNRISE to sunrise,
            PrayerType.DHUHR to dhuhr,
            PrayerType.ASR to asr,
            PrayerType.MAGHRIB to maghrib,
            PrayerType.ISHA to isha
        )

    fun timeFor(prayer: PrayerType): LocalTime = when (prayer) {
        PrayerType.FAJR -> fajr
        PrayerType.SUNRISE -> sunrise
        PrayerType.DHUHR -> dhuhr
        PrayerType.ASR -> asr
        PrayerType.MAGHRIB -> maghrib
        PrayerType.ISHA -> isha
    }
}

/**
 * الصلاة القادمة والوقت المتبقي عليها، والصلاة الحالية التي نحن في وقتها.
 */
data class NextPrayerInfo(
    val currentPrayer: PrayerType,
    val nextPrayer: PrayerType,
    val nextPrayerTime: LocalTime,
    val remainingMillis: Long
)

/**
 * تفضيلات المستخدم لمواقيت الصلاة والقبلة والتنبيهات، محفوظة في DataStore.
 */
data class PrayerPreferences(
    val selectedCityId: String = DEFAULT_CITY_ID,
    val calculationMethod: CalculationMethod = CalculationMethod.EGYPTIAN,
    val asrJuristicMethod: AsrJuristicMethod = AsrJuristicMethod.STANDARD,
    val hijriDayOffset: Int = 0,
    val useGps: Boolean = false,
    val customLatitude: Double? = null,
    val customLongitude: Double? = null,
    val customCityName: String? = null,
    val notificationsEnabled: Boolean = false,
    val notifyFajr: Boolean = true,
    val notifyDhuhr: Boolean = true,
    val notifyAsr: Boolean = true,
    val notifyMaghrib: Boolean = true,
    val notifyIsha: Boolean = true,
    /** أسماء الصلوات التي تُنبَّه بصمت (تنبيه بلا صوت) بدلاً من الأذان. */
    val silentPrayers: Set<String> = emptySet(),
    val offsets: PrayerOffsets = PrayerOffsets(),
    val adhanSoundId: String = "mecca",
    val customAdhanFileName: String? = null,
    val customAdhanDisplayName: String? = null,
    /** الوضع الليلي التلقائي بعد المغرب، ويُطبَّق عندما يكون المظهر على «النظام». */
    val autoNightMode: Boolean = true
) {
    fun isNotificationEnabledFor(prayer: PrayerType): Boolean {
        if (!notificationsEnabled) return false
        return isPrayerToggleActive(prayer)
    }

    /** وضع التنبيه الفعلي لهذه الصلاة كما هو محفوظ في التفضيلات. */
    fun alertModeFor(prayer: PrayerType): PrayerAlertMode = when {
        !isPrayerToggleActive(prayer) -> PrayerAlertMode.OFF
        prayer.name in silentPrayers -> PrayerAlertMode.SILENT_NOTIFICATION
        else -> PrayerAlertMode.ADHAN
    }

    fun isPrayerToggleActive(prayer: PrayerType): Boolean = when (prayer) {
        PrayerType.FAJR -> notifyFajr
        PrayerType.SUNRISE -> false
        PrayerType.DHUHR -> notifyDhuhr
        PrayerType.ASR -> notifyAsr
        PrayerType.MAGHRIB -> notifyMaghrib
        PrayerType.ISHA -> notifyIsha
    }

    companion object {
        const val DEFAULT_CITY_ID = "cairo"
    }
}
