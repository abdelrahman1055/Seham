package com.sihamalislam.quran.features.prayer.adhan

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity

/**
 * يشغّل تسجيل الأذان كاملًا داخل خدمة أمامية (foreground service)،
 * فلا يقطعه النظام ولا إعدادات قناة الإشعارات كما يحدث مع نغمة إشعار عادية.
 */
class AdhanPlaybackService : Service() {

    private var player: MediaPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopPlayback()
            return START_NOT_STICKY
        }

        val sound = AdhanSound.fromId(intent?.getStringExtra(EXTRA_SOUND_ID))
        val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME).orEmpty()
        val customFile = intent?.getStringExtra(EXTRA_FILE_PATH)
            ?.let { java.io.File(it) }
            ?.takeIf { it.exists() && it.length() > 0 }

        startForeground(NOTIFICATION_ID, buildNotification(prayerName, sound, customFile))

        if (customFile == null && !sound.hasAudio) {
            stopPlayback()
            return START_NOT_STICKY
        }

        stopPlayerOnly()
        return try {
            val mediaPlayer = MediaPlayer()
            player = mediaPlayer
            if (customFile != null) {
                mediaPlayer.setDataSource(customFile.absolutePath)
            } else {
                resources.openRawResourceFd(sound.rawResId).use { descriptor ->
                    mediaPlayer.setDataSource(
                        descriptor.fileDescriptor,
                        descriptor.startOffset,
                        descriptor.length
                    )
                }
            }
            mediaPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mediaPlayer.setOnCompletionListener { stopPlayback() }
            mediaPlayer.setOnErrorListener { _, _, _ ->
                stopPlayback()
                true
            }
            mediaPlayer.prepare()
            mediaPlayer.start()
            START_NOT_STICKY
        } catch (_: Throwable) {
            stopPlayback()
            START_NOT_STICKY
        }
    }

    private fun buildNotification(
        prayerName: String,
        sound: AdhanSound,
        customFile: java.io.File?
    ) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(
                if (prayerName.isBlank()) "الأذان" else "أذان $prayerName"
            )
            .setContentText(if (customFile != null || sound.hasAudio) "الأذان شغّال" else "تنبيه صلاة")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppIntent())
            .addAction(
                0,
                "إيقاف",
                stopIntent()
            )
            .build()

    private fun openAppIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            6101,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun stopIntent(): PendingIntent {
        val intent = Intent(this, AdhanPlaybackService::class.java).apply {
            action = ACTION_STOP
        }
        return PendingIntent.getService(
            this,
            6102,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "تشغيل الأذان",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "إشعار ثابت أثناء تشغيل صوت الأذان"
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun stopPlayerOnly() {
        runCatching {
            player?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        player = null
    }

    private fun stopPlayback() {
        stopPlayerOnly()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        stopSelf()
    }

    override fun onDestroy() {
        stopPlayerOnly()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "com.sihamalislam.quran.action.PLAY_ADHAN"
        const val ACTION_STOP = "com.sihamalislam.quran.action.STOP_ADHAN"
        const val EXTRA_PRAYER_NAME = "extra_adhan_prayer_name"
        const val EXTRA_SOUND_ID = "extra_adhan_sound_id"
        const val EXTRA_FILE_PATH = "extra_adhan_file_path"
        const val CHANNEL_ID = "siham_adhan_playback"
        const val NOTIFICATION_ID = 5310

        fun play(
            context: Context,
            prayerName: String,
            sound: AdhanSound,
            filePath: String? = null
        ) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_SOUND_ID, sound.id)
                filePath?.let { putExtra(EXTRA_FILE_PATH, it) }
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
