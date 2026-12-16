package com.sihamalislam.quran.features.prayer.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class PrayerRescheduleWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        PrayerNotificationScheduler.rescheduleFromPreferences(applicationContext)
        return Result.success()
    }
}
