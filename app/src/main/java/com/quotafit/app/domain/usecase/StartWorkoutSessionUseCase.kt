package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.PlannedExercise
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import kotlin.time.Clock

/** Creates a workout from its plan and starts it right away. */
class StartWorkoutSessionUseCase @Inject constructor(
    private val repository: WorkoutRepository,
    private val clock: Clock = Clock.System
) {
    suspend operator fun invoke(
        name: String,
        exercises: List<PlannedExercise>,
        startTime: Long = clock.now().toEpochMilliseconds()
    ): Result<Long> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return workoutFailure(WorkoutError.INVALID_NAME)
        if (startTime < 0) return workoutFailure(WorkoutError.INVALID_TIME)
        if (exercises.isEmpty()) return workoutFailure(WorkoutError.NO_EXERCISES)
        if (exercises.any { !WorkoutLimits.isValidSetCount(it.plannedSets) }) {
            return workoutFailure(WorkoutError.INVALID_PLANNED_SETS)
        }
        if (repository.getActiveSession().first() != null) return workoutFailure(WorkoutError.ACTIVE_SESSION_EXISTS)
        val session = WorkoutSessionEntity(name = trimmed, startTime = startTime)
        return Result.success(repository.createWorkout(session, exercises))
    }
}
