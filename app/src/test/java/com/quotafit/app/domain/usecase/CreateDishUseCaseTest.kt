package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.repository.DishRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class CreateDishUseCaseTest {

    private lateinit var dishRepository: DishRepository
    private lateinit var createDishUseCase: CreateDishUseCase

    @Before
    fun setUp() {
        dishRepository = mockk()
        createDishUseCase = CreateDishUseCase(dishRepository)
    }

    @Test
    fun `invoke should create dish and return id`() = runTest {
        // Arrange
        val expectedId = 1L
        coEvery {
            dishRepository.createDish(any(), any(), any())
        } returns expectedId

        // Act
        val result = createDishUseCase(
            name = "Test Dish",
            cookedWeight = 500.0,
            ingredients = listOf(1L to 200.0),
            totalCalories = 500.0,
            totalProteins = 50.0,
            totalFats = 20.0,
            totalCarbs = 30.0,
            saveAsRecipe = true,
            recipeId = null
        )

        // Assert
        assertEquals(expectedId, result)
        coVerify(exactly = 1) {
            dishRepository.createDish(match { it.name == "Test Dish" && it.initialWeight == 500.0 }, any(), true)
        }
    }
}