package com.quotafit.app.widget

import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.data.local.entity.WaterLogEntity
import com.quotafit.app.domain.repository.WaterRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class WaterWidgetSourceTest {
    @Test
    fun `widget shows the saved water goal`() = runTest {
        val water = mockk<WaterRepository> {
            every { getWaterLogsForDay(any()) } returns flowOf(listOf(WaterLogEntity(amountMl = 600, timestamp = 1)))
        }
        val preferences = mockk<AppPreferencesRepository> {
            every { waterVolumesFlow } returns flowOf(listOf(250))
            every { currentWaterIndexFlow } returns flowOf(0)
            every { waterGoalFlow } returns flowOf(3000)
        }
        val model = WaterWidgetSource(water, preferences).modelFor(LocalDate(2026, 12, 1)).first()
        assertEquals("3000", model.goal)
        assertEquals(0.2f, model.progress, 0.0001f)
    }
}
