package com.sihamalislam.quran.app

import android.app.Application
import com.sihamalislam.quran.app.di.AppContainer
import com.sihamalislam.quran.features.prayer.notification.PrayerNotificationScheduler
import com.sihamalislam.quran.features.widget.NextPrayerWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SihamAlIslamApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            runCatching {
                PrayerNotificationScheduler.rescheduleFromPreferences(this@SihamAlIslamApplication)
            }
            runCatching {
                NextPrayerWidgetProvider.refresh(this@SihamAlIslamApplication)
            }
        }
    }
}
