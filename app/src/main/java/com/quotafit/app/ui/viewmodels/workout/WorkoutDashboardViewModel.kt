package com.quotafit.app.ui.viewmodels.workout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.domain.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class ActiveWorkoutSummary(
    val sessionId: Long,
    val name: String,
    val startTime: Long,
    val doneSets: Int,
    val plannedSets: Int
)

@HiltViewModel
class WorkoutDashboardViewModel @Inject constructor(
    repository: WorkoutRepository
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
}
