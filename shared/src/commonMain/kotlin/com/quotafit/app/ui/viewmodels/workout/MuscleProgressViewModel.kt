package com.quotafit.app.ui.viewmodels.workout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.data.repository.WeightRepository
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.stats.BodyWeight
import com.quotafit.app.domain.stats.GroupProgress
import com.quotafit.app.domain.stats.MuscleProgress
import com.quotafit.app.domain.stats.ProgressPeriod
import com.quotafit.app.domain.stats.StrengthSet
import com.quotafit.app.utils.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

/** Whether the chart compares muscle groups or single muscles. */
enum class ProgressScope { GROUPS, MUSCLES }

/**
 * What the progress section shows: chosen groups in chip order and their progress, and the same for
 * single muscles ([muscles] are the chips: muscles of exercises that have finished sets).
 */
data class MuscleProgressState(
    val selected: List<ExerciseCategory>,
    val period: ProgressPeriod,
    val groups: Map<ExerciseCategory, GroupProgress>,
    val scope: ProgressScope = ProgressScope.GROUPS,
    val muscles: List<Muscle> = emptyList(),
    val selectedMuscles: List<Muscle> = emptyList(),
    val muscleProgress: Map<Muscle, GroupProgress> = emptyMap()
)

/**
 * Strength progress of muscle groups. One or more groups can be chosen (never none); the screen
 * opens on the group passed as `category` or on the one trained last.
 */
class MuscleProgressViewModel(
    repository: WorkoutRepository,
    weights: WeightRepository,
    private val clock: Clock,
    savedStateHandle: SavedStateHandle,
    private val zone: TimeZone = TimeZone.currentSystemDefault()
) : ViewModel() {
    private val requested = ExerciseCategory.entries.firstOrNull { it.name == savedStateHandle.get<String>("category") }
        ?.takeIf { it in GROUPS }
    /** Null until a chip is tapped: then the screen follows the requested or the last trained group. */
    private val chosen = MutableStateFlow<Set<ExerciseCategory>?>(null)
    private val period = MutableStateFlow(ProgressPeriod.QUARTER)
    private val scope = MutableStateFlow(ProgressScope.GROUPS)
    /** Null until a muscle chip is tapped: then the main muscle trained last is shown. */
    private val chosenMuscles = MutableStateFlow<Set<Muscle>?>(null)

    private val sets = repository.getFinishedSetRecords()
    private val bodyWeights = weights.history()
    private val view = combine(chosen, period, scope, chosenMuscles) { chosen, period, scope, muscles ->
        View(chosen, period, scope, muscles)
    }

    /** Stored data turned into sets once; chip and period taps only reuse it. */
    private val data = combine(sets, bodyWeights, repository.getExerciseMuscles()) { records, logs, targets ->
        Data(records, MuscleProgress.fromRecords(records, zone),
            logs.map { BodyWeight(DateUtils.toLocalDate(it.timestamp, zone), it.weightKg) }, targets)
    }

    val state: StateFlow<MuscleProgressState> = combine(data, view) { (records, strength, body, targets), view ->
        val today = DateUtils.today(clock, zone)
        val progress = { sets: List<StrengthSet> -> MuscleProgress.group(sets, body, today, view.period) }
        val groups = selection(view.groups, records)
        if (view.scope == ProgressScope.GROUPS) {
            val categoryOf = records.associate { it.exerciseId to it.category }
            MuscleProgressState(groups, view.period, groups.associateWith { group ->
                progress(strength.filter { categoryOf[it.exerciseId] == group.name })
            })
        } else {
            val trained = strength.mapTo(HashSet()) { it.exerciseId }
            val muscles = targets.filterKeys { it in trained }.values.flatten().map { it.muscle }.distinct().sorted()
            val selected = muscles.filter { it in (view.muscles ?: setOfNotNull(lastMainMuscle(records, targets))) }
                .ifEmpty { muscles.take(1) }
            MuscleProgressState(groups, view.period, emptyMap(), ProgressScope.MUSCLES, muscles, selected,
                selected.associateWith { progress(MuscleProgress.forMuscle(strength, targets, it)) })
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MuscleProgressState(listOf(requested ?: GROUPS.first()),
        ProgressPeriod.QUARTER, emptyMap()))

    /** Adds or removes a group; the last chosen one stays. */
    fun toggle(group: ExerciseCategory) {
        val current = state.value.selected.toSet()
        chosen.value = when {
            group !in current -> current + group
            current.size > 1 -> current - group
            else -> current
        }
    }

    /** Shows [group] alone, e.g. after a tap on its row in the statistics. */
    fun show(group: ExerciseCategory) {
        if (group !in GROUPS) return
        chosen.value = setOf(group)
        scope.value = ProgressScope.GROUPS
    }

    fun selectPeriod(value: ProgressPeriod) {
        period.value = value
    }

    fun selectScope(value: ProgressScope) {
        scope.value = value
    }

    /** Adds or removes a muscle; the last chosen one stays. */
    fun toggleMuscle(muscle: Muscle) {
        val current = state.value.selectedMuscles.toSet()
        chosenMuscles.value = when {
            muscle !in current -> current + muscle
            current.size > 1 -> current - muscle
            else -> current
        }
    }

    /** First main muscle of the exercise trained last. */
    private fun lastMainMuscle(records: List<WorkoutSetRecord>, targets: Map<Long, List<MuscleTarget>>) =
        records.filter { targets[it.exerciseId].orEmpty().isNotEmpty() }.maxByOrNull { it.startTime }
            ?.let { last -> targets.getValue(last.exerciseId).firstOrNull { it.involvement == Involvement.PRIMARY }?.muscle }

    private data class Data(val records: List<WorkoutSetRecord>, val strength: List<StrengthSet>,
        val body: List<BodyWeight>, val targets: Map<Long, List<MuscleTarget>>)

    private class View(val groups: Set<ExerciseCategory>?, val period: ProgressPeriod, val scope: ProgressScope,
        val muscles: Set<Muscle>?)

    private fun selection(chosen: Set<ExerciseCategory>?, records: List<WorkoutSetRecord>) =
        if (chosen != null) GROUPS.filter { it in chosen }
        else listOf(requested
            ?: records.filter { ExerciseCategory.from(it.category) in GROUPS }.maxByOrNull { it.startTime }
                ?.let { ExerciseCategory.from(it.category) }
            ?: GROUPS.first())

    companion object {
        /** Groups on the progress screen, in chip order. */
        val GROUPS = listOf(ExerciseCategory.CHEST, ExerciseCategory.BACK, ExerciseCategory.LEGS,
            ExerciseCategory.SHOULDERS, ExerciseCategory.ARMS)
    }
}
