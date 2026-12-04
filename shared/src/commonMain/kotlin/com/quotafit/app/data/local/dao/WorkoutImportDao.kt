package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.ExerciseMuscleEntity
import com.quotafit.app.data.local.entity.PlannedSetEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutException

/** One exercise of an imported workout: a catalog one by [existingId], or [newExercise] to add with its muscles. */
data class ImportRows(
    val existingId: Long?,
    val newExercise: ExerciseEntity?,
    val muscles: List<ExerciseMuscleEntity>,
    val plan: List<PlannedSetEntity>,
    val restSeconds: Int? = null
)

@Dao
interface WorkoutImportDao {
    @Insert suspend fun insertExercise(exercise: ExerciseEntity): Long
    @Insert suspend fun insertMuscles(muscles: List<ExerciseMuscleEntity>)
    @Insert suspend fun insertSession(session: WorkoutSessionEntity): Long
    @Insert suspend fun insertLog(log: ExerciseLogEntity): Long
    @Insert suspend fun insertPlan(sets: List<PlannedSetEntity>)

    @Query("SELECT EXISTS(SELECT 1 FROM exercises WHERE name = :name COLLATE NOCASE)")
    suspend fun nameExists(name: String): Boolean

    /**
     * Saves the workout, its new exercises and planned sets together. A new exercise named twice is added
     * once; a name already in the catalog throws [WorkoutException] and nothing is kept.
     */
    @Transaction
    suspend fun importWorkout(session: WorkoutSessionEntity, exercises: List<ImportRows>): Long {
        val sessionId = insertSession(session)
        val created = mutableMapOf<String, Long>()
        exercises.forEachIndexed { position, rows ->
            val exerciseId = rows.existingId ?: rows.newExercise!!.let { exercise ->
                created.getOrPut(exercise.name.lowercase()) {
                    if (nameExists(exercise.name)) throw WorkoutException(WorkoutError.DUPLICATE_NAME)
                    insertExercise(exercise).also { id -> insertMuscles(rows.muscles.map { it.copy(exerciseId = id) }) }
                }
            }
            val logId = insertLog(ExerciseLogEntity(sessionId = sessionId, exerciseId = exerciseId,
                plannedSets = rows.plan.size, position = position, restSeconds = rows.restSeconds))
            insertPlan(rows.plan.mapIndexed { i, set -> set.copy(id = 0, exerciseLogId = logId, setNumber = i + 1) })
        }
        return sessionId
    }
}
