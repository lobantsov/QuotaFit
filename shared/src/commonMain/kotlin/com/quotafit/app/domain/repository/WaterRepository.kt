package com.quotafit.app.domain.repository

import com.quotafit.app.data.local.entity.WaterLogEntity
import kotlinx.coroutines.flow.Flow

interface WaterRepository {
    fun getWaterLogsForDay(timestamp: Long): Flow<List<WaterLogEntity>>
    suspend fun getWaterLogById(id: Long): WaterLogEntity?
    suspend fun insertWaterLog(waterLog: WaterLogEntity)
    suspend fun updateWaterLog(waterLog: WaterLogEntity)
    suspend fun deleteWaterLog(waterLog: WaterLogEntity)
}
