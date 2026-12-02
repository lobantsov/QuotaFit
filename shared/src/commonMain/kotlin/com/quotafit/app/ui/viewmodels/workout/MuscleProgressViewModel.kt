package com.quotafit.app.ui.viewmodels.workout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.data.repository.WeightRepository
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.stats.BodyWeight
import com.quotafit.app.domain.stats.GroupProgress
import com.quotafit.app.domain.stats.MuscleProgress
import com.quotafit.app.domain.stats.ProgressPeriod
import com.quotafit.app.utils.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

/** What the muscle-group progress screen shows: chosen groups in chip order and their progress. */
data class MuscleProgressState(
    val selected: List<ExerciseCategory>,
    val period: ProgressPeriod,
    val groups: Map<ExerciseCategory, GroupProgress>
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

    private val sets = repository.getFinishedSetRecords()
    private val bodyWeights = weights.history()

    val state: StateFlow<MuscleProgressState> = combine(sets, bodyWeights, chosen, period) { records, logs, chosen, period ->
        val selected = selection(chosen, records)
        val strength = MuscleProgress.fromRecords(records, zone)
        val categoryOf = records.associate { it.exerciseId to it.category }
        val body = logs.map { BodyWeight(DateUtils.toLocalDate(it.timestamp, zone), it.weightKg) }
        val today = DateUtils.today(clock, zone)
        MuscleProgressState(selected, period, selected.associateWith { group ->
            MuscleProgress.group(strength.filter { categoryOf[it.exerciseId] == group.name }, body, today, period)
        })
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
        if (group in GROUPS) chosen.value = setOf(group)
    }

    fun selectPeriod(value: ProgressPeriod) {
        period.value = value
    }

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
