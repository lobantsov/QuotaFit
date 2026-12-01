package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.Dish
import com.quotafit.app.domain.repository.DishRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LogDishPortionUseCaseTest {

    private lateinit var dishRepository: DishRepository
    private lateinit var logDishPortionUseCase: LogDishPortionUseCase

    @Before
    fun setUp() {
        dishRepository = mockk()
        logDishPortionUseCase = LogDishPortionUseCase(dishRepository)
    }

    @Test
    fun `invoke should log dish portion and return true on success`() = runTest {
        // Arrange
        val dish = Dish(
            id = 1L,
            name = "Test Dish",
            initialWeight = 500.0,
            remainingWeight = 500.0,
            recipeId = null,
            timestamp = 0L,
            totalCalories = 500.0,
            totalProteins = 50.0,
            totalFats = 20.0,
            totalCarbohydrates = 30.0
        )
        val portionWeight = 100.0
        val timestamp = 123456789L

        coEvery {
            dishRepository.logDishPortion(dish, portionWeight, timestamp)
        } returns true

        // Act
        val result = logDishPortionUseCase(dish, portionWeight, timestamp)

        // Assert
        assertTrue(result)
        coVerify(exactly = 1) {
            dishRepository.logDishPortion(dish, portionWeight, timestamp)
        }
    }
}