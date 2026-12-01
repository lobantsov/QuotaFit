package com.quotafit.app.ui.screens.settings

import kotlinx.coroutines.runBlocking

import com.quotafit.shared.resources.*

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.quotafit.app.ui.theme.QuotaFitTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class, qualifiers = "uk-rUA-w360dp-h800dp")
class SamsungProductsImportTest {
    @get:Rule val compose = createComposeRule()
    private val app get() = RuntimeEnvironment.getApplication()

    @Test
    fun `button picks file and shows result`() {
        var picked = 0
        compose.setContent {
            QuotaFitTheme(themePreference = "Light") {
                SamsungProductsImportButton(busy = false, addedCount = 12, error = null, onPick = { picked++ })
            }
        }
        compose.onNodeWithText(runBlocking { org.jetbrains.compose.resources.getString(Res.string.samsung_import_button) }).performClick()
        compose.onNodeWithText(runBlocking { org.jetbrains.compose.resources.getString(Res.string.samsung_import_done, 12) }).assertIsDisplayed()
        assertEquals(1, picked)
    }

    @Test
    fun `busy disables button`() {
        compose.setContent {
            QuotaFitTheme(themePreference = "Light") {
                SamsungProductsImportButton(busy = true, addedCount = null, error = Res.string.samsung_import_failed, onPick = {})
            }
        }
        compose.onNodeWithText(runBlocking { org.jetbrains.compose.resources.getString(Res.string.samsung_import_button) }).assertIsNotEnabled()
        compose.onNodeWithText(runBlocking { org.jetbrains.compose.resources.getString(Res.string.samsung_import_failed) }).assertIsDisplayed()
    }

    @Test
    fun `dialog shows counts`() {
        var confirmed = false
        compose.setContent {
            QuotaFitTheme(themePreference = "Light") {
                SamsungImportConfirmDialog(toAdd = 268, skipped = 3, onConfirm = { confirmed = true }, onDismiss = {})
            }
        }
        compose.onNodeWithText(runBlocking { org.jetbrains.compose.resources.getString(Res.string.samsung_import_confirm_text, 268, 3) }).assertIsDisplayed()
        compose.onNodeWithText(runBlocking { org.jetbrains.compose.resources.getString(Res.string.samsung_import_confirm) }).performClick()
        assertTrue(confirmed)
    }
}
