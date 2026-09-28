package com.quotafit.app.ui.viewmodels.water

import app.cash.turbine.test
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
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
    fun `initial amount should be empty`() = runTest {
        viewModel.amountMl.test {
            assertEquals("", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}