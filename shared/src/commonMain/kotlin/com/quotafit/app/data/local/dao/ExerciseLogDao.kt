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
    @Query("SELECT * FROM exercise_logs WHERE sessionId = :sessionId ORDER BY position ASC, id ASC")
    fun getSessionExercises(sessionId: Long): Flow<List<ExerciseLogWithSets>>

    @Transaction
    @Query("SELECT * FROM exercise_logs WHERE id = :id")
    fun observeExerciseLog(id: Long): Flow<ExerciseLogWithSets?>

    @Query("UPDATE exercise_logs SET plannedSets = :plannedSets WHERE id = :id")
    suspend fun updatePlannedSets(id: Long, plannedSets: Int)

    @Query("UPDATE exercise_logs SET position = :position WHERE id = :id")
    suspend fun updatePosition(id: Long, position: Int)

    /** Puts the exercises of a workout in the given order (first id first). */
    @Transaction
    suspend fun reorder(ids: List<Long>) {
        ids.forEachIndexed { index, id -> updatePosition(id, index) }
    }

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM exercise_logs WHERE sessionId = :sessionId")
    suspend fun nextPosition(sessionId: Long): Int

    /** Adds an exercise after the ones already in the workout. */
    @Transaction
    suspend fun insertLast(log: ExerciseLogEntity): Long = insert(log.copy(position = nextPosition(log.sessionId)))

    @Query("DELETE FROM exercise_logs WHERE id = :id")
    suspend fun deleteById(id: Long)
}
