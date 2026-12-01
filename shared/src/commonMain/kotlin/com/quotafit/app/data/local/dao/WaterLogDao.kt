package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.quotafit.app.data.local.entity.WaterLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterLogDao : BaseDao<WaterLogEntity> {
    @Query("SELECT * FROM water_logs WHERE timestamp BETWEEN :start AND :end ORDER BY timestamp ASC")
    fun getWaterLogsForDay(start: Long, end: Long): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs WHERE id = :id")
    suspend fun getWaterLogById(id: Long): WaterLogEntity?
}
