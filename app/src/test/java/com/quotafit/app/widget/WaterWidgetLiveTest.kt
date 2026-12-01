package com.quotafit.app.widget

import android.app.Application
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A running widget session only recomposes on update(); it never calls provideGlance again.
 * So the content has to follow the data itself, or a quick add leaves the old numbers on screen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class WaterWidgetLiveTest {
    private fun model(ml: Int) = WaterWidgetMapper.map(ml, 2000, listOf(250), 0)

    @Test
    fun redrawsNewTotal() = runGlanceAppWidgetUnitTest {
        // Drawn with the total known at session start, then the data changes (a quick add, an entry in the app).
        val models = flow {
            emit(model(750))
            delay(100)
            emit(model(1000))
        }
        setContext(RuntimeEnvironment.getApplication())
        setAppWidgetSize(DpSize(180.dp, 72.dp))
        provideComposable { LiveWaterWidget(models, model(750)) }

        awaitIdle()

        onNode(hasText("1000")).assertExists()
    }
}
