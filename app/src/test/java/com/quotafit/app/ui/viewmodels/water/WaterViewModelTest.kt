package com.quotafit.app.ui.viewmodels.water

import app.cash.turbine.test
import com.quotafit.app.domain.repository.WaterRepository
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
    private lateinit var viewModel: WaterViewModel

    @Before
    fun setUp() {
        waterRepository = mockk(relaxed = true)
        
        viewModel = WaterViewModel(waterRepository)
    }

    @Test
    fun `initial state should be empty logs`() = runTest {
        viewModel.waterLogs.test {
            assertEquals(emptyList<Any>(), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}