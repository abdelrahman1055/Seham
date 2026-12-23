package com.sihamalislam.quran.features.prayer.notification

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sihamalislam.quran.features.prayer.adhan.AdhanAlarmActivity
import com.sihamalislam.quran.features.prayer.adhan.AdhanPlaybackService
import com.sihamalislam.quran.features.prayer.adhan.AdhanSound
import com.sihamalislam.quran.features.prayer.data.PrayerPreferencesRepository
import com.sihamalislam.quran.features.prayer.domain.model.PrayerAlertMode
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * ينفّذ تنبيه الصلاة عند دخول وقتها.
 *
 * وضع كل صلاة محفوظ في التفضيلات: «أذان» يشغّل التسجيل المختار عبر [AdhanPlaybackService]
 * مع إشعار ملء الشاشة، و«تنبيه صامت» يُظهر إشعاراً هادئاً بلا صوت ولا شاشة،
 * و«صامت» لا يُظهر شيئاً.
 */
class PrayerNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val prayerTypeName = intent?.getStringExtra(PrayerNotificationScheduler.EXTRA_PRAYER_TYPE)
        val prayerType = PrayerType.entries.firstOrNull { it.name == prayerTypeName } ?: PrayerType.FAJR
        val prayerName = intent?.getStringExtra(PrayerNotificationScheduler.EXTRA_PRAYER_ARABIC_NAME)
            ?: prayerType.arabicName
        val formattedTime = intent?.getStringExtra(PrayerNotificationScheduler.EXTRA_FORMATTED_TIME).orEmpty()
        val cityName = intent?.getStringExtra(PrayerNotificationScheduler.EXTRA_CITY_NAME).orEmpty()
        val sound = AdhanSound.fromId(
            intent?.getStringExtra(PrayerNotificationScheduler.EXTRA_ADHAN_SOUND_ID)
        )
        val customFilePath = intent?.getStringExtra(PrayerNotificationScheduler.EXTRA_ADHAN_FILE_PATH)
            ?.takeIf { java.io.File(it).exists() }

        // Schedule tomorrow's occurrence of this prayer (and keep all 5 up to date)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val preferences = PrayerPreferencesRepository(appContext).preferences.first()
                val mode = preferences.alertModeFor(prayerType)
                if (preferences.notificationsEnabled && mode != PrayerAlertMode.OFF) {
                    val silent = mode == PrayerAlertMode.SILENT_NOTIFICATION
                    showPrayerNotification(
                        context = appContext,
                        prayerName = prayerName,
                        formattedTime = formattedTime,
                        cityName = cityName,
                        silent = silent
                    )
                    if (!silent) {
                        if (customFilePath != null) {
                            AdhanPlaybackService.play(appContext, prayerName, sound, customFilePath)
                        } else if (sound.hasAudio) {
                            AdhanPlaybackService.play(appContext, prayerName, sound)
                        }
                    }
                }
                PrayerNotificationScheduler.rescheduleFromPreferences(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showPrayerNotification(
        context: Context,
        prayerName: String,
        formattedTime: String,
        cityName: String,
        silent: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val channelId = if (silent) {
            PrayerNotificationScheduler.ensureSilentChannel(context)
        } else {
            PrayerNotificationScheduler.ensureNotificationChannel(context)
        }

        val title = "حان الآن موعد صلاة $prayerName"
        val body = buildString {
            if (formattedTime.isNotBlank()) {
                append("الوقت: $formattedTime")
            }
            if (cityName.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append(cityName)
            }
            if (isEmpty()) {
                append("حيّ على الصلاة — سهام الإسلام")
            }
        }

        val fullScreenIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_BASE + 100,
            AdhanAlarmActivity.intent(context, prayerName, formattedTime, cityName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(fullScreenIntent)

        if (silent) {
            builder
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setSilent(true)
        } else {
            builder
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setFullScreenIntent(fullScreenIntent, true)
        }

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID_BASE, builder.build())
        }
    }

    private companion object {
        const val NOTIFICATION_ID_BASE = 5200
    }
}
