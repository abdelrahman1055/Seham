package com.sihamalislam.quran.features.memorization.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.sihamalislam.quran.app.SihamAlIslamApplication
import com.sihamalislam.quran.core.database.SihamDatabase
import com.sihamalislam.quran.features.memorization.domain.SpacedRepetitionScheduler

class MemorizationReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val dao = (applicationContext as? SihamAlIslamApplication)
            ?.container
            ?.database
            ?.memorizationDao()
            ?: SihamDatabase.build(applicationContext).memorizationDao()

        val segments = dao.getAllSegmentsOnce()
        val endOfToday = SpacedRepetitionScheduler.endOfTodayMillis()
        val dueSegments = segments.filter { it.isMemorized && it.nextReviewAtMillis <= endOfToday }
        val dueAyahsCount = dueSegments.sumOf { (it.endAyah - it.startAyah + 1).coerceAtLeast(1) }

        if (segments.isEmpty()) {
            return Result.success()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                return Result.success()
            }
        }

        ensureChannel()

        val title = if (dueSegments.isNotEmpty()) {
            "موعد مراجعة الحفظ اليومي"
        } else {
            "تذكير ورد الحفظ"
        }
        val body = if (dueSegments.isNotEmpty()) {
            "عندك ${dueSegments.size} مقاطع (${dueAyahsCount} آية) مستحقة للمراجعة النهاردة في سهام الإسلام."
        } else {
            "افتح خطة الحفظ في سهام الإسلام وراجع وردك اليومي."
        }

        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            1004,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        return Result.success()
    }

    private fun ensureChannel() {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تذكير مراجعة الحفظ",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "تنبيه يومي بمقاطع القرآن المستحقة للمراجعة المتباعدة"
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "siham_memorization_reminders"
        const val NOTIFICATION_ID = 4041
    }
}
