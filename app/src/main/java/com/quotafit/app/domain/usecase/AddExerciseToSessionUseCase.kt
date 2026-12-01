package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository
import javax.inject.Inject

/** Adds an exercise to a workout in progress or to a template; finished workouts stay unchanged. */
class AddExerciseToSessionUseCase @Inject constructor(
    private val repository: WorkoutRepository
) {
    suspend operator fun invoke(
        sessionId: Long,
        exerciseId: Long,
        plannedSets: Int = WorkoutLimits.DEFAULT_SETS
    ): Result<Long> {
        if (!WorkoutLimits.isValidSetCount(plannedSets)) return workoutFailure(WorkoutError.INVALID_PLANNED_SETS)
        val session = repository.getSessionById(sessionId) ?: return workoutFailure(WorkoutError.SESSION_NOT_FOUND)
        if (session.endTime != null) return workoutFailure(WorkoutError.SESSION_NOT_ACTIVE)
        repository.getExerciseById(exerciseId) ?: return workoutFailure(WorkoutError.EXERCISE_NOT_FOUND)
        return Result.success(repository.addExerciseToSession(sessionId, exerciseId, plannedSets))
    }
}
