package com.sihamalislam.quran.features.prayer.domain.calculator

import com.batoulapps.adhan.CalculationMethod as AdhanCalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes as AdhanPrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.sihamalislam.quran.features.prayer.domain.model.AsrJuristicMethod
import com.sihamalislam.quran.features.prayer.domain.model.CalculationMethod
import com.sihamalislam.quran.features.prayer.domain.model.PrayerOffsets
import com.sihamalislam.quran.features.prayer.domain.model.NextPrayerInfo
import com.sihamalislam.quran.features.prayer.domain.model.PrayerTimes
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.util.Date

/**
 * حساب مواقيت الصلاة عبر مكتبة adhan (com.batoulapps.adhan)، فلا توجد حسابات فلكية مكتوبة يدوياً.
 *
 * كل مواقيت المكتبة تُرجع لحظات زمنية مطلقة، ثم تُحوَّل إلى التوقيت المحلي للمدينة بمنطقتها الزمنية
 * ([ZoneId]) حتى يعمل التوقيت الصيفي المصري تلقائياً.
 */
object PrayerTimeCalculator {

    private val FALLBACK_ZONE: ZoneId = ZoneId.of("Africa/Cairo")

    /**
     * ذاكرة مؤقتة لمواقيت يوم واحد لمدينة واحدة.
     *
     * الحساب دالة خالصة لمدخلاته، وكل ما يؤثر فيه (التاريخ، الإحداثيات، المنطقة الزمنية، طريقة
     * الحساب، المذهب، تعديل التاريخ الهجري، والتعديلات اليدوية بالدقائق) جزء من مفتاح الذاكرة،
     * فأي تغيير في الإعدادات يعطي مفتاحاً جديداً تلقائياً ولا يُخدم نتيجة قديمة.
     * الصلاحية ٢٤ ساعة: المدخلات نفسها لا تتغير، والصلاحية موجودة فقط حتى لا يبقى شيء محسوب
     * قبل تغيير في قواعد التوقيت الصيفي محفوظاً للأبد.
     */
    private const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L
    private const val CACHE_LIMIT = 32
    private val cacheLock = Any()
    private val cache = object : LinkedHashMap<CacheKey, CacheEntry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey, CacheEntry>): Boolean =
            size > CACHE_LIMIT
    }

    private data class CacheKey(
        val date: LocalDate,
        val latitude: Double,
        val longitude: Double,
        val timeZoneId: String,
        val calculationMethod: CalculationMethod,
        val asrMethod: AsrJuristicMethod,
        val hijriDayOffset: Int,
        val offsets: PrayerOffsets
    )

    private data class CacheEntry(
        val computedAtMillis: Long,
        val times: PrayerTimes
    )

    private val ARABIC_WEEKDAYS = listOf(
        "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد"
    )

    private val ARABIC_GREGORIAN_MONTHS = listOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    private val ARABIC_HIJRI_MONTHS = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    /**
     * مواقيت يوم واحد لمدينة محددة.
     *
     * @param date التاريخ الميلادي المطلوب (يوم محلي في المدينة).
     * @param timeZoneId معرّف منطقة IANA للمدينة، مثل "Africa/Cairo".
     * @param hijriDayOffset أيام تُضاف أو تُطرح من التاريخ الهجري المعروض فقط.
     */
    fun calculate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        timeZoneId: String,
        calculationMethod: CalculationMethod,
        asrMethod: AsrJuristicMethod,
        hijriDayOffset: Int,
        offsets: PrayerOffsets = PrayerOffsets()
    ): PrayerTimes {
        val cacheKey = CacheKey(
            date = date,
            latitude = latitude,
            longitude = longitude,
            timeZoneId = timeZoneId,
            calculationMethod = calculationMethod,
            asrMethod = asrMethod,
            hijriDayOffset = hijriDayOffset,
            offsets = offsets
        )
        val nowMillis = System.currentTimeMillis()
        synchronized(cacheLock) {
            val cached = cache[cacheKey]
            if (cached != null && nowMillis - cached.computedAtMillis < CACHE_TTL_MS) {
                return cached.times
            }
        }

        val zone = resolveZone(timeZoneId)
        val parameters = parametersFor(calculationMethod, asrMethod)

        val adhanTimes = AdhanPrayerTimes(
            Coordinates(latitude, longitude),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            parameters
        )

        val computed = PrayerTimes(
            date = date,
            fajr = adhanTimes.fajr.toLocalTime(zone).shiftedBy(offsets.fajr),
            sunrise = adhanTimes.sunrise.toLocalTime(zone),
            dhuhr = adhanTimes.dhuhr.toLocalTime(zone).shiftedBy(offsets.dhuhr),
            asr = adhanTimes.asr.toLocalTime(zone).shiftedBy(offsets.asr),
            maghrib = adhanTimes.maghrib.toLocalTime(zone).shiftedBy(offsets.maghrib),
            isha = adhanTimes.isha.toLocalTime(zone).shiftedBy(offsets.isha),
            gregorianDateText = formatGregorianDate(date),
            hijriDateText = formatHijriDate(date, hijriDayOffset)
        )
        synchronized(cacheLock) {
            cache[cacheKey] = CacheEntry(computedAtMillis = nowMillis, times = computed)
        }
        return computed
    }

    /** يزيح الوقت بالدقائق حسب التعديل اليدوي للمستخدم. */
    private fun LocalTime.shiftedBy(minutes: Int): LocalTime =
        if (minutes == 0) this else this.plusMinutes(minutes.toLong())

    /**
     * الصلاة القادمة والوقت المتبقي عليها.
     *
     * يُبنى خط زمني من مواقيت اليوم ثم مواقيت الغد، وتُختار أول صلاة لم يحن وقتها بعد.
     * إن انتهت مواقيت الغد أيضاً (كأن تُركت الشاشة مفتوحة أياماً) نُكمل على فجر اليوم التالي لآخر ميعاد معروف.
     */
    fun getNextPrayerInfo(
        currentDateTime: LocalDateTime,
        todayTimes: PrayerTimes,
        tomorrowTimes: PrayerTimes
    ): NextPrayerInfo {
        val timeline = buildList {
            todayTimes.orderedTimes.forEach { (type, time) ->
                add(type to LocalDateTime.of(todayTimes.date, time))
            }
            tomorrowTimes.orderedTimes.forEach { (type, time) ->
                add(type to LocalDateTime.of(tomorrowTimes.date, time))
            }
        }.sortedBy { it.second }

        val upcoming = timeline.firstOrNull { it.second.isAfter(currentDateTime) }
        if (upcoming != null) {
            val previous = timeline.lastOrNull { !it.second.isAfter(currentDateTime) }?.first
                ?: PrayerType.ISHA
            return NextPrayerInfo(
                currentPrayer = previous,
                nextPrayer = upcoming.first,
                nextPrayerTime = upcoming.second.toLocalTime(),
                remainingMillis = Duration.between(currentDateTime, upcoming.second).toMillis().coerceAtLeast(0L)
            )
        }

        // الحالة الاحتياطية: كل المواقيت المعروفة مضت، فنحسب فجر اليوم التالي لآخر يوم متاح.
        val lastKnown = timeline.lastOrNull()
        val lastDate = lastKnown?.second?.toLocalDate() ?: currentDateTime.toLocalDate()
        var nextFajrDateTime = LocalDateTime.of(lastDate.plusDays(1), tomorrowTimes.fajr)
        var guard = 0
        while (!nextFajrDateTime.isAfter(currentDateTime) && guard < 7) {
            nextFajrDateTime = nextFajrDateTime.plusDays(1)
            guard++
        }

        return NextPrayerInfo(
            currentPrayer = lastKnown?.first ?: PrayerType.ISHA,
            nextPrayer = PrayerType.FAJR,
            nextPrayerTime = nextFajrDateTime.toLocalTime(),
            remainingMillis = Duration.between(currentDateTime, nextFajrDateTime).toMillis().coerceAtLeast(0L)
        )
    }

    /** خريطة طريقة الحساب في التطبيق إلى طريقة adhan، ومذهب العصر إلى Madhab. */
    internal fun parametersFor(
        calculationMethod: CalculationMethod,
        asrMethod: AsrJuristicMethod
    ): CalculationParameters {
        val parameters = calculationMethod.toAdhanMethod().parameters
        parameters.madhab = when (asrMethod) {
            AsrJuristicMethod.STANDARD -> Madhab.SHAFI
            AsrJuristicMethod.HANAFI -> Madhab.HANAFI
        }
        parameters.highLatitudeRule = HighLatitudeRule.SEVENTH_OF_THE_NIGHT
        return parameters
    }

    internal fun CalculationMethod.toAdhanMethod(): AdhanCalculationMethod = when (this) {
        CalculationMethod.EGYPTIAN -> AdhanCalculationMethod.EGYPTIAN
        CalculationMethod.MUSLIM_WORLD_LEAGUE -> AdhanCalculationMethod.MUSLIM_WORLD_LEAGUE
        CalculationMethod.UMM_AL_QURA -> AdhanCalculationMethod.UMM_AL_QURA
        CalculationMethod.KARACHI -> AdhanCalculationMethod.KARACHI
        CalculationMethod.NORTH_AMERICA -> AdhanCalculationMethod.NORTH_AMERICA
        CalculationMethod.DUBAI -> AdhanCalculationMethod.DUBAI
    }

    private fun resolveZone(timeZoneId: String): ZoneId =
        runCatching { ZoneId.of(timeZoneId) }.getOrDefault(FALLBACK_ZONE)

    private fun Date.toLocalTime(zone: ZoneId): LocalTime =
        toInstant().atZone(zone).toLocalTime().truncatedTo(ChronoUnit.MINUTES)

    private fun formatGregorianDate(date: LocalDate): String {
        val weekday = ARABIC_WEEKDAYS.getOrElse(date.dayOfWeek.value - 1) { "" }
        val month = ARABIC_GREGORIAN_MONTHS.getOrElse(date.monthValue - 1) { "" }
        return "$weekday ${date.dayOfMonth} $month ${date.year}"
    }

    /** التاريخ الهجري (أم القرى عبر java.time) مع تعديل الأيام الذي يختاره المستخدم. */
    private fun formatHijriDate(date: LocalDate, hijriDayOffset: Int): String {
        val hijri = HijrahDate.from(date.plusDays(hijriDayOffset.toLong()))
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        val monthIndex = hijri.get(ChronoField.MONTH_OF_YEAR) - 1
        val month = ARABIC_HIJRI_MONTHS.getOrElse(monthIndex) { "" }
        val year = hijri.get(ChronoField.YEAR)
        return "$day $month $year هـ"
    }
}
