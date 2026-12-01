package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import com.quotafit.app.data.local.entity.SetLogEntity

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

    @Query("""UPDATE exercises SET workingWeight = :weight
        WHERE id = (SELECT exerciseId FROM exercise_logs WHERE id = :exerciseLogId)""")
    suspend fun updateWorkingWeightFor(exerciseLogId: Long, weight: Double)

    /** Saves the next set and makes its weight the exercise's working weight, in one transaction. */
    @Transaction
    suspend fun insertNextSet(exerciseLogId: Long, weight: Double, reps: Int): Long {
        val id = insert(SetLogEntity(exerciseLogId = exerciseLogId, setNumber = getNextSetNumber(exerciseLogId),
            weight = weight, reps = reps))
        updateWorkingWeightFor(exerciseLogId, weight)
        return id
    }
}
