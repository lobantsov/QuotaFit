package com.quotafit.app.data.local

import android.database.sqlite.SQLiteConstraintException
import com.quotafit.app.data.local.entity.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AppDatabaseTest : RoomTest() {
    @Test
    fun `all application tables are created with foreign keys enabled`() {
        val db = database.openHelper.writableDatabase
        val tables = db.query("SELECT name FROM sqlite_master WHERE type = 'table'").use { cursor ->
            buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }
        val expected = setOf("products", "recipes", "recipe_ingredients", "dishes",
            "dish_ingredients", "meal_logs", "water_logs", "weight_logs", "body_measurements",
            "exercises", "exercise_logs", "workout_sessions", "set_logs", "users")
        assertTrue("Missing tables: ${expected - tables}", tables.containsAll(expected))
        db.query("PRAGMA foreign_keys").use {
            assertTrue(it.moveToFirst())
            assertEquals(1, it.getInt(0))
        }
    }

    @Test
    fun `deleting product preserves meal with null reference`() = runBlocking {
        val product = ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0)
        database.productDao().insert(product)
        val meal = MealLogEntity(timestamp = 100, weightGrams = 80.0, productId = 1,
            customCalories = 104.0)
        val mealId = database.mealLogDao().insert(meal)
        database.productDao().delete(product)
        assertEquals(meal.copy(id = mealId, productId = null), database.productDao().getMealLogById(mealId))
    }

    @Test
    fun `recipe ingredients prevent product deletion and recipe deletion cascades`() = runBlocking {
        val product = ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0)
        database.productDao().insert(product)
        val recipeId = database.dishDao().saveRecipeWithIngredients(
            RecipeEntity(name = "Cooked rice", totalCookedWeight = 300.0),
            listOf(RecipeIngredientEntity(0, 1, 100.0))
        )
        val mealId = database.mealLogDao().insert(
            MealLogEntity(timestamp = 100, weightGrams = 150.0, recipeId = recipeId)
        )
        try {
            database.productDao().delete(product)
            fail("Deleting a product used by a recipe must fail")
        } catch (_: SQLiteConstraintException) {
            // The actual SQLite foreign-key constraint must reject the delete.
        }
        assertNotNull(database.productDao().getProductById(1))
        database.dishDao().deleteRecipeById(recipeId)
        assertEquals(0L, rowCount("recipe_ingredients"))
        assertNull(database.productDao().getMealLogById(mealId)!!.recipeId)
        database.productDao().delete(product)
        assertNull(database.productDao().getProductById(1))
    }

    @Test
    fun `invalid ingredient rolls back recipe creation`() = runBlocking {
        try {
            database.dishDao().saveRecipeWithIngredients(
                RecipeEntity(name = "Invalid recipe", totalCookedWeight = 100.0),
                listOf(RecipeIngredientEntity(0, 999, 100.0))
            )
            fail("Missing product must reject the transaction")
        } catch (_: SQLiteConstraintException) {
            // Neither the recipe nor its ingredients may remain after failure.
        }
        assertEquals(0L, rowCount("recipes"))
        assertEquals(0L, rowCount("recipe_ingredients"))
    }

    @Test
    fun `workout deletion cascades to exercises and sets but preserves exercise catalog`() {
        val db = database.openHelper.writableDatabase
        db.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (1, 'Squat', 'Legs', 'Barbell')")
        db.execSQL("INSERT INTO workout_sessions (id, name, isTemplate) VALUES (1, 'Workout', 0)")
        db.execSQL("INSERT INTO exercise_logs (id, sessionId, exerciseId) VALUES (1, 1, 1)")
        db.execSQL("INSERT INTO set_logs (id, exerciseLogId, setNumber, weight, reps, isCompleted) VALUES (1, 1, 1, 40, 10, 1)")
        assertEquals(1L, rowCount("set_logs"))
        db.execSQL("DELETE FROM workout_sessions WHERE id = 1")
        assertEquals(0L, rowCount("exercise_logs"))
        assertEquals(0L, rowCount("set_logs"))
        assertEquals(1L, rowCount("exercises"))
    }

    private fun rowCount(table: String): Long =
        database.openHelper.writableDatabase.query("SELECT COUNT(*) FROM $table").use {
            check(it.moveToFirst())
            it.getLong(0)
        }
}
