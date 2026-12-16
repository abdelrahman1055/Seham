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
import com.example.MainActivity
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PrayerNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val appContext = context.applicationContext
        val prayerTypeName = intent?.getStringExtra(PrayerNotificationScheduler.EXTRA_PRAYER_TYPE)
        val prayerType = PrayerType.entries.firstOrNull { it.name == prayerTypeName } ?: PrayerType.FAJR
        val prayerName = intent?.getStringExtra(PrayerNotificationScheduler.EXTRA_PRAYER_ARABIC_NAME)
            ?: prayerType.arabicName
        val formattedTime = intent?.getStringExtra(PrayerNotificationScheduler.EXTRA_FORMATTED_TIME).orEmpty()
        val cityName = intent?.getStringExtra(PrayerNotificationScheduler.EXTRA_CITY_NAME).orEmpty()

        showPrayerNotification(
            context = appContext,
            prayerType = prayerType,
            prayerName = prayerName,
            formattedTime = formattedTime,
            cityName = cityName
        )

        // Schedule tomorrow's occurrence of this prayer (and keep all 5 up to date)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                PrayerNotificationScheduler.rescheduleFromPreferences(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showPrayerNotification(
        context: Context,
        prayerType: PrayerType,
        prayerName: String,
        formattedTime: String,
        cityName: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        PrayerNotificationScheduler.ensureNotificationChannel(context)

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

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_BASE + prayerType.ordinal,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, PrayerNotificationScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID_BASE + prayerType.ordinal, notification)
        }
    }

    private companion object {
        const val NOTIFICATION_ID_BASE = 5200
    }
}
