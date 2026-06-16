package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.quotafit.app.data.local.entity.MealLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MealLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealLog(mealLog: MealLogEntity): Long

    @Query("SELECT * FROM meal_logs WHERE timestamp >= :startOfDay AND timestamp <= :endOfDay ORDER BY timestamp ASC")
    fun getMealLogsForDay(startOfDay: Long, endOfDay: Long): Flow<List<MealLogEntity>>

    @Query("DELETE FROM meal_logs WHERE id = :mealLogId")
    suspend fun deleteMealLog(mealLogId: Long)
}