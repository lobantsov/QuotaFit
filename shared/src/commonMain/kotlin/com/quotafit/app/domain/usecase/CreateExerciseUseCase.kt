package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.model.MuscleTargets
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository

/**
 * Adds an exercise to the catalog; names are unique regardless of letter case. [muscles] must name a main
 * muscle of the exercise's group (see [MuscleTargets.hasMainMuscle]).
 */
class CreateExerciseUseCase(
    private val repository: WorkoutRepository
) {
    suspend operator fun invoke(
        name: String,
        category: ExerciseCategory,
        equipment: Equipment,
        workingWeight: Double? = null,
        oneSided: Boolean = false,
        role: ExerciseRole = ExerciseRole.MAIN,
        bodyweight: Boolean = false,
        muscles: List<MuscleTarget> = emptyList()
    ): Result<Long> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return workoutFailure(WorkoutError.INVALID_NAME)
        if (workingWeight != null && (!workingWeight.isFinite() || workingWeight < 0)) {
            return workoutFailure(WorkoutError.INVALID_WEIGHT)
        }
        if (!MuscleTargets.hasMainMuscle(muscles, category)) return workoutFailure(WorkoutError.NO_MUSCLE)
        if (repository.findExerciseByName(trimmed) != null) return workoutFailure(WorkoutError.DUPLICATE_NAME)
        val id = repository.addExercise(
            ExerciseEntity(name = trimmed, category = category.name, equipment = equipment.name, workingWeight = workingWeight,
                isUnilateral = oneSided, role = role.name, isBodyweight = bodyweight)
        )
        repository.setExerciseMuscles(id, muscles)
        return Result.success(id)
    }
}
