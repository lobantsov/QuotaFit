package com.quotafit.app.domain.model

import com.quotafit.app.data.local.entity.WorkoutSessionEntity

enum class WorkoutError {
    ACTIVE_SESSION_EXISTS,
    SESSION_NOT_FOUND,
    SESSION_NOT_ACTIVE,
    EXERCISE_NOT_FOUND,
    EXERCISE_LOG_NOT_FOUND,
    INVALID_NAME,
    INVALID_TIME,
    INVALID_WEIGHT,
    INVALID_REPS,
    INVALID_REST,
    NO_EXERCISES,
    INVALID_PLANNED_SETS,
    DUPLICATE_NAME,
    /** The exercise does not say which muscle of its group it trains. */
    NO_MUSCLE
}

class WorkoutException(val error: WorkoutError) : Exception(error.name)

internal fun <T> workoutFailure(error: WorkoutError): Result<T> = Result.failure(WorkoutException(error))

/** A real workout that has started and is not finished yet. */
internal val WorkoutSessionEntity.isInProgress: Boolean
    get() = !isTemplate && startTime != null && endTime == null

/** A real workout that has started and ended. */
internal val WorkoutSessionEntity.isFinished: Boolean
    get() = !isTemplate && startTime != null && endTime != null
