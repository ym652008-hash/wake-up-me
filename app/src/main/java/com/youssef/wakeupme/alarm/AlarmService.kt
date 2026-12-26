package com.youssef.wakeupme.alarm

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.youssef.wakeupme.R
import com.youssef.wakeupme.data.Alarm
import com.youssef.wakeupme.data.AlarmStore
import com.youssef.wakeupme.data.ThemePrefs
import com.youssef.wakeupme.ui.trIn
import com.youssef.wakeupme.data.VibrationPatterns

/**
 * Rings, vibrates and holds the alarm screen up until the mission is done.
 * Runs as a foreground service so the system does not kill it mid-alarm.
 */
class AlarmService : Service() {

    companion object {
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_IS_TIMER = "is_timer"
        const val CHANNEL_ID = "wakeupme_alarms"
        private const val NOTIFICATION_ID = 4201

        fun intentFor(context: Context, alarmId: String?, isTimer: Boolean): Intent =
            Intent(context, AlarmService::class.java)
                .putExtra(EXTRA_ALARM_ID, alarmId)
                .putExtra(EXTRA_IS_TIMER, isTimer)

        fun stop(context: Context) {
            context.stopService(Intent(context, AlarmService::class.java))
        }

        /** Used only if the system refuses to start the service. */
        fun postFallbackNotification(context: Context, alarmId: String?, isTimer: Boolean) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            try {
                ensureChannel(context)
                NotificationManagerCompat.from(context)
                    .notify(NOTIFICATION_ID, buildNotification(context, alarmId, isTimer))
            } catch (t: Throwable) {
                // Nothing else can be done without notification permission.
            }
        }

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val arabic = ThemePrefs.arabic.value
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                trIn(arabic, "Alarms"),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = trIn(arabic, "Alarms that only stop when the mission is done")
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }

        private fun buildNotification(context: Context, alarmId: String?, isTimer: Boolean): Notification {
            val arabic = ThemePrefs.arabic.value
            val open = PendingIntent.getActivity(
                context,
                101,
                AlarmActivity.intentFor(context, alarmId, isTimer),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_alarm)
                .setContentTitle(if (isTimer) trIn(arabic, "Time's up") else trIn(arabic, "Wake up me"))
                .setContentText(
                    if (isTimer) trIn(arabic, "Your timer has finished.")
                    else trIn(arabic, "Finish your mission to stop this alarm.")
                )
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setContentIntent(open)
                .setFullScreenIntent(open, true)
                .setWhen(System.currentTimeMillis())
                .build()
        }
    }

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var previousVolume = -1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val alarmId = intent?.getStringExtra(EXTRA_ALARM_ID)
        val isTimer = intent?.getBooleanExtra(EXTRA_IS_TIMER, false) ?: false

        ensureChannel(this)
        val notification = buildNotification(this, alarmId, isTimer)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val alarm: Alarm? = if (isTimer) null else AlarmStore.alarm(alarmId)
        acquireWakeLock()
        startRinging(alarm?.soundUri)
        if (alarm == null || alarm.vibrate) startVibrating(alarm?.vibrationPattern)
        openAlarmScreen(alarmId, isTimer)
        return START_STICKY
    }

    override fun onDestroy() {
        stopRinging()
        stopVibrating()
        releaseWakeLock()
        super.onDestroy()
    }

    private fun openAlarmScreen(alarmId: String?, isTimer: Boolean) {
        val intent = AlarmActivity.intentFor(this, alarmId, isTimer).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION
        )
        try {
            startActivity(intent)
        } catch (t: Throwable) {
            // The full-screen notification still brings the screen up.
        }
    }

    private fun startRinging(soundUri: String?) {
        if (player != null) return
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        try {
            previousVolume = audio.getStreamVolume(AudioManager.STREAM_ALARM)
            audio.setStreamVolume(
                AudioManager.STREAM_ALARM,
                audio.getStreamMaxVolume(AudioManager.STREAM_ALARM),
                0
            )
        } catch (t: Throwable) {
            previousVolume = -1
        }
        val uri: Uri = soundUri?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmService, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (t: Throwable) {
            player = null
        }
    }

    private fun stopRinging() {
        try {
            player?.stop()
        } catch (t: Throwable) {
            // Already stopped.
        }
        player?.release()
        player = null
        if (previousVolume >= 0) {
            try {
                val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audio.setStreamVolume(AudioManager.STREAM_ALARM, previousVolume, 0)
            } catch (t: Throwable) {
                // Ignore: volume restore is best effort.
            }
        }
    }

    private fun startVibrating(patternName: String?) {
        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator = device
        val pattern = VibrationPatterns.byName(patternName).timings
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                device.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                device.vibrate(pattern, 0)
            }
        } catch (t: Throwable) {
            // Some devices refuse without the vibrate permission edge cases.
        }
    }

    private fun stopVibrating() {
        try {
            vibrator?.cancel()
        } catch (t: Throwable) {
            // Ignore.
        }
        vibrator = null
    }

    private fun acquireWakeLock() {
        if (wakeLock != null) return
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "wakeupme:alarm").apply {
            setReferenceCounted(false)
            acquire(10 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.release()
        } catch (t: Throwable) {
            // Ignore.
        }
        wakeLock = null
    }
}
