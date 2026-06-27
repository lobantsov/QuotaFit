package com.quotafit.app.domain.model

data class Dish(
    val id: Long,
    val name: String,
    val initialWeight: Double,
    val remainingWeight: Double,
    val recipeId: Long?,
    val timestamp: Long,
    val totalCalories: Double,
    val totalProteins: Double,
    val totalFats: Double,
    val totalCarbohydrates: Double,
    val ingredients: List<RecipeIngredient> = emptyList()
) {
    val caloriesPer100g: Double = if (initialWeight > 0) (totalCalories / initialWeight) * 100 else 0.0
    val proteinsPer100g: Double = if (initialWeight > 0) (totalProteins / initialWeight) * 100 else 0.0
    val fatsPer100g: Double = if (initialWeight > 0) (totalFats / initialWeight) * 100 else 0.0
    val carbsPer100g: Double = if (initialWeight > 0) (totalCarbohydrates / initialWeight) * 100 else 0.0
}
