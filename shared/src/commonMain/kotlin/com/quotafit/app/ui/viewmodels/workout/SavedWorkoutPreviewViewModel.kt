package com.quotafit.app.ui.viewmodels.workout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.entity.PlannedSetEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.RestTime
import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.EditSavedWorkoutUseCase
import com.quotafit.app.domain.usecase.StartSavedWorkoutUseCase
import com.quotafit.shared.resources.Res
import com.quotafit.shared.resources.storage_error
import com.quotafit.shared.resources.workout_error_reps
import com.quotafit.shared.resources.workout_error_rest
import com.quotafit.shared.resources.workout_error_weight
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

/** One exercise of a saved workout as the preview shows it; [sets] is empty when only a set count is planned. */
data class PreviewExercise(
    val name: String,
    val category: ExerciseCategory,
    val plannedSets: Int,
    val workingWeight: Double?,
    val oneSided: Boolean,
    val sets: List<PlannedSetEntity>,
    /** Rest between sets in seconds; null when none is set. */
    val restSeconds: Int? = null,
    val logId: Long = 0,
    val exerciseId: Long = 0
)

data class SavedWorkoutPreview(val name: String, val isTemplate: Boolean, val exercises: List<PreviewExercise>) {
    val setCount: Int get() = exercises.sumOf { it.plannedSets }
}

/**
 * A template or planned workout before it starts: shown, edited in place (name, exercises, order, sets,
 * rest) or deleted; it only starts with [start].
 */
class SavedWorkoutPreviewViewModel(
    private val repository: WorkoutRepository,
    private val startSavedWorkout: StartSavedWorkoutUseCase,
    private val edit: EditSavedWorkoutUseCase,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val sessionId: Long = savedStateHandle["sessionId"] ?: -1L
    private val session = MutableStateFlow<WorkoutSessionEntity?>(null)

    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<StringResource?>(null)
        private set
    /** Problem with a planned set being changed, shown in its dialog. */
    var editError by mutableStateOf<StringResource?>(null)
        private set

    init {
        viewModelScope.launch {
            try { session.value = repository.getSessionById(sessionId)
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error }
        }
    }

    val preview: StateFlow<SavedWorkoutPreview?> = combine(session, repository.getSessionExercises(sessionId)) { session, exercises ->
        session?.let {
            SavedWorkoutPreview(it.name, it.isTemplate, exercises.map { item ->
                PreviewExercise(item.exercise.name, ExerciseCategory.from(item.exercise.category), item.log.plannedSets,
                    item.exercise.workingWeight, item.exercise.isUnilateral, item.sortedPlan,
                    item.log.restSeconds ?: item.exercise.restSeconds, item.log.id, item.exercise.id)
            })
        }
    }.catch { error = Res.string.storage_error; emit(null) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Another workout is running, so this one cannot start yet. */
    val running: StateFlow<Boolean> = repository.getActiveSession().map { it != null }
        .catch { emit(false) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val exerciseIds: Set<Long> get() = preview.value?.exercises.orEmpty().map { it.exerciseId }.toSet()

    fun start(onStarted: (Long) -> Unit) = launchEdit { startSavedWorkout(sessionId).onSuccess(onStarted) }

    fun rename(name: String, onDone: () -> Unit) = launchEdit {
        edit.rename(sessionId, name).onSuccess {
            session.value = session.value?.copy(name = InputBounds.cleanName(name))
            onDone()
        }
    }

    fun delete(onDeleted: () -> Unit) = launchEdit { edit.delete(sessionId).onSuccess { onDeleted() } }

    fun addExercises(ids: List<Long>) = launchEdit { edit.addExercises(sessionId, ids.filterNot { it in exerciseIds }) }

    fun removeExercise(exerciseLogId: Long) = launchEdit { edit.removeExercise(exerciseLogId) }

    /** Moves an exercise from place [from] to place [to]. */
    fun moveExercise(from: Int, to: Int) {
        val ids = preview.value?.exercises.orEmpty().map { it.logId }.toMutableList()
        if (from !in ids.indices || to !in ids.indices || from == to) return
        ids.add(to, ids.removeAt(from))
        launchEdit { edit.reorder(sessionId, ids) }
    }

    fun changeSets(exerciseLogId: Long, delta: Int) {
        val exercise = preview.value?.exercises?.firstOrNull { it.logId == exerciseLogId } ?: return
        launchEdit { edit.changeSets(exerciseLogId, exercise.plannedSets + delta) }
    }

    /** Rest typed as "90" or "1:30", empty for none; false when it is not a valid time. */
    fun setRest(exerciseLogId: Long, text: String): Boolean {
        val rest = if (text.isBlank()) null else RestTime.parse(text) ?: return false
        launchEdit { edit.setRest(exerciseLogId, rest) }
        return true
    }

    fun clearEditError() { editError = null }

    /** Saves a planned set's typed values; a wrong value is shown in [editError] and [onDone] is not called. */
    fun updatePlannedSet(set: PlannedSetEntity, weight: String, reps: String, weightRight: String?, repsRight: String?,
        rest: String?, onDone: () -> Unit) {
        val left = parseWeight(weight) ?: run { editError = Res.string.workout_error_weight; return }
        val leftReps = reps.trim().toIntOrNull() ?: run { editError = Res.string.workout_error_reps; return }
        val right = weightRight?.let { parseWeight(it) ?: run { editError = Res.string.workout_error_weight; return } }
        val rightReps = repsRight?.let { it.trim().toIntOrNull() ?: run { editError = Res.string.workout_error_reps; return } }
        val restSeconds = if (rest.isNullOrBlank()) null else RestTime.parse(rest) ?: run { editError = Res.string.workout_error_rest; return }
        editError = null
        launchEdit {
            edit.updatePlannedSet(set, left, leftReps, right, rightReps, restSeconds)
                .onSuccess { onDone() }
                .onFailure { editError = it.workoutMessageRes() }
        }
    }

    fun addPlannedSet(exerciseLogId: Long) = launchEdit { edit.addPlannedSet(exerciseLogId) }

    fun deletePlannedSet(set: PlannedSetEntity) = launchEdit { edit.deletePlannedSet(set) }

    private fun launchEdit(action: suspend () -> Result<*>) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                action().onFailure { if (editError == null) error = it.workoutMessageRes() }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error
            } finally { busy = false }
        }
    }
}
