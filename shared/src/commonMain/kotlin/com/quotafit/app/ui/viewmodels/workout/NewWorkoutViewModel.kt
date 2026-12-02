package com.quotafit.app.ui.viewmodels.workout

import com.quotafit.shared.resources.*
import org.jetbrains.compose.resources.StringResource

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.PlannedExercise
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.StartWorkoutSessionUseCase
import com.quotafit.app.domain.usecase.SaveWorkoutPlanUseCase
import com.quotafit.app.domain.usecase.StartSavedWorkoutUseCase
import com.quotafit.app.domain.model.SavedWorkout
import com.quotafit.app.ui.selection.MultiSelection
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class PlanItem(
    val exerciseId: Long,
    val name: String,
    val category: ExerciseCategory,
    val plannedSets: Int = WorkoutLimits.DEFAULT_SETS,
    val workingWeight: Double? = null
)

class NewWorkoutViewModel(
    private val repository: WorkoutRepository,
    private val startWorkout: StartWorkoutSessionUseCase,
    private val savePlan: SaveWorkoutPlanUseCase,
    private val startSavedWorkout: StartSavedWorkoutUseCase
) : ViewModel() {
    /** Templates and planned workouts the person can start instead of building a new plan. */
    val saved: StateFlow<List<SavedWorkout>> = repository.getSavedWorkouts()
        .catch { error = Res.string.storage_error; emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Saved workouts (by id) selected for deletion. */
    val savedSelection = MultiSelection<Long>()

    var name by mutableStateOf("")
    var items by mutableStateOf<List<PlanItem>>(emptyList())
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<StringResource?>(null)
        private set
    val canStart get() = !busy && name.isNotBlank() && items.isNotEmpty()

    fun addExercises(ids: List<Long>) {
        viewModelScope.launch {
            try {
                val added = ids.distinct().filter { id -> items.none { it.exerciseId == id } }
                    .mapNotNull { repository.getExerciseById(it) }
                    .map { PlanItem(it.id, it.name, ExerciseCategory.from(it.category), workingWeight = it.workingWeight) }
                items = items + added
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error }
        }
    }

    /** Moves an exercise of the plan from place [from] to place [to]. */
    fun move(from: Int, to: Int) {
        if (from !in items.indices || to !in items.indices || from == to) return
        items = items.toMutableList().apply { add(to, removeAt(from)) }
    }

    fun remove(exerciseId: Long) {
        items = items.filterNot { it.exerciseId == exerciseId }
    }

    fun changeSets(exerciseId: Long, delta: Int) {
        items = items.map {
            if (it.exerciseId != exerciseId) it
            else it.copy(plannedSets = (it.plannedSets + delta).coerceIn(WorkoutLimits.MIN_SETS, WorkoutLimits.MAX_SETS))
        }
    }

    private val plan get() = items.map { PlannedExercise(it.exerciseId, it.plannedSets) }

    fun start(onStarted: (Long) -> Unit) {
        if (!canStart) return
        run { startWorkout(name, plan).onSuccess(onStarted) }
    }

    /** Keeps the plan as a reusable template or as a workout planned for later, without starting it. */
    fun save(asTemplate: Boolean, onSaved: () -> Unit) {
        if (!canStart) return
        run { savePlan(name, plan, asTemplate).onSuccess { onSaved() } }
    }

    fun startSaved(sessionId: Long, onStarted: (Long) -> Unit) {
        if (busy) return
        run { startSavedWorkout(sessionId).onSuccess(onStarted) }
    }

    fun deleteSelectedSaved() {
        val ids = savedSelection.selected.toList()
        savedSelection.clear()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            try {
                for (id in ids) {
                    val session = repository.getSessionById(id) ?: continue
                    // Only plans that never started; a running or finished workout belongs to history.
                    if (session.startTime == null && session.endTime == null) repository.deleteSession(session)
                }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error }
        }
    }

    private fun run(action: suspend () -> Result<*>) {
        busy = true
        error = null
        viewModelScope.launch {
            try {
                action().onFailure { error = it.workoutMessageRes() }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error
            } finally { busy = false }
        }
    }
}
