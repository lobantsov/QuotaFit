package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.WaterLogEntity
import com.quotafit.app.domain.repository.WaterRepository
import com.quotafit.app.domain.repository.WaterVolumeSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class QuickAddWaterUseCaseTest {
    private class FakeWater : WaterRepository {
        val inserted = mutableListOf<WaterLogEntity>()
        override fun getWaterLogsForDay(timestamp: Long): Flow<List<WaterLogEntity>> = flowOf(inserted)
        override suspend fun getWaterLogById(id: Long): WaterLogEntity? = inserted.firstOrNull { it.id == id }
        override suspend fun insertWaterLog(waterLog: WaterLogEntity) { inserted += waterLog }
        override suspend fun updateWaterLog(waterLog: WaterLogEntity) = Unit
        override suspend fun deleteWaterLog(waterLog: WaterLogEntity) = Unit
    }

    private class FakeSettings(volumes: List<Int>, index: Int) : WaterVolumeSettings {
        override val waterVolumesFlow: Flow<List<Int>> = flowOf(volumes)
        override val currentWaterIndexFlow: Flow<Int> = flowOf(index)
    }

    @Test
    fun logsTheSelectedVolumeAtTheGivenTime() = runTest {
        val water = FakeWater()
        val added = QuickAddWaterUseCase(water, FakeSettings(listOf(250, 500, 750), 2))(timestamp = 1_700_000_000_000)

        assertEquals(750, added)
        assertEquals(listOf(WaterLogEntity(amountMl = 750, timestamp = 1_700_000_000_000)), water.inserted)
    }

    @Test
    fun staleIndexLogsTheFirstVolumeLikeTheDashboardShows() = runTest {
        val water = FakeWater()
        assertEquals(300, QuickAddWaterUseCase(water, FakeSettings(listOf(300, 600), 4))(timestamp = 1L))
        assertEquals(listOf(WaterLogEntity(amountMl = 300, timestamp = 1L)), water.inserted)
    }
}
