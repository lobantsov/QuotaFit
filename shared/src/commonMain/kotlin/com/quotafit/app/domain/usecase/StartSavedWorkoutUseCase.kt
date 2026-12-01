package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.PlannedExercise
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Clock

/**
 * Starts a saved workout. A template stays as it is and its plan is copied into a new running
 * workout; a planned workout is itself started. Returns the id of the running workout.
 */
class StartSavedWorkoutUseCase(
    private val repository: WorkoutRepository,
    private val clock: Clock = Clock.System
) {
    suspend operator fun invoke(sessionId: Long): Result<Long> {
        val saved = repository.getSessionById(sessionId) ?: return workoutFailure(WorkoutError.SESSION_NOT_FOUND)
        if (saved.startTime != null || saved.endTime != null) return workoutFailure(WorkoutError.SESSION_NOT_ACTIVE)
        if (repository.getActiveSession().first() != null) return workoutFailure(WorkoutError.ACTIVE_SESSION_EXISTS)
        val now = clock.now().toEpochMilliseconds()
        if (!saved.isTemplate) {
            repository.updateSession(saved.copy(startTime = now))
            return Result.success(saved.id)
        }
        val plan = repository.getSessionExercises(saved.id).first()
            .map { PlannedExercise(it.log.exerciseId, it.log.plannedSets) }
        if (plan.isEmpty()) return workoutFailure(WorkoutError.NO_EXERCISES)
        return Result.success(repository.createWorkout(WorkoutSessionEntity(name = saved.name, startTime = now), plan))
    }
}
