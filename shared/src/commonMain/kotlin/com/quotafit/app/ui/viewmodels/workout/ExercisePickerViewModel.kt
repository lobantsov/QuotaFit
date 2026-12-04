package com.quotafit.app.ui.viewmodels.workout

import com.quotafit.shared.resources.*
import org.jetbrains.compose.resources.StringResource

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.CreateExerciseUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExercisePickerViewModel(
    private val repository: WorkoutRepository,
    private val createExerciseUseCase: CreateExerciseUseCase
) : ViewModel() {
    private val filter = MutableStateFlow<Pair<String, ExerciseCategory?>>("" to null)
    private var queryState by mutableStateOf("")
    private var categoryState by mutableStateOf<ExerciseCategory?>(null)

    var query: String
        get() = queryState
        set(value) { queryState = value; filter.value = value.trim() to categoryState }
    var category: ExerciseCategory?
        get() = categoryState
        set(value) { categoryState = value; filter.value = queryState.trim() to value }
    var selected by mutableStateOf<Set<Long>>(emptySet())
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<StringResource?>(null)
        private set

    val exercises: StateFlow<List<ExerciseEntity>> = combine(
        repository.getExercises(),
        filter
    ) { all, (text, group) ->
        all.filter {
            (text.isEmpty() || it.name.contains(text, ignoreCase = true)) &&
                (group == null || ExerciseCategory.from(it.category) == group)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun toggle(id: Long) {
        selected = if (id in selected) selected - id else selected + id
    }

    fun clearSelection() {
        selected = emptySet()
        query = ""
        category = null
    }

    fun clearError() { error = null }

    /** Catalog items picked for deletion; separate from the picks being added to a workout. */
    val deleteSelection = com.quotafit.app.ui.selection.MultiSelection<Long>()

    /** Deletes the selected exercises; ones already used in workouts stay and are reported. */
    fun deleteSelectedExercises() {
        if (busy) return
        val ids = deleteSelection.selected.toList()
        deleteSelection.clear()
        if (ids.isEmpty()) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                var kept = 0
                ids.forEach { id ->
                    val exercise = repository.getExerciseById(id) ?: return@forEach
                    if (repository.deleteExercise(exercise)) selected = selected - id else kept++
                }
                if (kept > 0) error = Res.string.selection_exercises_in_use
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error
            } finally { busy = false }
        }
    }

    fun createExercise(name: String, category: ExerciseCategory, equipment: Equipment, workingWeight: Double? = null,
        oneSided: Boolean = false, role: ExerciseRole = ExerciseRole.MAIN, bodyweight: Boolean = false,
        muscles: List<MuscleTarget> = emptyList(), restSeconds: Int? = null, onCreated: () -> Unit) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                createExerciseUseCase(name, category, equipment, workingWeight, oneSided, role, bodyweight, muscles, restSeconds)
                    .onSuccess { id -> selected = selected + id; onCreated() }
                    .onFailure { error = it.workoutMessageRes() }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error
            } finally { busy = false }
        }
    }
}
