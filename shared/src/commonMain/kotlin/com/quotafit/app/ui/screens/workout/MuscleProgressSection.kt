package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.stats.ExerciseProgress
import com.quotafit.app.domain.stats.GroupProgress
import com.quotafit.app.domain.stats.ProgressPeriod
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.format.DateFormatting
import com.quotafit.app.ui.theme.*
import com.quotafit.app.ui.viewmodels.workout.MuscleProgressState
import com.quotafit.app.ui.viewmodels.workout.MuscleProgressViewModel
import com.quotafit.app.ui.viewmodels.workout.formatWeight
import com.quotafit.app.ui.viewmodels.workout.labelRes
import com.quotafit.app.utils.ProgressFormat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format.char
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToLong

/** Color of a muscle group on progress charts. */
fun ExerciseCategory.progressColor(): Color = when (this) {
    ExerciseCategory.CHEST -> MuscleChest
    ExerciseCategory.BACK -> MuscleBack
    ExerciseCategory.LEGS -> MuscleLegs
    ExerciseCategory.SHOULDERS -> MuscleShoulders
    ExerciseCategory.ARMS -> MuscleArms
    else -> Color.Gray
}

/** Point shape of a muscle group on progress charts. */
fun ExerciseCategory.markerShape(): MarkerShape = when (this) {
    ExerciseCategory.BACK -> MarkerShape.SQUARE
    ExerciseCategory.LEGS -> MarkerShape.TRIANGLE
    ExerciseCategory.SHOULDERS -> MarkerShape.DIAMOND
    ExerciseCategory.ARMS -> MarkerShape.RING
    else -> MarkerShape.CIRCLE
}

fun ExerciseRole.labelRes(): StringResource = when (this) {
    ExerciseRole.MAIN -> Res.string.exercise_role_main
    ExerciseRole.ACCESSORY -> Res.string.exercise_role_accessory
}

private fun ProgressPeriod.labelRes(): StringResource = when (this) {
    ProgressPeriod.MONTH -> Res.string.progress_period_month
    ProgressPeriod.QUARTER -> Res.string.progress_period_quarter
    ProgressPeriod.HALF_YEAR -> Res.string.progress_period_half_year
    ProgressPeriod.YEAR -> Res.string.progress_period_year
}

private val dayMonthDots = LocalDate.Format { day(); char('.'); monthNumber() }

/**
 * Strength progress of muscle groups, shown at the top of the statistics: one group with its
 * exercises, or several groups overlaid, each line in its group's color and point shape, as
 * percent against the start of the period.
 */
@Composable
fun MuscleProgressSection(viewModel: MuscleProgressViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GroupChips(state.selected, viewModel::toggle)
        SegmentedSelector(ProgressPeriod.entries, state.period, { stringResource(it.labelRes()) }, viewModel::selectPeriod)
        val single = state.selected.singleOrNull()
        if (single != null) SingleGroup(single, state) else OverlaidGroups(state)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupChips(selected: List<ExerciseCategory>, onToggle: (ExerciseCategory) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MuscleProgressViewModel.GROUPS.forEach { group ->
            FilterChip(selected = group in selected, onClick = { onToggle(group) },
                label = { Text(stringResource(group.labelRes())) },
                leadingIcon = { MarkerIcon(group.markerShape(), group.progressColor()) })
        }
    }
}

@Composable
private fun SingleGroup(group: ExerciseCategory, state: MuscleProgressState) {
    val progress = state.groups[group] ?: GroupProgress(emptyList(), emptyList())
    val period = stringResource(state.period.labelRes())
    BigChange(percent(progress.change),
        stringResource(Res.string.muscle_progress_single_subtitle, stringResource(group.labelRes()), period))
    if (progress.points.isEmpty()) { EmptyNote(); return }
    val grey = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val groupName = stringResource(group.labelRes())
    MuscleChart(progress.exercises.map { ChartSeries(null, grey, it.points, width = 1.2.dp) } +
        ChartSeries(groupName, group.progressColor(), progress.points, marker = group.markerShape()))
    Caption(stringResource(Res.string.muscle_progress_caption_single))
    if (progress.exercises.isNotEmpty()) ListCard {
        progress.exercises.forEachIndexed { index, exercise ->
            if (index > 0) ListDivider()
            ProgressRow(exercise.name, exerciseSubtitle(exercise), percent(exercise.change), exercise.change,
                stringResource(Res.string.muscle_progress_e1rm, exercise.last.e1rm.roundToLong().toString()))
        }
    }
}

@Composable
private fun OverlaidGroups(state: MuscleProgressState) {
    val period = stringResource(state.period.labelRes())
    BigChange(pluralStringResource(Res.plurals.muscle_progress_groups, state.selected.size, state.selected.size),
        stringResource(Res.string.muscle_progress_overlay_subtitle, period))
    val lines = state.selected.mapNotNull { group ->
        state.groups[group]?.takeIf { it.points.isNotEmpty() }?.let {
            ChartSeries(stringResource(group.labelRes()), group.progressColor(), it.points, width = 2.2.dp,
                marker = group.markerShape(), endLabel = true)
        }
    }
    if (lines.isEmpty()) EmptyNote() else {
        MuscleChart(lines)
        Caption(stringResource(Res.string.muscle_progress_caption_overlay))
    }
    ListCard {
        state.selected.forEachIndexed { index, group ->
            if (index > 0) ListDivider()
            val progress = state.groups[group] ?: GroupProgress(emptyList(), emptyList())
            ProgressRow(stringResource(group.labelRes()),
                stringResource(Res.string.muscle_progress_group_row, progress.exercises.size, progress.points.size),
                percent(progress.change), progress.change, stringResource(Res.string.muscle_progress_for_period, period),
                leading = { MarkerIcon(group.markerShape(), group.progressColor(), size = 12.dp) })
        }
    }
}

@Composable
private fun MuscleChart(series: List<ChartSeries>) {
    val separator = currentDecimalSeparator()
    ProgressOverlayChart(series, stringResource(Res.string.muscle_progress_chart_description),
        valueText = { ProgressFormat.percent(it, separator) },
        dayText = { dayMonthDots.format(it) },
        monthText = { DateFormatting.shortMonth(it) },
        readoutTitle = { stringResource(Res.string.muscle_progress_week_of, dayMonthDots.format(it)) })
}

@Composable
private fun BigChange(value: String, subtitle: String) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(value, fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp))
    }
}

@Composable
private fun Caption(text: String) =
    Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun EmptyNote() =
    Text(stringResource(Res.string.muscle_progress_empty), color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 24.dp))

/** A list line with a name, a detail line and a change on the right with a small caption under it. */
@Composable
private fun ProgressRow(title: String, subtitle: String, value: String, change: Double, caption: String,
    leading: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(value, fontWeight = FontWeight.SemiBold,
                color = if (change >= 0.005) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(caption, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun exerciseSubtitle(exercise: ExerciseProgress): String {
    val role = stringResource(exercise.role.labelRes()).lowercase()
    val last = exercise.last
    return when {
        !exercise.isBodyweight -> stringResource(Res.string.muscle_progress_set, role, formatWeight(last.weight), last.reps)
        last.weight > 0 -> stringResource(Res.string.muscle_progress_set_bodyweight, role, formatWeight(last.weight), last.reps)
        else -> stringResource(Res.string.muscle_progress_set_bodyweight_only, role, last.reps)
    }
}

@Composable
private fun percent(change: Double): String = ProgressFormat.percent(change, currentDecimalSeparator())
