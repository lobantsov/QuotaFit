package com.quotafit.app.ui.screens.workout

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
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
    viewModel: ExercisePickerViewModel = hiltViewModel()
) {
    val exercises by viewModel.exercises.collectAsState()
    var creating by rememberSaveable { mutableStateOf(false) }
    val close = { viewModel.clearSelection(); onDismiss() }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.exercise_picker_title), style = MaterialTheme.typography.titleMedium) },
                    navigationIcon = { IconButton(onClick = close) { Icon(Icons.Default.Close, stringResource(R.string.action_cancel)) } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            },
            bottomBar = {
                BottomActionBar {
                    val picked = viewModel.selected - excludedIds
                    NutritionButton(stringResource(R.string.exercise_add_selected, picked.size), {
                        onConfirm(picked.toList())
                        viewModel.clearSelection()
                    }, enabled = picked.isNotEmpty())
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = viewModel.query,
                        onValueChange = { viewModel.query = it },
                        placeholder = { Text(stringResource(R.string.exercise_search)) },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    CategoryFilter(viewModel.category) { viewModel.category = it }
                }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
                    item {
                        if (exercises.isEmpty()) {
                            Text(stringResource(R.string.exercise_picker_empty), color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp))
                        } else ListCard {
                            exercises.forEachIndexed { index, exercise ->
                                if (index > 0) ListDivider()
                                ExerciseCheckRow(exercise, added = exercise.id in excludedIds,
                                    checked = exercise.id in viewModel.selected) { viewModel.toggle(exercise.id) }
                            }
                        }
                    }
                    item {
                        TextButton(onClick = { viewModel.clearError(); creating = true },
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            Text(stringResource(R.string.exercise_create_link), fontSize = 15.sp)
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
            onCreate = { name, category, equipment, weight ->
                viewModel.createExercise(name, category, equipment, weight) { creating = false }
            }
        )
    }
}

@Composable
private fun CategoryFilter(selected: ExerciseCategory?, onSelect: (ExerciseCategory?) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = selected == null, onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.exercise_filter_all)) })
        ExerciseCategory.entries.forEach { category ->
            FilterChip(selected = selected == category, onClick = { onSelect(category) },
                label = { Text(stringResource(category.labelRes())) })
        }
    }
}

@Composable
private fun ExerciseCheckRow(exercise: ExerciseEntity, added: Boolean, checked: Boolean, onToggle: () -> Unit) {
    val subtitle = if (added) stringResource(R.string.exercise_already_added)
    else listOfNotNull(
        stringResource(ExerciseCategory.from(exercise.category).labelRes()),
        stringResource(Equipment.from(exercise.equipment).labelRes()),
        exercise.workingWeight?.let { stringResource(R.string.workout_weight_kg, formatWeight(it)) }
    ).joinToString(" · ")
    Row(Modifier.fillMaxWidth().clickable(enabled = !added, onClick = onToggle).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Checkbox(checked = checked || added, onCheckedChange = { onToggle() }, enabled = !added)
        RowTitle(exercise.name, subtitle, Modifier.weight(1f).padding(vertical = 8.dp))
    }
}
