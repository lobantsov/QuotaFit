package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository
import javax.inject.Inject

/** Adds an exercise to the catalog; names are unique regardless of letter case. */
class CreateExerciseUseCase @Inject constructor(
    private val repository: WorkoutRepository
) {
    suspend operator fun invoke(
        name: String,
        category: ExerciseCategory,
        equipment: Equipment,
        workingWeight: Double? = null
    ): Result<Long> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return workoutFailure(WorkoutError.INVALID_NAME)
        if (workingWeight != null && (!workingWeight.isFinite() || workingWeight < 0)) {
            return workoutFailure(WorkoutError.INVALID_WEIGHT)
        }
        if (repository.findExerciseByName(trimmed) != null) return workoutFailure(WorkoutError.DUPLICATE_NAME)
        return Result.success(repository.addExercise(
            ExerciseEntity(name = trimmed, category = category.name, equipment = equipment.name, workingWeight = workingWeight)
        ))
    }
}
