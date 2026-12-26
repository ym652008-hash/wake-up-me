package com.youssef.wakeupme.data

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

/** Counts up, keeps laps, and survives moving between tabs. */
object StopwatchEngine {

    data class State(
        val running: Boolean = false,
        val elapsedMs: Long = 0L,
        val laps: List<Long> = emptyList()
    )

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private var job: Job? = null
    private var startedAt = 0L
    private var accumulated = 0L

    fun start() {
        if (_state.value.running) return
        startedAt = System.currentTimeMillis()
        _state.value = _state.value.copy(running = true)
        job?.cancel()
        job = scope.launch {
            while (isActive) {
                val elapsed = accumulated + (System.currentTimeMillis() - startedAt)
                _state.value = _state.value.copy(elapsedMs = elapsed)
                delay(16L)
            }
        }
    }

    fun stop() {
        if (!_state.value.running) return
        job?.cancel()
        accumulated += System.currentTimeMillis() - startedAt
        _state.value = _state.value.copy(running = false, elapsedMs = accumulated)
    }

    fun reset() {
        job?.cancel()
        accumulated = 0L
        _state.value = State()
    }

    fun lap() {
        val current = _state.value
        if (!current.running) return
        _state.value = current.copy(laps = current.laps + current.elapsedMs)
    }
}
