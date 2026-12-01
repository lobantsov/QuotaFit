package com.quotafit.app.ui.viewmodels.workout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.R
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.PlannedExercise
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.StartWorkoutSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlanItem(
    val exerciseId: Long,
    val name: String,
    val category: ExerciseCategory,
    val plannedSets: Int = WorkoutLimits.DEFAULT_SETS,
    val workingWeight: Double? = null
)

@HiltViewModel
class NewWorkoutViewModel @Inject constructor(
    private val repository: WorkoutRepository,
    private val startWorkout: StartWorkoutSessionUseCase
) : ViewModel() {
    var name by mutableStateOf("")
    var items by mutableStateOf<List<PlanItem>>(emptyList())
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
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
            } catch (_: Exception) { error = R.string.storage_error }
        }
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

    fun start(onStarted: (Long) -> Unit) {
        if (!canStart) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                startWorkout(name, items.map { PlannedExercise(it.exerciseId, it.plannedSets) })
                    .onSuccess(onStarted)
                    .onFailure { error = it.workoutMessageRes() }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error
            } finally { busy = false }
        }
    }
}
