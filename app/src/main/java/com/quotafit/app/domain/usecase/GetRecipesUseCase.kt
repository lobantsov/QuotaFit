package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.Recipe
import com.quotafit.app.domain.repository.DishRepository
import kotlinx.coroutines.flow.Flow

class GetRecipesUseCase(
    private val dishRepository: DishRepository
) {
    operator fun invoke(): Flow<List<Recipe>> {
        return dishRepository.getAllRecipes()
    }
}
