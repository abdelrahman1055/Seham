package com.sihamalislam.quran.features.audio.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.sihamalislam.quran.app.SihamAlIslamApplication
import com.sihamalislam.quran.app.di.AppContainer
import com.sihamalislam.quran.core.domain.model.Surah
import com.sihamalislam.quran.features.audio.data.RecitersCatalog

class SurahDownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val reciterId = inputData.getString(KEY_RECITER_ID) ?: return Result.failure()
        val surahNumber = inputData.getInt(KEY_SURAH_NUMBER, -1)
        val surahName = inputData.getString(KEY_SURAH_NAME) ?: "السورة"
        val ayahCount = inputData.getInt(KEY_AYAH_COUNT, -1)

        if (surahNumber <= 0 || ayahCount <= 0) {
            return Result.failure()
        }

        val app = applicationContext as? SihamAlIslamApplication
        val container = app?.container ?: AppContainer(applicationContext)
        val downloadManager = container.audioDownloadManager
        val reciter = RecitersCatalog.findById(reciterId)
        val surah = container.quranRepository.getSurah(surahNumber) ?: Surah(
            number = surahNumber,
            nameArabic = surahName,
            ayahCount = ayahCount
        )

        // Register foreground notification immediately
        runCatching {
            setForeground(
                createForegroundInfo(
                    surahNumber = surahNumber,
                    surahName = surahName,
                    reciterName = reciter.nameArabic,
                    completedAyahs = 0,
                    totalAyahs = ayahCount
                )
            )
        }

        val downloadResult = downloadManager.downloadSurahDirect(
            reciterId = reciterId,
            surah = surah,
            checkCancellation = { isStopped },
            onProgress = { completed, total, _ ->
                if (!isStopped) {
                    runCatching {
                        setForeground(
                            createForegroundInfo(
                                surahNumber = surahNumber,
                                surahName = surahName,
                                reciterName = reciter.nameArabic,
                                completedAyahs = completed,
                                totalAyahs = total
                            )
                        )
                    }
                    setProgress(
                        workDataOf(
                            PROGRESS_KEY_COMPLETED to completed,
                            PROGRESS_KEY_TOTAL to total
                        )
                    )
                }
            }
        )

        return if (downloadResult.isSuccess) {
            Result.success()
        } else if (isStopped) {
            Result.failure()
        } else {
            Result.failure()
        }
    }

    private fun createForegroundInfo(
        surahNumber: Int,
        surahName: String,
        reciterName: String,
        completedAyahs: Int,
        totalAyahs: Int
    ): ForegroundInfo {
        createNotificationChannelIfNeeded()

        val cancelPendingIntent = WorkManager.getInstance(applicationContext)
            .createCancelPendingIntent(id)

        val percent = if (totalAyahs > 0) ((completedAyahs * 100) / totalAyahs) else 0

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setContentTitle("تنزيل سورة $surahName")
            .setContentText("القارئ: $reciterName • $completedAyahs/$totalAyahs آية ($percent%)")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setProgress(totalAyahs, completedAyahs, false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "إلغاء",
                cancelPendingIntent
            )
            .build()

        val notificationId = NOTIFICATION_BASE_ID + surahNumber

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ForegroundInfo(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    private fun createNotificationChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (manager != null && manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تنزيلات السور القرآنية",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "إشعارات تقدم تنزيل تلاوات السور للاستماع أوفلاين"
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "siham_surah_downloads_channel"
        const val NOTIFICATION_BASE_ID = 5000

        const val KEY_RECITER_ID = "reciter_id"
        const val KEY_SURAH_NUMBER = "surah_number"
        const val KEY_SURAH_NAME = "surah_name"
        const val KEY_AYAH_COUNT = "ayah_count"

        const val PROGRESS_KEY_COMPLETED = "completed_ayahs"
        const val PROGRESS_KEY_TOTAL = "total_ayahs"

        fun workTag(reciterId: String, surahNumber: Int): String =
            "download_${reciterId}_$surahNumber"
    }
}
