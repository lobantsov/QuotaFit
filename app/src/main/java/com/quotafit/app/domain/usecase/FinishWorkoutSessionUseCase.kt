package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.isInProgress
import com.quotafit.app.domain.model.workoutFailure
import com.quotafit.app.domain.repository.WorkoutRepository
import javax.inject.Inject
import kotlin.time.Clock

class FinishWorkoutSessionUseCase @Inject constructor(
    private val repository: WorkoutRepository,
    private val clock: Clock = Clock.System
) {
    suspend operator fun invoke(sessionId: Long, endTime: Long = clock.now().toEpochMilliseconds()): Result<Unit> {
        val session = repository.getSessionById(sessionId) ?: return workoutFailure(WorkoutError.SESSION_NOT_FOUND)
        if (!session.isInProgress) return workoutFailure(WorkoutError.SESSION_NOT_ACTIVE)
        if (endTime < session.startTime!!) return workoutFailure(WorkoutError.INVALID_TIME)
        repository.updateSession(session.copy(endTime = endTime))
        return Result.success(Unit)
    }
}
