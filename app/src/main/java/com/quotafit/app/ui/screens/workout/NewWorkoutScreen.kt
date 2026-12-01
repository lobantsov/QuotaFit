package com.quotafit.app.ui.screens.workout

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.viewmodels.workout.NewWorkoutViewModel
import com.quotafit.app.ui.viewmodels.workout.formatWeight
import com.quotafit.app.ui.viewmodels.workout.labelRes

@Composable
fun NewWorkoutScreen(
    onBack: () -> Unit,
    onStarted: (Long) -> Unit,
    viewModel: NewWorkoutViewModel = hiltViewModel()
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = { NutritionTopBar(stringResource(R.string.workout_new_title), onBack = onBack) },
        bottomBar = {
            BottomActionBar {
                viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                NutritionButton(stringResource(R.string.workout_start), { viewModel.start(onStarted) }, enabled = viewModel.canStart)
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            OutlinedTextField(
                value = viewModel.name,
                onValueChange = { viewModel.name = it },
                label = { Text(stringResource(R.string.workout_name_label)) },
                placeholder = { Text(stringResource(R.string.workout_name_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(stringResource(R.string.workout_exercises),
                    stringResource(R.string.workout_planned_sets_caption).takeIf { viewModel.items.isNotEmpty() })
                if (viewModel.items.isEmpty()) {
                    Text(stringResource(R.string.workout_empty_plan), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else ListCard {
                    viewModel.items.forEachIndexed { index, item ->
                        if (index > 0) ListDivider()
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val category = stringResource(item.category.labelRes())
                            val subtitle = item.workingWeight?.let {
                                stringResource(R.string.exercise_subtitle, category,
                                    stringResource(R.string.workout_weight_kg, formatWeight(it)))
                            } ?: category
                            RowTitle(item.name, subtitle, Modifier.weight(1f))
                            CountStepper(
                                value = item.plannedSets,
                                onMinus = { viewModel.changeSets(item.exerciseId, -1) },
                                onPlus = { viewModel.changeSets(item.exerciseId, +1) },
                                minusLabel = stringResource(R.string.workout_fewer_sets, item.name),
                                plusLabel = stringResource(R.string.workout_more_sets, item.name),
                                canMinus = item.plannedSets > WorkoutLimits.MIN_SETS,
                                canPlus = item.plannedSets < WorkoutLimits.MAX_SETS
                            )
                            IconButton(onClick = { viewModel.remove(item.exerciseId) }) {
                                Icon(Icons.Default.Close, stringResource(R.string.workout_remove_exercise, item.name),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                QuotaOutlinedButton(stringResource(R.string.workout_add_exercise), { picking = true }, icon = Icons.Default.Add)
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
