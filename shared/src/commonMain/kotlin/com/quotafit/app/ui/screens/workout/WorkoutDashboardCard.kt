package com.quotafit.app.ui.screens.workout

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.quotafit.app.ui.components.NutritionButton
import com.quotafit.app.ui.components.QuotaOutlinedButton
import com.quotafit.app.ui.viewmodels.workout.ActiveWorkoutSummary
import com.quotafit.app.ui.components.NutritionCard
import com.quotafit.app.ui.components.NutritionIcon
import com.quotafit.app.ui.format.DateFormatting
import com.quotafit.app.ui.viewmodels.workout.WorkoutDashboardViewModel
import com.quotafit.app.ui.viewmodels.workout.WorkoutHistoryViewModel
import com.quotafit.app.utils.DateUtils

/**
 * The running workout with its progress: continue it, or finish it (after a confirmation)
 * with the sets logged so far. Shown wherever a new workout could be started.
 */
@Composable
fun ActiveWorkoutCard(running: ActiveWorkoutSummary, onContinue: () -> Unit, onFinish: () -> Unit) {
    var confirmFinish by rememberSaveable { mutableStateOf(false) }
    NutritionCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NutritionIcon(Icons.Default.FitnessCenter, MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(stringResource(Res.string.workout_in_progress), fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(running.name, fontWeight = FontWeight.Bold)
                    Text(stringResource(Res.string.workout_progress_total, running.doneSets, running.plannedSets),
                        fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuotaOutlinedButton(stringResource(Res.string.workout_finish_short), { confirmFinish = true }, Modifier.weight(1f))
                NutritionButton(stringResource(Res.string.workout_continue_short), onContinue, Modifier.weight(1f))
            }
        }
    }
    if (confirmFinish) {
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text(stringResource(Res.string.workout_finish_confirm_title)) },
            text = { Text(stringResource(Res.string.workout_finish_confirm_text, running.doneSets, running.plannedSets)) },
            confirmButton = {
                TextButton(onClick = { confirmFinish = false; onFinish() }) { Text(stringResource(Res.string.workout_finish)) }
            },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text(stringResource(Res.string.action_cancel)) } }
        )
    }
}

/**
 * Dashboard entry: a tap opens the workouts section, the button starts a workout
 * (or continues the running one).
 */
@Composable
fun WorkoutDashboardCard(
    onOpenWorkouts: () -> Unit,
    onOpenWorkout: (Long) -> Unit,
    onNewWorkout: () -> Unit,
    viewModel: WorkoutDashboardViewModel = koinViewModel(),
    historyViewModel: WorkoutHistoryViewModel = koinViewModel()
) {
    val active by viewModel.active.collectAsState()
    val history by historyViewModel.history.collectAsState()
    val running = active
    NutritionCard(onClick = onOpenWorkouts) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NutritionIcon(Icons.Default.FitnessCenter, MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    if (running != null) {
                        Text(stringResource(Res.string.workout_in_progress), fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(running.name, fontWeight = FontWeight.Bold)
                        Text(stringResource(Res.string.workout_progress_total, running.doneSets, running.plannedSets),
                            fontSize = 12.sp, lineHeight = 16.sp)
                    } else {
                        Text(stringResource(Res.string.workout_title), fontWeight = FontWeight.Bold)
                        val last = history.firstOrNull()
                        Text(if (last == null) stringResource(Res.string.workout_dashboard_hint)
                            else stringResource(Res.string.workout_history_dashboard_summary, history.size,
                                DateFormatting.dayMonth(DateUtils.toLocalDate(last.startTime))),
                            fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (running != null) NutritionButton(stringResource(Res.string.workout_continue), { onOpenWorkout(running.sessionId) })
            else NutritionButton(stringResource(Res.string.workout_start), onNewWorkout)
        }
    }
}
