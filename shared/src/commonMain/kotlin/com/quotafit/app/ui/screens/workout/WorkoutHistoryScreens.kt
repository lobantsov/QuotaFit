package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.domain.model.SavedWorkout
import com.quotafit.app.domain.stats.ExerciseStats
import com.quotafit.app.domain.stats.MuscleGroupStats
import com.quotafit.app.domain.stats.StatsPeriod
import com.quotafit.app.domain.stats.SessionExercise
import com.quotafit.app.domain.stats.WorkoutHistoryItem
import com.quotafit.app.domain.stats.WorkoutText
import com.quotafit.app.domain.stats.parts
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.format.DateFormatting
import com.quotafit.app.ui.navigation.LocalMainBarPadding
import com.quotafit.app.ui.platform.rememberTextCopier
import com.quotafit.app.ui.selection.MultiSelection
import com.quotafit.app.ui.viewmodels.workout.*
import com.quotafit.app.utils.DateUtils
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToLong

private fun dayMonth(timestamp: Long) = DateFormatting.dayMonth(DateUtils.toLocalDate(timestamp))

private fun volumeText(volume: Double) = formatWeight(volume.roundToLong().toDouble())

/**
 * The workouts section: history, statistics and templates in tabs, with starting
 * (or continuing) a workout as the main action at the bottom.
 */
@Composable
fun WorkoutsScreen(
    onOpenSession: (Long) -> Unit,
    onOpenExercise: (Long) -> Unit,
    onNewWorkout: () -> Unit,
    onOpenWorkout: (Long) -> Unit,
    viewModel: WorkoutHistoryViewModel = koinViewModel(),
    savedViewModel: NewWorkoutViewModel = koinViewModel(),
    activeViewModel: WorkoutDashboardViewModel = koinViewModel(),
    catalogViewModel: ExerciseCatalogViewModel = koinViewModel(),
    progressViewModel: MuscleProgressViewModel = koinViewModel(),
    onBack: (() -> Unit)? = null
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val history by viewModel.history.collectAsState()
    val saved by savedViewModel.saved.collectAsState()
    val active by activeViewModel.active.collectAsState()
    val historySelection = viewModel.selection
    val savedSelection = savedViewModel.savedSelection
    val catalogSelection = catalogViewModel.selection
    LaunchedEffect(history) { historySelection.retain(history.map { it.sessionId }) }
    LaunchedEffect(saved) { savedSelection.retain(saved.map { it.id }) }
    LaunchedEffect(pagerState.currentPage) { historySelection.clear(); savedSelection.clear(); catalogSelection.clear() }
    val snackbar = remember { SnackbarHostState() }
    val copyWorkout = rememberWorkoutCopy(snackbar)
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            when {
                historySelection.active ->
                    SelectionTopBar(historySelection.count, historySelection::clear, viewModel::deleteSelected)
                savedSelection.active ->
                    SelectionTopBar(savedSelection.count, savedSelection::clear, savedViewModel::deleteSelectedSaved)
                catalogSelection.active ->
                    SelectionTopBar(catalogSelection.count, catalogSelection::clear, catalogViewModel::deleteSelected)
                else -> NutritionTopBar(stringResource(Res.string.workout_title), onBack = onBack)
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            // The main action sits on top: the running workout, or the button that starts one.
            Box(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp)) {
                val running = active
                if (running != null) ActiveWorkoutCard(running, { onOpenWorkout(running.sessionId) }, activeViewModel::finishActive)
                else NutritionButton(stringResource(Res.string.workout_start), onNewWorkout)
            }
            QuotaFitSlidingTabs(pagerState, scope, listOf(stringResource(Res.string.workout_history_tab),
                stringResource(Res.string.workout_stats_tab), stringResource(Res.string.workout_tab_templates),
                stringResource(Res.string.workout_tab_exercises)),
                Modifier.padding(vertical = 8.dp))
            HorizontalPager(pagerState, Modifier.weight(1f).fillMaxWidth()) { page ->
                when (page) {
                    0 -> HistoryPage(history, historySelection, onOpenSession) { id -> copyWorkout(viewModel.exercisesOf(id)) }
                    1 -> StatsPage(viewModel, progressViewModel, onOpenExercise)
                    2 -> TemplatesPage(savedViewModel, saved) { id -> savedViewModel.startSaved(id, onOpenWorkout) }
                    else -> ExerciseCatalogPage(catalogViewModel)
                }
            }
        }
    }
}

@Composable
private fun HistoryPage(history: List<WorkoutHistoryItem>, selection: MultiSelection<Long>, onOpenSession: (Long) -> Unit,
    onCopy: (Long) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pagePadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (history.isEmpty()) item {
            Text(stringResource(Res.string.workout_history_empty), color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp))
        } else {
            item {
                Text(stringResource(Res.string.workout_history_hint), fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                ListCard {
                    history.forEachIndexed { index, workout ->
                        if (index > 0) ListDivider()
                        HistoryRow(workout, selection, { onCopy(workout.sessionId) }) { onOpenSession(workout.sessionId) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(workout: WorkoutHistoryItem, selection: MultiSelection<Long>, onCopy: () -> Unit, onClick: () -> Unit) {
    val categories = workout.categories.map { stringResource(it.labelRes()) }.joinToString(", ")
    val subtitle = stringResource(Res.string.workout_history_row, dayMonth(workout.startTime), workout.durationMinutes,
        workout.setCount) + if (categories.isNotEmpty()) "\n$categories" else ""
    val marked = selection.isSelected(workout.sessionId)
    NavigationRow(workout.name, subtitle,
        Modifier.background(selectionTint(marked, Color.Transparent))
            .selectionClickable(selection, workout.sessionId, onClick = onClick),
        showArrow = !selection.active, leading = { if (selection.active) SelectionMark(marked) },
        trailing = { if (!selection.active && workout.setCount > 0) CopyWorkoutButton(onCopy) })
}

/** Page padding that leaves room at the bottom for the floating tab icons. */
@Composable
private fun pagePadding() = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + LocalMainBarPadding.current)

@Composable
private fun TemplatesPage(viewModel: NewWorkoutViewModel, saved: List<SavedWorkout>, onStart: (Long) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(pagePadding()),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
        if (saved.isEmpty()) Text(stringResource(Res.string.workout_saved_empty),
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp))
        else SavedWorkoutsSection(saved, viewModel.savedSelection, onStart)
    }
}

@Composable
private fun StatsPage(viewModel: WorkoutHistoryViewModel, progressViewModel: MuscleProgressViewModel,
    onOpenExercise: (Long) -> Unit) {
    val period by viewModel.period.collectAsState()
    val groups by viewModel.muscleGroups.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val history by viewModel.history.collectAsState()
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LazyColumn(Modifier.fillMaxSize(), list, contentPadding = pagePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Group progress charts come first; totals for the chosen period follow below them.
        if (history.isNotEmpty()) item {
            MuscleProgressSection(progressViewModel, Modifier.padding(bottom = 12.dp))
        }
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
                        val tracked = group.category in MuscleProgressViewModel.GROUPS
                        MuscleGroupRow(group, group.setCount.toFloat() / most,
                            if (tracked) Modifier.clickable {
                                progressViewModel.show(group.category)
                                scope.launch { list.animateScrollToItem(0) }
                            } else Modifier)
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
private fun MuscleGroupRow(group: MuscleGroupStats, share: Float, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

/** One finished workout with its exercises and sets: copy it as text, or delete it. */
@Composable
fun WorkoutSessionHistoryScreen(onBack: () -> Unit, viewModel: WorkoutSessionHistoryViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsState()
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val copyWorkout = rememberWorkoutCopy(snackbar)
    Scaffold(
        topBar = {
            NutritionTopBar(state?.workout?.name.orEmpty(), onBack = onBack, actions = {
                val current = state
                if (current != null && current.exercises.isNotEmpty()) CopyWorkoutButton { copyWorkout(current.exercises) }
                if (current != null) IconButton(onClick = { confirmingDelete = true }) {
                    Icon(Icons.Default.Delete, stringResource(Res.string.workout_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            })
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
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
                            val (weightText, repsText) = loggedSetTexts(set.weight, set.reps, set.weightRight, set.repsRight)
                            LoggedSetRow(set.setNumber, weightText, repsText)
                        }
                    }
                }
            }
        }
    }
    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(Res.string.workout_delete)) },
            text = { Text(stringResource(Res.string.workout_delete_confirmation)) },
            confirmButton = {
                TextButton(onClick = { confirmingDelete = false; viewModel.delete(onBack) }) {
                    Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(Res.string.action_cancel)) }
            }
        )
    }
}

/** Small copy icon for a workout. */
@Composable
private fun CopyWorkoutButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Default.ContentCopy, stringResource(Res.string.workout_text_copy),
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Copies a workout to the clipboard as text and confirms with a short snackbar. */
@Composable
private fun rememberWorkoutCopy(snackbar: SnackbarHostState): (List<SessionExercise>) -> Unit {
    val copy = rememberTextCopier()
    val scope = rememberCoroutineScope()
    return { exercises ->
        scope.launch {
            copy(workoutText(exercises))
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(getString(Res.string.workout_text_copied))
        }
    }
}

/**
 * The workout as text, by muscle group: "Block:" then "Exercise: weight kg - reps" for every set.
 * A one-sided set gives a line per side: "Exercise (left leg): ..." and "Exercise (right leg): ...".
 */
private suspend fun workoutText(exercises: List<SessionExercise>): String {
    val blocks = exercises.map { it.category }.distinct().associateWith { getString(it.labelRes()) }
    val lines = mutableMapOf<Pair<Long, Int>, String>()
    for (exercise in exercises) for (set in exercise.sets) {
        lines[exercise.exerciseLogId to set.setNumber] = set.parts().map { part ->
            val name = part.side?.let { "${exercise.exerciseName} (${getString(sideLabelRes(exercise.category, it)).lowercase()})" }
                ?: exercise.exerciseName
            val reps = getPluralString(Res.plurals.workout_text_reps, part.reps, part.reps)
            if (part.weight > 0) getString(Res.string.workout_text_set, name, formatWeight(part.weight), reps)
            else getString(Res.string.workout_text_set_no_weight, name, reps)
        }.joinToString("\n")
    }
    return WorkoutText.build(null, exercises, blockName = { blocks.getValue(it) },
        setLine = { _, set -> lines.getValue(set.exerciseLogId to set.setNumber) })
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
                        point.sets.joinToString(", ") { set ->
                            set.parts().joinToString(" / ") { "${formatWeight(it.weight)}×${it.reps}" }
                        },
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp))
                }
            }
        }
    }
}
