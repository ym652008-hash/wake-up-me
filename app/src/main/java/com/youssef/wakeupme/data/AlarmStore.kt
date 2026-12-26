package com.youssef.wakeupme.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Alarms and the world-clock city list live in SharedPreferences as JSON so the
 * broadcast receivers can read them without a database round trip.
 */
object AlarmStore {

    private const val PREFS = "wakeupme_prefs"
    private const val KEY_ALARMS = "alarms"
    private const val KEY_CITIES = "cities"

    val DEFAULT_CITIES = listOf(
        "Africa/Cairo",
        "Asia/Riyadh",
        "Asia/Dubai",
        "Europe/London",
        "America/New_York",
        "Asia/Tokyo"
    )

    private var prefs: SharedPreferences? = null

    private val _alarms = MutableStateFlow<List<Alarm>>(emptyList())
    val alarms: StateFlow<List<Alarm>> = _alarms.asStateFlow()

    private val _cities = MutableStateFlow(DEFAULT_CITIES)
    val cities: StateFlow<List<String>> = _cities.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        _alarms.value = readAlarms(p)
        val saved = p.getStringSet(KEY_CITIES, null)
        _cities.value = saved?.toList() ?: DEFAULT_CITIES
    }

    fun alarm(id: String?): Alarm? = _alarms.value.firstOrNull { it.id == id }

    fun save(alarm: Alarm) {
        val current = _alarms.value.toMutableList()
        val index = current.indexOfFirst { it.id == alarm.id }
        if (index >= 0) current[index] = alarm else current.add(alarm)
        write(current)
    }

    fun delete(id: String) {
        write(_alarms.value.filterNot { it.id == id })
    }

    fun setEnabled(id: String, enabled: Boolean) {
        val updated = _alarms.value.map { if (it.id == id) it.copy(enabled = enabled) else it }
        write(updated)
    }

    fun setCities(list: List<String>) {
        val clean = list.distinct()
        _cities.value = clean
        prefs?.edit()?.putStringSet(KEY_CITIES, clean.toSet())?.apply()
    }

    private fun write(list: List<Alarm>) {
        _alarms.value = list
        prefs?.edit()?.putString(KEY_ALARMS, toJson(list).toString())?.apply()
    }

    private fun readAlarms(p: SharedPreferences): List<Alarm> {
        val raw = p.getString(KEY_ALARMS, null) ?: return emptyList()
        return try {
            fromJson(JSONArray(raw))
        } catch (t: Throwable) {
            emptyList()
        }
    }

    private fun toJson(list: List<Alarm>): JSONArray {
        val array = JSONArray()
        list.forEach { alarm ->
            val o = JSONObject()
            o.put("id", alarm.id)
            o.put("hour", alarm.hour)
            o.put("minute", alarm.minute)
            o.put("label", alarm.label)
            o.put("mission", alarm.mission.name)
            o.put("shakeTarget", alarm.shakeTarget)
            o.put("enabled", alarm.enabled)
            alarm.soundUri?.let { o.put("soundUri", it) }
            alarm.soundName?.let { o.put("soundName", it) }
            o.put("vibrate", alarm.vibrate)
            o.put("vibrationPattern", alarm.vibrationPattern)
            o.put("snoozeMinutes", alarm.snoozeMinutes)
            o.put("snoozeEnabled", alarm.snoozeEnabled)
            o.put("group", alarm.group)
            o.put("background", alarm.background)
            o.put("mathEnabled", alarm.mathEnabled)
            val dates = JSONArray()
            alarm.dates.sorted().forEach { dates.put(it) }
            o.put("dates", dates)
            val days = JSONArray()
            alarm.days.sorted().forEach { days.put(it) }
            o.put("days", days)
            array.put(o)
        }
        return array
    }

    private fun fromJson(array: JSONArray): List<Alarm> {
        val result = ArrayList<Alarm>(array.length())
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val days = HashSet<Int>()
            val daysJson = o.optJSONArray("days")
            if (daysJson != null) {
                for (d in 0 until daysJson.length()) days.add(daysJson.optInt(d))
            }
            val mission = try {
                MissionType.valueOf(o.optString("mission", MissionType.MATH.name))
            } catch (t: Throwable) {
                MissionType.MATH
            }
            result.add(
                Alarm(
                    id = o.optString("id"),
                    hour = o.optInt("hour", 7),
                    minute = o.optInt("minute", 0),
                    label = o.optString("label", "Wake up"),
                    mission = mission,
                    shakeTarget = o.optInt("shakeTarget", 25),
                    days = days,
                    enabled = o.optBoolean("enabled", true),
                    soundUri = if (o.has("soundUri")) o.optString("soundUri") else null,
                    soundName = if (o.has("soundName")) o.optString("soundName") else null,
                    vibrate = o.optBoolean("vibrate", true),
                    vibrationPattern = o.optString("vibrationPattern", "Basic call"),
                    mathEnabled = o.optBoolean("mathEnabled", true),
                    dates = readDates(o),
                    snoozeMinutes = o.optInt("snoozeMinutes", 5),
                    snoozeEnabled = o.optBoolean("snoozeEnabled", true),
                    group = o.optString("group", "Default"),
                    background = o.optString("background", "Default")
                )
            )
        }
        return result.sortedBy { it.hour * 60 + it.minute }
    }
}

private fun readDates(o: JSONObject): Set<String> {
    val set = HashSet<String>()
    val array = o.optJSONArray("dates") ?: return set
    for (i in 0 until array.length()) {
        val value = array.optString(i)
        if (!value.isNullOrEmpty()) set.add(value)
    }
    return set
}
