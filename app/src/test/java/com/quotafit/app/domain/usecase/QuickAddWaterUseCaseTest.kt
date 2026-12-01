package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.data.local.entity.WaterLogEntity
import com.quotafit.app.domain.repository.WaterRepository
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class QuickAddWaterUseCaseTest {
    private val water: WaterRepository = mockk(relaxed = true)
    private val prefs: AppPreferencesRepository = mockk(relaxed = true)
    private val useCase = QuickAddWaterUseCase(water, prefs)

    private fun given(volumes: List<Int>, index: Int) {
        every { prefs.waterVolumesFlow } returns flowOf(volumes)
        every { prefs.currentWaterIndexFlow } returns flowOf(index)
    }

    @Test
    fun `logs the selected volume at the given time`() = runTest {
        given(listOf(250, 500, 750), index = 2)

        val added = useCase(timestamp = 1_700_000_000_000)

        assertEquals(750, added)
        coVerify(exactly = 1) { water.insertWaterLog(WaterLogEntity(amountMl = 750, timestamp = 1_700_000_000_000)) }
    }

    @Test
    fun `stale index logs the first volume like the dashboard shows`() = runTest {
        given(listOf(300, 600), index = 4)

        assertEquals(300, useCase(timestamp = 1L))
        coVerify { water.insertWaterLog(WaterLogEntity(amountMl = 300, timestamp = 1L)) }
    }

    @Test
    fun `does not change the selected volume`() = runTest {
        given(listOf(250, 500), index = 1)

        useCase(timestamp = 1L)

        coVerify(exactly = 0) { prefs.saveCurrentWaterIndex(any()) }
    }
}
