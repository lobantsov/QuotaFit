package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.quotafit.app.ui.viewmodels.workout.MuscleProgressViewModel
import com.quotafit.app.ui.viewmodels.workout.ProgressScope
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

internal fun ProgressPeriod.labelRes(): StringResource = when (this) {
    ProgressPeriod.MONTH -> Res.string.progress_period_month
    ProgressPeriod.QUARTER -> Res.string.progress_period_quarter
    ProgressPeriod.HALF_YEAR -> Res.string.progress_period_half_year
    ProgressPeriod.YEAR -> Res.string.progress_period_year
}

/** Day and month as on chart axes: 02.12. */
internal val dayMonthDots = LocalDate.Format { day(); char('.'); monthNumber() }

private fun ProgressScope.labelRes(): StringResource = when (this) {
    ProgressScope.GROUPS -> Res.string.progress_scope_groups
    ProgressScope.MUSCLES -> Res.string.progress_scope_muscles
}

/** One line of the chart: a muscle group or a single muscle. */
private class ProgressLine(val name: String, val color: Color, val marker: MarkerShape, val progress: GroupProgress)

/**
 * Strength progress of muscle groups or of single muscles, shown at the top of the statistics: one line
 * with its exercises, or several overlaid, each in its own color and point shape, as percent against
 * the start of the period. Under the chart are the exercises of every shown line; a tap opens one.
 */
@Composable
fun MuscleProgressSection(viewModel: MuscleProgressViewModel, modifier: Modifier = Modifier,
    onOpenExercise: (Long) -> Unit = {}) {
    val state by viewModel.state.collectAsState()
    val groups = state.scope == ProgressScope.GROUPS
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SegmentedSelector(ProgressScope.entries, state.scope, { stringResource(it.labelRes()) }, viewModel::selectScope)
        if (groups) ChipFlow(MuscleProgressViewModel.GROUPS, { it in state.selected }, { stringResource(it.labelRes()) },
            viewModel::toggle, spacing = 6.dp) { MarkerIcon(it.markerShape(), it.progressColor()) }
        else if (state.muscles.isEmpty()) { EmptyNote(stringResource(Res.string.muscle_progress_no_muscles)); return@Column }
        else ChipFlow(state.muscles, { it in state.selectedMuscles }, { stringResource(it.labelRes()) },
            viewModel::toggleMuscle, spacing = 6.dp) { muscle ->
            val slot = state.selectedMuscles.indexOf(muscle)
            if (slot >= 0) MarkerIcon(muscleLineMarker(slot), muscleLineColor(slot))
        }
        SegmentedSelector(ProgressPeriod.entries, state.period, { stringResource(it.labelRes()) }, viewModel::selectPeriod)
        val empty = GroupProgress(emptyList(), emptyList())
        val lines = if (groups) state.selected.map {
            ProgressLine(stringResource(it.labelRes()), it.progressColor(), it.markerShape(), state.groups[it] ?: empty)
        } else state.selectedMuscles.mapIndexed { slot, muscle ->
            ProgressLine(stringResource(muscle.labelRes()), muscleLineColor(slot), muscleLineMarker(slot),
                state.muscleProgress[muscle] ?: empty)
        }
        val single = lines.singleOrNull()
        if (single != null) SingleLine(single, state.period, stringResource(
            if (groups) Res.string.muscle_progress_caption_single else Res.string.muscle_progress_caption_muscle))
        else OverlaidLines(lines, state.period, pluralStringResource(
            if (groups) Res.plurals.muscle_progress_groups else Res.plurals.muscle_progress_muscles, lines.size, lines.size))
        ExerciseList(lines, marked = single == null, onOpenExercise)
    }
}

@Composable
private fun SingleLine(line: ProgressLine, period: ProgressPeriod, caption: String) {
    val progress = line.progress
    BigChange(percent(progress.change),
        stringResource(Res.string.muscle_progress_single_subtitle, line.name, stringResource(period.labelRes())))
    if (progress.points.isEmpty()) { EmptyNote(stringResource(Res.string.muscle_progress_empty)); return }
    val grey = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    MuscleChart(progress.exercises.map { ChartSeries(null, grey, it.points, width = 1.2.dp) } +
        ChartSeries(line.name, line.color, progress.points, marker = line.marker))
    Caption(caption)
}

/** Exercises of every shown line; with several lines a bar in the line's color marks where each belongs. */
@Composable
private fun ExerciseList(lines: List<ProgressLine>, marked: Boolean, onOpen: (Long) -> Unit) {
    val rows = lines.flatMap { line -> line.progress.exercises.map { line to it } }
    if (rows.isNotEmpty()) ListCard {
        rows.forEachIndexed { index, (line, exercise) ->
            if (index > 0) ListDivider()
            ProgressRow(exercise.name, exerciseSubtitle(exercise), percent(exercise.change), exercise.change,
                stringResource(Res.string.muscle_progress_e1rm, exercise.last.e1rm.roundToLong().toString()),
                leading = if (marked) ({ LineMark(line.color) }) else null, onClick = { onOpen(exercise.exerciseId) })
        }
    }
}

/** A short vertical bar in a chart line's color. */
@Composable
private fun LineMark(color: Color) {
    Box(Modifier.size(width = 4.dp, height = 32.dp).clip(RoundedCornerShape(2.dp)).background(color))
}

@Composable
private fun OverlaidLines(lines: List<ProgressLine>, period: ProgressPeriod, count: String) {
    val periodText = stringResource(period.labelRes())
    BigChange(count, stringResource(Res.string.muscle_progress_overlay_subtitle, periodText))
    val drawn = lines.filter { it.progress.points.isNotEmpty() }.map {
        ChartSeries(it.name, it.color, it.progress.points, width = 2.2.dp, marker = it.marker, endLabel = true)
    }
    if (drawn.isEmpty()) EmptyNote(stringResource(Res.string.muscle_progress_empty)) else {
        MuscleChart(drawn)
        Caption(stringResource(Res.string.muscle_progress_caption_overlay))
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


/** A list line with a name, a detail line and a change on the right with a small caption under it. */
@Composable
private fun ProgressRow(title: String, subtitle: String, value: String, change: Double, caption: String,
    leading: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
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
