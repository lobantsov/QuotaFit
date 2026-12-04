package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.model.MuscleTargets
import com.quotafit.app.domain.model.RestTime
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
        muscles: List<MuscleTarget> = emptyList(),
        restSeconds: Int? = null
    ): Result<Long> {
        val trimmed = InputBounds.cleanName(name)
        if (!InputBounds.isValidName(trimmed)) return workoutFailure(WorkoutError.INVALID_NAME)
        if (workingWeight != null && !InputBounds.isValidWeight(workingWeight)) return workoutFailure(WorkoutError.INVALID_WEIGHT)
        if (restSeconds != null && !RestTime.isValid(restSeconds)) return workoutFailure(WorkoutError.INVALID_REST)
        if (!MuscleTargets.hasMainMuscle(muscles, category)) return workoutFailure(WorkoutError.NO_MUSCLE)
        if (repository.findExerciseByName(trimmed) != null) return workoutFailure(WorkoutError.DUPLICATE_NAME)
        val id = repository.addExercise(
            ExerciseEntity(name = trimmed, category = category.name, equipment = equipment.name, workingWeight = workingWeight,
                isUnilateral = oneSided, role = role.name, isBodyweight = bodyweight, restSeconds = restSeconds)
        )
        repository.setExerciseMuscles(id, muscles)
        return Result.success(id)
    }
}
