package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.quotafit.app.data.local.entity.WeightLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightLogDao : BaseDao<WeightLogEntity> {
    @Query("SELECT * FROM weight_logs ORDER BY timestamp DESC, id DESC")
    fun getAll(): Flow<List<WeightLogEntity>>

    @Query("SELECT * FROM weight_logs ORDER BY timestamp DESC, id DESC LIMIT 1")
    suspend fun latest(): WeightLogEntity?

    @Query("SELECT * FROM weight_logs WHERE id = :id")
    suspend fun getById(id: Long): WeightLogEntity?

    @Query("DELETE FROM weight_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE users SET currentWeightKg = :weight WHERE id = 1")
    suspend fun updateProfileWeight(weight: Float)
    @Query("SELECT * FROM body_measurements WHERE weightLogId IS NOT NULL")
    fun measurements(): Flow<List<com.quotafit.app.data.local.entity.BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements WHERE weightLogId = :id")
    suspend fun measurementsFor(id: Long): List<com.quotafit.app.data.local.entity.BodyMeasurementEntity>

    @Query("DELETE FROM body_measurements WHERE weightLogId = :id")
    suspend fun deleteMeasurements(id: Long)

    @androidx.room.Insert
    suspend fun insertMeasurements(entries: List<com.quotafit.app.data.local.entity.BodyMeasurementEntity>)
}
