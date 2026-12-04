package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.koin.compose.viewmodel.koinViewModel
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.viewmodels.workout.ExercisePickerViewModel
import com.quotafit.app.ui.viewmodels.workout.formatWeight
import com.quotafit.app.ui.viewmodels.workout.labelRes
import com.quotafit.app.ui.viewmodels.workout.parseWeight

/** Full-screen list of the exercise catalog with search, a muscle-group filter and multi-select. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerDialog(
    excludedIds: Set<Long>,
    onDismiss: () -> Unit,
    onConfirm: (List<Long>) -> Unit,
    viewModel: ExercisePickerViewModel = koinViewModel()
) {
    val exercises by viewModel.exercises.collectAsState()
    var creating by rememberSaveable { mutableStateOf(false) }
    val deleteSelection = viewModel.deleteSelection
    val close = { viewModel.clearSelection(); deleteSelection.clear(); onDismiss() }
    LaunchedEffect(exercises) { deleteSelection.retain(exercises.map { it.id }) }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                if (deleteSelection.active) SelectionTopBar(deleteSelection.count, deleteSelection::clear,
                    viewModel::deleteSelectedExercises, enabled = !viewModel.busy)
                else TopAppBar(
                    title = { Text(stringResource(Res.string.exercise_picker_title), style = MaterialTheme.typography.titleMedium) },
                    navigationIcon = { IconButton(onClick = close) { Icon(Icons.Default.Close, stringResource(Res.string.action_cancel)) } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            },
            bottomBar = {
                if (!deleteSelection.active) BottomActionBar {
                    val picked = viewModel.selected - excludedIds
                    NutritionButton(stringResource(Res.string.exercise_add_selected, picked.size), {
                        onConfirm(picked.toList())
                        viewModel.clearSelection()
                    }, enabled = picked.isNotEmpty())
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ExerciseSearchField(viewModel.query) { viewModel.query = it }
                    CategoryFilter(viewModel.category, onSelect = { viewModel.category = it })
                    if (!creating) viewModel.error?.let {
                        Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }
                    if (exercises.isNotEmpty()) Caption(stringResource(Res.string.selection_hint))
                }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
                    item {
                        if (exercises.isEmpty()) {
                            Text(stringResource(Res.string.exercise_picker_empty), color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp))
                        } else ListCard {
                            exercises.forEachIndexed { index, exercise ->
                                if (index > 0) ListDivider()
                                ExerciseCheckRow(exercise, added = exercise.id in excludedIds,
                                    checked = exercise.id in viewModel.selected,
                                    selecting = deleteSelection.active,
                                    marked = deleteSelection.isSelected(exercise.id),
                                    clickModifier = Modifier.selectionClickable(deleteSelection, exercise.id,
                                        enabled = exercise.id !in excludedIds) { viewModel.toggle(exercise.id) }
                                ) { viewModel.toggle(exercise.id) }
                            }
                        }
                    }
                    item {
                        TextButton(onClick = { viewModel.clearError(); creating = true },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            Text(stringResource(Res.string.exercise_create_link), fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    }
    if (creating) {
        CreateExerciseDialog(
            busy = viewModel.busy,
            error = viewModel.error,
            initialCategory = viewModel.category ?: ExerciseCategory.LEGS,
            onDismiss = { creating = false },
            onCreate = { draft ->
                viewModel.createExercise(draft.name, draft.category, draft.equipment, draft.workingWeight, draft.oneSided,
                    draft.role, draft.bodyweight, draft.muscles, draft.restSeconds) { creating = false }
            }
        )
    }
}

/** Search field of the exercise lists (picker and catalog). */
@Composable
internal fun ExerciseSearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(query, onQueryChange, singleLine = true,
        placeholder = { Text(stringResource(Res.string.exercise_search)) },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
}

/** Scrolling chips "All" and one per muscle group; [extra] chips follow at the end. */
@Composable
internal fun CategoryFilter(selected: ExerciseCategory?, onSelect: (ExerciseCategory?) -> Unit,
    extra: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = selected == null, onClick = { onSelect(null) },
            label = { Text(stringResource(Res.string.exercise_filter_all)) })
        ExerciseCategory.entries.forEach { category ->
            FilterChip(selected = selected == category, onClick = { onSelect(category) },
                label = { Text(stringResource(category.labelRes())) })
        }
        extra()
    }
}

@Composable
private fun ExerciseCheckRow(exercise: ExerciseEntity, added: Boolean, checked: Boolean, selecting: Boolean,
    marked: Boolean, clickModifier: Modifier, onToggle: () -> Unit) {
    val subtitle = if (added) stringResource(Res.string.exercise_already_added)
    else listOfNotNull(
        stringResource(ExerciseCategory.from(exercise.category).labelRes()),
        stringResource(Equipment.from(exercise.equipment).labelRes()),
        exercise.workingWeight?.let { stringResource(Res.string.workout_weight_kg, formatWeight(it)) }
    ).joinToString(" · ")
    Row(Modifier.fillMaxWidth().background(selectionTint(marked, Color.Transparent)).then(clickModifier)
        .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (selecting) Box(Modifier.minimumInteractiveComponentSize(), contentAlignment = Alignment.Center) { SelectionMark(marked) }
        else Checkbox(checked = checked || added, onCheckedChange = { onToggle() }, enabled = !added)
        RowTitle(exercise.name, subtitle, Modifier.weight(1f).padding(vertical = 8.dp))
    }
}
