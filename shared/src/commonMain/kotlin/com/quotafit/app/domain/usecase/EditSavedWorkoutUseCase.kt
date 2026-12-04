package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.PlannedSetEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.model.RestTime
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository

/**
 * Changes a template or a planned workout before it starts: its name, exercises and their order, set
 * counts, planned sets and rest, or deletes it. A started or finished workout is never changed here.
 */
class EditSavedWorkoutUseCase(
    private val repository: WorkoutRepository,
    private val addExercise: AddExerciseToSessionUseCase
) {
    suspend fun rename(sessionId: Long, name: String): Result<Unit> = withSession(sessionId) { session ->
        val clean = InputBounds.cleanName(name)
        if (!InputBounds.isValidName(clean)) return workoutFailure(WorkoutError.INVALID_NAME)
        repository.updateSession(session.copy(name = clean))
    }

    suspend fun delete(sessionId: Long): Result<Unit> = withSession(sessionId) { repository.deleteSession(it) }

    suspend fun addExercises(sessionId: Long, exerciseIds: List<Long>): Result<Unit> = withSession(sessionId) {
        for (id in exerciseIds.distinct()) addExercise(sessionId, id).onFailure { error -> return Result.failure(error) }
    }

    suspend fun removeExercise(exerciseLogId: Long): Result<Unit> =
        withLog(exerciseLogId) { repository.removeExerciseFromSession(exerciseLogId) }

    suspend fun reorder(sessionId: Long, exerciseLogIds: List<Long>): Result<Unit> =
        withSession(sessionId) { repository.reorderSessionExercises(exerciseLogIds) }

    suspend fun changeSets(exerciseLogId: Long, plannedSets: Int): Result<Unit> = withLog(exerciseLogId) {
        if (!WorkoutLimits.isValidSetCount(plannedSets)) return workoutFailure(WorkoutError.INVALID_PLANNED_SETS)
        repository.updatePlannedSets(exerciseLogId, plannedSets)
    }

    suspend fun setRest(exerciseLogId: Long, restSeconds: Int?): Result<Unit> = withLog(exerciseLogId) {
        if (restSeconds != null && !RestTime.isValid(restSeconds)) return workoutFailure(WorkoutError.INVALID_REST)
        repository.updateExerciseRest(exerciseLogId, restSeconds)
    }

    /** [restSeconds] is the rest after this set; null uses the exercise's rest. */
    suspend fun updatePlannedSet(set: PlannedSetEntity, weight: Double, reps: Int, weightRight: Double?, repsRight: Int?,
        restSeconds: Int?): Result<Unit> =
        withLog(set.exerciseLogId) {
            validateSet(weight, reps, weightRight, repsRight)?.let { return workoutFailure(it) }
            if (restSeconds != null && !RestTime.isValid(restSeconds)) return workoutFailure(WorkoutError.INVALID_REST)
            repository.updatePlannedSet(set.copy(weight = weight, reps = reps, weightRight = weightRight, repsRight = repsRight,
                restSeconds = restSeconds))
        }

    suspend fun addPlannedSet(exerciseLogId: Long): Result<Unit> = withLog(exerciseLogId) { log ->
        if (log.plannedSets >= WorkoutLimits.MAX_SETS) return workoutFailure(WorkoutError.INVALID_PLANNED_SETS)
        repository.addPlannedSet(exerciseLogId)
    }

    suspend fun deletePlannedSet(set: PlannedSetEntity): Result<Unit> = withLog(set.exerciseLogId) { repository.deletePlannedSet(set) }

    private inline fun <T> savedOrError(session: WorkoutSessionEntity?, action: (WorkoutSessionEntity) -> T): Result<Unit> {
        if (session == null) return workoutFailure(WorkoutError.SESSION_NOT_FOUND)
        if (session.startTime != null || session.endTime != null) return workoutFailure(WorkoutError.SESSION_NOT_ACTIVE)
        action(session)
        return Result.success(Unit)
    }

    private suspend inline fun withSession(sessionId: Long, action: (WorkoutSessionEntity) -> Unit): Result<Unit> =
        savedOrError(repository.getSessionById(sessionId), action)

    private suspend inline fun withLog(exerciseLogId: Long, action: (ExerciseLogEntity) -> Unit): Result<Unit> {
        val log = repository.getExerciseLogById(exerciseLogId) ?: return workoutFailure(WorkoutError.EXERCISE_LOG_NOT_FOUND)
        return savedOrError(repository.getSessionById(log.sessionId)) { action(log) }
    }
}
