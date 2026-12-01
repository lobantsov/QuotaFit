package com.quotafit.app.ui.components

import kotlinx.coroutines.runBlocking

import com.quotafit.shared.resources.*

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class SwipeRevealDeleteTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `swiping reveals delete without deleting and reverse swipe closes it`() {
        var deleted = false
        var clicked = false
        compose.setContent {
            MaterialTheme {
                var revealed by remember { mutableStateOf(false) }
                Box(Modifier.width(320.dp)) {
                    SwipeRevealDelete(revealed, { revealed = it }, { deleted = true }, Modifier.testTag("row")) {
                        Card(onClick = { clicked = true }, modifier = Modifier.fillMaxWidth().height(100.dp).testTag("card")) { Text("Entry") }
                    }
                }
            }
        }
        val label = runBlocking { org.jetbrains.compose.resources.getString(Res.string.action_delete) }
        compose.onNodeWithContentDescription(label).assertDoesNotExist()
        compose.onNodeWithTag("row").performTouchInput { swipeLeft() }
        compose.onNodeWithContentDescription(label).assertIsDisplayed()
        compose.onNodeWithText(label).assertDoesNotExist()
        compose.runOnIdle { assertFalse(deleted); assertFalse(clicked) }
        compose.onNodeWithTag("row").performTouchInput { swipeRight() }
        compose.onNodeWithContentDescription(label).assertDoesNotExist()
        compose.onNodeWithTag("card").performClick()
        compose.runOnIdle { assertTrue(clicked); assertFalse(deleted) }
        compose.onNodeWithTag("row").performTouchInput { swipeLeft() }
        compose.onNodeWithContentDescription(label).performClick()
        compose.runOnIdle { assertTrue(deleted) }
    }
}
