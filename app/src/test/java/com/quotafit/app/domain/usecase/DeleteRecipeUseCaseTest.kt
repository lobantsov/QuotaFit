package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.repository.DishRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class DeleteRecipeUseCaseTest {

    private lateinit var dishRepository: DishRepository
    private lateinit var deleteRecipeUseCase: DeleteRecipeUseCase

    @Before
    fun setUp() {
        dishRepository = mockk()
        deleteRecipeUseCase = DeleteRecipeUseCase(dishRepository)
    }

    @Test
    fun `invoke should call deleteRecipe on repository`() = runTest {
        // Arrange
        val recipeId = 1L
        coEvery { dishRepository.deleteRecipe(recipeId) } returns Unit

        // Act
        deleteRecipeUseCase(recipeId)

        // Assert
        coVerify(exactly = 1) {
            dishRepository.deleteRecipe(recipeId)
        }
    }
}