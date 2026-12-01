package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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
                        LoggedSetRow(set.setNumber, formatWeight(set.weight), set.reps)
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
                    TextButton(onClick = viewModel::addPlannedSet, contentPadding = PaddingValues(horizontal = 4.dp)) {
                        Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.workout_add_set))
                    }
                }
            }
            viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
        }
    }
}
