package com.quotafit.app.ui.screens.workout

import com.quotafit.app.domain.model.RestTime
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import com.quotafit.app.domain.model.Side
import com.quotafit.app.ui.viewmodels.workout.sideLabelRes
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
                current.restNow?.let { StatBlock(stringResource(Res.string.workout_rest_label), RestTime.format(it)) }
            }
            NutritionCard {
                Column {
                    SetTableHeader()
                    current.sets.forEach { set ->
                        ListDivider()
                        val (weightText, repsText) = loggedSetTexts(set.weight, set.reps, set.weightRight, set.repsRight)
                        LoggedSetRow(set.setNumber, weightText, repsText,
                            onEdit = { viewModel.clearEditError(); editingId = set.id })
                    }
                    if (current.sets.size < current.plannedSets) {
                        ListDivider()
                        val repsPlaceholder = (current.sets.lastOrNull() ?: current.lastTime)?.reps?.toString()
                        if (current.oneSided) OneSidedCurrentSetRows(
                            number = current.nextSetNumber,
                            leftLabel = stringResource(sideLabelRes(current.category, Side.LEFT)),
                            rightLabel = stringResource(sideLabelRes(current.category, Side.RIGHT)),
                            weight = viewModel.weight, onWeight = { viewModel.weight = it },
                            reps = viewModel.reps, onReps = { viewModel.reps = it },
                            weightRight = viewModel.weightRight, onWeightRight = { viewModel.weightRight = it },
                            repsRight = viewModel.repsRight, onRepsRight = { viewModel.repsRight = it },
                            repsPlaceholder = repsPlaceholder, canLog = viewModel.canLog, onLog = viewModel::logSet
                        )
                        else CurrentSetRow(
                            number = current.nextSetNumber,
                            weight = viewModel.weight, onWeight = { viewModel.weight = it },
                            reps = viewModel.reps, onReps = { viewModel.reps = it },
                            repsPlaceholder = repsPlaceholder,
                            canLog = viewModel.canLog, onLog = viewModel::logSet
                        )
                        if (current.plannedFor(current.nextSetNumber)?.isWarmup == true) {
                            Caption(stringResource(Res.string.workout_set_warmup_now))
                        }
                        for (number in current.nextSetNumber + 1..current.nextSetNumber + current.plannedSets - current.sets.size - 1) {
                            ListDivider()
                            val planned = current.plannedFor(number)
                            val texts = planned?.let { loggedSetTexts(it.weight, it.reps, it.weightRight, it.repsRight) }
                            PlannedSetRow(number, texts?.first ?: "—", texts?.second ?: "—", planned?.isWarmup == true)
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
            key = editing.id,
            title = stringResource(Res.string.workout_set_edit_title, editing.setNumber),
            weight = editing.weight, reps = editing.reps, weightRight = editing.weightRight, repsRight = editing.repsRight,
            error = viewModel.editError?.let { stringResource(it) },
            sideLabels = state?.takeIf { editing.weightRight != null }?.let {
                stringResource(sideLabelRes(it.category, Side.LEFT)) to stringResource(sideLabelRes(it.category, Side.RIGHT))
            },
            onSave = { weight, reps, weightRight, repsRight, _ ->
                viewModel.updateSet(editing, weight, reps, weightRight, repsRight) { editingId = null }
            },
            onDelete = { viewModel.deleteSet(editing) { editingId = null } },
            onDismiss = { editingId = null }
        )
    }
}

/**
 * Corrects weight and reps of a set, or deletes it after a second tap on "Delete". [key] identifies the set
 * so typed values survive rotation; empty values start as empty fields. With [sideLabels] both sides are shown.
 */
@Composable
internal fun EditSetDialog(
    key: Any,
    title: String,
    weight: Double?,
    reps: Int?,
    weightRight: Double?,
    repsRight: Int?,
    error: String?,
    sideLabels: Pair<String, String>?,
    onSave: (weight: String, reps: String, weightRight: String?, repsRight: String?, rest: String?) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    withRest: Boolean = false,
    rest: Int? = null
) {
    var restText by rememberSaveable(key) { mutableStateOf(rest?.let(RestTime::format).orEmpty()) }
    var weightText by rememberSaveable(key) { mutableStateOf(weight?.let(::formatWeight).orEmpty()) }
    var repsText by rememberSaveable(key) { mutableStateOf(reps?.toString().orEmpty()) }
    var weightRightText by rememberSaveable(key) { mutableStateOf(weightRight?.let(::formatWeight).orEmpty()) }
    var repsRightText by rememberSaveable(key) { mutableStateOf(repsRight?.toString().orEmpty()) }
    var confirmingDelete by rememberSaveable(key) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (confirmingDelete) Text(stringResource(Res.string.workout_set_delete_confirmation))
                else if (sideLabels == null) SetFields(null, weightText, { weightText = it }, repsText, { repsText = it })
                else {
                    SetFields(sideLabels.first, weightText, { weightText = it }, repsText, { repsText = it })
                    SetFields(sideLabels.second, weightRightText, { weightRightText = it }, repsRightText, { repsRightText = it })
                }
                if (!confirmingDelete && withRest) {
                    OutlinedTextField(restText, { restText = it.take(5) }, singleLine = true, placeholder = { Text("1:30") },
                        label = { Text(stringResource(Res.string.workout_set_rest_label)) },
                        supportingText = { Text(stringResource(Res.string.workout_set_rest_hint)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            if (confirmingDelete) TextButton(onClick = onDelete) {
                Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
            else TextButton(onClick = {
                onSave(weightText, repsText, weightRightText.takeIf { sideLabels != null }, repsRightText.takeIf { sideLabels != null },
                    restText.takeIf { withRest })
            }) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = {
            if (confirmingDelete) TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(Res.string.action_cancel)) }
            else TextButton(onClick = { confirmingDelete = true }) {
                Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    )
}

/** Weight and reps fields of one set, or of one side of it under its [side] name. */
@Composable
private fun SetFields(side: String?, weight: String, onWeight: (String) -> Unit, reps: String, onReps: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (side != null) Text(side, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val label = stringResource(Res.string.workout_col_weight)
                Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                CompactNumberField(weight, onWeight, listOfNotNull(side, label).joinToString(": "), decimal = true)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val label = stringResource(Res.string.workout_col_reps)
                Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                CompactNumberField(reps, onReps, listOfNotNull(side, label).joinToString(": "))
            }
        }
    }
}
