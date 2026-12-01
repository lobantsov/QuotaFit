package com.quotafit.app.ui.viewmodels.dashboard

import app.cash.turbine.test
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.domain.repository.UserRepository
import com.quotafit.app.domain.repository.WaterRepository
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlinx.coroutines.flow.flowOf

@ExperimentalCoroutinesApi
class DashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var userRepository: UserRepository
    private lateinit var productDao: ProductDao
    private lateinit var waterRepository: WaterRepository
    private lateinit var prefsRepository: AppPreferencesRepository
    private lateinit var viewModel: DashboardViewModel

    @Before
    fun setUp() {
        userRepository = mockk(relaxed = true)
        productDao = mockk(relaxed = true)
        waterRepository = mockk(relaxed = true)
        prefsRepository = mockk(relaxed = true)
        
        viewModel = DashboardViewModel(
            userRepository,
            productDao,
            waterRepository,
            prefsRepository,
            mockk(relaxed = true)
        )
    }

    private fun givenVolumes(volumes: List<Int>, index: Int) {
        every { prefsRepository.waterVolumesFlow } returns flowOf(volumes)
        every { prefsRepository.currentWaterIndexFlow } returns flowOf(index)
    }

    @Test
    fun `initial state should be 0`() = runTest {
        viewModel.targetCalories.test {
            assertEquals(0, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `swipe up saves next water volume`() = runTest {
        givenVolumes(listOf(250, 500, 750), index = 0)
        viewModel.cycleWaterAmount(step = 1)
        coVerify { prefsRepository.saveCurrentWaterIndex(1) }
    }

    @Test
    fun `swipe down from first wraps to last`() = runTest {
        givenVolumes(listOf(250, 500, 750), index = 0)
        viewModel.cycleWaterAmount(step = -1)
        coVerify { prefsRepository.saveCurrentWaterIndex(2) }
    }

    @Test
    fun `swipe up from last wraps to first`() = runTest {
        givenVolumes(listOf(250, 500, 750), index = 2)
        viewModel.cycleWaterAmount(step = 1)
        coVerify { prefsRepository.saveCurrentWaterIndex(0) }
    }

    @Test
    fun `default cycle step moves forward`() = runTest {
        givenVolumes(listOf(250, 500), index = 0)
        viewModel.cycleWaterAmount()
        coVerify { prefsRepository.saveCurrentWaterIndex(1) }
    }

    @Test
    fun `no volumes saves nothing`() = runTest {
        givenVolumes(emptyList(), index = 0)
        viewModel.cycleWaterAmount(step = 1)
        coVerify(exactly = 0) { prefsRepository.saveCurrentWaterIndex(any()) }
    }

    @Test
    fun `water target follows the saved goal`() = runTest {
        every { prefsRepository.waterGoalFlow } returns flowOf(3000)
        val vm = DashboardViewModel(userRepository, productDao, waterRepository, prefsRepository, mockk(relaxed = true))
        vm.targetWater.test {
            val first = awaitItem()
            assertEquals(3000, if (first == 3000) first else awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
