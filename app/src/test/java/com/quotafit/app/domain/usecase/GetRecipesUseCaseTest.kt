package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.Recipe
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

class GetRecipesUseCaseTest {

    private lateinit var dishRepository: DishRepository
    private lateinit var getRecipesUseCase: GetRecipesUseCase

    @Before
    fun setUp() {
        dishRepository = mockk()
        getRecipesUseCase = GetRecipesUseCase(dishRepository)
    }

    @Test
    fun `invoke should return flow of recipes`() = runTest {
        // Arrange
        val expectedRecipes = listOf(
            Recipe(1L, "Recipe 1", 500.0, emptyList()),
            Recipe(2L, "Recipe 2", 300.0, emptyList())
        )
        every {
            dishRepository.getAllRecipes()
        } returns flowOf(expectedRecipes)

        // Act
        val resultFlow = getRecipesUseCase()
        val result = resultFlow.toList().first()

        // Assert
        assertEquals(expectedRecipes, result)
        verify(exactly = 1) {
            dishRepository.getAllRecipes()
        }
    }
}