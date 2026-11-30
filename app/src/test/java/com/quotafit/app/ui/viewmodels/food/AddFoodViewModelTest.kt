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

    @Test
    fun `meal edit waits for atomic stock update and keeps selection on rejection`() = runTest {
        val product = com.quotafit.app.data.local.entity.ProductEntity(1, "Rice", 100.0, 10.0, 2.0, 20.0)
        coEvery { productDao.getProductById(1) } returns product
        val original = MealLogEntity(4, 1000, 50.0, productId = 1)
        coEvery { productDao.getMealLogsByIds(listOf(4)) } returns listOf(original)
        viewModel.loadMealLogs(listOf(4))
        viewModel.selectProduct(1, 1.0)
        coEvery { mealLogDao.replaceMealLogs(any(), any()) } returns false
        var saved = false
        viewModel.saveLoggedMeal("12:30", InputValues.timestamp("15.06.2025", "00:00")!!) { saved = true }
        assertFalse(saved)
        assertEquals(mapOf(1L to 1.0), viewModel.selectedProducts.value)
        assertNotNull(viewModel.mealError)
        val gate = CompletableDeferred<Boolean>()
        val replacements = slot<List<MealLogEntity>>()
        coEvery { mealLogDao.replaceMealLogs(listOf(4), capture(replacements)) } coAnswers { gate.await() }
        viewModel.saveLoggedMeal("14:45", InputValues.timestamp("15.06.2025", "00:00")!!) { saved = true }
        assertFalse(saved)
        assertTrue(viewModel.savingMeal)
        assertEquals(InputValues.timestamp("15.06.2025", "14:45"), replacements.captured.single().timestamp)
        assertEquals(100.0, replacements.captured.single().customCalories!!, 0.001)
        gate.complete(true)
        assertTrue(saved)
        assertTrue(viewModel.selectedProducts.value.isEmpty())
        coVerify(exactly = 0) { productDao.deleteMealLog(any()) }
    }

    @Test
    fun `editing nutrition preview uses original snapshot after product changes`() = runTest {
        coEvery { productDao.getMealLogsByIds(listOf(4)) } returns listOf(
            MealLogEntity(4, 1000, 50.0, productId = 1, customCalories = 50.0,
                customProteins = 5.0, customFats = 1.0, customCarbohydrates = 10.0))
        viewModel.loadMealLogs(listOf(4))
        val updated = com.quotafit.app.data.local.entity.ProductEntity(1, "Rice", 900.0, 90.0, 90.0, 90.0)
        assertEquals(100.0, viewModel.nutritionForSelection(updated, 1.0).customCalories!!, 0.001)
    }

    private val rice = com.quotafit.app.data.local.entity.ProductEntity(3, "Rice", 100.0, 10.0, 2.0, 20.0)

    @Test
    fun `product used in a dish or recipe is kept and reported`() = runTest {
        coEvery { productRepository.isProductInUse(3) } returns true
        viewModel.deleteProduct(rice)
        coVerify(exactly = 0) { productRepository.deleteProduct(any()) }
        assertEquals(com.quotafit.app.R.string.product_in_use_error, viewModel.productDeleteError)
    }

    @Test
    fun `failed product deletion shows storage error instead of crashing`() = runTest {
        coEvery { productRepository.isProductInUse(3) } returns false
        coEvery { productRepository.deleteProduct(rice) } throws IllegalStateException("constraint")
        viewModel.deleteProduct(rice)
        assertEquals(com.quotafit.app.R.string.storage_error, viewModel.productDeleteError)
    }

    @Test
    fun `unused product is deleted without error`() = runTest {
        coEvery { productRepository.isProductInUse(3) } returns false
        viewModel.deleteProduct(rice)
        coVerify { productRepository.deleteProduct(rice) }
        assertNull(viewModel.productDeleteError)
    }

    private val pastDay = InputValues.timestamp("15.06.2025", "00:00")!!

    @Test
    fun `quick record rejects negative, non finite and empty macros`() = runTest {
        var navigated = false
        listOf(
            listOf(-1.0, 0.0, 0.0, 0.0),
            listOf(100.0, Double.NaN, 0.0, 0.0),
            listOf(Double.POSITIVE_INFINITY, 0.0, 0.0, 0.0),
            listOf(0.0, 0.0, 0.0, 0.0)
        ).forEach { (cal, p, f, c) ->
            viewModel.saveQuickMacrosLog(cal, p, f, c, "12:30", null, pastDay) { navigated = true }
            assertEquals(com.quotafit.app.R.string.quick_macro_invalid, viewModel.quickMacroError)
        }
        assertFalse(navigated)
        coVerify(exactly = 0) { mealLogDao.insert(any()) }
    }

    @Test
    fun `quick record cannot be saved in the future`() = runTest {
        val tomorrow = System.currentTimeMillis() + 2 * 24 * 60 * 60 * 1000L
        var navigated = false
        viewModel.saveQuickMacrosLog(200.0, 10.0, 5.0, 20.0, "00:00", null, tomorrow) { navigated = true }
        assertFalse(navigated)
        assertEquals(com.quotafit.app.R.string.quick_macro_invalid, viewModel.quickMacroError)
        coVerify(exactly = 0) { mealLogDao.insert(any()) }
    }

    @Test
    fun `quick record storage failure is reported instead of crashing`() = runTest {
        coEvery { mealLogDao.insert(any()) } throws IllegalStateException("disk")
        var navigated = false
        viewModel.saveQuickMacrosLog(200.0, 10.0, 5.0, 20.0, "12:30", null, pastDay) { navigated = true }
        assertFalse(navigated)
        assertEquals(com.quotafit.app.R.string.storage_error, viewModel.quickMacroError)
    }
}