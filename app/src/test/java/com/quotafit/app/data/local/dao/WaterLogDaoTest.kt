package com.quotafit.app.data.local.dao

import com.quotafit.app.data.local.RoomTest
import com.quotafit.app.data.local.entity.WaterLogEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class WaterLogDaoTest : RoomTest() {
    @Test
    fun `day query includes boundaries and sorts water logs by time`() = runBlocking {
        val dao = database.waterLogDao()
        dao.insertAll(listOf(201L, 200L, 99L, 150L, 100L).map {
            WaterLogEntity(amountMl = 250, timestamp = it)
        })
        val logs = dao.getWaterLogsForDay(100, 200).first()
        assertEquals(listOf(100L, 150L, 200L), logs.map { it.timestamp })
        assertEquals(750, logs.sumOf { it.amountMl })
    }

    @Test
    fun `editing water changes stored volume and deleting removes the entry`() = runBlocking {
        val dao = database.waterLogDao()
        val water = WaterLogEntity(amountMl = 250, timestamp = 100)
        val id = dao.insert(water)
        val changed = water.copy(id = id, amountMl = 500, timestamp = 200)
        dao.update(changed)
        assertEquals(changed, dao.getWaterLogById(id))
        assertTrue(dao.getWaterLogsForDay(100, 199).first().isEmpty())
        dao.delete(changed)
        assertNull(dao.getWaterLogById(id))
    }
}
