package com.quotafit.app.widget

import android.app.Application
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasText
import com.quotafit.app.domain.model.NutritionTargets
import com.quotafit.app.ui.viewmodels.food.NutritionAmounts
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Locale

/** Same session rule as the water widget: new food totals must show without a new provideGlance call. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class NutritionWidgetLiveTest {
    private val targets = NutritionTargets(calories = 2000, protein = 150.0, fats = 66.0, carbs = 200.0)
    private fun model(kcal: Double) = NutritionWidgetMapper.map(NutritionAmounts(calories = kcal), targets, Locale.US)

    @Test
    fun redrawsNewTotal() = runGlanceAppWidgetUnitTest {
        // Drawn with the total known at session start, then the data changes (a quick add, an entry in the app).
        val models = flow {
            emit(model(1240.0))
            delay(100)
            emit(model(1500.0))
        }
        setContext(RuntimeEnvironment.getApplication())
        setAppWidgetSize(DpSize(250.dp, 110.dp))
        provideComposable { LiveNutritionWidget(models, model(1240.0)) }

        awaitIdle()

        onNode(hasText("1500")).assertExists()
    }
}
