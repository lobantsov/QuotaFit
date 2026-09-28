package com.quotafit.app.ui.viewmodels.food

import com.quotafit.app.domain.repository.DishRepository
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.domain.usecase.CreateDishUseCase
import com.quotafit.app.domain.usecase.GetRecipeWithIngredientsUseCase
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
}