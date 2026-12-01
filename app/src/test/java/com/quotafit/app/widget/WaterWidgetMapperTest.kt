package com.quotafit.app.widget

import com.quotafit.app.domain.model.WaterVolumeCycle
import org.junit.Assert.assertEquals
import org.junit.Test

class WaterWidgetMapperTest {
    @Test
    fun showsTodayGoalProgressAndSelectedVolume() {
        val model = WaterWidgetMapper.map(consumedMl = 750, goalMl = 2000, volumes = listOf(250, 500, 750), index = 1)

        assertEquals(WaterWidgetModel(consumed = "750", goal = "2000", progress = 0.375f, quickAddMl = 500), model)
    }

    @Test
    fun progressStopsAtFull() {
        assertEquals(1f, WaterWidgetMapper.map(2600, 2000, listOf(250), 0).progress)
    }

    @Test
    fun emptyDayOrMissingGoalHasEmptyBar() {
        assertEquals(0f, WaterWidgetMapper.map(0, 2000, listOf(250), 0).progress)
        assertEquals(0f, WaterWidgetMapper.map(500, 0, listOf(250), 0).progress)
    }

    @Test
    fun quickAddFollowsDashboardSelection() {
        assertEquals(250, WaterWidgetMapper.map(0, 2000, listOf(250, 500), 9).quickAddMl)
        assertEquals(WaterVolumeCycle.DEFAULT_VOLUME_ML, WaterWidgetMapper.map(0, 2000, emptyList(), 0).quickAddMl)
    }

    @Test
    fun sumsTodayLogs() {
        assertEquals("1250", WaterWidgetMapper.map(listOf(250, 500, 500).sum(), 2000, listOf(250), 0).consumed)
    }
}
