package com.quotafit.app.ui.viewmodels.food

import com.quotafit.app.domain.usecase.DeleteDishUseCase
import com.quotafit.app.domain.usecase.GetAvailableDishesUseCase
import com.quotafit.app.domain.usecase.LogDishPortionUseCase
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.*
import com.quotafit.app.domain.model.Dish
import com.quotafit.app.utils.InputValues
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@ExperimentalCoroutinesApi
class LogDishPortionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var getAvailableDishesUseCase: GetAvailableDishesUseCase
    private lateinit var logDishPortionUseCase: LogDishPortionUseCase
    private lateinit var deleteDishUseCase: DeleteDishUseCase
    private lateinit var viewModel: LogDishPortionViewModel

    @Before
    fun setUp() {
        getAvailableDishesUseCase = mockk(relaxed = true)
        logDishPortionUseCase = mockk(relaxed = true)
        deleteDishUseCase = mockk(relaxed = true)

        viewModel = LogDishPortionViewModel(
            getAvailableDishesUseCase,
            logDishPortionUseCase,
            deleteDishUseCase
        )
    }

    @Test
    fun `initial state should be empty`() {
        assertEquals(null, viewModel.selectedDish)
        assertEquals("", viewModel.portionWeight)
    }

    @Test
    fun `selected date and time are passed to portion use case`() = runTest {
        val dish = Dish(1, "Rice", 300.0, 200.0, null, 0, 100.0, 2.0, 3.0, 4.0)
        viewModel.selectedDish = dish
        viewModel.portionWeight = "75,5"
        viewModel.date = "15.06.2025"
        viewModel.time = "13:45"
        coEvery { logDishPortionUseCase(any(), any(), any()) } returns true
        viewModel.logPortion()
        coVerify(exactly = 1) { logDishPortionUseCase(dish, 75.5, InputValues.timestamp("15.06.2025", "13:45")!!) }
        assertNull(viewModel.error)
    }

    @Test
    fun `invalid date and oversized portion do not call use case`() = runTest {
        viewModel.selectedDish = Dish(1, "Rice", 300.0, 200.0, null, 0, 100.0, 2.0, 3.0, 4.0)
        viewModel.date = "31.02.2025"
        viewModel.time = "13:45"
        viewModel.portionWeight = "75"
        viewModel.logPortion()
        assertNotNull(viewModel.error)
        viewModel.date = "15.06.2025"
        viewModel.portionWeight = "201"
        viewModel.logPortion()
        coVerify(exactly = 0) { logDishPortionUseCase(any(), any(), any()) }
    }

    @Test
    fun `navigation date initializes once without overwriting edited values`() {
        viewModel.initializeDate(InputValues.timestamp("15.06.2025", "00:00")!!, "12:10")
        assertEquals("15.06.2025", viewModel.date)
        assertEquals("12:10", viewModel.time)
        viewModel.date = "16.06.2025"
        viewModel.initializeDate(InputValues.timestamp("15.06.2025", "00:00")!!, "12:10")
        assertEquals("16.06.2025", viewModel.date)
    }
}
