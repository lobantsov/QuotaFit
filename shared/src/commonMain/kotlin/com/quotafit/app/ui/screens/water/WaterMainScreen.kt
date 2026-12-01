package com.quotafit.app.ui.screens.water

import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.quotafit.app.ui.components.QuotaFitCard
import com.quotafit.app.ui.components.QuotaFitWeekCalendar
import com.quotafit.app.ui.viewmodels.water.WaterHistoryItem
import com.quotafit.app.ui.viewmodels.water.WaterViewModel
import com.quotafit.app.utils.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterMainScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAddWater: (Long) -> Unit,
    onNavigateToEditWater: (Long, Long) -> Unit,
    viewModel: WaterViewModel = koinViewModel()
) {
    var revealedId by remember { mutableStateOf<Long?>(null) }
    val selectedDate by viewModel.selectedDate.collectAsState()
    val totalWater by viewModel.totalWaterConsumed.collectAsState()
    val targetWater by viewModel.targetWaterMl.collectAsState()
    val waterHistory by viewModel.waterHistory.collectAsState()
    var editingGoal by remember { mutableStateOf(false) }

    if (editingGoal) {
        WaterGoalDialog(
            currentMl = targetWater,
            busy = viewModel.savingGoal,
            error = viewModel.goalError,
            onDismiss = { editingGoal = false; viewModel.clearGoalError() },
            onSave = { viewModel.saveWaterGoal(it) { editingGoal = false } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(Res.string.water_tracking_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val timestamp = DateUtils.getStartOfDay(selectedDate)
                    onNavigateToAddWater(timestamp)
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Water")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            QuotaFitWeekCalendar(
                selectedDate = selectedDate,
                onDateSelected = { viewModel.setSelectedDate(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            QuotaFitCard {
                val progress = if (targetWater > 0) {
                    (totalWater.toFloat() / targetWater.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "$totalWater ${stringResource(Res.string.ml_suffix)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                    Row(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClickLabel = stringResource(Res.string.water_goal_edit)) { editingGoal = true }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${stringResource(Res.string.target_label)} $targetWater",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp).size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                stringResource(Res.string.water_history_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            if (waterHistory.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(Res.string.empty_water_log),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                waterHistory.forEach { item ->
                  key(item.id) {
                    com.quotafit.app.ui.components.ConfirmSwipeDelete(
                        revealed = revealedId == item.id,
                        onRevealedChange = { revealedId = if (it) item.id else null },
                        onDelete = { viewModel.deleteWaterLog(item.id) }
                    ) {
                    WaterHistoryItemRow(
                        item = item,
                        onClick = {
                            val timestamp = DateUtils.getStartOfDay(selectedDate)
                            onNavigateToEditWater(item.id, timestamp)
                        }
                    )
                    }
                  }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun WaterHistoryItemRow(
    item: WaterHistoryItem,
    onClick: () -> Unit
) {
    QuotaFitCard(
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    item.timeString,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${item.amountMl} ${stringResource(Res.string.ml_suffix)}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            }

        }
    }
}
