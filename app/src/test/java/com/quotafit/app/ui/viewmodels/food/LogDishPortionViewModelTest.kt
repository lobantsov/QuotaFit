package com.quotafit.app.ui.viewmodels.food

import com.quotafit.app.domain.usecase.DeleteDishUseCase
import com.quotafit.app.domain.usecase.GetAvailableDishesUseCase
import com.quotafit.app.domain.usecase.LogDishPortionUseCase
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.mockk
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
}
