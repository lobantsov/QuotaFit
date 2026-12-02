package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Transaction
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import androidx.room.Query
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.SavedWorkout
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

    /** Templates and planned workouts that have not started, planned ones first, each with its plan size. */
    @Query("""SELECT s.id, s.name, s.isTemplate,
            COUNT(l.id) AS exerciseCount, COALESCE(SUM(l.plannedSets), 0) AS plannedSets
        FROM workout_sessions s LEFT JOIN exercise_logs l ON l.sessionId = s.id
        WHERE s.startTime IS NULL AND s.endTime IS NULL
        GROUP BY s.id
        ORDER BY s.isTemplate ASC, s.name COLLATE NOCASE ASC""")
    fun getSavedWorkouts(): Flow<List<SavedWorkout>>

    @Insert
    suspend fun insertExerciseLogs(logs: List<ExerciseLogEntity>)

    /** Saves the workout and its planned exercises together, or nothing at all. */
    @Transaction
    suspend fun createWithExercises(session: WorkoutSessionEntity, exercises: List<ExerciseLogEntity>): Long {
        val sessionId = insert(session)
        insertExerciseLogs(exercises.mapIndexed { index, log -> log.copy(id = 0, sessionId = sessionId, position = index) })
        return sessionId
    }
}
