package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.isInProgress
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository

/**
 * Logs a set into a workout in progress. Weight 0 means a bodyweight set. For a one-sided exercise
 * [weight] and [reps] are the left side and [weightRight] and [repsRight] the right side.
 */
class LogSetUseCase(
    private val repository: WorkoutRepository
) {
    suspend operator fun invoke(exerciseLogId: Long, weight: Double, reps: Int, weightRight: Double? = null,
        repsRight: Int? = null): Result<Long> {
        validateSet(weight, reps, weightRight, repsRight)?.let { return workoutFailure(it) }
        val log = repository.getExerciseLogById(exerciseLogId)
            ?: return workoutFailure(WorkoutError.EXERCISE_LOG_NOT_FOUND)
        val session = repository.getSessionById(log.sessionId)
        if (session == null || !session.isInProgress) return workoutFailure(WorkoutError.SESSION_NOT_ACTIVE)
        return Result.success(repository.addSet(exerciseLogId, weight, reps, weightRight, repsRight))
    }
}

/** What is wrong with a set's numbers, or null; the right side is checked when there is one. */
internal fun validateSet(weight: Double, reps: Int, weightRight: Double?, repsRight: Int?): WorkoutError? {
    if (!InputBounds.isValidWeight(weight) || (weightRight != null && !InputBounds.isValidWeight(weightRight))) {
        return WorkoutError.INVALID_WEIGHT
    }
    if (!InputBounds.isValidReps(reps) || (repsRight != null && !InputBounds.isValidReps(repsRight))) return WorkoutError.INVALID_REPS
    if ((weightRight == null) != (repsRight == null)) return WorkoutError.INVALID_REPS
    return null
}
