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
import com.quotafit.app.domain.stats.ExerciseCatalog
import com.quotafit.app.domain.usecase.CreateExerciseUseCase
import com.quotafit.app.domain.usecase.UpdateExerciseUseCase
import com.quotafit.app.ui.selection.MultiSelection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The exercise catalog: every exercise by muscle group, with search, a group filter and the hidden ones
 * (used by past workouts, removed from the catalog). Exercises are created, edited, deleted and restored here.
 */
class ExerciseCatalogViewModel(
    private val repository: WorkoutRepository,
    private val createExercise: CreateExerciseUseCase,
    private val updateExercise: UpdateExerciseUseCase
) : ViewModel() {
    private val queryFlow = MutableStateFlow("")
    var query: String
        get() = queryFlow.value
        set(value) { queryFlow.value = value }

    private val _category = MutableStateFlow<ExerciseCategory?>(null)
    val category: StateFlow<ExerciseCategory?> = _category.asStateFlow()

    private val _showArchived = MutableStateFlow(false)
    val showArchived: StateFlow<Boolean> = _showArchived.asStateFlow()

    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<StringResource?>(null)
        private set
    /** Note after deleting, e.g. that used exercises were hidden instead. */
    var message by mutableStateOf<StringResource?>(null)
        private set

    /** Exercises (by id) selected for deletion. */
    val selection = MultiSelection<Long>()

    private val active = repository.getExercises().catch { error = Res.string.storage_error; emit(emptyList()) }
    private val archived = repository.getArchivedExercises().catch { emit(emptyList()) }

    val groups: StateFlow<List<Pair<ExerciseCategory, List<ExerciseEntity>>>> =
        combine(active, archived, queryFlow, _category, _showArchived) { list, hidden, query, category, showHidden ->
            ExerciseCatalog.group(if (showHidden) hidden else list, query, category)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Workouts that use each exercise, by exercise id. */
    val usage: StateFlow<Map<Long, Int>> = repository.getExerciseUsage().catch { emit(emptyMap()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Muscles of every exercise, by exercise id. */
    val muscles: StateFlow<Map<Long, List<MuscleTarget>>> = repository.getExerciseMuscles().catch { emit(emptyMap()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun selectCategory(category: ExerciseCategory?) {
        _category.value = category
    }

    fun toggleArchived() {
        selection.clear()
        _showArchived.value = !_showArchived.value
    }

    fun clearMessage() {
        message = null
        error = null
    }

    /**
     * Creates a new exercise when [existing] is null, otherwise saves the changes; [onDone] closes the form.
     * [muscles] null keeps an existing exercise's muscles.
     */
    fun save(existing: ExerciseEntity?, name: String, category: ExerciseCategory, equipment: Equipment,
        workingWeight: Double?, oneSided: Boolean, role: ExerciseRole? = null, bodyweight: Boolean? = null,
        muscles: List<MuscleTarget>? = null, restSeconds: Int? = null, onDone: () -> Unit) {
        run(onDone) {
            if (existing == null) createExercise(name, category, equipment, workingWeight, oneSided,
                role ?: ExerciseRole.MAIN, bodyweight ?: (equipment == Equipment.BODYWEIGHT), muscles.orEmpty(), restSeconds).map { }
            else updateExercise(existing.copy(name = name, category = category.name, equipment = equipment.name,
                workingWeight = workingWeight, isUnilateral = oneSided, role = role?.name ?: existing.role,
                isBodyweight = bodyweight ?: existing.isBodyweight, restSeconds = restSeconds), muscles)
        }
    }

    /** Puts a hidden exercise back into the catalog and the picker. */
    fun restore(exercise: ExerciseEntity, onDone: () -> Unit) {
        run(onDone) { repository.restoreExercise(exercise.id); Result.success(Unit) }
    }

    /** Deletes the selected exercises; ones that workouts use are hidden instead, so their history stays. */
    fun deleteSelected() {
        val ids = selection.selected.toList()
        selection.clear()
        if (ids.isEmpty()) return
        message = null
        viewModelScope.launch {
            try {
                var hidden = 0
                ids.forEach { id ->
                    val exercise = repository.getExerciseById(id) ?: return@forEach
                    if (!repository.deleteExercise(exercise)) hidden++
                }
                if (hidden > 0) message = Res.string.exercise_hidden_in_use
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error }
        }
    }

    private fun run(onDone: () -> Unit, action: suspend () -> Result<Unit>) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                action().onSuccess { onDone() }.onFailure { error = it.workoutMessageRes() }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = Res.string.storage_error
            } finally { busy = false }
        }
    }
}
