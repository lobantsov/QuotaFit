package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.repository.DishRepository
import javax.inject.Inject

class DeleteRecipeUseCase @Inject constructor(
    private val dishRepository: DishRepository
) {
    suspend operator fun invoke(recipeId: Long) {
        dishRepository.deleteRecipe(recipeId)
    }
}
