package com.quotafit.app.data.repository

import com.quotafit.app.data.local.dao.DishDao
import com.quotafit.app.data.local.dao.MealLogDao
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.domain.model.Dish
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DishRepositoryImplTest {

    private lateinit var dishDao: DishDao
    private lateinit var mealLogDao: MealLogDao
    private lateinit var productDao: ProductDao
    private lateinit var dishRepository: DishRepositoryImpl

    @Before
    fun setUp() {
        dishDao = mockk()
        mealLogDao = mockk()
        productDao = mockk()
        dishRepository = DishRepositoryImpl(dishDao, mealLogDao, productDao)
    }

    @Test
    fun `createDish should return id on success`() = runTest {
        val dish = Dish(
            id = 0L,
            name = "Test",
            initialWeight = 100.0,
            remainingWeight = 100.0,
            recipeId = null,
            timestamp = 0L,
            totalCalories = 100.0,
            totalProteins = 10.0,
            totalFats = 5.0,
            totalCarbohydrates = 10.0
        )
        coEvery { dishDao.saveDishWithTemplate(any(), any(), any(), any()) } returns 1L
        coEvery { dishDao.existsRecipeByName(any()) } returns false
        coEvery { dishDao.saveRecipeWithIngredients(any(), any()) } returns 1L

        val result = dishRepository.createDish(dish, emptyList(), true)

        assertEquals(1L, result)
    }
}