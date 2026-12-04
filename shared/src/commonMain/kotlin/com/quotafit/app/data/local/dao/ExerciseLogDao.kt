package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Update
import com.quotafit.app.data.local.entity.PlannedSetEntity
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

    @Query("UPDATE exercise_logs SET restSeconds = :restSeconds WHERE id = :id")
    suspend fun updateRest(id: Long, restSeconds: Int?)

    @Insert
    suspend fun insertPlannedSet(set: PlannedSetEntity): Long

    @Update
    suspend fun updatePlannedSet(set: PlannedSetEntity)

    @Query("DELETE FROM planned_sets WHERE id = :id")
    suspend fun deletePlannedSetById(id: Long)

    @Query("SELECT * FROM planned_sets WHERE exerciseLogId = :exerciseLogId ORDER BY setNumber DESC LIMIT 1")
    suspend fun lastPlannedSet(exerciseLogId: Long): PlannedSetEntity?

    @Query("SELECT COUNT(*) FROM planned_sets WHERE exerciseLogId = :exerciseLogId")
    suspend fun plannedSetCount(exerciseLogId: Long): Int

    /** Numbers are unique per exercise, so later sets step aside (negative) before they move up one place. */
    @Query("UPDATE planned_sets SET setNumber = -setNumber WHERE exerciseLogId = :exerciseLogId AND setNumber > :setNumber")
    suspend fun parkPlannedSetsAfter(exerciseLogId: Long, setNumber: Int)

    @Query("UPDATE planned_sets SET setNumber = -setNumber - 1 WHERE exerciseLogId = :exerciseLogId AND setNumber < 0")
    suspend fun unparkPlannedSets(exerciseLogId: Long)

    /** Adds a planned set after the last one with its weight and reps; the set count follows. */
    @Transaction
    suspend fun appendPlannedSet(exerciseLogId: Long): Long? {
        val last = lastPlannedSet(exerciseLogId) ?: return null
        val id = insertPlannedSet(last.copy(id = 0, setNumber = last.setNumber + 1))
        updatePlannedSets(exerciseLogId, plannedSetCount(exerciseLogId))
        return id
    }

    /** Deletes a planned set; later ones move up so numbers stay 1, 2, 3…, and the set count follows (at least 1). */
    @Transaction
    suspend fun deletePlannedSet(set: PlannedSetEntity) {
        deletePlannedSetById(set.id)
        parkPlannedSetsAfter(set.exerciseLogId, set.setNumber)
        unparkPlannedSets(set.exerciseLogId)
        updatePlannedSets(set.exerciseLogId, maxOf(1, plannedSetCount(set.exerciseLogId)))
    }
}
