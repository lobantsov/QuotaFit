package com.quotafit.app.ui.viewmodels.dashboard

import app.cash.turbine.test
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.domain.repository.UserRepository
import com.quotafit.app.domain.repository.WaterRepository
import com.quotafit.app.utils.MainDispatcherRule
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

    @Test
    fun `initial state should be 0`() = runTest {
        viewModel.targetCalories.test {
            assertEquals(0, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}