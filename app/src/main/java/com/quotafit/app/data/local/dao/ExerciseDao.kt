package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.quotafit.app.data.local.entity.ExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao : BaseDao<ExerciseEntity> {
    @Query("SELECT * FROM exercises ORDER BY name COLLATE NOCASE ASC")
    fun getAllExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getExerciseById(id: Long): ExerciseEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM exercise_logs WHERE exerciseId = :exerciseId)")
    suspend fun isExerciseInUse(exerciseId: Long): Boolean

    @Query("SELECT * FROM exercises WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): ExerciseEntity?

    @Query("UPDATE exercises SET workingWeight = :weight WHERE id = :id")
    suspend fun updateWorkingWeight(id: Long, weight: Double)
}
