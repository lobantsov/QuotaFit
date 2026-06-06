package com.quotafit.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Створюємо нашу темну палітру
private val DarkColorPalette = darkColorScheme(
    background = DarkBackground,
    surface = CardBackground,
    primary = NeonGreen,
    onPrimary = Color.Black,
    onBackground = TextWhite,
    onSurfaceVariant = TextGray
)

@Composable
fun QuotaFitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorPalette,
        typography = Typography,
        content = content
    )
}