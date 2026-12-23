package com.sihamalislam.quran.features.prayer.adhan

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sihamalislam.quran.core.design.theme.SihamTheme

/**
 * شاشة الأذان التي تظهر فوق شاشة القفل عند دخول وقت الصلاة،
 * ومعها زر إيقاف الصوت.
 */
class AdhanAlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()

        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME).orEmpty()
        val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
        val cityName = intent.getStringExtra(EXTRA_CITY_NAME).orEmpty()

        setContent {
            SihamTheme {
                AdhanAlarmContent(
                    prayerName = prayerName,
                    prayerTime = prayerTime,
                    cityName = cityName,
                    onStop = {
                        AdhanPlaybackService.stop(this)
                        finish()
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }

    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    companion object {
        const val EXTRA_PRAYER_NAME = "extra_alarm_prayer_name"
        const val EXTRA_PRAYER_TIME = "extra_alarm_prayer_time"
        const val EXTRA_CITY_NAME = "extra_alarm_city_name"

        fun intent(
            context: Context,
            prayerName: String,
            prayerTime: String,
            cityName: String
        ): Intent = Intent(context, AdhanAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_PRAYER_NAME, prayerName)
            putExtra(EXTRA_PRAYER_TIME, prayerTime)
            putExtra(EXTRA_CITY_NAME, cityName)
        }
    }
}

@Composable
private fun AdhanAlarmContent(
    prayerName: String,
    prayerTime: String,
    cityName: String,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 28.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "حان الآن موعد صلاة",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = if (prayerName.isBlank()) "الصلاة" else prayerName,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        if (prayerTime.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = prayerTime,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
        }
        if (cityName.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = cityName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                textAlign = TextAlign.Center
            )
        }
        Spacer(modifier = Modifier.height(36.dp))
        Button(
            onClick = onStop,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            )
        ) {
            Text(text = "إيقاف الأذان", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(6.dp))
        TextButton(onClick = onDismiss) {
            Text(
                text = "إغلاق",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )
        }
    }
}
