package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.PlannedExercise
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository

/**
 * Saves a workout plan without starting it: as a reusable template, or as a planned workout
 * that is started once later. Either kind can be saved while another workout is running.
 */
class SaveWorkoutPlanUseCase(
    private val repository: WorkoutRepository
) {
    suspend operator fun invoke(name: String, exercises: List<PlannedExercise>, asTemplate: Boolean): Result<Long> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return workoutFailure(WorkoutError.INVALID_NAME)
        if (exercises.isEmpty()) return workoutFailure(WorkoutError.NO_EXERCISES)
        if (exercises.any { !WorkoutLimits.isValidSetCount(it.plannedSets) }) {
            return workoutFailure(WorkoutError.INVALID_PLANNED_SETS)
        }
        return Result.success(repository.createWorkout(WorkoutSessionEntity(name = trimmed, isTemplate = asTemplate), exercises))
    }
}
