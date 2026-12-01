package com.quotafit.app.ui.theme

import androidx.compose.ui.graphics.Color
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4EDEA3),
    surfaceContainerLow = Color(0xFF232C34),
    outlineVariant = Color(0xFF3C4A42),
    onPrimary = DarkBackground,
    background = DarkBackground,
    onBackground = TextWhite,
    surface = CardBackground,
    onSurface = TextWhite,
    onSurfaceVariant = TextGray,
    error = ErrorRed
)

internal val LightColorScheme = lightColorScheme(
    primary = Color(0xFF10B981),
    primaryContainer = Color(0xFFECFDF5),
    onPrimaryContainer = Color(0xFF006C49),
    secondary = Color(0xFF6366F1),
    surfaceContainerLow = Color(0xFFF1F5F9),
    surfaceContainer = Color(0xFFEAEDFF),
    outlineVariant = Color(0xFFE2E8F0),
    onPrimary = TextWhite,
    background = Color(0xFFFAF8FF),
    onBackground = Color(0xFF131B2E),
    surface = LightCardBackground,
    onSurface = Color(0xFF131B2E),
    onSurfaceVariant = Color(0xFF6C7A71),
    error = Color(0xFFEF4444)
)

@Suppress("DEPRECATION")
@Composable
fun QuotaFitTheme(
    themePreference: String = "System",
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themePreference) {
        "Dark" -> true
        "Light" -> false
        else -> darkTheme
    }

    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.background.toArgb()
            androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useDarkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
