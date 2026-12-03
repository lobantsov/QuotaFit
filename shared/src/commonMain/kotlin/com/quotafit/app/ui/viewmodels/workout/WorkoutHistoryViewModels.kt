package com.quotafit.app.ui.viewmodels.workout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.domain.model.isFinished
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.ui.selection.MultiSelection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.quotafit.app.domain.stats.ExerciseStats
import com.quotafit.app.domain.stats.MuscleGroupStats
import com.quotafit.app.domain.stats.MuscleProgress
import com.quotafit.app.domain.stats.ProgressPeriod
import com.quotafit.app.domain.stats.ProgressPoint
import com.quotafit.app.utils.DateUtils
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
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
                    if (session.isFinished) repository.deleteSession(session)
                }
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { /* the list keeps showing what is still stored */ }
        }
    }
}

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
                if (session != null && session.isFinished) repository.deleteSession(session)
                onDeleted()
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { /* the workout stays and the screen stays open */ }
        }
    }
}

enum class ProgressMetric { WEIGHT, VOLUME, REPS }

/** Progress of one exercise across all finished workouts; the chart shows the chosen [period]. */
class ExerciseProgressViewModel(
    repository: WorkoutRepository,
    savedStateHandle: SavedStateHandle,
    private val clock: Clock,
    private val zone: TimeZone = TimeZone.currentSystemDefault()
) : ViewModel() {
    private val exerciseId: Long = savedStateHandle["exerciseId"] ?: -1L
    private val _metric = MutableStateFlow(ProgressMetric.WEIGHT)
    val metric: StateFlow<ProgressMetric> = _metric.asStateFlow()
    private val _period = MutableStateFlow(ProgressPeriod.QUARTER)
    val period: StateFlow<ProgressPeriod> = _period.asStateFlow()

    val stats: StateFlow<ExerciseStats?> = repository.getFinishedSetRecords()
        .map { sets -> WorkoutStatistics.exercises(sets.filter { it.exerciseId == exerciseId }).firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * One point per training day in the period, oldest first: the heaviest weight, or the day's volume or
     * reps. A gap of more than [MuscleProgress.GAP_DAYS] days is drawn dashed, as on the group chart.
     */
    val chartPoints: StateFlow<List<ProgressPoint>> = combine(stats, _metric, _period) { stats, metric, period ->
        val from = DateUtils.today(clock, zone).minus(period.days, DateTimeUnit.DAY)
        val days = stats?.points.orEmpty().groupBy { DateUtils.toLocalDate(it.date, zone) }.filterKeys { it >= from }
            .map { (date, points) ->
                date to when (metric) {
                    ProgressMetric.WEIGHT -> points.maxOf { it.maxWeight }
                    ProgressMetric.VOLUME -> points.sumOf { it.volume }
                    ProgressMetric.REPS -> points.sumOf { it.reps }.toDouble()
                }
            }.sortedBy { it.first }
        days.mapIndexed { i, (date, value) ->
            ProgressPoint(date, value, i > 0 && days[i - 1].first.daysUntil(date) > MuscleProgress.GAP_DAYS)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun selectPeriod(value: ProgressPeriod) {
        _period.value = value
    }

    fun selectMetric(metric: ProgressMetric) {
        _metric.value = metric
    }
}
