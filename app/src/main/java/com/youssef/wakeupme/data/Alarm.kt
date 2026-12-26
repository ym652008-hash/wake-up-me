package com.youssef.wakeupme.data

import java.util.UUID

/** The three ways a user can prove they are awake. */
enum class MissionType(val title: String, val blurb: String) {
    MATH("Maths problem", "Solve three sums"),
    TYPING("Type a sentence", "Copy the sentence exactly"),
    SHAKE("Shake the phone", "Shake it until the ring fills")
}

data class Alarm(
    val id: String = UUID.randomUUID().toString(),
    val hour: Int = 7,
    val minute: Int = 0,
    val label: String = "Wake up",
    val mission: MissionType = MissionType.MATH,
    val shakeTarget: Int = 25,
    val days: Set<Int> = emptySet(),
    val enabled: Boolean = true,
    val soundUri: String? = null,
    val soundName: String? = null,
    val vibrate: Boolean = true,
    val vibrationPattern: String = "Basic call",
    val snoozeMinutes: Int = 5,
    val snoozeEnabled: Boolean = true,
    val group: String = "Default",
    val background: String = "Default",
    /** Specific dates (ISO yyyy-MM-dd) for alarms that are not a weekly repeat. */
    val dates: Set<String> = emptySet(),
    /** Whether the maths mission is offered for this alarm. */
    val mathEnabled: Boolean = true
) {
    val isRepeating: Boolean get() = days.isNotEmpty() || dates.isNotEmpty()

    fun timeText(): String = "%02d:%02d".format(hour, minute)

    fun daysText(): String {
        if (days.isEmpty()) return "Once"
        if (days.size == 7) return "Every day"
        val names = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        return days.sorted().joinToString(" ") { names[(it - 1).coerceIn(0, 6)] }
    }
}
