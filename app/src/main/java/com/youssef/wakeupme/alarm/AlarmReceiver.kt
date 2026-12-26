package com.youssef.wakeupme.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/** Exact alarms and the countdown backstop both land here. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val isTimer = intent.action == AlarmScheduler.ACTION_TIMER
        val alarmId = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID)
        val serviceIntent = AlarmService.intentFor(context, alarmId, isTimer)
        try {
            ContextCompat.startForegroundService(context, serviceIntent)
        } catch (t: Throwable) {
            // Extremely rare: the system refused the foreground service.
            AlarmService.postFallbackNotification(context, alarmId, isTimer)
        }
    }
}
