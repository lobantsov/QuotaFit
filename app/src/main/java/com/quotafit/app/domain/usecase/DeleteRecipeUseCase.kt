package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.repository.DishRepository

class DeleteRecipeUseCase(
    private val dishRepository: DishRepository
) {
    suspend operator fun invoke(recipeId: Long) {
        dishRepository.deleteRecipe(recipeId)
    }
}
