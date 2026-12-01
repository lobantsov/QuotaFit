package com.quotafit.app.ui.screens.settings

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.quotafit.app.R
import com.quotafit.app.ui.theme.QuotaFitTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class, qualifiers = "uk-rUA-w360dp-h800dp")
class DataBackupSectionTest {
    @get:Rule val compose = createComposeRule()
    private fun text(id: Int) = RuntimeEnvironment.getApplication().getString(id)

    @Test
    fun `buttons trigger actions`() {
        var exported = 0
        var imported = 0
        compose.setContent {
            QuotaFitTheme(themePreference = "Light") {
                DataBackupSection(busy = false, message = R.string.backup_export_done,
                    onExport = { exported++ }, onImport = { imported++ })
            }
        }
        compose.onNodeWithText(text(R.string.backup_export)).performClick()
        compose.onNodeWithText(text(R.string.backup_import)).performClick()
        compose.onNodeWithText(text(R.string.backup_export_done)).assertIsDisplayed()
        assertEquals(1, exported)
        assertEquals(1, imported)
    }

    @Test
    fun `busy disables buttons`() {
        compose.setContent {
            QuotaFitTheme(themePreference = "Light") {
                DataBackupSection(busy = true, message = null, onExport = {}, onImport = {})
            }
        }
        compose.onNodeWithText(text(R.string.backup_export)).assertIsNotEnabled()
        compose.onNodeWithText(text(R.string.backup_import)).assertIsNotEnabled()
    }

    @Test
    fun `confirm dialog explains replacement`() {
        var confirmed = false
        compose.setContent {
            QuotaFitTheme(themePreference = "Light") {
                ImportConfirmDialog(onConfirm = { confirmed = true }, onDismiss = {})
            }
        }
        compose.onNodeWithText(text(R.string.backup_import_confirm_text)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.backup_import_confirm)).performClick()
        assertTrue(confirmed)
    }
}
