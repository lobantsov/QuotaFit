package com.quotafit.app.domain.model

data class Recipe(
    val id: Long,
    val name: String,
    val cookedWeight: Double,
    val ingredients: List<RecipeIngredient>
)

data class RecipeIngredient(
    val productId: Long,
    val productName: String,
    val weightGrams: Double
)
