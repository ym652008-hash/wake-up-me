package com.youssef.wakeupme.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF0B0E13)
private val Surface = Color(0xFF141A22)
private val SurfaceVariant = Color(0xFF1E2630)
private val Coral = Color(0xFFFF6B57)
private val Mint = Color(0xFF4ED8C3)
private val Paper = Color(0xFFEDF1F7)
private val Muted = Color(0xFF9AA6B5)

private val DarkColors = darkColorScheme(
    primary = Coral,
    onPrimary = Color(0xFF1A0C09),
    primaryContainer = Color(0xFF3A1B15),
    onPrimaryContainer = Coral,
    secondary = Mint,
    onSecondary = Color(0xFF04201C),
    secondaryContainer = Color(0xFF10322D),
    onSecondaryContainer = Mint,
    background = Ink,
    onBackground = Paper,
    surface = Surface,
    onSurface = Paper,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = Muted,
    outline = Color(0xFF2B3644),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF2A0A08)
)

// Light mode: black on white, black accents and black toggles.
private val LightColors = lightColorScheme(
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6E6E6),
    onPrimaryContainer = Color(0xFF000000),
    secondary = Color(0xFF000000),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDEDED),
    onSecondaryContainer = Color(0xFF000000),
    tertiary = Color(0xFF000000),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFF7F7F7),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFEDEDED),
    onSurfaceVariant = Color(0xFF5A5A5A),
    outline = Color(0xFFC9C9C9),
    outlineVariant = Color(0xFFDDDDDD),
    error = Color(0xFF000000),
    onError = Color(0xFFFFFFFF)
)

@Composable
fun WakeUpMeTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
