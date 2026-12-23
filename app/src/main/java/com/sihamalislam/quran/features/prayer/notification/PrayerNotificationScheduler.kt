package com.sihamalislam.quran.features.prayer.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.sihamalislam.quran.features.prayer.data.EgyptianCitiesCatalog
import com.sihamalislam.quran.features.prayer.data.PrayerPreferencesRepository
import com.sihamalislam.quran.features.prayer.domain.calculator.PrayerTimeCalculator
import com.sihamalislam.quran.features.prayer.domain.model.City
import com.sihamalislam.quran.features.prayer.domain.model.PrayerPreferences
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import com.sihamalislam.quran.features.prayer.ui.components.formatTime12h
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

data class ScheduledPrayerAlarm(
    val prayer: PrayerType,
    val triggerAtMillis: Long,
    val localDate: LocalDate,
    val formattedTime: String,
    val cityName: String
)

object PrayerNotificationScheduler {

    const val CHANNEL_ID = "siham_prayer_adhan_notifications"
    const val SILENT_CHANNEL_ID = "siham_prayer_silent_notifications"
    const val CHANNEL_ID = "siham_prayer_adhan_v2"
    const val LEGACY_CHANNEL_ID = "siham_prayer_adhan_notifications"
    const val DAILY_RESCHEDULE_WORK_NAME = "siham_prayer_daily_reschedule"

    const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
    const val EXTRA_PRAYER_ARABIC_NAME = "extra_prayer_arabic_name"
    const val EXTRA_FORMATTED_TIME = "extra_formatted_time"
    const val EXTRA_CITY_NAME = "extra_city_name"
    const val EXTRA_ADHAN_SOUND_ID = "extra_adhan_sound_id"
    const val EXTRA_ADHAN_FILE_PATH = "extra_adhan_file_path"

    fun ensureNotificationChannel(context: Context): String {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (manager != null && manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "مواقيت الصلاة والأذان",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات دخول أوقات الصلوات الخمس حسب المدينة وطريقة الحساب"
                enableVibration(true)
                // الصوت يشغّله AdhanPlaybackService كاملًا، فالقناة نفسها صامتة
                // حتى لا يشتغل صوتان مع بعض.
                setSound(null, null)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
        // القناة القديمة كانت بنغمة إشعار افتراضية؛ نحذفها حتى لا تتكرر الأصوات.
        runCatching { manager?.deleteNotificationChannel(LEGACY_CHANNEL_ID) }
        return CHANNEL_ID
    }

    /** قناة تنبيه صامتة لمن اختار «تنبيه صامت» لصلاة معيّنة. */
    fun ensureSilentChannel(context: Context): String {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (manager != null && manager.getNotificationChannel(SILENT_CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                SILENT_CHANNEL_ID,
                "تنبيهات المواقيت الصامتة",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "تنبيهات دخول وقت الصلاة بلا صوت للصلوات التي اخترت لها تنبيهاً صامتاً"
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }
        return SILENT_CHANNEL_ID
    }

    /**
     * يحسب أقرب موعد قادم لكل صلاة من الصلوات الخمس المفعّلة في التفضيلات.
     */
    fun computeUpcomingAlarms(
        prefs: PrayerPreferences,
        now: ZonedDateTime = ZonedDateTime.now()
    ): List<ScheduledPrayerAlarm> {
        if (!prefs.notificationsEnabled) return emptyList()

        val city = resolveCity(prefs)
        val cityZone = runCatching { ZoneId.of(city.timeZoneId) }.getOrDefault(now.zone)
        val nowInCity = now.withZoneSameInstant(cityZone)
        val today = nowInCity.toLocalDate()
        val tomorrow = today.plusDays(1)

        val todayTimes = PrayerTimeCalculator.calculate(
            date = today,
            latitude = city.latitude,
            longitude = city.longitude,
            timeZoneId = cityZone.id,
            calculationMethod = prefs.calculationMethod,
            asrMethod = prefs.asrJuristicMethod,
            hijriDayOffset = prefs.hijriDayOffset,
            offsets = prefs.offsets
        )
        val tomorrowTimes = PrayerTimeCalculator.calculate(
            date = tomorrow,
            latitude = city.latitude,
            longitude = city.longitude,
            timeZoneId = cityZone.id,
            calculationMethod = prefs.calculationMethod,
            asrMethod = prefs.asrJuristicMethod,
            hijriDayOffset = prefs.hijriDayOffset,
            offsets = prefs.offsets
        )

        return PrayerType.dailyObligatoryPrayers.mapNotNull { prayer ->
            if (!prefs.isNotificationEnabledFor(prayer)) return@mapNotNull null

            val todayTime = todayTimes.timeFor(prayer)
            val todayCandidate = ZonedDateTime.of(today, todayTime, cityZone)

            val (targetZdt, displayTime) = if (todayCandidate.isAfter(now)) {
                todayCandidate to todayTime
            } else {
                val tmrTime = tomorrowTimes.timeFor(prayer)
                ZonedDateTime.of(tomorrow, tmrTime, cityZone) to tmrTime
            }

            ScheduledPrayerAlarm(
                prayer = prayer,
                triggerAtMillis = targetZdt.toInstant().toEpochMilli(),
                localDate = targetZdt.toLocalDate(),
                formattedTime = formatTime12h(displayTime),
                cityName = city.arabicName
            )
        }.sortedBy { it.triggerAtMillis }
    }

    suspend fun rescheduleFromPreferences(context: Context) {
        val appContext = context.applicationContext
        val prefs = PrayerPreferencesRepository(appContext).preferences.first()
        reschedule(appContext, prefs)
    }

    fun reschedule(context: Context, prefs: PrayerPreferences) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val workManager = runCatching { WorkManager.getInstance(appContext) }.getOrNull()

        // Cancel existing alarms first so disabled prayers don't fire stale intents
        if (alarmManager != null) {
            PrayerType.dailyObligatoryPrayers.forEach { prayer ->
                alarmManager.cancel(buildPendingIntent(appContext, prayer, null))
            }
        }

        if (!prefs.notificationsEnabled) {
            workManager?.cancelUniqueWork(DAILY_RESCHEDULE_WORK_NAME)
            return
        }

        ensureNotificationChannel(appContext)
        val upcomingAlarms = computeUpcomingAlarms(prefs)

        if (alarmManager != null) {
            upcomingAlarms.forEach { alarm ->
                val customPath = com.sihamalislam.quran.features.prayer.adhan.CustomAdhanStore
                    .absolutePath(appContext, prefs.customAdhanFileName)
                val pendingIntent = buildPendingIntent(
                    appContext,
                    alarm.prayer,
                    alarm,
                    prefs.adhanSoundId,
                    customPath
                )
                scheduleAlarmCompat(appContext, alarmManager, alarm.triggerAtMillis, pendingIntent)
            }
        }

        // WorkManager fallback ensures alarms stay refreshed across days even under aggressive OEM power saving
        if (workManager != null) {
            val request = PeriodicWorkRequestBuilder<PrayerRescheduleWorker>(12, TimeUnit.HOURS)
                .addTag(DAILY_RESCHEDULE_WORK_NAME)
                .build()
            workManager.enqueueUniquePeriodicWork(
                DAILY_RESCHEDULE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }

    private fun scheduleAlarmCompat(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val showIntent = PendingIntent.getActivity(
            context,
            SHOW_INTENT_REQUEST_CODE,
            Intent(context, com.example.MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        // setAlarmClock هو الأدق، ويظهر أيقونة المنبه في شريط الحالة،
        // ويسمح بتشغيل خدمة الأذان من الخلفية على أندرويد ١٢+.
        val alarmClockSet = runCatching {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                pendingIntent
            )
        }.isSuccess
        if (alarmClockSet) return

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }
        if (canExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Fall back to inexact allow-while-idle below
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    private fun buildPendingIntent(
        context: Context,
        prayer: PrayerType,
        alarm: ScheduledPrayerAlarm?,
        soundId: String? = null,
        customFilePath: String? = null
    ): PendingIntent {
        val intent = Intent(context, PrayerNotificationReceiver::class.java).apply {
            putExtra(EXTRA_PRAYER_TYPE, prayer.name)
            if (alarm != null) {
                putExtra(EXTRA_PRAYER_ARABIC_NAME, prayer.arabicName)
                putExtra(EXTRA_FORMATTED_TIME, alarm.formattedTime)
                putExtra(EXTRA_CITY_NAME, alarm.cityName)
            }
            soundId?.let { putExtra(EXTRA_ADHAN_SOUND_ID, it) }
            customFilePath?.let { putExtra(EXTRA_ADHAN_FILE_PATH, it) }
        }
        val requestCode = REQUEST_CODE_BASE + prayer.ordinal
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun resolveCity(prefs: PrayerPreferences): City {
        return if (prefs.useGps && prefs.customLatitude != null && prefs.customLongitude != null) {
            City(
                id = "gps_location",
                arabicName = prefs.customCityName ?: "الموقع الحالي (GPS)",
                country = "تحديد آلي",
                latitude = prefs.customLatitude,
                longitude = prefs.customLongitude,
                timeZoneId = ZoneId.systemDefault().id
            )
        } else {
            EgyptianCitiesCatalog.findCityById(prefs.selectedCityId)
        }
    }

    private const val REQUEST_CODE_BASE = 5100
    private const val SHOW_INTENT_REQUEST_CODE = 6200
}
