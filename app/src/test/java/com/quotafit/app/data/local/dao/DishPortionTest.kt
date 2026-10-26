package com.quotafit.app.data.local.dao

import com.quotafit.app.data.local.RoomTest
import com.quotafit.app.data.local.entity.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class DishPortionTest : RoomTest() {
    @Test
    fun `portion keeps chosen historical timestamp and rechecks remaining weight`() = runBlocking {
        database.productDao().insert(ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0))
        val dao = database.dishDao()
        val id = dao.createDishWithIngredients(
            DishEntity(name = "Cooked rice", initialWeight = 300.0, remainingWeight = 300.0,
                timestamp = 100, totalCalories = 130.0, totalProteins = 2.7, totalFats = 0.3, totalCarbohydrates = 28.0),
            listOf(DishIngredientEntity(0, 1, 100.0))
        )
        val chosenTime = 1700000000000L
        assertTrue(dao.logPortion(id, 180.0, chosenTime))
        val logs = database.mealLogDao().getMealLogsForDay(chosenTime, chosenTime).first()
        assertEquals(1, logs.size)
        assertEquals(chosenTime, logs.single().timestamp)
        assertEquals(60.0, logs.single().weightGrams, 0.001)
        assertEquals(120.0, dao.getDishById(id)!!.remainingWeight, 0.001)
        assertFalse(dao.logPortion(id, 180.0, chosenTime))
        assertFalse(dao.logPortion(id, Double.NaN, chosenTime))
        assertEquals(1, database.mealLogDao().getMealLogsForDay(chosenTime, chosenTime).first().size)
        assertTrue(dao.logPortion(id, 120.0, chosenTime))
        assertTrue(dao.getAvailableDishes().first().isEmpty())
    }
}
