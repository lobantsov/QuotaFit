package com.quotafit.app.ui.viewmodels.water

import app.cash.turbine.test
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.domain.repository.WaterRepository
import io.mockk.coVerify
import io.mockk.every
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@ExperimentalCoroutinesApi
class WaterViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var waterRepository: WaterRepository
    private lateinit var preferences: AppPreferencesRepository
    private lateinit var viewModel: WaterViewModel

    @Before
    fun setUp() {
        waterRepository = mockk(relaxed = true)
        preferences = mockk(relaxed = true)
        every { preferences.waterGoalFlow } returns flowOf(2500)
        viewModel = WaterViewModel(waterRepository, preferences)
    }

    @Test
    fun `initial state should be empty logs`() = runTest {
        viewModel.waterLogs.test {
            assertEquals(emptyList<Any>(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `target follows the saved goal`() = runTest {
        viewModel.targetWaterMl.test {
            val first = awaitItem()
            assertEquals(2500, if (first == 2500) first else awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `valid goal is saved and closes the editor`() = runTest {
        var closed = false
        viewModel.saveWaterGoal(" 3250 ") { closed = true }
        coVerify { preferences.saveWaterGoal(3250) }
        assertNull(viewModel.goalError)
        assert(closed)
    }

    @Test
    fun `invalid goal shows an error and is not saved`() = runTest {
        for (text in listOf("", "0", "abc", "100000")) {
            viewModel.saveWaterGoal(text) { error("must not close") }
            assertNotNull(viewModel.goalError)
        }
        coVerify(exactly = 0) { preferences.saveWaterGoal(any()) }
    }
}
