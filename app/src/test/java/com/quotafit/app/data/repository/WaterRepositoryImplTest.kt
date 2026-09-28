package com.quotafit.app.data.repository

import com.quotafit.app.data.local.dao.WaterLogDao
import com.quotafit.app.data.local.entity.WaterLogEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class WaterRepositoryImplTest {

    private lateinit var waterLogDao: WaterLogDao
    private lateinit var waterRepository: WaterRepositoryImpl

    @Before
    fun setUp() {
        waterLogDao = mockk()
        waterRepository = WaterRepositoryImpl(waterLogDao)
    }

    @Test
    fun `getWaterLogsForDay should return flow of logs`() = runTest {
        val timestamp = 12345L
        val logs = listOf(WaterLogEntity(1L, 250, timestamp))
        every { waterLogDao.getWaterLogsForDay(any(), any()) } returns flowOf(logs)

        val result = waterRepository.getWaterLogsForDay(timestamp).toList().first()

        assertEquals(logs, result)
        verify(exactly = 1) { waterLogDao.getWaterLogsForDay(any(), any()) }
    }

    @Test
    fun `insertWaterLog should call insert on dao`() = runTest {
        val log = WaterLogEntity(0L, 250, 12345L)
        coEvery { waterLogDao.insert(log) } returns 1L

        waterRepository.insertWaterLog(log)

        coVerify(exactly = 1) { waterLogDao.insert(log) }
    }
}