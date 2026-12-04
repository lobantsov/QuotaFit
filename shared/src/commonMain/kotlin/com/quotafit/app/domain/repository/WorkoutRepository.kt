package com.quotafit.app.domain.repository

import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.ExerciseLogWithSets
import com.quotafit.app.data.local.entity.SetLogEntity
import com.quotafit.app.data.local.entity.PlannedSetEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.model.PlannedExercise
import com.quotafit.app.domain.model.SavedWorkout
import com.quotafit.app.domain.model.WorkoutLimits
import kotlinx.coroutines.flow.Flow

interface WorkoutRepository {
    fun getExercises(): Flow<List<ExerciseEntity>>
    suspend fun getExerciseById(id: Long): ExerciseEntity?
    suspend fun findExerciseByName(name: String): ExerciseEntity?
    suspend fun addExercise(exercise: ExerciseEntity): Long
    suspend fun updateExercise(exercise: ExerciseEntity)
    /** Muscles of every exercise that has any, by exercise id, in muscle order. */
    fun getExerciseMuscles(): Flow<Map<Long, List<MuscleTarget>>>
    /** The exercise works exactly these muscles from now on. */
    suspend fun setExerciseMuscles(exerciseId: Long, muscles: List<MuscleTarget>)
    fun getArchivedExercises(): Flow<List<ExerciseEntity>>
    /** Workouts that use each exercise, by exercise id. */
    fun getExerciseUsage(): Flow<Map<Long, Int>>
    suspend fun restoreExercise(id: Long)
    /**
     * Deletes an unused exercise and returns true. An exercise that workouts use is hidden instead
     * (history keeps it) and false is returned.
     */
    suspend fun deleteExercise(exercise: ExerciseEntity): Boolean

    fun getActiveSession(): Flow<WorkoutSessionEntity?>
    fun getFinishedSessions(): Flow<List<WorkoutSessionEntity>>
    fun getTemplates(): Flow<List<WorkoutSessionEntity>>
    /** Templates and planned workouts that have not started yet. */
    fun getSavedWorkouts(): Flow<List<SavedWorkout>>
    suspend fun getSessionById(id: Long): WorkoutSessionEntity?
    suspend fun insertSession(session: WorkoutSessionEntity): Long
    /** Saves the workout together with its planned exercises. */
    suspend fun createWorkout(session: WorkoutSessionEntity, plan: List<PlannedExercise>): Long
    suspend fun updateSession(session: WorkoutSessionEntity)
    suspend fun deleteSession(session: WorkoutSessionEntity)

    fun getSessionExercises(sessionId: Long): Flow<List<ExerciseLogWithSets>>
    fun observeSessionExercise(exerciseLogId: Long): Flow<ExerciseLogWithSets?>
    suspend fun getExerciseLogById(id: Long): ExerciseLogEntity?
    suspend fun addExerciseToSession(
        sessionId: Long,
        exerciseId: Long,
        plannedSets: Int = WorkoutLimits.DEFAULT_SETS
    ): Long
    suspend fun updatePlannedSets(exerciseLogId: Long, plannedSets: Int)
    suspend fun removeExerciseFromSession(exerciseLogId: Long)
    /** Rest between sets for one exercise of a workout; null falls back to the exercise's own rest. */
    suspend fun updateExerciseRest(exerciseLogId: Long, restSeconds: Int?)
    suspend fun updatePlannedSet(set: PlannedSetEntity)
    /** Adds a planned set after the last one, with its values; the exercise's set count follows. */
    suspend fun addPlannedSet(exerciseLogId: Long)
    /** Deletes a planned set; later ones move up a number and the exercise's set count follows. */
    suspend fun deletePlannedSet(set: PlannedSetEntity)
    /** Puts the exercises of one workout in the given order, first id first. */
    suspend fun reorderSessionExercises(exerciseLogIds: List<Long>)

    /** The final set of this exercise in the latest finished workout, shown as "last time". */
    suspend fun getLastFinishedSet(exerciseId: Long): SetLogEntity?
    /** Saves the next set; its weight becomes the exercise's working weight. */
    suspend fun addSet(exerciseLogId: Long, weight: Double, reps: Int, weightRight: Double? = null, repsRight: Int? = null): Long
    suspend fun updateSet(set: SetLogEntity)
    /** Deletes the set; later sets of the exercise move up one number. */
    suspend fun deleteSet(set: SetLogEntity)

    /**
     * Saves an imported plan as a new planned workout with its new exercises and planned sets, all or
     * nothing; throws [com.quotafit.app.domain.model.WorkoutException] if a new exercise's name is taken.
     */
    suspend fun importWorkout(plan: com.quotafit.app.domain.workoutimport.ImportPlan): Long

    /** Every set of finished workouts, newest workout first, for history and statistics. */
    fun getFinishedSetRecords(): Flow<List<WorkoutSetRecord>>
}
