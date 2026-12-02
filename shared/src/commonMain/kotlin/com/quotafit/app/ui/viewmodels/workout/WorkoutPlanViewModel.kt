package com.quotafit.app.ui.viewmodels.workout

import com.quotafit.shared.resources.*
import org.jetbrains.compose.resources.StringResource

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.entity.SetLogEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.AddExerciseToSessionUseCase
import com.quotafit.app.domain.usecase.FinishWorkoutSessionUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlanRow(
    val exerciseLogId: Long,
    val exerciseId: Long,
    val name: String,
    val doneSets: Int,
    val plannedSets: Int,
    val lastSet: SetLogEntity?,
    val workingWeight: Double? = null
) {
    val isComplete get() = doneSets >= plannedSets
}

class WorkoutPlanViewModel(
    private val repository: WorkoutRepository,
    private val addExercise: AddExerciseToSessionUseCase,
    private val finishWorkout: FinishWorkoutSessionUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val sessionId: Long = savedStateHandle["sessionId"] ?: -1L

    private val _session = MutableStateFlow<WorkoutSessionEntity?>(null)
    val session: StateFlow<WorkoutSessionEntity?> = _session.asStateFlow()

    val rows: StateFlow<List<PlanRow>> = repository.getSessionExercises(sessionId).map { list ->
        list.map {
            val sets = it.sortedSets
            PlanRow(it.log.id, it.exercise.id, it.exercise.name, sets.size, it.log.plannedSets, sets.lastOrNull(),
                it.exercise.workingWeight)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Done and planned sets over the whole workout. */
    val totals: StateFlow<Pair<Int, Int>> = rows.map { list ->
        list.sumOf { minOf(it.doneSets, it.plannedSets) } to list.sumOf { it.plannedSets }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0 to 0)

    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<StringResource?>(null)
        private set

    init {
        viewModelScope.launch {
            try {
                _session.value = repository.getSessionById(sessionId)
                if (_session.value == null) error = Res.string.workout_error_not_found
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error }
        }
    }

    val exerciseIds get() = rows.value.map { it.exerciseId }.toSet()

    fun addExercises(ids: List<Long>) {
        viewModelScope.launch {
            try {
                for (id in ids.distinct().filterNot { it in exerciseIds }) {
                    addExercise(sessionId, id).onFailure { error = it.workoutMessageRes() }
                }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error }
        }
    }

    /** Exercise rows (by exercise log id) selected for removal from this workout. */
    val selection = com.quotafit.app.ui.selection.MultiSelection<Long>()

    /** Removes the selected exercises from the workout together with their logged sets. */
    fun removeSelectedExercises() {
        val ids = selection.selected.toList()
        selection.clear()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            try {
                ids.forEach { repository.removeExerciseFromSession(it) }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error }
        }
    }

    /** Moves an exercise from place [from] to place [to] and keeps that order. */
    fun moveExercise(from: Int, to: Int) {
        val ids = rows.value.map { it.exerciseLogId }.toMutableList()
        if (from !in ids.indices || to !in ids.indices || from == to) return
        ids.add(to, ids.removeAt(from))
        viewModelScope.launch {
            try { repository.reorderSessionExercises(ids)
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error }
        }
    }

    fun finish(onFinished: () -> Unit) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                finishWorkout(sessionId).onSuccess { onFinished() }.onFailure { error = it.workoutMessageRes() }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error
            } finally { busy = false }
        }
    }
}
