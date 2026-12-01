package com.quotafit.app.ui.platform

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat

actual fun applyAppLanguage(language: String) {
    AppCompatDelegate.setApplicationLocales(
        if (language == "System") LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(language)
    )
}

@Composable
actual fun screenHeight(): Dp = LocalConfiguration.current.screenHeightDp.dp
