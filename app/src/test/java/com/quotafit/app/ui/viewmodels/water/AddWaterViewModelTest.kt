package com.quotafit.app.ui.viewmodels.water

import app.cash.turbine.test
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.domain.repository.WaterRepository
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@ExperimentalCoroutinesApi
class AddWaterViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var waterRepository: WaterRepository
    private lateinit var prefsRepository: AppPreferencesRepository
    private lateinit var viewModel: AddWaterViewModel

    @Before
    fun setUp() {
        waterRepository = mockk(relaxed = true)
        prefsRepository = mockk(relaxed = true)
        
        viewModel = AddWaterViewModel(waterRepository, prefsRepository)
    }

    @Test
    fun `initial time comes from the clock`() = runTest {
        val clockTime = com.quotafit.app.utils.InputValues.timestamp("15.06.2025", "07:45")!!
        val vm = AddWaterViewModel(waterRepository, prefsRepository, com.quotafit.app.utils.FixedClock(clockTime))
        assertEquals("07:45", vm.selectedTime.value)
    }

    @Test
    fun `initial amount should be empty`() = runTest {
        viewModel.amountMl.test {
            assertEquals("", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `historical water save waits for persistence and editing retains original day`() = runTest {
        val date = com.quotafit.app.utils.InputValues.timestamp("15.06.2025", "00:00")!!
        val recorded = slot<com.quotafit.app.data.local.entity.WaterLogEntity>()
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        coEvery { waterRepository.insertWaterLog(capture(recorded)) } coAnswers { gate.await() }
        viewModel.onAmountChanged("250")
        viewModel.onTimeChanged("12:30")
        var saved = false
        viewModel.saveWaterLog(date) { saved = true }
        assertFalse(saved)
        assertTrue(viewModel.saving)
        assertEquals(com.quotafit.app.utils.InputValues.timestamp("15.06.2025", "12:30"), recorded.captured.timestamp)
        gate.complete(Unit)
        assertTrue(saved)
        coEvery { waterRepository.getWaterLogById(9) } returns recorded.captured.copy(id = 9)
        viewModel.loadWaterLog(9)
        viewModel.onTimeChanged("14:45")
        coEvery { waterRepository.updateWaterLog(capture(recorded)) } returns Unit
        viewModel.saveWaterLog(System.currentTimeMillis())
        assertEquals(9L, recorded.captured.id)
        assertEquals(com.quotafit.app.utils.InputValues.timestamp("15.06.2025", "14:45"), recorded.captured.timestamp)
    }
}