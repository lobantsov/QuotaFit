package com.quotafit.app.data.local.dao

import com.quotafit.app.data.local.RoomTest
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.data.local.entity.MealLogEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ProductDaoTest : RoomTest() {
    @Test
    fun `catalog is sorted and search matches part of the name`() = runBlocking {
        val dao = database.productDao()
        dao.insertAll(listOf("Rice", "Apple", "Pineapple").map {
            ProductEntity(name = it, calories = 100.0, proteins = 1.0, fats = 2.0, carbohydrates = 3.0)
        })
        assertEquals(listOf("Apple", "Pineapple", "Rice"), dao.getAllProducts().first().map { it.name })
        assertEquals(setOf("Apple", "Pineapple"), dao.searchProducts("apple").first().map { it.name }.toSet())
        assertTrue(dao.searchProducts("missing").first().isEmpty())
        assertTrue(dao.existsProductByName("Rice"))
        assertFalse(dao.existsProductByName("missing"))
    }

    @Test
    fun `meal lookup filters ids and date bounds and supports deletion`() = runBlocking {
        val meals = database.mealLogDao()
        val dao = database.productDao()
        val before = meals.insert(MealLogEntity(timestamp = 99, weightGrams = 100.0))
        val start = meals.insert(MealLogEntity(timestamp = 100, weightGrams = 100.0))
        val end = meals.insert(MealLogEntity(timestamp = 200, weightGrams = 100.0))
        meals.insert(MealLogEntity(timestamp = 201, weightGrams = 100.0))
        assertEquals(listOf(end, start), dao.getMealLogsForDay(100, 200).first().map { it.id })
        assertEquals(setOf(before, end), dao.getMealLogsByIds(listOf(before, end)).map { it.id }.toSet())
        dao.deleteMealLog(end)
        assertNull(dao.getMealLogById(end))
        assertNotNull(dao.getMealLogById(start))
    }

    @Test
    fun `product is in use while a dish or recipe lists it`() = runBlocking {
        val dao = database.productDao()
        val dishes = database.dishDao()
        fun product(name: String) = ProductEntity(name = name, calories = 100.0, proteins = 1.0, fats = 2.0, carbohydrates = 3.0)
        val free = dao.insert(product("Free"))
        val inDish = dao.insert(product("Dish part"))
        val inRecipe = dao.insert(product("Recipe part"))
        dishes.createDishWithIngredients(
            com.quotafit.app.data.local.entity.DishEntity(name = "Soup", initialWeight = 100.0, remainingWeight = 100.0,
                timestamp = 0, totalCalories = 0.0, totalProteins = 0.0, totalFats = 0.0, totalCarbohydrates = 0.0),
            listOf(com.quotafit.app.data.local.entity.DishIngredientEntity(0, inDish, 100.0)))
        dishes.saveRecipeWithIngredients(com.quotafit.app.data.local.entity.RecipeEntity(name = "Salad", totalCookedWeight = 0.0),
            listOf(com.quotafit.app.data.local.entity.RecipeIngredientEntity(0, inRecipe, 0.0)))
        assertFalse(dao.isProductInUse(free))
        assertTrue(dao.isProductInUse(inDish))
        assertTrue(dao.isProductInUse(inRecipe))
    }
}
