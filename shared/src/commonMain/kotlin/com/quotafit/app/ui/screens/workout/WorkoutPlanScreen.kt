package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.viewmodels.workout.PlanRow
import com.quotafit.app.ui.viewmodels.workout.WorkoutPlanViewModel
import com.quotafit.app.ui.viewmodels.workout.formatWeight
import kotlinx.coroutines.delay

@Composable
fun WorkoutPlanScreen(
    onBack: () -> Unit,
    onOpenExercise: (Long) -> Unit,
    onFinished: () -> Unit,
    viewModel: WorkoutPlanViewModel = koinViewModel()
) {
    val session by viewModel.session.collectAsState()
    val rows by viewModel.rows.collectAsState()
    val totals by viewModel.totals.collectAsState()
    var picking by rememberSaveable { mutableStateOf(false) }
    var confirmFinish by rememberSaveable { mutableStateOf(false) }

    val selection = viewModel.selection
    LaunchedEffect(rows) { selection.retain(rows.map { it.exerciseLogId }) }

    Scaffold(
        topBar = {
            if (selection.active) SelectionTopBar(selection.count, selection::clear, viewModel::removeSelectedExercises,
                confirmText = stringResource(Res.string.selection_remove_from_workout))
            else NutritionTopBar(session?.name.orEmpty(), onBack = onBack, actions = {
                session?.startTime?.let { ElapsedTime(it) }
            })
        },
        bottomBar = {
            BottomActionBar {
                viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                QuotaOutlinedButton(stringResource(Res.string.workout_finish), { confirmFinish = true },
                    enabled = !viewModel.busy && session != null, strong = true)
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(Res.string.workout_progress_total, totals.first, totals.second),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (rows.isNotEmpty()) Text(stringResource(Res.string.selection_hint), fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (rows.isNotEmpty()) ListCard {
                ReorderableColumn(rows, key = { it.exerciseLogId }, onMove = viewModel::moveExercise) { row, index, handle ->
                    Column {
                        if (index > 0) ListDivider()
                        PlanExerciseRow(row, selection.active, selection.isSelected(row.exerciseLogId),
                            Modifier.selectionClickable(selection, row.exerciseLogId) { onOpenExercise(row.exerciseLogId) },
                            handle)
                    }
                }
            }
            QuotaOutlinedButton(stringResource(Res.string.workout_add_exercise), { picking = true }, icon = Icons.Default.Add)
        }
    }

    if (picking) {
        ExercisePickerDialog(
            excludedIds = viewModel.exerciseIds,
            onDismiss = { picking = false },
            onConfirm = { ids -> viewModel.addExercises(ids); picking = false }
        )
    }
    if (confirmFinish) {
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text(stringResource(Res.string.workout_finish_confirm_title)) },
            text = { Text(stringResource(Res.string.workout_finish_confirm_text, totals.first, totals.second)) },
            confirmButton = {
                TextButton(onClick = { confirmFinish = false; viewModel.finish(onFinished) }) {
                    Text(stringResource(Res.string.workout_finish))
                }
            },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text(stringResource(Res.string.action_cancel)) } }
        )
    }
}

@Composable
private fun PlanExerciseRow(row: PlanRow, selecting: Boolean, marked: Boolean, clickModifier: Modifier, handle: Modifier) {
    val subtitle = row.lastSet?.let { stringResource(Res.string.workout_last_set, formatWeight(it.weight), it.reps) }
        ?: row.workingWeight?.let { stringResource(Res.string.workout_working_weight, formatWeight(it)) }
        ?: stringResource(Res.string.workout_not_started)
    NavigationRow(row.name, subtitle, Modifier.background(selectionTint(marked, Color.Transparent)).then(clickModifier),
        showArrow = !selecting, leading = { if (selecting) SelectionMark(marked) else DragHandle(handle) }) {
        val progress = stringResource(Res.string.workout_progress_short, row.doneSets, row.plannedSets)
        if (row.isComplete) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(progress, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
            }
        } else {
            Text(progress, fontWeight = FontWeight.Medium,
                color = if (row.doneSets == 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** Minutes and seconds since the workout started, updated every second. */
@Composable
private fun ElapsedTime(startTime: Long) {
    var now by remember { mutableLongStateOf(kotlin.time.Clock.System.now().toEpochMilliseconds()) }
    LaunchedEffect(startTime) {
        while (true) { now = kotlin.time.Clock.System.now().toEpochMilliseconds(); delay(1_000) }
    }
    val seconds = ((now - startTime) / 1_000).coerceAtLeast(0)
    val text = if (seconds >= 3_600) "%d:%02d:%02d".format(seconds / 3_600, seconds % 3_600 / 60, seconds % 60)
    else "%02d:%02d".format(seconds / 60, seconds % 60)
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp, modifier = Modifier.padding(end = 8.dp))
}
