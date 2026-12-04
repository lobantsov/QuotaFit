package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.quotafit.app.domain.model.SavedWorkout
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.ui.selection.MultiSelection
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.viewmodels.workout.ActiveWorkoutSummary
import com.quotafit.app.ui.viewmodels.workout.NewWorkoutViewModel
import com.quotafit.app.ui.viewmodels.workout.formatWeight
import com.quotafit.app.ui.viewmodels.workout.labelRes

@Composable
fun NewWorkoutScreen(
    onBack: () -> Unit,
    onStarted: (Long) -> Unit,
    viewModel: NewWorkoutViewModel = koinViewModel(),
    running: ActiveWorkoutSummary? = null,
    onFinishRunning: () -> Unit = {},
    onImport: () -> Unit = {},
    onOpenSaved: (Long) -> Unit = {}
) {
    // Only one workout runs at a time: while one does, it is shown on top and starting is off.
    val canStart = viewModel.canStart && running == null
    var picking by rememberSaveable { mutableStateOf(false) }
    val saved by viewModel.saved.collectAsState()
    val selection = viewModel.savedSelection
    LaunchedEffect(saved) { selection.retain(saved.map { it.id }) }
    Scaffold(
        topBar = {
            if (selection.active) SelectionTopBar(selection.count, selection::clear, viewModel::deleteSelectedSaved)
            else NutritionTopBar(stringResource(Res.string.workout_new_title), onBack = onBack)
        },
        bottomBar = {
            BottomActionBar {
                viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuotaOutlinedButton(stringResource(Res.string.workout_save_template),
                        { viewModel.save(asTemplate = true, onSaved = onBack) }, Modifier.weight(1f), enabled = viewModel.canStart)
                    QuotaOutlinedButton(stringResource(Res.string.workout_save_planned),
                        { viewModel.save(asTemplate = false, onSaved = onBack) }, Modifier.weight(1f), enabled = viewModel.canStart)
                }
                NutritionButton(stringResource(Res.string.workout_start), { viewModel.start(onStarted) }, enabled = canStart)
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            running?.let { ActiveWorkoutCard(it, { onStarted(it.sessionId) }, onFinishRunning) }
            if (saved.isNotEmpty()) {
                SavedWorkoutsSection(saved, selection, onOpenSaved)
                SectionHeader(stringResource(Res.string.workout_new_plan))
            }
            OutlinedTextField(
                value = viewModel.name,
                onValueChange = { viewModel.name = it },
                label = { Text(stringResource(Res.string.workout_name_label)) },
                placeholder = { Text(stringResource(Res.string.workout_name_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(stringResource(Res.string.workout_exercises),
                    stringResource(Res.string.workout_planned_sets_caption).takeIf { viewModel.items.isNotEmpty() })
                if (viewModel.items.isEmpty()) {
                    Text(stringResource(Res.string.workout_empty_plan), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else ListCard {
                    ReorderableColumn(viewModel.items, key = { it.exerciseId }, onMove = viewModel::move) { item, index, handle ->
                      Column {
                        if (index > 0) ListDivider()
                        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DragHandle(handle)
                            val category = stringResource(item.category.labelRes())
                            val subtitle = item.workingWeight?.let {
                                stringResource(Res.string.exercise_subtitle, category,
                                    stringResource(Res.string.workout_weight_kg, formatWeight(it)))
                            } ?: category
                            RowTitle(item.name, subtitle, Modifier.weight(1f))
                            CountStepper(
                                value = item.plannedSets,
                                onMinus = { viewModel.changeSets(item.exerciseId, -1) },
                                onPlus = { viewModel.changeSets(item.exerciseId, +1) },
                                minusLabel = stringResource(Res.string.workout_fewer_sets, item.name),
                                plusLabel = stringResource(Res.string.workout_more_sets, item.name),
                                canMinus = item.plannedSets > WorkoutLimits.MIN_SETS,
                                canPlus = item.plannedSets < WorkoutLimits.MAX_SETS
                            )
                            IconButton(onClick = { viewModel.remove(item.exerciseId) }) {
                                Icon(Icons.Default.Close, stringResource(Res.string.workout_remove_exercise, item.name),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                      }
                    }
                }
                QuotaOutlinedButton(stringResource(Res.string.workout_add_exercise), { picking = true }, icon = Icons.Default.Add)
                QuotaOutlinedButton(stringResource(Res.string.workout_import_open), onImport, icon = Icons.Default.ContentPaste)
            }
        }
    }
    if (picking) {
        ExercisePickerDialog(
            excludedIds = viewModel.items.map { it.exerciseId }.toSet(),
            onDismiss = { picking = false },
            onConfirm = { ids -> viewModel.addExercises(ids); picking = false }
        )
    }
}

/** Templates and planned workouts: a tap opens a preview to start from, a long press selects them for deletion. */
@Composable
internal fun SavedWorkoutsSection(saved: List<SavedWorkout>, selection: MultiSelection<Long>, onOpen: (Long) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(stringResource(Res.string.workout_saved_title))
        Text(stringResource(Res.string.workout_saved_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ListCard {
            saved.forEachIndexed { index, item ->
                if (index > 0) ListDivider()
                val subtitle = stringResource(
                    if (item.isTemplate) Res.string.workout_saved_template else Res.string.workout_saved_planned,
                    item.exerciseCount, item.plannedSets)
                val marked = selection.isSelected(item.id)
                NavigationRow(item.name, subtitle,
                    Modifier.background(selectionTint(marked, Color.Transparent))
                        .selectionClickable(selection, item.id) { onOpen(item.id) },
                    showArrow = !selection.active, leading = { if (selection.active) SelectionMark(marked) })
            }
        }
    }
}
