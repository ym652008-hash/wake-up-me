package com.youssef.wakeupme.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Remembers whether the app is in the light theme. Dark is the default. */
object ThemePrefs {
    private const val PREFS = "wakeupme_theme"
    private const val KEY_LIGHT = "light"
    private const val KEY_ARABIC = "arabic"

    private val _light = MutableStateFlow(false)
    val light: StateFlow<Boolean> = _light

    private val _arabic = MutableStateFlow(false)
    val arabic: StateFlow<Boolean> = _arabic

    fun init(context: Context) {
        val p = prefs(context)
        _light.value = p.getBoolean(KEY_LIGHT, false)
        _arabic.value = p.getBoolean(KEY_ARABIC, false)
    }

    fun setArabic(context: Context, arabic: Boolean) {
        _arabic.value = arabic
        prefs(context).edit().putBoolean(KEY_ARABIC, arabic).apply()
    }

    fun setLight(context: Context, light: Boolean) {
        _light.value = light
        prefs(context).edit().putBoolean(KEY_LIGHT, light).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
