package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.ExerciseLogWithSets
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseLogDao : BaseDao<ExerciseLogEntity> {
    @Query("SELECT * FROM exercise_logs WHERE id = :id")
    suspend fun getExerciseLogById(id: Long): ExerciseLogEntity?

    @Transaction
    @Query("SELECT * FROM exercise_logs WHERE sessionId = :sessionId ORDER BY id ASC")
    fun getSessionExercises(sessionId: Long): Flow<List<ExerciseLogWithSets>>

    @Transaction
    @Query("SELECT * FROM exercise_logs WHERE id = :id")
    fun observeExerciseLog(id: Long): Flow<ExerciseLogWithSets?>

    @Query("UPDATE exercise_logs SET plannedSets = :plannedSets WHERE id = :id")
    suspend fun updatePlannedSets(id: Long, plannedSets: Int)

    @Query("DELETE FROM exercise_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}
