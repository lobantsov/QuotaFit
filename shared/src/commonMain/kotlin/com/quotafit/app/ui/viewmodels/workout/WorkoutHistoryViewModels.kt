package com.quotafit.app.ui.viewmodels.workout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.ui.selection.MultiSelection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.quotafit.app.domain.stats.ExerciseStats
import com.quotafit.app.domain.stats.MuscleGroupStats
import com.quotafit.app.domain.stats.SessionExercise
import com.quotafit.app.domain.stats.StatsPeriod
import com.quotafit.app.domain.stats.WorkoutHistoryItem
import com.quotafit.app.domain.stats.WorkoutStatistics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock

/** Workout history and statistics by exercise and muscle group for the chosen period. */
class WorkoutHistoryViewModel(
    private val repository: WorkoutRepository,
    private val clock: Clock
) : ViewModel() {
    private val records = repository.getFinishedSetRecords()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Exercises with sets of one finished workout, e.g. to copy it as text. */
    fun exercisesOf(sessionId: Long): List<SessionExercise> =
        WorkoutStatistics.sessionExercises(sessionId, records.value)
    private val _period = MutableStateFlow(StatsPeriod.ALL)
    val period: StateFlow<StatsPeriod> = _period.asStateFlow()

    val history: StateFlow<List<WorkoutHistoryItem>> =
        combine(repository.getFinishedSessions(), records) { sessions, sets -> WorkoutStatistics.history(sessions, sets) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val periodRecords = combine(records, _period) { sets, period ->
        WorkoutStatistics.since(sets, period.startFrom(clock.now().toEpochMilliseconds()))
    }

    val exercises: StateFlow<List<ExerciseStats>> = periodRecords.map { WorkoutStatistics.exercises(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val muscleGroups: StateFlow<List<MuscleGroupStats>> = periodRecords.map { WorkoutStatistics.muscleGroups(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun selectPeriod(period: StatsPeriod) {
        _period.value = period
    }

    /** Finished workouts (by id) selected for deletion. */
    val selection = MultiSelection<Long>()

    /** Deletes the selected finished workouts with their sets; running and planned ones are left alone. */
    fun deleteSelected() {
        val ids = selection.selected.toList()
        selection.clear()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            try {
                for (id in ids) {
                    val session = repository.getSessionById(id) ?: continue
                    if (session.isFinished()) repository.deleteSession(session)
                }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { /* the list keeps showing what is still stored */ }
        }
    }
}

private fun WorkoutSessionEntity.isFinished() = !isTemplate && startTime != null && endTime != null

data class WorkoutSessionHistory(val workout: WorkoutHistoryItem, val exercises: List<SessionExercise>)

/** One finished workout, read only. */
class WorkoutSessionHistoryViewModel(
    private val repository: WorkoutRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val sessionId: Long = savedStateHandle["sessionId"] ?: -1L

    val state: StateFlow<WorkoutSessionHistory?> =
        combine(repository.getFinishedSessions(), repository.getFinishedSetRecords()) { sessions, sets ->
            val session = sessions.firstOrNull { it.id == sessionId } ?: return@combine null
            WorkoutSessionHistory(WorkoutStatistics.history(listOf(session), sets).single(),
                WorkoutStatistics.sessionExercises(sessionId, sets))
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Deletes this finished workout with its sets, then calls [onDeleted]. */
    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            try {
                val session = repository.getSessionById(sessionId)
                if (session != null && session.isFinished()) repository.deleteSession(session)
                onDeleted()
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { /* the workout stays and the screen stays open */ }
        }
    }
}

enum class ProgressMetric { WEIGHT, VOLUME, REPS }

/** Progress of one exercise across all finished workouts. */
class ExerciseProgressViewModel(
    repository: WorkoutRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val exerciseId: Long = savedStateHandle["exerciseId"] ?: -1L
    private val _metric = MutableStateFlow(ProgressMetric.WEIGHT)
    val metric: StateFlow<ProgressMetric> = _metric.asStateFlow()

    val stats: StateFlow<ExerciseStats?> = repository.getFinishedSetRecords()
        .map { sets -> WorkoutStatistics.exercises(sets.filter { it.exerciseId == exerciseId }).firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Values for the chart, oldest workout first. */
    val chartValues: StateFlow<List<Double>> = combine(stats, _metric) { stats, metric ->
        stats?.points.orEmpty().map { point ->
            when (metric) {
                ProgressMetric.WEIGHT -> point.maxWeight
                ProgressMetric.VOLUME -> point.volume
                ProgressMetric.REPS -> point.reps.toDouble()
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun selectMetric(metric: ProgressMetric) {
        _metric.value = metric
    }
}
