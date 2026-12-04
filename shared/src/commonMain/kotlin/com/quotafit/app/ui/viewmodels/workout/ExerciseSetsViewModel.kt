package com.quotafit.app.ui.viewmodels.workout

import com.quotafit.shared.resources.*
import org.jetbrains.compose.resources.StringResource

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.entity.PlannedSetEntity
import com.quotafit.app.data.local.entity.SetLogEntity
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.ChangePlannedSetsUseCase
import com.quotafit.app.domain.usecase.EditSetUseCase
import com.quotafit.app.domain.usecase.LogSetUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExerciseSetsState(
    val exerciseName: String,
    val sets: List<SetLogEntity>,
    val plannedSets: Int,
    val lastTime: SetLogEntity?,
    val workingWeight: Double? = null,
    /** One arm, leg or side at a time: each set has a left and a right part. */
    val oneSided: Boolean = false,
    val category: ExerciseCategory = ExerciseCategory.OTHER,
    /** Sets planned ahead with weight and reps (an imported plan); empty otherwise. */
    val plan: List<PlannedSetEntity> = emptyList(),
    /** Rest between sets in seconds: this workout's, else the exercise's; null when neither is set. */
    val restSeconds: Int? = null
) {
    val nextSetNumber get() = (sets.maxOfOrNull { it.setNumber } ?: 0) + 1

    fun plannedFor(setNumber: Int): PlannedSetEntity? = plan.firstOrNull { it.setNumber == setNumber }

    /** Rest after the latest set (after the first one before any is done): the plan's for that set, else [restSeconds]. */
    val restNow: Int? get() = plannedFor(maxOf(1, sets.maxOfOrNull { it.setNumber } ?: 0))?.restSeconds ?: restSeconds
}

class ExerciseSetsViewModel(
    private val repository: WorkoutRepository,
    private val logSetUseCase: LogSetUseCase,
    private val changePlannedSets: ChangePlannedSetsUseCase,
    private val editSet: EditSetUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val exerciseLogId: Long = savedStateHandle["exerciseLogId"] ?: -1L

    /** Problem with the set being corrected, shown in the edit dialog. */
    var editError by mutableStateOf<StringResource?>(null)
        private set

    fun clearEditError() {
        editError = null
    }

    /** Saves new weight and reps of a logged set; [onDone] runs only when it was saved. */
    fun updateSet(set: SetLogEntity, weightText: String, repsText: String, weightRightText: String? = null,
        repsRightText: String? = null, onDone: () -> Unit) {
        val parsedWeight = parseWeight(weightText)?.takeIf(InputBounds::isValidWeight)
        if (parsedWeight == null) { editError = Res.string.workout_error_weight; return }
        val parsedReps = repsText.trim().toIntOrNull()?.takeIf(InputBounds::isValidReps)
        if (parsedReps == null) { editError = Res.string.workout_error_reps; return }
        val weightRight = weightRightText?.let { parseWeight(it)?.takeIf(InputBounds::isValidWeight)
            ?: run { editError = Res.string.workout_error_weight; return } }
        val repsRight = repsRightText?.let { it.trim().toIntOrNull()?.takeIf(InputBounds::isValidReps)
            ?: run { editError = Res.string.workout_error_reps; return } }
        editError = null
        runEdit(onDone) { editSet.update(set, parsedWeight, parsedReps, weightRight, repsRight) }
    }

    /** Removes a logged set; later sets move up one number. */
    fun deleteSet(set: SetLogEntity, onDone: () -> Unit) {
        editError = null
        runEdit(onDone) { editSet.delete(set) }
    }

    private fun runEdit(onDone: () -> Unit, action: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            try {
                action().onSuccess { onDone() }.onFailure { editError = it.workoutMessageRes() }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { editError = Res.string.storage_error }
        }
    }

    /** Weight of the set (the left side of a one-sided set); the right side follows until it is changed. */
    var weight by mutableStateOf("")
    var reps by mutableStateOf("")
    /** Right side typed by the user; null while it still copies the left side. */
    private var weightRightOverride by mutableStateOf<String?>(null)
    private var repsRightOverride by mutableStateOf<String?>(null)
    var weightRight: String
        get() = weightRightOverride ?: weight
        set(value) { weightRightOverride = value }
    var repsRight: String
        get() = repsRightOverride ?: reps
        set(value) { repsRightOverride = value }
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<StringResource?>(null)
        private set
    /** Set number the fields were last filled for. */
    private var prefilledFor: Int? = null

    private val lastTime = flow {
        val exerciseId = repository.getExerciseLogById(exerciseLogId)?.exerciseId
        emit(exerciseId?.let { repository.getLastFinishedSet(it) })
    }

    val state: StateFlow<ExerciseSetsState?> = combine(
        repository.observeSessionExercise(exerciseLogId), lastTime
    ) { item, last ->
        item?.let {
            ExerciseSetsState(it.exercise.name, it.sortedSets, it.log.plannedSets, last, it.exercise.workingWeight,
                oneSided = it.exercise.isUnilateral, category = ExerciseCategory.from(it.exercise.category), plan = it.sortedPlan,
                restSeconds = it.log.restSeconds ?: it.exercise.restSeconds)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            state.collect { current ->
                if (current == null || current.nextSetNumber == prefilledFor) return@collect
                val first = prefilledFor == null
                prefilledFor = current.nextSetNumber
                val planned = current.plannedFor(current.nextSetNumber)
                if (planned != null) fillFrom(planned)
                else if (first) {
                    val suggestion = current.sets.lastOrNull()?.weight ?: current.workingWeight ?: current.lastTime?.weight
                    if (suggestion != null && weight.isEmpty()) weight = formatWeight(suggestion)
                    current.sets.lastOrNull()?.weightRight?.let { if (it != current.sets.last().weight) weightRight = formatWeight(it) }
                }
            }
        }
    }

    /** The next set starts from its planned values; a right side equal to the left keeps following it. */
    private fun fillFrom(planned: PlannedSetEntity) {
        weight = formatWeight(planned.weight)
        reps = planned.reps.toString()
        weightRightOverride = planned.weightRight?.takeIf { it != planned.weight }?.let(::formatWeight)
        repsRightOverride = planned.repsRight?.takeIf { it != planned.reps }?.toString()
    }

    val canLog get() = !busy && state.value != null && weight.isNotBlank() && reps.isNotBlank() &&
        (state.value?.oneSided != true || (weightRight.isNotBlank() && repsRight.isNotBlank()))

    fun logSet() {
        if (!canLog) return
        val parsedWeight = parseWeight(weight)
        if (parsedWeight == null) { error = Res.string.workout_error_weight; return }
        val parsedReps = reps.trim().toIntOrNull()
        if (parsedReps == null) { error = Res.string.workout_error_reps; return }
        val oneSided = state.value?.oneSided == true
        val parsedWeightRight = if (oneSided) parseWeight(weightRight) ?: run { error = Res.string.workout_error_weight; return } else null
        val parsedRepsRight = if (oneSided) repsRight.trim().toIntOrNull() ?: run { error = Res.string.workout_error_reps; return } else null
        busy = true
        error = null
        viewModelScope.launch {
            try {
                logSetUseCase(exerciseLogId, parsedWeight, parsedReps, parsedWeightRight, parsedRepsRight)
                    .onSuccess {
                        weight = formatWeight(parsedWeight)
                        repsRightOverride = null
                        reps = ""
                    }
                    .onFailure { error = it.workoutMessageRes() }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error
            } finally { busy = false }
        }
    }

    fun addPlannedSet() {
        val current = state.value ?: return
        setPlannedSets(current.plannedSets + 1)
    }

    /** The plan can shrink down to the sets already done, and never below one. */
    val canRemovePlannedSet: Boolean
        get() = state.value?.let { it.plannedSets > maxOf(WorkoutLimits.MIN_SETS, it.sets.size) } ?: false

    fun removePlannedSet() {
        if (!canRemovePlannedSet) return
        setPlannedSets(state.value!!.plannedSets - 1)
    }

    private fun setPlannedSets(count: Int) {
        viewModelScope.launch {
            try {
                changePlannedSets(exerciseLogId, count).onFailure { error = it.workoutMessageRes() }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error }
        }
    }
}
