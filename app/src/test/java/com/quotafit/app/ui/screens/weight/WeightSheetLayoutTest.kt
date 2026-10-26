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
@Config(sdk = [28], application = Application::class)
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
        compose.setContent { MaterialTheme { WeightEntrySheet(vm, onDelete = {}) } }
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
    }
}
