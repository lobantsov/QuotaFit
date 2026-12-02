package com.quotafit.app.ui.viewmodels.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.FinishWorkoutSessionUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ActiveWorkoutSummary(
    val sessionId: Long,
    val name: String,
    val startTime: Long,
    val doneSets: Int,
    val plannedSets: Int
)

/** The running workout, shown wherever a new one could be started, so it is never lost. */
class WorkoutDashboardViewModel(
    repository: WorkoutRepository,
    private val finishWorkout: FinishWorkoutSessionUseCase
) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val active: StateFlow<ActiveWorkoutSummary?> = repository.getActiveSession().flatMapLatest { session ->
        if (session == null) flowOf(null)
        else repository.getSessionExercises(session.id).map { exercises ->
            ActiveWorkoutSummary(
                sessionId = session.id,
                name = session.name,
                startTime = session.startTime ?: 0L,
                doneSets = exercises.sumOf { minOf(it.sets.size, it.log.plannedSets) },
                plannedSets = exercises.sumOf { it.log.plannedSets }
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Finishes the running workout with the sets logged so far. */
    fun finishActive() {
        val running = active.value ?: return
        viewModelScope.launch {
            try { finishWorkout(running.sessionId) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { /* the card keeps showing the workout */ }
        }
    }
}
