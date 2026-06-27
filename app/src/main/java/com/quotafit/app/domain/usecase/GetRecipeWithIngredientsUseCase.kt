package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.Recipe
import com.quotafit.app.domain.repository.DishRepository
import javax.inject.Inject

class GetRecipeWithIngredientsUseCase @Inject constructor(
    private val dishRepository: DishRepository
) {
    suspend operator fun invoke(recipeId: Long): Recipe? {
        return dishRepository.getRecipeWithIngredients(recipeId)
    }
}
