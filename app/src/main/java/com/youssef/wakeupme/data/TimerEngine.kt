package com.youssef.wakeupme.data

import android.content.Context
import com.youssef.wakeupme.alarm.AlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * The countdown timer. It ticks in the app while it is alive, and an exact alarm
 * is booked for the end time so the ring still happens if the process dies.
 */
object TimerEngine {

    data class State(
        val totalMs: Long = 5 * 60 * 1000L,
        val remainingMs: Long = 5 * 60 * 1000L,
        val running: Boolean = false
    )

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var job: Job? = null
    private var context: Context? = null
    private var endAt: Long = 0L

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    fun attach(context: Context) {
        this.context = context.applicationContext
    }

    fun setTotal(ms: Long) {
        val current = _state.value
        if (current.running) return
        val safe = ms.coerceIn(1_000L, 100 * 60 * 60 * 1000L)
        _state.value = current.copy(totalMs = safe, remainingMs = safe)
    }

    fun addMinutes(minutes: Int) {
        setTotal(_state.value.totalMs + minutes * 60_000L)
    }

    fun start() {
        val current = _state.value
        if (current.running || current.remainingMs <= 0) return
        endAt = System.currentTimeMillis() + current.remainingMs
        _state.value = current.copy(running = true)
        context?.let { AlarmScheduler.scheduleTimerEnd(it, endAt) }
        job?.cancel()
        job = scope.launch {
            while (isActive) {
                val left = endAt - System.currentTimeMillis()
                if (left <= 0L) {
                    _state.value = _state.value.copy(remainingMs = 0L, running = false)
                    break
                }
                _state.value = _state.value.copy(remainingMs = left)
                delay(200L)
            }
        }
    }

    fun pause() {
        job?.cancel()
        _state.value = _state.value.copy(running = false)
        context?.let { AlarmScheduler.cancelTimerEnd(it) }
    }

    fun reset() {
        job?.cancel()
        context?.let { AlarmScheduler.cancelTimerEnd(it) }
        val current = _state.value
        _state.value = current.copy(running = false, remainingMs = current.totalMs)
    }

    fun clearAfterRing() {
        job?.cancel()
        val current = _state.value
        _state.value = current.copy(running = false, remainingMs = current.totalMs)
    }
}
