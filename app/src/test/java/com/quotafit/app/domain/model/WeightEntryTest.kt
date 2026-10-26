package com.quotafit.app.domain.model

import com.quotafit.app.data.local.entity.WeightLogEntity
import org.junit.Assert.*
import org.junit.Test

class WeightEntryTest {
    @Test
    fun `weekly change uses available week baseline and never invents missing progress`() {
        val day = 86400000L
        val latest = 1700000000000L
        val current = WeightEntry(WeightLogEntity(3, 129.0, latest))
        assertNull(weeklyWeightChange(emptyList()))
        assertNull(weeklyWeightChange(listOf(current)))
        val recent = WeightEntry(WeightLogEntity(2, 130.0, latest - day))
        assertNull(weeklyWeightChange(listOf(current, recent)))
        val baseline = WeightEntry(WeightLogEntity(1, 130.4, latest - 8 * day))
        assertEquals(-1.4, weeklyWeightChange(listOf(baseline, current, recent))!!, 0.001)
    }
}
