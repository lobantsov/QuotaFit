package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.model.MuscleTargets
import com.quotafit.app.domain.model.RestTime
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository

/**
 * Saves changes to a catalog exercise. Names stay unique regardless of letter case; renaming an
 * exercise to a different case of its own name is fine. Past workouts show the new name and group.
 * [muscles] replace the exercise's muscles and must name a main muscle of its group; null keeps them.
 */
class UpdateExerciseUseCase(
    private val repository: WorkoutRepository
) {
    suspend operator fun invoke(exercise: ExerciseEntity, muscles: List<MuscleTarget>? = null): Result<Unit> {
        val name = InputBounds.cleanName(exercise.name)
        if (!InputBounds.isValidName(name)) return workoutFailure(WorkoutError.INVALID_NAME)
        val weight = exercise.workingWeight
        if (weight != null && !InputBounds.isValidWeight(weight)) return workoutFailure(WorkoutError.INVALID_WEIGHT)
        exercise.restSeconds?.let { if (!RestTime.isValid(it)) return workoutFailure(WorkoutError.INVALID_REST) }
        if (muscles != null && !MuscleTargets.hasMainMuscle(muscles, ExerciseCategory.from(exercise.category))) {
            return workoutFailure(WorkoutError.NO_MUSCLE)
        }
        val sameName = repository.findExerciseByName(name)
        if (sameName != null && sameName.id != exercise.id) return workoutFailure(WorkoutError.DUPLICATE_NAME)
        repository.updateExercise(exercise.copy(name = name))
        if (muscles != null) repository.setExerciseMuscles(exercise.id, muscles)
        return Result.success(Unit)
    }
}