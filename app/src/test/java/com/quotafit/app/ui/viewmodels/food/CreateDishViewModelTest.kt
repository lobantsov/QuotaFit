package com.quotafit.app.ui.viewmodels.food

import com.quotafit.shared.resources.*

import com.quotafit.app.domain.repository.DishRepository
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.domain.usecase.CreateDishUseCase
import com.quotafit.app.domain.usecase.GetRecipeWithIngredientsUseCase
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@ExperimentalCoroutinesApi
class CreateDishViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var createDishUseCase: CreateDishUseCase
    private lateinit var getRecipeWithIngredientsUseCase: GetRecipeWithIngredientsUseCase
    private lateinit var productRepository: ProductRepository
    private lateinit var dishRepository: DishRepository
    private lateinit var viewModel: CreateDishViewModel

    @Before
    fun setUp() {
        createDishUseCase = mockk(relaxed = true)
        getRecipeWithIngredientsUseCase = mockk(relaxed = true)
        productRepository = mockk(relaxed = true)
        dishRepository = mockk(relaxed = true)
        
        viewModel = CreateDishViewModel(
            createDishUseCase,
            getRecipeWithIngredientsUseCase,
            productRepository,
            dishRepository
        )
    }

    @Test
    fun `initial state should be empty`() = runTest {
        assertEquals("", viewModel.dishName)
        assertEquals("", viewModel.cookedWeight)
        assertEquals(true, viewModel.saveAsRecipe)
        assertEquals(emptyList<Any>(), viewModel.ingredients)
    }

    private val template = com.quotafit.app.domain.model.Recipe(9, "Soup", 500.0, listOf(
        com.quotafit.app.domain.model.RecipeIngredient(1, "Carrot", 200.0),
        com.quotafit.app.domain.model.RecipeIngredient(2, "Potato", 300.0)))

    @Test
    fun `recipe requires fresh quantities for every ingredient before saving batch`() = runTest {
        coEvery { getRecipeWithIngredientsUseCase(9) } returns template
        coEvery { productRepository.getProductById(any()) } answers {
            com.quotafit.app.data.local.entity.ProductEntity(firstArg(), "Ingredient", 100.0, 10.0, 2.0, 15.0)
        }
        viewModel.loadFromRecipe(9)
        assertEquals("", viewModel.cookedWeight)
        assertTrue(viewModel.ingredients.all { it.weightGrams == 0.0 })
        assertFalse(viewModel.saveAsRecipe)
        viewModel.cookedWeight = "400"
        viewModel.addIngredient(1, 100.0)
        viewModel.saveDish()
        coVerify(exactly = 0) { createDishUseCase(any(), any(), any(), any(), any(), any(), any(), any(), any()) }
        viewModel.addIngredient(2, 200.0)
        assertTrue(viewModel.canSave)
        viewModel.saveDish()
        coVerify { createDishUseCase("Soup", 400.0, listOf(1L to 100.0, 2L to 200.0),
            300.0, 30.0, 6.0, 45.0, false, 9L) }
        viewModel.loadFromRecipe(9)
        assertTrue(viewModel.ingredients.all { it.weightGrams == 0.0 })
    }

    @Test
    fun `ingredient quantity replaces previous value and invalid weights cannot be saved`() = runTest {
        coEvery { productRepository.getProductById(1) } returns
            com.quotafit.app.data.local.entity.ProductEntity(1, "Carrot", 100.0, 10.0, 2.0, 15.0)
        viewModel.dishName = "Soup"
        viewModel.cookedWeight = "300"
        viewModel.addIngredient(1, 150.0)
        viewModel.addIngredient(1, 75.0)
        assertEquals(1, viewModel.ingredients.size)
        assertEquals(75.0, viewModel.ingredients.single().weightGrams, 0.0)
        for (weight in listOf("0", "-10", "NaN", "Infinity")) {
            viewModel.cookedWeight = weight
            assertFalse(viewModel.canSave)
        }
        viewModel.cookedWeight = "200,5"
        assertTrue(viewModel.canSave)
        viewModel.removeIngredient(1)
        assertFalse(viewModel.canSave)
    }

    @Test
    fun `editing batch below consumed weight explains the real reason`() = runTest {
        val dish = com.quotafit.app.domain.model.Dish(5, "Soup", 500.0, 200.0, null, 0, 300.0, 30.0, 6.0, 45.0,
            listOf(com.quotafit.app.domain.model.RecipeIngredient(1, "Carrot", 200.0)))
        coEvery { dishRepository.getDishWithIngredients(5) } returns dish
        coEvery { dishRepository.getDishById(5) } returns dish
        coEvery { productRepository.getProductById(1) } returns
            com.quotafit.app.data.local.entity.ProductEntity(1, "Carrot", 100.0, 10.0, 2.0, 15.0)
        viewModel.loadFromDish(5)
        viewModel.cookedWeight = "250"
        val errors = mutableListOf<org.jetbrains.compose.resources.StringResource?>()
        val job = backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) {
            viewModel.error.collect { errors += it }
        }
        viewModel.saveDish()
        assertEquals(listOf<org.jetbrains.compose.resources.StringResource?>(Res.string.dish_weight_below_consumed), errors)
        coVerify(exactly = 0) { dishRepository.updateDish(any(), any(), any()) }
        job.cancel()
    }
}
