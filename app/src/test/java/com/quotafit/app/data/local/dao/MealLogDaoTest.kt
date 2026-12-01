package com.quotafit.app.data.local.dao

import com.quotafit.app.data.local.RoomTest
import com.quotafit.app.data.local.entity.MealLogEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class MealLogDaoTest : RoomTest() {
    @Test
    fun `day query includes boundaries excludes adjacent days and sorts by time`() = runBlocking {
        val dao = database.mealLogDao()
        dao.insertAll(listOf(201L, 200L, 99L, 150L, 100L).map {
            MealLogEntity(timestamp = it, weightGrams = 100.0)
        })
        assertEquals(listOf(100L, 150L, 200L), dao.getMealLogsForDay(100, 200).first().map { it.timestamp })
    }

    @Test
    fun `quick macros survive storage and deletion removes only selected meal`() = runBlocking {
        val dao = database.mealLogDao()
        val meal = MealLogEntity(timestamp = 150, weightGrams = 1.0,
            customCalories = 420.0, customProteins = 30.0, customFats = 12.0, customCarbohydrates = 48.0)
        val firstId = dao.insert(meal)
        val secondId = dao.insert(meal.copy(timestamp = 160))
        assertEquals(meal.copy(id = firstId), database.productDao().getMealLogById(firstId))
        dao.deleteMealLog(firstId)
        assertEquals(listOf(secondId), dao.getMealLogsForDay(100, 200).first().map { it.id })
    }
}
