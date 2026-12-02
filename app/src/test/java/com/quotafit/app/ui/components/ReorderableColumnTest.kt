package com.quotafit.app.ui.components

import android.app.Application
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class ReorderableColumnTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `dragging a handle down moves the row`() {
        var moved: Pair<Int, Int>? = null
        compose.setContent {
            ReorderableColumn(listOf("A", "B", "C"), key = { it }, onMove = { from, to -> moved = from to to }) { item, _, handle ->
                Row(Modifier.height(60.dp)) {
                    Text(item, handle.testTag("handle $item").height(60.dp))
                }
            }
        }

        compose.onNodeWithTag("handle A").performTouchInput {
            down(center)
            repeat(30) { moveBy(androidx.compose.ui.geometry.Offset(0f, 5.dp.toPx())) }
            up()
        }

        compose.runOnIdle { assertEquals(0 to 2, moved) }
    }
}
