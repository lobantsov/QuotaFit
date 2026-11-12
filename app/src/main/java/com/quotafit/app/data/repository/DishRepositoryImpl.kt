package com.quotafit.app.data.repository

import com.quotafit.app.data.local.dao.DishDao
import com.quotafit.app.data.local.dao.MealLogDao
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.data.local.entity.*
import com.quotafit.app.domain.model.Dish
import com.quotafit.app.domain.model.Recipe
import com.quotafit.app.domain.model.RecipeIngredient
import com.quotafit.app.domain.repository.DishRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DishRepositoryImpl @Inject constructor(
    private val dishDao: DishDao,
    private val mealLogDao: MealLogDao,
    private val productDao: ProductDao
) : DishRepository {

    override fun getAvailableDishes(): Flow<List<Dish>> {
        return dishDao.getAvailableDishes().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getDishById(id: Long): Dish? {
        return dishDao.getDishById(id)?.toDomain()
    }

    override fun getAllRecipes(): Flow<List<Recipe>> {
        return dishDao.getAllRecipes().map { entities ->
            entities.map { Recipe(it.id, it.name, it.totalCookedWeight, emptyList()) }
        }
    }

    override suspend fun getRecipeWithIngredients(recipeId: Long): Recipe? {
        val recipeWithIngredients = dishDao.getRecipeWithIngredients(recipeId) ?: return null
        val ingredients = recipeWithIngredients.ingredients.map { ri ->
            val product = productDao.getProductById(ri.productId)
            RecipeIngredient(ri.productId, product?.name ?: "Unknown", 0.0)
        }
        return Recipe(
            recipeWithIngredients.recipe.id,
            recipeWithIngredients.recipe.name,
            0.0,
            ingredients
        )
    }

    override suspend fun createDish(dish: Dish, ingredients: List<Pair<Long, Double>>, saveAsRecipe: Boolean): Long =
        dishDao.saveDishWithTemplate(dish.toEntity(), ingredients.map { (id, weight) ->
            DishIngredientEntity(0, id, weight)
        }, saveAsRecipe)

    override suspend fun updateDish(dish: Dish, ingredients: List<Pair<Long, Double>>, saveAsRecipe: Boolean) {
        dishDao.saveDishWithTemplate(dish.toEntity(), ingredients.map { (id, weight) ->
            DishIngredientEntity(dish.id, id, weight)
        }, saveAsRecipe, editing = true)
    }

    override suspend fun updateRecipe(recipe: Recipe) {
        val recipeEntity = RecipeEntity(recipe.id, recipe.name, 0.0)
        val recipeIngredients = recipe.ingredients.map { ri ->
            RecipeIngredientEntity(recipe.id, ri.productId, 0.0)
        }
        dishDao.updateRecipeWithIngredients(recipeEntity, recipeIngredients)
    }

    override suspend fun deleteDish(dish: Dish) {
        dishDao.delete(dish.toEntity())
    }

    override suspend fun deleteRecipe(recipeId: Long) {
        dishDao.deleteRecipeById(recipeId)
    }

    override suspend fun existsDishByName(name: String): Boolean {
        return dishDao.existsDishByName(name)
    }

    override suspend fun existsRecipeByName(name: String): Boolean {
        return dishDao.existsRecipeByName(name)
    }

    override suspend fun getDishWithIngredients(dishId: Long): Dish? {
        val dishWithIngredients = dishDao.getDishWithIngredients(dishId) ?: return null
        val ingredients = dishWithIngredients.ingredients.map { di ->
            val product = productDao.getProductById(di.productId)
            RecipeIngredient(di.productId, product?.name ?: "Unknown", di.weightGrams)
        }
        return dishWithIngredients.dish.toDomain().copy(ingredients = ingredients)
    }

    override suspend fun logDishPortion(dish: Dish, portionWeight: Double, timestamp: Long): Boolean =
        dishDao.logPortion(dish.id, portionWeight, timestamp)

    private fun DishEntity.toDomain() = Dish(
        id, name, initialWeight, remainingWeight, recipeId, timestamp,
        totalCalories, totalProteins, totalFats, totalCarbohydrates
    )

    private fun Dish.toEntity() = DishEntity(
        id, name, initialWeight, remainingWeight, recipeId, timestamp,
        totalCalories, totalProteins, totalFats, totalCarbohydrates
    )
}
