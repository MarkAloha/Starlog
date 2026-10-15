package com.example.caloriecounting.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

const val ThemeSystem = "system"
const val ThemeLight = "light"
const val ThemeDark = "dark"

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

fun themeIsDark(mode: String, systemDark: Boolean): Boolean = when (mode) {
    ThemeLight -> false
    ThemeDark -> true
    else -> systemDark
}

private val LightColorScheme = lightColorScheme(
    primary = Stamp,
    onPrimary = PaperRaised,
    primaryContainer = Stamp,
    onPrimaryContainer = PaperRaised,
    secondary = Ink,
    onSecondary = Paper,
    background = Paper,
    onBackground = Ink,
    surface = PaperRaised,
    onSurface = Ink,
    surfaceVariant = BarIdle,
    onSurfaceVariant = Muted,
    outline = Rule,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    error = Stamp,
    onError = PaperRaised
)

private val DarkColorScheme = darkColorScheme(
    primary = NightStamp,
    onPrimary = NightPaper,
    primaryContainer = NightStamp,
    onPrimaryContainer = NightPaper,
    secondary = NightInk,
    onSecondary = NightPaper,
    background = NightPaper,
    onBackground = NightInk,
    surface = NightRaised,
    onSurface = NightInk,
    surfaceVariant = NightBarIdle,
    onSurfaceVariant = NightMuted,
    outline = NightRule,
    inverseSurface = NightInk,
    inverseOnSurface = NightPaper,
    error = NightStamp,
    onError = NightPaper
)

@Composable
fun CalorieCountingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val activity = view.context.findActivity()
    if (!view.isInEditMode && activity != null) {
        SideEffect {
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
