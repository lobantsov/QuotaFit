package com.quotafit.app.data.local.dao

import androidx.room.*
import com.quotafit.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DishDao : BaseDao<DishEntity> {
    @Insert
    suspend fun insertPortionLogs(logs: List<MealLogEntity>)

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun portionProduct(id: Long): ProductEntity?

    @Transaction
    suspend fun logPortion(dishId: Long, weight: Double, timestamp: Long): Boolean {
        if (!weight.isFinite() || weight <= 0 || timestamp < 0 || timestamp > kotlin.time.Clock.System.now().toEpochMilliseconds()) return false
        val current = getDishWithIngredients(dishId) ?: return false
        val dish = current.dish
        if (weight > dish.remainingWeight || dish.initialWeight <= 0 || current.ingredients.isEmpty()) return false
        val ratio = weight / dish.initialWeight
        val totalRawWeight = current.ingredients.sumOf { it.weightGrams }
        if (!totalRawWeight.isFinite() || totalRawWeight <= 0) return false
        val logs = current.ingredients.map {
            val product = portionProduct(it.productId) ?: return false
            MealLogEntity(timestamp = timestamp, weightGrams = it.weightGrams * ratio, productId = it.productId,
                sourceDishId = dishId, sourceDishGrams = weight * it.weightGrams / totalRawWeight)
                .withProductSnapshot(product)
        }
        insertPortionLogs(logs)
        update(dish.copy(remainingWeight = dish.remainingWeight - weight))
        return true
    }

    /** Batch quantities stay on the dish; a recipe only stores its ingredient list. */
    @Transaction
    suspend fun saveDishWithTemplate(dish: DishEntity, ingredients: List<DishIngredientEntity>,
        saveAsRecipe: Boolean, editing: Boolean = false): Long {
        require(dish.initialWeight.isFinite() && dish.initialWeight > 0)
        require(ingredients.isNotEmpty() && ingredients.all { it.weightGrams.isFinite() && it.weightGrams > 0 })
        var recipeId = dish.recipeId
        if (saveAsRecipe) {
            val templateIngredients = ingredients.map { RecipeIngredientEntity(recipeId ?: 0, it.productId, 0.0) }
            if (recipeId == null) {
                require(!existsRecipeByName(dish.name))
                recipeId = saveRecipeWithIngredients(RecipeEntity(0, dish.name, 0.0), templateIngredients)
            } else {
                updateRecipeWithIngredients(RecipeEntity(recipeId, dish.name, 0.0), templateIngredients)
            }
        }
        val linkedDish = dish.copy(recipeId = recipeId)
        return if (editing) {
            updateDishWithIngredients(linkedDish, ingredients)
            dish.id
        } else createDishWithIngredients(linkedDish, ingredients)
    }

    @Query("SELECT * FROM dishes WHERE remainingWeight > 0 ORDER BY timestamp DESC")
    fun getAvailableDishes(): Flow<List<DishEntity>>

    @Query("SELECT * FROM dishes WHERE id = :id")
    suspend fun getDishById(id: Long): DishEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDishIngredients(ingredients: List<DishIngredientEntity>)

    @Query("SELECT * FROM recipes ORDER BY name ASC")
    fun getAllRecipes(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun getRecipeById(id: Long): RecipeEntity?

    @Query("DELETE FROM recipes WHERE id = :recipeId")
    suspend fun deleteRecipeById(recipeId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM dishes WHERE name = :name LIMIT 1)")
    suspend fun existsDishByName(name: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM recipes WHERE name = :name LIMIT 1)")
    suspend fun existsRecipeByName(name: String): Boolean

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :recipeId")
    suspend fun getRecipeWithIngredients(recipeId: Long): RecipeWithIngredients?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipeIngredients(ingredients: List<RecipeIngredientEntity>)

    @Query("DELETE FROM dishes WHERE name = :name")
    suspend fun deleteDishByName(name: String)

    @Transaction
    suspend fun createDishWithIngredients(dish: DishEntity, ingredients: List<DishIngredientEntity>): Long {
        // If a dish with same name exists, we delete it (overwrite) or user manages it.
        // Based on user requirements, let's allow "batches", so maybe don't delete.
        // But for "remnants" logic, usually only one active batch per name makes sense.
        // For now, just insert.
        val dishId = insert(dish)
        val ingredientsWithId = ingredients.map { it.copy(dishId = dishId) }
        insertDishIngredients(ingredientsWithId)
        return dishId
    }

    @Transaction
    suspend fun saveRecipeWithIngredients(recipe: RecipeEntity, ingredients: List<RecipeIngredientEntity>): Long {
        val recipeId = insertRecipe(recipe)
        val ingredientsWithId = ingredients.map { it.copy(recipeId = recipeId) }
        insertRecipeIngredients(ingredientsWithId)
        return recipeId
    }

    @Transaction
    @Query("SELECT * FROM dishes WHERE id = :dishId")
    suspend fun getDishWithIngredients(dishId: Long): DishWithIngredients?

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    suspend fun deleteRecipeIngredients(recipeId: Long)

    @Query("DELETE FROM dish_ingredients WHERE dishId = :dishId")
    suspend fun deleteDishIngredients(dishId: Long)

    @Transaction
    suspend fun updateRecipeWithIngredients(recipe: RecipeEntity, ingredients: List<RecipeIngredientEntity>) {
        updateRecipe(recipe)
        deleteRecipeIngredients(recipe.id)
        insertRecipeIngredients(ingredients.map { it.copy(recipeId = recipe.id) })
    }

    @Update
    suspend fun updateRecipe(recipe: RecipeEntity)

    @Transaction
    suspend fun updateDishWithIngredients(dish: DishEntity, ingredients: List<DishIngredientEntity>) {
        update(dish)
        deleteDishIngredients(dish.id)
        insertDishIngredients(ingredients.map { it.copy(dishId = dish.id) })
    }
}

data class RecipeWithIngredients(
    @Embedded val recipe: RecipeEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "recipeId"
    )
    val ingredients: List<RecipeIngredientEntity>
)

data class DishWithIngredients(
    @Embedded val dish: DishEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "dishId"
    )
    val ingredients: List<DishIngredientEntity>
)
