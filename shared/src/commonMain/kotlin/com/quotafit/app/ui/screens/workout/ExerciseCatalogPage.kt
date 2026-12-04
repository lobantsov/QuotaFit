package com.quotafit.app.ui.screens.workout

import com.quotafit.app.domain.model.RestTime
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.navigation.mainTabPagePadding
import com.quotafit.app.ui.viewmodels.workout.ExerciseCatalogViewModel
import com.quotafit.app.ui.viewmodels.workout.formatWeight
import com.quotafit.app.ui.viewmodels.workout.labelRes
import org.jetbrains.compose.resources.stringResource

/** The exercise catalog page: search, muscle-group filter, grouped list, create, edit, delete and restore. */
@Composable
internal fun ExerciseCatalogPage(viewModel: ExerciseCatalogViewModel) {
    val groups by viewModel.groups.collectAsState()
    val usage by viewModel.usage.collectAsState()
    val muscles by viewModel.muscles.collectAsState()
    val category by viewModel.category.collectAsState()
    val showHidden by viewModel.showArchived.collectAsState()
    var query by rememberSaveable { mutableStateOf(viewModel.query) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selection = viewModel.selection
    LaunchedEffect(groups) { selection.retain(groups.flatMap { g -> g.second.map { it.id } }) }

    LazyColumn(Modifier.fillMaxSize(),
        contentPadding = mainTabPagePadding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ExerciseSearchField(query) { query = it; viewModel.query = it } }
        item {
            CategoryFilter(category, viewModel::selectCategory) {
                FilterChip(selected = showHidden, onClick = viewModel::toggleArchived,
                    label = { Text(stringResource(Res.string.exercise_catalog_hidden)) })
            }
        }
        if (!showHidden) item {
            QuotaOutlinedButton(stringResource(Res.string.exercise_catalog_new), { viewModel.clearMessage(); creating = true },
                icon = Icons.Default.Add)
        }
        (viewModel.message ?: viewModel.error)?.let { note ->
            item { Text(stringResource(note), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (groups.isEmpty()) item {
            EmptyNote(stringResource(if (showHidden) Res.string.exercise_catalog_hidden_empty else Res.string.exercise_catalog_empty))
        } else item {
            Caption(stringResource(if (showHidden) Res.string.exercise_catalog_hidden_hint else Res.string.exercise_catalog_hint))
        }
        groups.forEach { (group, exercises) ->
            item(key = "header-${group.name}") { SectionHeader(stringResource(group.labelRes())) }
            item(key = "group-${group.name}") {
                ListCard {
                    exercises.forEachIndexed { index, exercise ->
                        if (index > 0) ListDivider()
                        CatalogRow(exercise, muscles[exercise.id].orEmpty(), usage[exercise.id] ?: 0, selection.takeUnless { showHidden }) {
                            viewModel.clearMessage(); editingId = exercise.id
                        }
                    }
                }
            }
        }
    }

    if (creating) {
        CreateExerciseDialog(viewModel.busy, viewModel.error, category ?: ExerciseCategory.OTHER,
            onDismiss = { creating = false },
            onCreate = { draft ->
                viewModel.save(null, draft.name, draft.category, draft.equipment, draft.workingWeight, draft.oneSided,
                    draft.role, draft.bodyweight, draft.muscles, draft.restSeconds) { creating = false }
            })
    }
    val editing = groups.flatMap { it.second }.firstOrNull { it.id == editingId }
    if (editing != null) {
        CreateExerciseDialog(viewModel.busy, viewModel.error, ExerciseCategory.from(editing.category),
            onDismiss = { editingId = null },
            onCreate = { draft ->
                viewModel.save(editing, draft.name, draft.category, draft.equipment, draft.workingWeight, draft.oneSided,
                    draft.role, draft.bodyweight, draft.muscles, draft.restSeconds) { editingId = null }
            },
            initial = editing,
            usage = usage[editing.id] ?: 0,
            onRestore = if (editing.isArchived) ({ viewModel.restore(editing) { editingId = null } }) else null,
            initialMuscles = muscles[editing.id].orEmpty())
    }
}

@Composable
private fun CatalogRow(exercise: ExerciseEntity, muscles: List<MuscleTarget>, workouts: Int, selection: com.quotafit.app.ui.selection.MultiSelection<Long>?,
    onOpen: () -> Unit) {
    val details = buildList {
        val main = muscles.filter { it.involvement == Involvement.PRIMARY }
        if (main.isNotEmpty()) add(main.map { stringResource(it.muscle.labelRes()) }.joinToString(", "))
        add(stringResource(Equipment.from(exercise.equipment).labelRes()))
        exercise.workingWeight?.let { add(stringResource(Res.string.workout_weight_kg, formatWeight(it))) }
        exercise.restSeconds?.let { add(stringResource(Res.string.exercise_rest_value, RestTime.format(it))) }
        if (exercise.isUnilateral) add(stringResource(Res.string.exercise_one_sided_short))
        if (workouts > 0) add(stringResource(Res.string.exercise_usage, workouts))
    }.joinToString(" · ")
    val marked = selection?.isSelected(exercise.id) == true
    val click = if (selection != null) Modifier.selectionClickable(selection, exercise.id, onClick = onOpen)
        else Modifier.clickable(onClick = onOpen)
    NavigationRow(exercise.name, details, Modifier.background(selectionTint(marked, Color.Transparent)).then(click),
        showArrow = selection?.active != true, leading = { if (selection?.active == true) SelectionMark(marked) })
}
