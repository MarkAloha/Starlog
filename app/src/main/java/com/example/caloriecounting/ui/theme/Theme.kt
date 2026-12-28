package com.example.caloriecounting.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val activity = view.context.findActivity()
    if (!view.isInEditMode && activity != null) {
        SideEffect {
            WindowCompat.getInsetsController(activity.window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography
    ) {
        CompositionLocalProvider(LocalContentColor provides DarkColorScheme.onBackground) {
            content()
        }
    }
}
