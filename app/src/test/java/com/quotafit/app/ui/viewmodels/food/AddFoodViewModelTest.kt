package com.quotafit.app.ui.viewmodels.food

import app.cash.turbine.test
import com.quotafit.app.data.local.dao.MealLogDao
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.domain.usecase.DeleteDishUseCase
import com.quotafit.app.domain.usecase.DeleteRecipeUseCase
import com.quotafit.app.domain.usecase.GetAvailableDishesUseCase
import com.quotafit.app.domain.usecase.GetRecipesUseCase
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.*
import org.junit.Assert.*
import com.quotafit.app.data.local.entity.MealLogEntity
import com.quotafit.app.utils.InputValues
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlinx.coroutines.flow.flowOf

@ExperimentalCoroutinesApi
class AddFoodViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var productRepository: ProductRepository
    private lateinit var productDao: ProductDao
    private lateinit var mealLogDao: MealLogDao
    private lateinit var getRecipesUseCase: GetRecipesUseCase
    private lateinit var getAvailableDishesUseCase: GetAvailableDishesUseCase
    private lateinit var deleteRecipeUseCase: DeleteRecipeUseCase
    private lateinit var deleteDishUseCase: DeleteDishUseCase
    private lateinit var viewModel: AddFoodViewModel

    @Before
    fun setUp() {
        productRepository = mockk(relaxed = true)
        productDao = mockk(relaxed = true)
        mealLogDao = mockk(relaxed = true)
        getRecipesUseCase = mockk(relaxed = true)
        getAvailableDishesUseCase = mockk(relaxed = true)
        deleteRecipeUseCase = mockk(relaxed = true)
        deleteDishUseCase = mockk(relaxed = true)
        
        viewModel = AddFoodViewModel(
            productRepository,
            productDao,
            mealLogDao,
            getRecipesUseCase,
            getAvailableDishesUseCase,
            deleteRecipeUseCase,
            deleteDishUseCase,
            mockk(relaxed = true)
        )
    }

    @Test
    fun `initial search query should be empty`() = runTest {
        viewModel.searchQuery.test {
            assertEquals("", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `quick record preserves chosen historical day and waits for save before navigating`() = runTest {
        val captured = slot<MealLogEntity>()
        val gate = CompletableDeferred<Long>()
        coEvery { mealLogDao.insert(capture(captured)) } coAnswers { gate.await() }
        val date = InputValues.timestamp("15.06.2025", "00:00")!!
        var navigated = false
        viewModel.saveQuickMacrosLog(200.0, 10.0, 5.0, 20.0, "12:30", null, date) { navigated = true }
        assertEquals(InputValues.timestamp("15.06.2025", "12:30"), captured.captured.timestamp)
        assertFalse(navigated)
        gate.complete(1L)
        assertTrue(navigated)
    }

    @Test
    fun `editing quick record updates time and retains original date`() = runTest {
        val existing = MealLogEntity(9, InputValues.timestamp("15.06.2025", "08:00")!!, 1.0, customCalories = 100.0)
        coEvery { productDao.getMealLogById(9) } returns existing
        val captured = slot<MealLogEntity>()
        coEvery { mealLogDao.update(capture(captured)) } returns Unit
        viewModel.saveQuickMacrosLog(220.0, 12.0, 6.0, 30.0, "14:45", 9)
        assertEquals(9L, captured.captured.id)
        assertEquals(InputValues.timestamp("15.06.2025", "14:45"), captured.captured.timestamp)
        assertEquals(220.0, captured.captured.customCalories!!, 0.001)
    }
}