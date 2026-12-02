package com.quotafit.app.ui.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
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

@Composable
actual fun rememberTextCopier(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { text ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(null, text))
        }
    }
}
