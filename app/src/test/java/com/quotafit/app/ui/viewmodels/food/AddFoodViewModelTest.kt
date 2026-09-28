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
import io.mockk.mockk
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
            deleteDishUseCase
        )
    }

    @Test
    fun `initial search query should be empty`() = runTest {
        viewModel.searchQuery.test {
            assertEquals("", awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}