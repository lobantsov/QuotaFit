package com.quotafit.app.data.local.dao

import com.quotafit.app.data.local.RoomTest
import com.quotafit.app.data.local.entity.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class MealStockTest : RoomTest() {
    private suspend fun batch(): Long {
        database.productDao().insert(ProductEntity(1, "Rice", 100.0, 10.0, 2.0, 20.0))
        database.productDao().insert(ProductEntity(2, "Carrot", 50.0, 1.0, 0.0, 10.0))
        return database.dishDao().createDishWithIngredients(
            DishEntity(name = "Pilaf", initialWeight = 1000.0, remainingWeight = 1000.0,
                timestamp = 100, totalCalories = 150.0, totalProteins = 11.0, totalFats = 2.0, totalCarbohydrates = 30.0),
            listOf(DishIngredientEntity(0, 1, 100.0), DishIngredientEntity(0, 2, 100.0)))
    }
    private suspend fun logs() = database.mealLogDao().getMealLogsForDay(0, Long.MAX_VALUE).first()

    @Test
    fun `deleting a portion restores its cooked weight exactly once`() = runBlocking {
        val id = batch()
        assertTrue(database.dishDao().logPortion(id, 200.0, 1000))
        val rows = logs()
        assertEquals(200.0, rows.sumOf { it.sourceDishGrams!! }, 0.001)
        assertTrue(database.mealLogDao().replaceMealLogs(rows.map { it.id }, emptyList()))
        assertEquals(1000.0, database.dishDao().getDishById(id)!!.remainingWeight, 0.001)
        assertTrue(database.mealLogDao().replaceMealLogs(rows.map { it.id }, emptyList()))
        assertEquals(1000.0, database.dishDao().getDishById(id)!!.remainingWeight, 0.001)
        assertTrue(logs().isEmpty())
    }

    @Test
    fun `editing portion adjusts only difference and keeps original nutrition snapshot and chosen timestamp`() = runBlocking {
        val id = batch()
        database.dishDao().logPortion(id, 200.0, 1000)
        val original = logs()
        database.productDao().update(ProductEntity(1, "Changed rice", 900.0, 99.0, 99.0, 99.0))
        val replacements = original.map { it.copy(id = 0, timestamp = 2000, weightGrams = it.weightGrams * 2) }
        assertTrue(database.mealLogDao().replaceMealLogs(original.map { it.id }, replacements))
        assertEquals(600.0, database.dishDao().getDishById(id)!!.remainingWeight, 0.001)
        val edited = logs()
        assertTrue(edited.all { it.timestamp == 2000L })
        val rice = edited.first { it.productId == 1L }
        assertEquals("Rice", rice.productNameSnapshot)
        assertEquals(40.0, rice.customCalories!!, 0.001)
        assertEquals(200.0, rice.sourceDishGrams!!, 0.001)
        database.mealLogDao().replaceMealLogs(edited.map { it.id }, emptyList())
        assertEquals(1000.0, database.dishDao().getDishById(id)!!.remainingWeight, 0.001)
    }

    @Test
    fun `insufficient stock rejects entire edit without deleting original logs`() = runBlocking {
        val id = batch()
        database.dishDao().logPortion(id, 200.0, 1000)
        val original = logs()
        assertFalse(database.mealLogDao().replaceMealLogs(original.map { it.id },
            original.map { it.copy(id = 0, weightGrams = it.weightGrams * 10) }))
        assertEquals(original, logs())
        assertEquals(800.0, database.dishDao().getDishById(id)!!.remainingWeight, 0.001)
    }

    @Test
    fun `same product in ordinary meal and dish retains separate stock attribution when merged for editing`() = runBlocking {
        val id = batch()
        database.dishDao().logPortion(id, 200.0, 1000)
        database.mealLogDao().insert(MealLogEntity(timestamp = 1000, weightGrams = 50.0, productId = 1)
            .withProductSnapshot(database.productDao().getProductById(1)!!))
        val original = logs()
        val replacements = listOf(
            MealLogEntity(timestamp = 3000, weightGrams = 140.0, productId = 1),
            MealLogEntity(timestamp = 3000, weightGrams = 20.0, productId = 2))
        assertTrue(database.mealLogDao().replaceMealLogs(original.map { it.id }, replacements))
        assertEquals(700.0, database.dishDao().getDishById(id)!!.remainingWeight, 0.001)
        assertEquals(100.0, logs().single { it.sourceDishId == null }.weightGrams, 0.001)
        database.mealLogDao().replaceMealLogs(logs().map { it.id }, emptyList())
        assertEquals(1000.0, database.dishDao().getDishById(id)!!.remainingWeight, 0.001)
    }

    @Test
    fun `deleting source dish keeps consumed meal nutrition and permits deleting its log`() = runBlocking {
        val id = batch()
        database.dishDao().logPortion(id, 200.0, 1000)
        val dish = database.dishDao().getDishById(id)!!
        database.dishDao().delete(dish)
        assertTrue(logs().all { it.sourceDishId == null && it.customCalories != null })
        assertTrue(database.mealLogDao().replaceMealLogs(logs().map { it.id }, emptyList()))
        assertTrue(logs().isEmpty())
    }
}
