package com.quotafit.app.data.local.entity

import org.junit.Test
import org.junit.Assert.assertEquals

class WaterLogEntityTest {

    @Test
    fun testWaterLogEntity() {
        val timestamp = System.currentTimeMillis()
        val waterLogEntity = WaterLogEntity(
            id = 1L,
            amountMl = 250,
            timestamp = timestamp
        )

        assertEquals(1L, waterLogEntity.id)
        assertEquals(250, waterLogEntity.amountMl)
        assertEquals(timestamp, waterLogEntity.timestamp)
    }
}
