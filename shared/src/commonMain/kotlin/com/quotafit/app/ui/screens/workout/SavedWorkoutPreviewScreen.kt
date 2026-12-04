package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.data.local.entity.PlannedSetEntity
import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.model.RestTime
import com.quotafit.app.domain.model.Side
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.viewmodels.workout.PreviewExercise
import com.quotafit.app.ui.viewmodels.workout.SavedWorkoutPreviewViewModel
import com.quotafit.app.ui.viewmodels.workout.formatWeight
import com.quotafit.app.ui.viewmodels.workout.labelRes
import com.quotafit.app.ui.viewmodels.workout.sideLabelRes
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * A template or planned workout before it starts. Everything can be changed here: name, exercises and
 * their order, set counts, planned weights and reps, rest; the workout can be deleted. It starts only
 * from the "Start" button; [onStarted] gets the id of the running workout, [onDeleted] runs after deletion.
 */
@Composable
fun SavedWorkoutPreviewScreen(
    onBack: () -> Unit,
    onStarted: (Long) -> Unit,
    viewModel: SavedWorkoutPreviewViewModel = koinViewModel(),
    onDeleted: () -> Unit = onBack
) {
    val preview by viewModel.preview.collectAsState()
    val running by viewModel.running.collectAsState()
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var restFor by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingSet by rememberSaveable { mutableStateOf<Long?>(null) }
    Scaffold(
        topBar = {
            NutritionTopBar(preview?.name.orEmpty(), onBack = onBack, actions = {
                if (preview != null) {
                    IconButton(onClick = { renaming = true }) {
                        Icon(Icons.Default.Edit, stringResource(Res.string.workout_preview_rename))
                    }
                    IconButton(onClick = { deleting = true }) {
                        Icon(Icons.Default.Delete, stringResource(Res.string.workout_preview_delete))
                    }
                }
            })
        },
        bottomBar = {
            BottomActionBar {
                viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                if (running) Caption(stringResource(Res.string.workout_preview_running))
                NutritionButton(stringResource(Res.string.workout_preview_start), { viewModel.start(onStarted) },
                    enabled = preview != null && !running && !viewModel.busy && preview?.exercises?.isNotEmpty() == true)
            }
        }
    ) { padding ->
        val current = preview ?: return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Caption(stringResource(
                if (current.isTemplate) Res.string.workout_saved_template else Res.string.workout_saved_planned,
                current.exercises.size, current.setCount))
            if (current.exercises.any { it.sets.isNotEmpty() }) Caption(stringResource(Res.string.workout_set_edit_hint))
            ReorderableColumn(current.exercises, key = { it.logId }, onMove = viewModel::moveExercise) { exercise, index, handle ->
                Column {
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    PreviewExerciseCard(exercise, handle,
                        onRemove = { viewModel.removeExercise(exercise.logId) },
                        onRest = { restFor = exercise.logId },
                        onSets = { delta -> viewModel.changeSets(exercise.logId, delta) },
                        onAddSet = { viewModel.addPlannedSet(exercise.logId) },
                        onEditSet = { set -> viewModel.clearEditError(); editingSet = set.id })
                }
            }
            QuotaOutlinedButton(stringResource(Res.string.workout_add_exercise), { picking = true }, icon = Icons.Default.Add)
        }
    }

    val current = preview
    if (renaming && current != null) {
        NameDialog(current.name, onSave = { name -> viewModel.rename(name) { renaming = false } }) { renaming = false }
    }
    if (deleting && current != null) {
        ConfirmDeleteDialog(stringResource(Res.string.workout_preview_delete_text, current.name),
            onConfirm = { viewModel.delete(onDeleted) }, onDismiss = { deleting = false },
            title = stringResource(Res.string.workout_preview_delete_title))
    }
    if (picking) {
        ExercisePickerDialog(
            excludedIds = viewModel.exerciseIds,
            onDismiss = { picking = false },
            onConfirm = { ids -> viewModel.addExercises(ids); picking = false }
        )
    }
    restFor?.let { logId ->
        val exercise = current?.exercises?.firstOrNull { it.logId == logId }
        if (exercise == null) { restFor = null; return@let }
        RestDialog(exercise.restSeconds, onSave = { text -> if (viewModel.setRest(logId, text)) restFor = null }) { restFor = null }
    }
    editingSet?.let { setId ->
        val exercise = current?.exercises?.firstOrNull { e -> e.sets.any { it.id == setId } }
        val set = exercise?.sets?.firstOrNull { it.id == setId }
        if (exercise == null || set == null) { editingSet = null; return@let }
        EditSetDialog(
            key = setId,
            title = stringResource(Res.string.workout_set_edit_title, set.setNumber),
            weight = set.weight, reps = set.reps,
            weightRight = if (exercise.oneSided) set.weightRight ?: set.weight else null,
            repsRight = if (exercise.oneSided) set.repsRight ?: set.reps else null,
            error = viewModel.editError?.let { stringResource(it) },
            sideLabels = if (exercise.oneSided) stringResource(sideLabelRes(exercise.category, Side.LEFT)) to
                stringResource(sideLabelRes(exercise.category, Side.RIGHT)) else null,
            onSave = { weight, reps, weightRight, repsRight, rest ->
                viewModel.updatePlannedSet(set, weight, reps, weightRight, repsRight, rest) { editingSet = null }
            },
            onDelete = { viewModel.deletePlannedSet(set); editingSet = null },
            onDismiss = { editingSet = null },
            withRest = true,
            rest = set.restSeconds
        )
    }
}

@Composable
private fun PreviewExerciseCard(
    exercise: PreviewExercise,
    handle: Modifier,
    onRemove: () -> Unit,
    onRest: () -> Unit,
    onSets: (Int) -> Unit,
    onAddSet: () -> Unit,
    onEditSet: (PlannedSetEntity) -> Unit
) {
    ListCard {
        Row(Modifier.padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DragHandle(handle)
            RowTitle(exercise.name, stringResource(exercise.category.labelRes()), Modifier.weight(1f))
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Close, stringResource(Res.string.workout_remove_exercise, exercise.name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        ListDivider()
        Row(Modifier.padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(exercise.restSeconds?.let { stringResource(Res.string.workout_import_rest, RestTime.format(it)) }
                ?: stringResource(Res.string.workout_import_rest_none), Modifier.weight(1f), fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onRest) { Text(stringResource(Res.string.workout_import_change)) }
        }
        ListDivider()
        if (exercise.sets.isEmpty()) {
            Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                val text = exercise.workingWeight?.let {
                    stringResource(Res.string.workout_preview_sets_only, exercise.plannedSets, formatWeight(it))
                } ?: stringResource(Res.string.workout_preview_sets_count, exercise.plannedSets)
                Text(text, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                CountStepper(
                    value = exercise.plannedSets,
                    onMinus = { onSets(-1) },
                    onPlus = { onSets(+1) },
                    minusLabel = stringResource(Res.string.workout_fewer_sets, exercise.name),
                    plusLabel = stringResource(Res.string.workout_more_sets, exercise.name),
                    canMinus = exercise.plannedSets > WorkoutLimits.MIN_SETS,
                    canPlus = exercise.plannedSets < WorkoutLimits.MAX_SETS
                )
            }
            return@ListCard
        }
        Column(Modifier.padding(horizontal = 12.dp)) {
            SetTableHeader()
            exercise.sets.forEach { set ->
                ListDivider()
                val (weight, reps) = loggedSetTexts(set.weight, set.reps,
                    set.weightRight.takeIf { exercise.oneSided }, set.repsRight.takeIf { exercise.oneSided })
                Column(Modifier.clickable { onEditSet(set) }.padding(vertical = 6.dp)) {
                    SetTableRow(Modifier.heightIn(min = 44.dp),
                        number = {
                            Column {
                                Text("${set.setNumber}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (set.isWarmup) Text(stringResource(Res.string.workout_set_warmup), fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        weight = { Text(weight, fontSize = 16.sp) },
                        reps = { Text(reps, fontSize = 16.sp) },
                        action = {
                            Icon(Icons.Default.Edit, stringResource(Res.string.workout_set_edit, set.setNumber),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        })
                    set.restSeconds?.let { Caption(stringResource(Res.string.workout_set_rest_after, RestTime.format(it))) }
                }
            }
            ListDivider()
            val addLabel = stringResource(Res.string.workout_preview_add_set, exercise.name)
            TextButton(onClick = onAddSet, enabled = exercise.sets.size < WorkoutLimits.MAX_SETS,
                modifier = Modifier.semantics { contentDescription = addLabel }) {
                Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.workout_preview_add_set_short))
            }
        }
    }
}

/** The workout's name, cleaned and limited like every other name. */
@Composable
private fun NameDialog(name: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(name) }
    val valid = InputBounds.isValidName(InputBounds.cleanName(text))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.workout_preview_rename)) },
        text = {
            OutlinedTextField(text, { text = it.take(InputBounds.MAX_NAME_LENGTH) }, singleLine = true, isError = !valid,
                label = { Text(stringResource(Res.string.workout_name_label)) },
                shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
        },
        confirmButton = { TextButton(onClick = { onSave(text) }, enabled = valid) { Text(stringResource(Res.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } }
    )
}
