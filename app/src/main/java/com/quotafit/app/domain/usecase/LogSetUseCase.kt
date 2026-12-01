package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.isInProgress
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository
import javax.inject.Inject

/** Logs a set into a workout in progress. Weight 0 means a bodyweight set. */
class LogSetUseCase @Inject constructor(
    private val repository: WorkoutRepository
) {
    suspend operator fun invoke(exerciseLogId: Long, weight: Double, reps: Int): Result<Long> {
        if (!weight.isFinite() || weight < 0) return workoutFailure(WorkoutError.INVALID_WEIGHT)
        if (reps <= 0) return workoutFailure(WorkoutError.INVALID_REPS)
        val log = repository.getExerciseLogById(exerciseLogId)
            ?: return workoutFailure(WorkoutError.EXERCISE_LOG_NOT_FOUND)
        val session = repository.getSessionById(log.sessionId)
        if (session == null || !session.isInProgress) return workoutFailure(WorkoutError.SESSION_NOT_ACTIVE)
        return Result.success(repository.addSet(exerciseLogId, weight, reps))
    }
}
