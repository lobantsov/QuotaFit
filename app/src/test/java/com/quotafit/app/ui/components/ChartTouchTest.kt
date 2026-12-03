package com.quotafit.app.ui.components

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.quotafit.app.domain.stats.ProgressPoint
import com.quotafit.app.ui.theme.QuotaFitTheme
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class, qualifiers = "w390dp-h844dp")
class ChartTouchTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `crosshair works after the lines change on the same days`() {
        var metric by mutableIntStateOf(1)
        val days = listOf(LocalDate(2026, 11, 2), LocalDate(2026, 11, 9), LocalDate(2026, 11, 16))
        compose.setContent {
            QuotaFitTheme(themePreference = "Light") {
                val points = days.mapIndexed { i, day -> ProgressPoint(day, (i + 1) * 10.0 * metric, false) }
                ProgressOverlayChart(listOf(ChartSeries("Лінія $metric", Color.Green, points)), "chart",
                    valueText = { "$it" }, dayText = { "${it.day}" }, monthText = { "" }, readoutTitle = { "Дата ${it.day}" },
                    scale = ChartScale(listOf(0.0, 100.0), { "" }), readoutKey = { it })
            }
        }
        compose.onNodeWithContentDescription("chart").performTouchInput { click(center) }
        compose.onNodeWithText("Дата 9").assertExists()
        // Switching the metric keeps the days; the touch must still reach the new lines.
        metric = 2
        compose.waitForIdle()
        compose.onNodeWithContentDescription("chart").performTouchInput { click(centerRight - androidx.compose.ui.geometry.Offset(60f, 0f)) }
        compose.onNodeWithText("Лінія 2").assertExists()
    }
}
