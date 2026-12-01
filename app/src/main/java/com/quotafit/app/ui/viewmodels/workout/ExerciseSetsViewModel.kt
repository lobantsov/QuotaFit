package com.quotafit.app.ui.viewmodels.workout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.R
import com.quotafit.app.data.local.entity.SetLogEntity
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.ChangePlannedSetsUseCase
import com.quotafit.app.domain.usecase.LogSetUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExerciseSetsState(
    val exerciseName: String,
    val sets: List<SetLogEntity>,
    val plannedSets: Int,
    val lastTime: SetLogEntity?,
    val workingWeight: Double? = null
) {
    val nextSetNumber get() = (sets.maxOfOrNull { it.setNumber } ?: 0) + 1
}

@HiltViewModel
class ExerciseSetsViewModel @Inject constructor(
    private val repository: WorkoutRepository,
    private val logSetUseCase: LogSetUseCase,
    private val changePlannedSets: ChangePlannedSetsUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val exerciseLogId: Long = savedStateHandle["exerciseLogId"] ?: -1L

    var weight by mutableStateOf("")
    var reps by mutableStateOf("")
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set
    private var weightPrefilled = false

    private val lastTime = flow {
        val exerciseId = repository.getExerciseLogById(exerciseLogId)?.exerciseId
        emit(exerciseId?.let { repository.getLastFinishedSet(it) })
    }

    val state: StateFlow<ExerciseSetsState?> = combine(
        repository.observeSessionExercise(exerciseLogId), lastTime
    ) { item, last ->
        item?.let { ExerciseSetsState(it.exercise.name, it.sortedSets, it.log.plannedSets, last, it.exercise.workingWeight) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            state.collect { current ->
                if (current != null && !weightPrefilled) {
                    weightPrefilled = true
                    val suggestion = current.sets.lastOrNull()?.weight ?: current.workingWeight ?: current.lastTime?.weight
                    if (suggestion != null && weight.isEmpty()) weight = formatWeight(suggestion)
                }
            }
        }
    }

    val canLog get() = !busy && state.value != null && weight.isNotBlank() && reps.isNotBlank()

    fun logSet() {
        if (!canLog) return
        val parsedWeight = parseWeight(weight)
        if (parsedWeight == null) { error = R.string.workout_error_weight; return }
        val parsedReps = reps.trim().toIntOrNull()
        if (parsedReps == null) { error = R.string.workout_error_reps; return }
        busy = true
        error = null
        viewModelScope.launch {
            try {
                logSetUseCase(exerciseLogId, parsedWeight, parsedReps)
                    .onSuccess { weight = formatWeight(parsedWeight); reps = "" }
                    .onFailure { error = it.workoutMessageRes() }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error
            } finally { busy = false }
        }
    }

    fun addPlannedSet() {
        val current = state.value ?: return
        viewModelScope.launch {
            try {
                changePlannedSets(exerciseLogId, current.plannedSets + 1).onFailure { error = it.workoutMessageRes() }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error }
        }
    }
}
