package com.quotafit.app.domain.repository

import com.quotafit.app.domain.model.Dish
import com.quotafit.app.domain.model.Recipe
import kotlinx.coroutines.flow.Flow

interface DishRepository {
    fun getAvailableDishes(): Flow<List<Dish>>
    suspend fun getDishById(id: Long): Dish?
    fun getAllRecipes(): Flow<List<Recipe>>
    suspend fun getRecipeWithIngredients(recipeId: Long): Recipe?
    suspend fun createDish(dish: Dish, ingredients: List<Pair<Long, Double>>, saveAsRecipe: Boolean): Long
    suspend fun updateDish(dish: Dish, ingredients: List<Pair<Long, Double>>, saveAsRecipe: Boolean = false)
    suspend fun updateRecipe(recipe: Recipe)
    suspend fun deleteDish(dish: Dish)
    suspend fun deleteRecipe(recipeId: Long)
    suspend fun getDishWithIngredients(dishId: Long): Dish?
    suspend fun existsDishByName(name: String): Boolean
    suspend fun existsRecipeByName(name: String): Boolean
    suspend fun logDishPortion(dish: Dish, portionWeight: Double, timestamp: Long): Boolean
}
