package com.youssef.wakeupme.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.youssef.wakeupme.data.Alarm
import com.youssef.wakeupme.data.AlarmStore
import java.util.Calendar

/**
 * Wraps AlarmManager. Alarms use setAlarmClock so they fire to the second and
 * survive Doze; the countdown timer uses an exact alarm as a backstop for when
 * the app process is gone.
 */
object AlarmScheduler {

    const val ACTION_FIRE = "com.youssef.wakeupme.action.FIRE_ALARM"
    const val ACTION_TIMER = "com.youssef.wakeupme.action.TIMER_DONE"
    const val EXTRA_ALARM_ID = "alarm_id"

    private const val TIMER_REQUEST_CODE = 987001

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return manager.canScheduleExactAlarms()
    }

    fun schedule(context: Context, alarm: Alarm) {
        if (!alarm.enabled) {
            cancel(context, alarm.id)
            return
        }
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = nextTrigger(alarm)
        val fireIntent = PendingIntent.getBroadcast(
            context,
            alarm.id.hashCode(),
            fireIntent(context, alarm.id),
            flags()
        )
        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id.hashCode() + 1,
            AlarmActivity.intentFor(context, alarm.id, false),
            flags()
        )
        try {
            if (canScheduleExact(context)) {
                manager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), fireIntent)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, fireIntent)
            }
        } catch (t: SecurityException) {
            // Exact alarms were revoked between the check and the call.
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, fireIntent)
        }
    }

    /** Rings the same alarm again in [minutes] minutes, without touching its normal schedule. */
    fun snooze(context: Context, alarm: Alarm, minutes: Int) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val fireIntent = PendingIntent.getBroadcast(
            context,
            alarm.id.hashCode(),
            fireIntent(context, alarm.id),
            flags()
        )
        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id.hashCode() + 1,
            AlarmActivity.intentFor(context, alarm.id, false),
            flags()
        )
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        try {
            if (canScheduleExact(context)) {
                manager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), fireIntent)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, fireIntent)
            }
        } catch (t: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, fireIntent)
        }
    }

    fun cancel(context: Context, alarmId: String) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.cancel(
            PendingIntent.getBroadcast(
                context,
                alarmId.hashCode(),
                fireIntent(context, alarmId),
                flags()
            )
        )
    }

    fun rescheduleAll(context: Context) {
        AlarmStore.init(context)
        AlarmStore.alarms.value.forEach { alarm ->
            if (alarm.enabled) schedule(context, alarm) else cancel(context, alarm.id)
        }
    }

    fun scheduleTimerEnd(context: Context, triggerAt: Long) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = PendingIntent.getBroadcast(
            context,
            TIMER_REQUEST_CODE,
            timerIntent(context),
            flags()
        )
        try {
            if (canScheduleExact(context)) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (t: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    fun cancelTimerEnd(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.cancel(
            PendingIntent.getBroadcast(context, TIMER_REQUEST_CODE, timerIntent(context), flags())
        )
    }

    /** The next wall-clock moment this alarm should ring. */
    fun nextTrigger(alarm: Alarm): Long = nextTrigger(alarm, System.currentTimeMillis())

    /**
     * The next moment this alarm rings, counted from [now]. A one-off alarm whose
     * time is still ahead today rings today; a time that has just gone by rolls to
     * tomorrow.
     */
    fun nextTrigger(alarm: Alarm, now: Long): Long {
        if (alarm.dates.isNotEmpty()) {
            val zone = java.time.ZoneId.systemDefault()
            for (iso in alarm.dates.sorted()) {
                val date = try {
                    java.time.LocalDate.parse(iso)
                } catch (t: Throwable) {
                    continue
                }
                val time = date.atTime(alarm.hour, alarm.minute).atZone(zone).toInstant().toEpochMilli()
                if (time > now) return time
            }
        }
        if (alarm.days.isEmpty()) {
            val cal = Calendar.getInstance().apply { timeInMillis = now }
            cal.set(Calendar.HOUR_OF_DAY, alarm.hour)
            cal.set(Calendar.MINUTE, alarm.minute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 1)
            return cal.timeInMillis
        }
        var best = Long.MAX_VALUE
        for (offset in 0..7) {
            val cal = Calendar.getInstance().apply { timeInMillis = now }
            cal.add(Calendar.DAY_OF_YEAR, offset)
            cal.set(Calendar.HOUR_OF_DAY, alarm.hour)
            cal.set(Calendar.MINUTE, alarm.minute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val time = cal.timeInMillis
            if (time > now && alarm.days.contains(cal.get(Calendar.DAY_OF_WEEK)) && time < best) {
                best = time
            }
        }
        return if (best == Long.MAX_VALUE) now + 24 * 60 * 60 * 1000L else best
    }

    private fun fireIntent(context: Context, alarmId: String): Intent =
        Intent(context, AlarmReceiver::class.java)
            .setAction(ACTION_FIRE)
            .setData(Uri.parse("wakeupme://alarm/$alarmId"))
            .putExtra(EXTRA_ALARM_ID, alarmId)

    private fun timerIntent(context: Context): Intent =
        Intent(context, AlarmReceiver::class.java)
            .setAction(ACTION_TIMER)
            .setData(Uri.parse("wakeupme://timer"))

    private fun flags(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
}
