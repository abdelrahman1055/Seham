package com.sihamalislam.quran.features.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import com.example.R
import com.sihamalislam.quran.features.prayer.data.EgyptianCitiesCatalog
import com.sihamalislam.quran.features.prayer.data.PrayerPreferencesRepository
import com.sihamalislam.quran.features.prayer.domain.calculator.PrayerTimeCalculator
import com.sihamalislam.quran.features.prayer.domain.model.City
import com.sihamalislam.quran.features.prayer.domain.model.PrayerPreferences
import com.sihamalislam.quran.features.prayer.ui.components.formatTime12h
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * ويدجت الشاشة الرئيسية: اسم الصلاة القادمة ووقتها والوقت المتبقي عليها.
 *
 * العدّاد عنصر Chronometer في وضع العدّاد التنازلي، فيتحدّث بنفسه كل ثانية دون فتح التطبيق
 * ودون أي مؤقّتات داخل التطبيق. أمّا الانتقال إلى الصلاة التالية فيحدث بمنبّه واحد يُضبط على
 * وقت الصلاة القادمة، ثم يعيد الويدجت جدولة نفسه للصلاة التي تليها.
 *
 * المواقيت تأتي من نفس حساب [PrayerTimeCalculator] المستخدم في التطبيق، بنفس المدينة
 * وطريقة الحساب ومذهب العصر وتعديل التقويم الهجري المحفوظة في تفضيلات المستخدم.
 */
class NextPrayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            refresh(context)
        }
    }

    companion object {
        /** إجراء داخلي يوقظ الويدجت عند دخول وقت الصلاة القادمة. */
        const val ACTION_REFRESH = "com.sihamalislam.quran.widget.ACTION_REFRESH"

        /** رابط فتح شاشة المواقيت مباشرة عند الضغط على الويدجت. */
        private const val PRAYER_TIMES_DEEP_LINK = "siham://prayer-times"

        private const val REQUEST_CODE_REFRESH = 5300
        private const val REQUEST_CODE_OPEN = 5301

        private val workScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** يحدّث كل نسخ الويدجت الموجودة على الشاشة الرئيسية. */
        fun refresh(context: Context) {
            val appContext = context.applicationContext
            workScope.launch {
                runCatching { render(appContext) }
            }
        }

        private suspend fun render(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val component = ComponentName(context, NextPrayerWidgetProvider::class.java)
            val widgetIds = manager.getAppWidgetIds(component)
            if (widgetIds.isEmpty()) return

            val preferences = PrayerPreferencesRepository(context).preferences.first()
            val city = resolveCity(preferences)
            val zone = runCatching { ZoneId.of(city.timeZoneId) }.getOrDefault(ZoneId.systemDefault())
            val now = LocalDateTime.now(zone)

            val todayTimes = PrayerTimeCalculator.calculate(
                date = now.toLocalDate(),
                latitude = city.latitude,
                longitude = city.longitude,
                timeZoneId = zone.id,
                calculationMethod = preferences.calculationMethod,
                asrMethod = preferences.asrJuristicMethod,
                hijriDayOffset = preferences.hijriDayOffset
            )
            val tomorrowTimes = PrayerTimeCalculator.calculate(
                date = now.toLocalDate().plusDays(1),
                latitude = city.latitude,
                longitude = city.longitude,
                timeZoneId = zone.id,
                calculationMethod = preferences.calculationMethod,
                asrMethod = preferences.asrJuristicMethod,
                hijriDayOffset = preferences.hijriDayOffset
            )
            val nextPrayer = PrayerTimeCalculator.getNextPrayerInfo(now, todayTimes, tomorrowTimes)

            val views = RemoteViews(context.packageName, R.layout.widget_next_prayer).apply {
                setTextViewText(R.id.widget_prayer_name, nextPrayer.nextPrayer.arabicName)
                setTextViewText(
                    R.id.widget_prayer_time,
                    "${formatTime12h(nextPrayer.nextPrayerTime)} • ${city.arabicName}"
                )
                val countdownBase = SystemClock.elapsedRealtime() +
                    nextPrayer.remainingMillis.coerceAtLeast(0L)
                setChronometer(R.id.widget_countdown, countdownBase, "%s", true)
                setChronometerCountDown(R.id.widget_countdown, true)
                setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context))
            }

            widgetIds.forEach { widgetId ->
                manager.updateAppWidget(widgetId, views)
            }

            scheduleNextRefresh(context, nextPrayer.remainingMillis)
        }

        /** منبّه واحد عند وقت الصلاة القادمة، ثم يعيد الويدجت جدولة نفسه من جديد. */
        private fun scheduleNextRefresh(context: Context, remainingMillis: Long) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val triggerAt = System.currentTimeMillis() + remainingMillis.coerceAtLeast(1_000L)
            val pendingIntent = refreshPendingIntent(context)

            val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
            } else {
                true
            }

            if (canScheduleExact) {
                val scheduled = runCatching {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAt,
                        pendingIntent
                    )
                }.isSuccess
                if (scheduled) return
            }

            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        }

        private fun refreshPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, NextPrayerWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_REFRESH,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun openAppPendingIntent(context: Context): PendingIntent {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRAYER_TIMES_DEEP_LINK)).apply {
                setPackage(context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            return PendingIntent.getActivity(
                context,
                REQUEST_CODE_OPEN,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun resolveCity(preferences: PrayerPreferences): City {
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
    }
}
