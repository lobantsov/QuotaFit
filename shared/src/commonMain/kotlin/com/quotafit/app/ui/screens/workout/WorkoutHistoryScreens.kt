package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.domain.stats.ExerciseStats
import com.quotafit.app.domain.stats.MuscleGroupStats
import com.quotafit.app.domain.stats.StatsPeriod
import com.quotafit.app.domain.stats.WorkoutHistoryItem
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.format.DateFormatting
import com.quotafit.app.ui.viewmodels.workout.*
import com.quotafit.app.utils.DateUtils
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToLong

private fun dayMonth(timestamp: Long) = DateFormatting.dayMonth(DateUtils.toLocalDate(timestamp))

private fun volumeText(volume: Double) = formatWeight(volume.roundToLong().toDouble())

/** Dashboard entry into workout history and statistics. */
@Composable
fun WorkoutHistoryDashboardCard(onClick: () -> Unit, viewModel: WorkoutHistoryViewModel = koinViewModel()) {
    val history by viewModel.history.collectAsState()
    NutritionCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NutritionIcon(Icons.Default.History, MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(stringResource(Res.string.workout_history_title), fontWeight = FontWeight.Bold)
                val last = history.firstOrNull()
                Text(if (last == null) stringResource(Res.string.workout_history_dashboard_empty)
                    else stringResource(Res.string.workout_history_dashboard_summary, history.size, dayMonth(last.startTime)),
                    fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Two tabs: finished workouts, and statistics by muscle group and exercise. */
@Composable
fun WorkoutHistoryScreen(
    onBack: () -> Unit,
    onOpenSession: (Long) -> Unit,
    onOpenExercise: (Long) -> Unit,
    viewModel: WorkoutHistoryViewModel = koinViewModel()
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    Scaffold(topBar = { NutritionTopBar(stringResource(Res.string.workout_history_title), onBack = onBack) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            QuotaFitSlidingTabs(pagerState, scope, listOf(stringResource(Res.string.workout_history_tab),
                stringResource(Res.string.workout_stats_tab)), Modifier.padding(vertical = 8.dp))
            HorizontalPager(pagerState, Modifier.weight(1f).fillMaxWidth()) { page ->
                if (page == 0) HistoryPage(viewModel, onOpenSession) else StatsPage(viewModel, onOpenExercise)
            }
        }
    }
}

@Composable
private fun HistoryPage(viewModel: WorkoutHistoryViewModel, onOpenSession: (Long) -> Unit) {
    val history by viewModel.history.collectAsState()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        if (history.isEmpty()) item {
            Text(stringResource(Res.string.workout_history_empty), color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp))
        } else item {
            ListCard {
                history.forEachIndexed { index, workout ->
                    if (index > 0) ListDivider()
                    HistoryRow(workout) { onOpenSession(workout.sessionId) }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(workout: WorkoutHistoryItem, onClick: () -> Unit) {
    val categories = workout.categories.map { stringResource(it.labelRes()) }.joinToString(", ")
    val subtitle = stringResource(Res.string.workout_history_row, dayMonth(workout.startTime), workout.durationMinutes,
        workout.setCount) + if (categories.isNotEmpty()) "\n$categories" else ""
    NavigationRow(workout.name, subtitle, onClick)
}

@Composable
private fun StatsPage(viewModel: WorkoutHistoryViewModel, onOpenExercise: (Long) -> Unit) {
    val period by viewModel.period.collectAsState()
    val groups by viewModel.muscleGroups.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatsPeriod.entries.forEach {
                    FilterChip(selected = period == it, onClick = { viewModel.selectPeriod(it) },
                        label = { Text(stringResource(it.labelRes())) })
                }
            }
        }
        if (groups.isEmpty()) item {
            Text(stringResource(Res.string.workout_stats_empty), color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp))
        } else {
            item { SectionHeader(stringResource(Res.string.workout_stats_muscles)) }
            item {
                val most = groups.maxOf { it.setCount }
                ListCard {
                    groups.forEachIndexed { index, group ->
                        if (index > 0) ListDivider()
                        MuscleGroupRow(group, group.setCount.toFloat() / most)
                    }
                }
            }
            item { SectionHeader(stringResource(Res.string.workout_stats_exercises)) }
            item {
                ListCard {
                    exercises.forEachIndexed { index, exercise ->
                        if (index > 0) ListDivider()
                        NavigationRow(exercise.name, exerciseSummary(exercise), { onOpenExercise(exercise.exerciseId) })
                    }
                }
            }
        }
    }
}

@Composable
private fun exerciseSummary(exercise: ExerciseStats): String =
    if (exercise.bestWeight > 0) stringResource(Res.string.workout_exercise_row, formatWeight(exercise.bestWeight),
        formatWeight(exercise.lastWeight), exercise.sessionCount)
    else stringResource(Res.string.workout_exercise_reps_row, exercise.points.last().reps, exercise.sessionCount)

@Composable
private fun MuscleGroupRow(group: MuscleGroupStats, share: Float) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        RowTitle(stringResource(group.category.labelRes()),
            stringResource(Res.string.workout_muscle_row, group.setCount, group.sessionCount, volumeText(group.volume)))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(NutritionColors.Soft)) {
            Box(Modifier.fillMaxWidth(share.coerceIn(0.02f, 1f)).fillMaxHeight()
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)))
        }
    }
}

private fun StatsPeriod.labelRes() = when (this) {
    StatsPeriod.MONTH -> Res.string.workout_period_month
    StatsPeriod.QUARTER -> Res.string.workout_period_quarter
    StatsPeriod.ALL -> Res.string.workout_period_all
}

private fun ProgressMetric.labelRes() = when (this) {
    ProgressMetric.WEIGHT -> Res.string.workout_metric_weight
    ProgressMetric.VOLUME -> Res.string.workout_metric_volume
    ProgressMetric.REPS -> Res.string.workout_metric_reps
}

/** One finished workout with its exercises and sets, read only. */
@Composable
fun WorkoutSessionHistoryScreen(onBack: () -> Unit, viewModel: WorkoutSessionHistoryViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    Scaffold(topBar = { NutritionTopBar(state?.workout?.name.orEmpty(), onBack = onBack) }) { padding ->
        val current = state ?: return@Scaffold
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                StatBlock(stringResource(Res.string.workout_history_date), dayMonth(current.workout.startTime))
                StatBlock(stringResource(Res.string.workout_history_duration),
                    stringResource(Res.string.workout_minutes, current.workout.durationMinutes))
                StatBlock(stringResource(Res.string.workout_history_sets), "${current.workout.setCount}")
                StatBlock(stringResource(Res.string.workout_history_volume),
                    stringResource(Res.string.workout_volume_kg, volumeText(current.workout.volume)))
            }
            if (current.exercises.isEmpty()) Text(stringResource(Res.string.workout_history_no_sets),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            current.exercises.forEach { exercise ->
                NutritionCard {
                    Column {
                        RowTitle(exercise.exerciseName, stringResource(exercise.category.labelRes()))
                        SetTableHeader()
                        exercise.sets.forEach { set ->
                            ListDivider()
                            LoggedSetRow(set.setNumber, formatWeight(set.weight), set.reps)
                        }
                    }
                }
            }
        }
    }
}

/** Progress of one exercise: best and last weight, a chart and every workout with it. */
@Composable
fun ExerciseProgressScreen(onBack: () -> Unit, viewModel: ExerciseProgressViewModel = koinViewModel()) {
    val stats by viewModel.stats.collectAsState()
    val metric by viewModel.metric.collectAsState()
    val values by viewModel.chartValues.collectAsState()
    Scaffold(topBar = { NutritionTopBar(stats?.name.orEmpty(), onBack = onBack) }) { padding ->
        val current = stats ?: return@Scaffold
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                StatBlock(stringResource(Res.string.workout_progress_best),
                    stringResource(Res.string.workout_weight_kg, formatWeight(current.bestWeight)))
                StatBlock(stringResource(Res.string.workout_progress_last),
                    stringResource(Res.string.workout_weight_kg, formatWeight(current.lastWeight)))
                current.weightChange?.let { change ->
                    StatBlock(stringResource(Res.string.workout_progress_change),
                        stringResource(Res.string.workout_weight_kg, (if (change > 0) "+" else "") + formatWeight(change)))
                }
                StatBlock(stringResource(Res.string.workout_progress_sessions), "${current.sessionCount}")
            }
            NutritionCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProgressMetric.entries.forEach {
                        FilterChip(selected = metric == it, onClick = { viewModel.selectMetric(it) },
                            label = { Text(stringResource(it.labelRes())) })
                    }
                }
                if (values.size < 2) Text(stringResource(Res.string.workout_progress_chart_hint), fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                else ProgressLineChart(values, stringResource(Res.string.workout_progress_chart_description,
                    stringResource(metric.labelRes())))
            }
            SectionHeader(stringResource(Res.string.workout_progress_history))
            ListCard {
                current.points.reversed().forEachIndexed { index, point ->
                    if (index > 0) ListDivider()
                    RowTitle(dayMonth(point.date),
                        point.sets.joinToString(", ") { "${formatWeight(it.weight)}×${it.reps}" },
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp))
                }
            }
        }
    }
}
