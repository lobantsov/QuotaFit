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
}
