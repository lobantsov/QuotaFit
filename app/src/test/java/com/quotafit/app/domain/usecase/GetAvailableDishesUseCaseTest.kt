package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.Dish
import com.quotafit.app.domain.repository.DishRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class GetAvailableDishesUseCaseTest {

    private lateinit var dishRepository: DishRepository
    private lateinit var getAvailableDishesUseCase: GetAvailableDishesUseCase

    @Before
    fun setUp() {
        dishRepository = mockk()
        getAvailableDishesUseCase = GetAvailableDishesUseCase(dishRepository)
    }

    @Test
    fun `invoke should return flow of dishes`() = runTest {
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
        val expectedDishes = listOf(dish)
        every {
            dishRepository.getAvailableDishes()
        } returns flowOf(expectedDishes)

        // Act
        val resultFlow = getAvailableDishesUseCase()
        val result = resultFlow.toList().first()

        // Assert
        assertEquals(expectedDishes, result)
        verify(exactly = 1) {
            dishRepository.getAvailableDishes()
        }
    }
}