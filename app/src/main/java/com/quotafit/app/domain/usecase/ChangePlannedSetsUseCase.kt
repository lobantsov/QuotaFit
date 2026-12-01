package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.model.isInProgress
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository
import javax.inject.Inject

/** Changes how many sets are planned for an exercise of a workout in progress. */
class ChangePlannedSetsUseCase @Inject constructor(
    private val repository: WorkoutRepository
) {
    suspend operator fun invoke(exerciseLogId: Long, plannedSets: Int): Result<Unit> {
        if (!WorkoutLimits.isValidSetCount(plannedSets)) return workoutFailure(WorkoutError.INVALID_PLANNED_SETS)
        val log = repository.getExerciseLogById(exerciseLogId)
            ?: return workoutFailure(WorkoutError.EXERCISE_LOG_NOT_FOUND)
        val session = repository.getSessionById(log.sessionId)
        if (session == null || !session.isInProgress) return workoutFailure(WorkoutError.SESSION_NOT_ACTIVE)
        repository.updatePlannedSets(exerciseLogId, plannedSets)
        return Result.success(Unit)
    }
}
