package com.quotafit.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import java.text.DecimalFormatSymbols
import java.util.Locale

@Composable
@ReadOnlyComposable
actual fun currentDecimalSeparator(): Char {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    return DecimalFormatSymbols.getInstance(locale).decimalSeparator
}
