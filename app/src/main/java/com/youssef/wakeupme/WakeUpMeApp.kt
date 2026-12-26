package com.youssef.wakeupme

import android.app.Application
import com.youssef.wakeupme.alarm.AlarmScheduler
import com.youssef.wakeupme.data.AlarmStore
import com.youssef.wakeupme.data.TimerEngine

class WakeUpMeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AlarmStore.init(this)
        TimerEngine.attach(this)
        AlarmScheduler.rescheduleAll(this)
    }
}
