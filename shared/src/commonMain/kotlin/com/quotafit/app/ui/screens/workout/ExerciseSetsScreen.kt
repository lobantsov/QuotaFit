package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import com.quotafit.app.data.local.entity.SetLogEntity
import org.jetbrains.compose.resources.StringResource
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.quotafit.app.domain.model.WorkoutLimits
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.viewmodels.workout.ExerciseSetsViewModel
import com.quotafit.app.ui.viewmodels.workout.formatWeight

@Composable
fun ExerciseSetsScreen(
    onBack: () -> Unit,
    viewModel: ExerciseSetsViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    Scaffold(
        topBar = { NutritionTopBar(state?.exerciseName.orEmpty(), onBack = onBack) },
        bottomBar = { BottomActionBar { NutritionButton(stringResource(Res.string.done), onBack) } }
    ) { padding ->
        val current = state ?: return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                StatBlock(stringResource(Res.string.workout_done_label),
                    stringResource(Res.string.workout_done_value, current.sets.size, current.plannedSets))
                current.lastTime?.let {
                    StatBlock(stringResource(Res.string.workout_last_time),
                        stringResource(Res.string.workout_set_value, formatWeight(it.weight), it.reps))
                }
            }
            NutritionCard {
                Column {
                    SetTableHeader()
                    current.sets.forEach { set ->
                        ListDivider()
                        LoggedSetRow(set.setNumber, formatWeight(set.weight), set.reps,
                            onEdit = { viewModel.clearEditError(); editingId = set.id })
                    }
                    if (current.sets.size < current.plannedSets) {
                        ListDivider()
                        CurrentSetRow(
                            number = current.nextSetNumber,
                            weight = viewModel.weight, onWeight = { viewModel.weight = it },
                            reps = viewModel.reps, onReps = { viewModel.reps = it },
                            repsPlaceholder = (current.sets.lastOrNull() ?: current.lastTime)?.reps?.toString(),
                            canLog = viewModel.canLog, onLog = viewModel::logSet
                        )
                        for (number in current.nextSetNumber + 1..current.nextSetNumber + current.plannedSets - current.sets.size - 1) {
                            ListDivider()
                            PlannedSetRow(number)
                        }
                    }
                    ListDivider()
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Res.string.workout_planned_sets_label), Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        CountStepper(
                            value = current.plannedSets,
                            onMinus = viewModel::removePlannedSet,
                            onPlus = viewModel::addPlannedSet,
                            minusLabel = stringResource(Res.string.workout_fewer_sets, current.exerciseName),
                            plusLabel = stringResource(Res.string.workout_more_sets, current.exerciseName),
                            canMinus = viewModel.canRemovePlannedSet,
                            canPlus = current.plannedSets < WorkoutLimits.MAX_SETS
                        )
                    }
                }
            }
            if (current.sets.isNotEmpty()) Text(stringResource(Res.string.workout_set_edit_hint), fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
        }
    }
    val editing = state?.sets?.firstOrNull { it.id == editingId }
    if (editing != null) {
        EditSetDialog(
            set = editing,
            error = viewModel.editError,
            onSave = { weight, reps -> viewModel.updateSet(editing, weight, reps) { editingId = null } },
            onDelete = { viewModel.deleteSet(editing) { editingId = null } },
            onDismiss = { editingId = null }
        )
    }
}

/** Corrects weight and reps of a logged set, or deletes it after a second tap on "Delete". */
@Composable
private fun EditSetDialog(
    set: SetLogEntity,
    error: StringResource?,
    onSave: (weight: String, reps: String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var weight by rememberSaveable(set.id) { mutableStateOf(formatWeight(set.weight)) }
    var reps by rememberSaveable(set.id) { mutableStateOf(set.reps.toString()) }
    var confirmingDelete by rememberSaveable(set.id) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.workout_set_edit_title, set.setNumber)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (confirmingDelete) Text(stringResource(Res.string.workout_set_delete_confirmation))
                else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val label = stringResource(Res.string.workout_col_weight)
                            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            CompactNumberField(weight, { weight = it }, label, decimal = true)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val label = stringResource(Res.string.workout_col_reps)
                            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            CompactNumberField(reps, { reps = it }, label)
                        }
                    }
                }
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            if (confirmingDelete) TextButton(onClick = onDelete) {
                Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
            else TextButton(onClick = { onSave(weight, reps) }) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = {
            if (confirmingDelete) TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(Res.string.action_cancel)) }
            else TextButton(onClick = { confirmingDelete = true }) {
                Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    )
}
