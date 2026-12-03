package com.quotafit.app.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp

/** Switches the app language: a tag like "uk" or "en", or "System" to follow the device. */
expect fun applyAppLanguage(language: String)

/** Height of the screen area available to the app. */
@Composable
expect fun screenHeight(): Dp

/** Puts plain text on the system clipboard. */
@Composable
expect fun rememberTextCopier(): (String) -> Unit

/** Reads plain text from the system clipboard; call it only when the person asks to paste. Null when there is none. */
@Composable
expect fun rememberTextPaster(): () -> String?
