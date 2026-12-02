package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.SetLogEntity
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository

/** Corrects or removes a set that is already logged. Weight 0 means a bodyweight set. */
class EditSetUseCase(
    private val repository: WorkoutRepository
) {
    /** For a one-sided set [weightRight] and [repsRight] are the right side; null keeps a normal set. */
    suspend fun update(set: SetLogEntity, weight: Double, reps: Int, weightRight: Double? = null,
        repsRight: Int? = null): Result<Unit> {
        validateSet(weight, reps, weightRight, repsRight)?.let { return workoutFailure(it) }
        repository.updateSet(set.copy(weight = weight, reps = reps, weightRight = weightRight, repsRight = repsRight))
        return Result.success(Unit)
    }

    suspend fun delete(set: SetLogEntity): Result<Unit> {
        repository.deleteSet(set)
        return Result.success(Unit)
    }
}
