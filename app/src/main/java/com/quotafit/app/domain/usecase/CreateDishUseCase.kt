package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.Dish
import com.quotafit.app.domain.repository.DishRepository
import javax.inject.Inject
import kotlin.time.Clock

class CreateDishUseCase @Inject constructor(
    private val dishRepository: DishRepository,
    private val clock: Clock = Clock.System
) {
    suspend operator fun invoke(
        name: String,
        cookedWeight: Double,
        ingredients: List<Pair<Long, Double>>,
        totalCalories: Double,
        totalProteins: Double,
        totalFats: Double,
        totalCarbs: Double,
        saveAsRecipe: Boolean,
        recipeId: Long? = null
    ): Long {
        val dish = Dish(
            id = 0,
            name = name,
            initialWeight = cookedWeight,
            remainingWeight = cookedWeight,
            recipeId = recipeId,
            timestamp = clock.now().toEpochMilliseconds(),
            totalCalories = totalCalories,
            totalProteins = totalProteins,
            totalFats = totalFats,
            totalCarbohydrates = totalCarbs
        )
        return dishRepository.createDish(dish, ingredients, saveAsRecipe)
    }
}
