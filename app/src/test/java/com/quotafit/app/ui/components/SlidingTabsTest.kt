package com.quotafit.app.ui.components

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], application = Application::class, qualifiers = "uk-rUA-w360dp-h800dp")
class SlidingTabsTest {
    @get:Rule val compose = createComposeRule()
    private val titles = listOf("Історія", "Статистика", "Шаблони", "Вправи")

    @Test
    fun `tabs that do not fit stay on one line and scroll`() {
        lateinit var state: PagerState
        compose.setContent {
            state = rememberPagerState { titles.size }
            Column(Modifier.width(360.dp)) {
                QuotaFitSlidingTabs(state, rememberCoroutineScope(), titles)
                HorizontalPager(state) { Text("page $it") }
            }
        }

        compose.runOnIdle {
            val view = androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(androidx.test.runner.lifecycle.Stage.RESUMED).first().window.decorView
            val bitmap = android.graphics.Bitmap.createBitmap(view.width, 200, android.graphics.Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            java.io.File("build/reports/workout-design").mkdirs()
            java.io.File("build/reports/workout-design/sliding_tabs.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
        val oneLine = compose.onNodeWithText("Історія").getUnclippedBoundsInRoot().height
        assertEquals(oneLine, compose.onNodeWithText("Вправи").getUnclippedBoundsInRoot().height)
        assertEquals(oneLine, compose.onNodeWithText("Статистика").getUnclippedBoundsInRoot().height)

        compose.onNodeWithText("Вправи").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(3, state.currentPage) }
    }
}
