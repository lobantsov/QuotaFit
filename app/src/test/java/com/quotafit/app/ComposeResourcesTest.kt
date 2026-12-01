package com.quotafit.app

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.quotafit.shared.resources.Res
import com.quotafit.shared.resources.samsung_import_confirm_text
import com.quotafit.shared.resources.selection_count
import com.quotafit.shared.resources.selection_keep_one_volume
import org.jetbrains.compose.resources.stringResource
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Shared compose resources load in the Android app, follow the device language and keep Android escapes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class, qualifiers = "uk-rUA")
class ComposeResourcesTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun ukrainianWithApostropheAndArguments() {
        compose.setContent {
            Column {
                Text(stringResource(Res.string.selection_keep_one_volume))
                Text(stringResource(Res.string.selection_count, 3))
            }
        }
        compose.onNodeWithText("Залиште хоча б один об'єм для швидкого додавання.").assertIsDisplayed()
        compose.onNodeWithText("Вибрано: 3").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "en")
    fun englishFollowsDeviceLanguageAndKeepsLineBreaks() {
        compose.setContent {
            Column {
                Text(stringResource(Res.string.selection_count, 3))
                Text(stringResource(Res.string.samsung_import_confirm_text, 2, 1))
            }
        }
        compose.onNodeWithText("Selected: 3").assertIsDisplayed()
        compose.onNodeWithText("To add: 2.\nSkipped: 1 ", substring = true).assertIsDisplayed()
    }
}
