package com.quotafit.app.ui.screens.food

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.quotafit.app.ui.theme.QuotaFitTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class, qualifiers = "w390dp-h844dp")
class RulerScrollTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `value follows the finger`() {
        val reported = mutableListOf<Double>()
        compose.setContent {
            QuotaFitTheme(themePreference = "Light") {
                Box(Modifier.testTag("ruler")) {
                    RulerPortionPicker(currentValue = 1.0, onValueChange = { reported += it })
                }
            }
        }
        compose.onNodeWithTag("ruler").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(-30f, 0f)) }
        }
        compose.waitForIdle()
        // The finger is still down: the value must already have moved past 1.0.
        assertTrue("reported $reported", reported.isNotEmpty() && reported.last() > 1.0)
        compose.onNodeWithTag("ruler").performTouchInput { up() }
    }
}
