package com.quotafit.app.ui.screens.workout

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.components.NutritionCard
import com.quotafit.app.ui.components.NutritionIcon
import com.quotafit.app.ui.viewmodels.workout.WorkoutDashboardViewModel

/** Dashboard entry: continues the running workout or starts planning a new one. */
@Composable
fun WorkoutDashboardCard(
    onOpenWorkout: (Long) -> Unit,
    onNewWorkout: () -> Unit,
    viewModel: WorkoutDashboardViewModel = hiltViewModel()
) {
    val active by viewModel.active.collectAsState()
    val running = active
    NutritionCard(onClick = { if (running != null) onOpenWorkout(running.sessionId) else onNewWorkout() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NutritionIcon(Icons.Default.FitnessCenter, MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                if (running != null) {
                    Text(stringResource(R.string.workout_in_progress), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(running.name, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.workout_progress_total, running.doneSets, running.plannedSets),
                        fontSize = 12.sp, lineHeight = 16.sp)
                } else {
                    Text(stringResource(R.string.workout_title), fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.workout_dashboard_hint), fontSize = 12.sp, lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (running != null) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(stringResource(R.string.workout_dashboard_start), color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold)
            }
        }
    }
}
