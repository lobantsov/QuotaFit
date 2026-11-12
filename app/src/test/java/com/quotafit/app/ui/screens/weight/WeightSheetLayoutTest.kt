package com.quotafit.app.ui.screens.weight

import android.app.Application
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.data.repository.WeightRepository
import com.quotafit.app.ui.viewmodels.weight.WeightViewModel
import io.mockk.*
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], application = Application::class, qualifiers = "en-w360dp-h800dp")
class WeightSheetLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `sheet height stays constant during entrance and save button stays fixed after opening`() {
        val repo = mockk<WeightRepository>()
        every { repo.entries() } returns flowOf(emptyList())
        every { repo.profileWeight() } returns flowOf(80.0)
        val prefs = mockk<AppPreferencesRepository>()
        every { prefs.weightGoalFlow } returns flowOf(null)
        val vm = WeightViewModel(repo, prefs)
        vm.edit()
        compose.mainClock.autoAdvance = false
        compose.setContent { com.quotafit.app.ui.theme.QuotaFitTheme(themePreference = "Light") { WeightScreen({}, vm) } }
        compose.mainClock.advanceTimeBy(32)
        compose.waitForIdle()
        val heights = mutableListOf<Int>()
        repeat(30) {
            compose.mainClock.advanceTimeBy(16)
            compose.waitForIdle()
            heights += compose.onNodeWithTag("weight_entry_sheet").fetchSemanticsNode().layoutInfo.height
        }
        assertTrue(heights.all { it > 0 })
        assertEquals(1, heights.distinct().size)
        val before = compose.onNodeWithTag("weight_entry_save").getUnclippedBoundsInRoot()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        assertEquals(before, compose.onNodeWithTag("weight_entry_save").getUnclippedBoundsInRoot())
        val bounds = compose.onNodeWithTag("weight_entry_sheet").getUnclippedBoundsInRoot()
        assertTrue("Sheet must reserve space for the screen header: $bounds", (bounds.bottom - bounds.top).value <= 736f)
        compose.runOnIdle {
            val type = Class.forName("android.view.WindowManagerGlobal")
            val manager = type.getDeclaredMethod("getInstance").invoke(null)
            val field = type.getDeclaredField("mViews").apply { isAccessible = true }
            val views = (field.get(manager) as List<*>).filterIsInstance<android.view.View>()
            val view = views.last()
            val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            views.forEach { it.draw(canvas) }
            val folder = java.io.File("build/reports/nutrition-design").apply { mkdirs() }
            java.io.File(folder, "weight_sheet.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }

    }
}
