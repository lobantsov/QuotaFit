package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.model.MuscleTargets
import com.quotafit.app.domain.model.RestTime
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutException
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.workoutimport.ImportPlan
import com.quotafit.app.domain.workoutimport.PlannedSet
import com.quotafit.app.domain.workoutimport.WorkoutImportLimits

/**
 * Saves a reviewed import as a new planned workout. Everything is checked again here with the same bounds
 * as manual input; then the workout, its new exercises and planned sets are written in one transaction.
 * Nothing that already exists is changed. Returns the new workout's id.
 */
class ImportWorkoutUseCase(
    private val repository: WorkoutRepository
) {
    suspend operator fun invoke(plan: ImportPlan): Result<Long> {
        val name = InputBounds.cleanName(plan.name)
        if (!InputBounds.isValidName(name)) return workoutFailure(WorkoutError.INVALID_NAME)
        if (plan.exercises.isEmpty() || plan.exercises.size > WorkoutImportLimits.MAX_EXERCISES) {
            return workoutFailure(WorkoutError.NO_EXERCISES)
        }
        val exercises = plan.exercises.map { exercise ->
            if (!WorkoutLimits.isValidSetCount(exercise.sets.size)) return workoutFailure(WorkoutError.INVALID_PLANNED_SETS)
            val rests = listOfNotNull(exercise.restSeconds, exercise.newExercise?.restSeconds) + exercise.sets.mapNotNull { it.restSeconds }
            if (rests.any { !RestTime.isValid(it) }) {
                return workoutFailure(WorkoutError.INVALID_REST)
            }
            val oneSided = when {
                exercise.existingId != null && exercise.newExercise == null ->
                    (repository.getExerciseById(exercise.existingId) ?: return workoutFailure(WorkoutError.EXERCISE_NOT_FOUND)).isUnilateral
                exercise.newExercise != null && exercise.existingId == null -> {
                    val new = exercise.newExercise
                    val newName = InputBounds.cleanName(new.name)
                    if (!InputBounds.isValidName(newName)) return workoutFailure(WorkoutError.INVALID_NAME)
                    if (!MuscleTargets.hasMainMuscle(new.muscles, new.category)) return workoutFailure(WorkoutError.NO_MUSCLE)
                    if (repository.findExerciseByName(newName) != null) return workoutFailure(WorkoutError.DUPLICATE_NAME)
                    new.oneSided
                }
                else -> return workoutFailure(WorkoutError.EXERCISE_NOT_FOUND)
            }
            val sets = exercise.sets.map { it.forSides(oneSided) }
            sets.firstNotNullOfOrNull { validateSet(it.weight, it.reps, it.weightRight, it.repsRight) }?.let { return workoutFailure(it) }
            exercise.copy(newExercise = exercise.newExercise?.let { it.copy(name = InputBounds.cleanName(it.name)) }, sets = sets)
        }
        return try {
            Result.success(repository.importWorkout(ImportPlan(name, exercises)))
        } catch (e: WorkoutException) {
            Result.failure(e)
        }
    }

    /** A one-sided set always has both sides (the right copies the left when missing); any other set has one. */
    private fun PlannedSet.forSides(oneSided: Boolean) =
        if (oneSided) copy(weightRight = weightRight ?: weight, repsRight = repsRight ?: reps)
        else copy(weightRight = null, repsRight = null)
}
