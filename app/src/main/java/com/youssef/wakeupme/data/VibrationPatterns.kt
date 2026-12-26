package com.youssef.wakeupme.data

/**
 * The vibration patterns the alarm can use. Each one is a real waveform of
 * alternating off/on durations in milliseconds, starting with an off time.
 */
object VibrationPatterns {

    data class Pattern(val name: String, val timings: LongArray)

    val all: List<Pattern> = listOf(
        Pattern("Basic call", longArrayOf(0, 1000, 1000, 0)),
        Pattern("Heartbeat", longArrayOf(0, 120, 120, 120, 800, 400)),
        Pattern("Medium", longArrayOf(0, 400, 300, 400, 700, 300)),
        Pattern("Short", longArrayOf(0, 150, 200, 0)),
        Pattern("Ticktock", longArrayOf(0, 200, 300, 200, 900, 300)),
        Pattern("Waltz", longArrayOf(0, 300, 150, 300, 150, 300, 900, 300)),
        Pattern("Zig-zig-zig", longArrayOf(0, 100, 100, 100, 100, 100, 800, 200)),
        Pattern("Long buzz", longArrayOf(0, 2000, 1000, 0)),
        Pattern("Pulse", longArrayOf(0, 600, 400, 0)),
        Pattern("Rapid", longArrayOf(0, 80, 120, 80, 120, 80, 600, 200)),
        Pattern("Wave", longArrayOf(0, 200, 200, 400, 200, 600, 200, 800, 800, 200)),
        Pattern("Alarm clock", longArrayOf(0, 500, 250, 500, 250, 500, 1200, 400))
    )

    fun byName(name: String?): Pattern = all.firstOrNull { it.name == name } ?: all.first()
}
