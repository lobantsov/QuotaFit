package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.Dish
import com.quotafit.app.domain.repository.DishRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class DeleteDishUseCaseTest {

    private lateinit var dishRepository: DishRepository
    private lateinit var deleteDishUseCase: DeleteDishUseCase

    @Before
    fun setUp() {
        dishRepository = mockk()
        deleteDishUseCase = DeleteDishUseCase(dishRepository)
    }

    @Test
    fun `invoke should call deleteDish on repository`() = runTest {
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
        coEvery { dishRepository.deleteDish(dish) } returns Unit

        // Act
        deleteDishUseCase(dish)

        // Assert
        coVerify(exactly = 1) {
            dishRepository.deleteDish(dish)
        }
    }
}