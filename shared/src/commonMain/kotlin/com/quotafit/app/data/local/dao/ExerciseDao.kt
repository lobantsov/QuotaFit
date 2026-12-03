package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Transaction
import androidx.room.Query
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseMuscleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao : BaseDao<ExerciseEntity> {
    @Query("SELECT * FROM exercises WHERE isArchived = 0 ORDER BY name COLLATE NOCASE ASC")
    fun getAllExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE isArchived = 1 ORDER BY name COLLATE NOCASE ASC")
    fun getArchivedExercises(): Flow<List<ExerciseEntity>>

    @Query("UPDATE exercises SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    /** In how many workouts (any state, templates too) each used exercise appears. */
    @Query("SELECT exerciseId, COUNT(DISTINCT sessionId) AS workouts FROM exercise_logs GROUP BY exerciseId")
    fun getUsage(): Flow<List<ExerciseUsage>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun getExerciseById(id: Long): ExerciseEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM exercise_logs WHERE exerciseId = :exerciseId)")
    suspend fun isExerciseInUse(exerciseId: Long): Boolean

    @Query("SELECT * FROM exercises WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): ExerciseEntity?

    @Query("UPDATE exercises SET workingWeight = :weight WHERE id = :id")
    suspend fun updateWorkingWeight(id: Long, weight: Double)

    @Query("SELECT * FROM exercise_muscles")
    fun getAllMuscles(): Flow<List<ExerciseMuscleEntity>>

    @Query("SELECT * FROM exercise_muscles WHERE exerciseId = :exerciseId")
    suspend fun getMuscles(exerciseId: Long): List<ExerciseMuscleEntity>

    @Insert
    suspend fun insertMuscles(muscles: List<ExerciseMuscleEntity>)

    @Query("DELETE FROM exercise_muscles WHERE exerciseId = :exerciseId")
    suspend fun deleteMuscles(exerciseId: Long)

    /** The exercise works exactly these muscles from now on. */
    @Transaction
    suspend fun replaceMuscles(exerciseId: Long, muscles: List<ExerciseMuscleEntity>) {
        deleteMuscles(exerciseId)
        insertMuscles(muscles)
    }
}

/** How many workouts use an exercise. */
data class ExerciseUsage(val exerciseId: Long, val workouts: Int)
