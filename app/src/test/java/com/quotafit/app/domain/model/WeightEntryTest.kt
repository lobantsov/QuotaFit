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

    @Test
    fun `week ago is the same local time seven calendar days back across DST`() {
        val kyiv = kotlinx.datetime.TimeZone.of("Europe/Kyiv")
        fun at(iso: String) = kotlin.time.Instant.parse(iso).toEpochMilliseconds()
        val current = WeightEntry(WeightLogEntity(2, 100.0, at("2026-04-01T09:00:00Z")))
        // 25.03 11:30 (UTC+2) is a week before 01.04 12:00 (UTC+3) by local time, but not by 7 x 24 hours.
        val baseline = WeightEntry(WeightLogEntity(1, 101.0, at("2026-03-25T09:30:00Z")))
        assertEquals(-1.0, weeklyWeightChange(listOf(current, baseline), kyiv)!!, 0.001)
    }
}
