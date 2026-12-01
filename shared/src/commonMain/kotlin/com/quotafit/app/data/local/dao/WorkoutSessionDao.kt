package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Transaction
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import androidx.room.Query
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutSessionDao : BaseDao<WorkoutSessionEntity> {
    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): WorkoutSessionEntity?

    @Query("""SELECT * FROM workout_sessions
        WHERE isTemplate = 0 AND startTime IS NOT NULL AND endTime IS NULL
        ORDER BY startTime DESC LIMIT 1""")
    fun getActiveSession(): Flow<WorkoutSessionEntity?>

    @Query("""SELECT * FROM workout_sessions
        WHERE isTemplate = 0 AND startTime IS NOT NULL AND endTime IS NOT NULL
        ORDER BY startTime DESC""")
    fun getFinishedSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workout_sessions WHERE isTemplate = 1 ORDER BY name COLLATE NOCASE ASC")
    fun getTemplates(): Flow<List<WorkoutSessionEntity>>

    @Insert
    suspend fun insertExerciseLogs(logs: List<ExerciseLogEntity>)

    /** Saves the workout and its planned exercises together, or nothing at all. */
    @Transaction
    suspend fun createWithExercises(session: WorkoutSessionEntity, exercises: List<ExerciseLogEntity>): Long {
        val sessionId = insert(session)
        insertExerciseLogs(exercises.map { it.copy(id = 0, sessionId = sessionId) })
        return sessionId
    }
}
