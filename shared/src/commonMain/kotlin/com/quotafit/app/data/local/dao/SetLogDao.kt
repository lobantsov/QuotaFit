package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import com.quotafit.app.data.local.entity.SetLogEntity
import com.quotafit.app.data.local.entity.WorkoutSetRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface SetLogDao : BaseDao<SetLogEntity> {
    @Query("SELECT * FROM set_logs WHERE id = :id")
    suspend fun getSetById(id: Long): SetLogEntity?

    @Query("SELECT COALESCE(MAX(setNumber), 0) + 1 FROM set_logs WHERE exerciseLogId = :exerciseLogId")
    suspend fun getNextSetNumber(exerciseLogId: Long): Int

    /** The final set of this exercise in the most recent finished workout. */
    @Query("""SELECT s.* FROM set_logs s
        JOIN exercise_logs e ON e.id = s.exerciseLogId
        JOIN workout_sessions w ON w.id = e.sessionId
        WHERE e.exerciseId = :exerciseId AND w.isTemplate = 0 AND w.endTime IS NOT NULL
        ORDER BY w.startTime DESC, s.setNumber DESC LIMIT 1""")
    suspend fun getLastFinishedSet(exerciseId: Long): SetLogEntity?

    /** Every set of finished workouts with its workout and exercise, for history and statistics. */
    @Query("""SELECT w.id AS sessionId, w.name AS sessionName, w.startTime AS startTime,
        e.id AS exerciseLogId, x.id AS exerciseId, x.name AS exerciseName, x.category AS category,
        s.setNumber AS setNumber, s.weight AS weight, s.reps AS reps, s.weightRight AS weightRight, s.repsRight AS repsRight,
        x.role AS role, x.isBodyweight AS isBodyweight
        FROM set_logs s
        JOIN exercise_logs e ON e.id = s.exerciseLogId
        JOIN workout_sessions w ON w.id = e.sessionId
        JOIN exercises x ON x.id = e.exerciseId
        WHERE w.isTemplate = 0 AND w.startTime IS NOT NULL AND w.endTime IS NOT NULL AND s.isCompleted = 1
        ORDER BY w.startTime DESC, e.position ASC, e.id ASC, s.setNumber ASC""")
    fun getFinishedSetRecords(): Flow<List<WorkoutSetRecord>>

    @Query("""UPDATE exercises SET workingWeight = :weight
        WHERE id = (SELECT exerciseId FROM exercise_logs WHERE id = :exerciseLogId)""")
    suspend fun updateWorkingWeightFor(exerciseLogId: Long, weight: Double)

    @Query("UPDATE set_logs SET setNumber = setNumber - 1 WHERE exerciseLogId = :exerciseLogId AND setNumber > :setNumber")
    suspend fun shiftSetsAfter(exerciseLogId: Long, setNumber: Int)

    /** Deletes a set and moves the later sets of the same exercise up, so numbers stay 1, 2, 3… */
    @Transaction
    suspend fun deleteAndRenumber(set: SetLogEntity) {
        delete(set)
        shiftSetsAfter(set.exerciseLogId, set.setNumber)
    }

    /** Saves the next set and makes its weight the exercise's working weight, in one transaction. */
    @Transaction
    suspend fun insertNextSet(exerciseLogId: Long, weight: Double, reps: Int, weightRight: Double? = null,
        repsRight: Int? = null): Long {
        val id = insert(SetLogEntity(exerciseLogId = exerciseLogId, setNumber = getNextSetNumber(exerciseLogId),
            weight = weight, reps = reps, weightRight = weightRight, repsRight = repsRight))
        updateWorkingWeightFor(exerciseLogId, weight)
        return id
    }
}
