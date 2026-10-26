package com.quotafit.app.ui.screens.weight

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.domain.model.*
import com.quotafit.app.ui.components.QuotaFitTextField
import com.quotafit.app.ui.viewmodels.weight.WeightViewModel
import com.quotafit.app.utils.InputValues
import java.time.LocalDate
import kotlin.math.abs

internal val WeightPurple = Color(0xFF7950FF)

internal fun BodyMeasure.labelRes() = when (this) {
    BodyMeasure.WAIST -> R.string.measure_waist
    BodyMeasure.HIPS -> R.string.measure_hips
    BodyMeasure.CHEST -> R.string.measure_chest
    BodyMeasure.BICEPS -> R.string.measure_biceps
    BodyMeasure.SHOULDERS -> R.string.measure_shoulders
    BodyMeasure.GLUTES -> R.string.measure_glutes
}

@Composable
internal fun weightDate(timestamp: Long): String {
    val date = InputValues.local(timestamp).toLocalDate()
    return when (date) {
        LocalDate.now() -> stringResource(R.string.weight_today)
        LocalDate.now().minusDays(1) -> stringResource(R.string.weight_yesterday)
        else -> date.format(InputValues.dateFormat)
    }
}

@Composable
private fun weightNumber(value: Double) = stringResource(R.string.weight_number, value)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightScreen(onBack: () -> Unit, viewModel: WeightViewModel = hiltViewModel()) {
    val entries by viewModel.history.collectAsState()
    val profile by viewModel.profileWeight.collectAsState()
    val goal by viewModel.goal.collectAsState()
    var goalDialog by remember { mutableStateOf(false) }
    var goalInput by remember { mutableStateOf("") }
    var revealedId by remember { mutableStateOf<Long?>(null) }
    var deleting by remember { mutableStateOf<Long?>(null) }
    val current = entries.firstOrNull()?.log?.weightKg ?: profile

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.weight_measurements_title), fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background))
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Button(onClick = { viewModel.edit() }, enabled = !viewModel.saving,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).height(54.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.weight_new_entry), fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                WeightSummary(current, entries, goal) {
                    goalInput = goal?.toString() ?: ""
                    goalDialog = true
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.weight_records_title), modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.weight_record_count, entries.size), fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!viewModel.editing) viewModel.error?.let { error ->
                item { Text(stringResource(error), color = MaterialTheme.colorScheme.error) }
            }
            if (entries.isEmpty()) item {
                Text(stringResource(R.string.weight_empty), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp))
            }
            items(entries, key = { it.log.id }) { entry ->
                com.quotafit.app.ui.components.SwipeRevealDelete(
                    revealed = revealedId == entry.log.id,
                    onRevealedChange = { open ->
                        revealedId = if (open) entry.log.id else null
                    },
                    onDelete = { revealedId = null; deleting = entry.log.id },
                    enabled = !viewModel.saving
                ) {
                    WeightHistoryCard(entry, enabled = !viewModel.saving, onClick = {
                        revealedId = null
                        viewModel.edit(entry.log.id)
                    })
                }
            }
        }
    }

    if (viewModel.editing) WeightEntrySheet(viewModel, onDelete = { deleting = viewModel.editingId })

    deleting?.let { id ->
        AlertDialog(onDismissRequest = { if (!viewModel.saving) deleting = null },
            title = { Text(stringResource(R.string.action_delete)) },
            text = { Text(stringResource(R.string.weight_measurements_delete)) },
            confirmButton = { TextButton(enabled = !viewModel.saving, onClick = { viewModel.delete(id); deleting = null }) {
                Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
            } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) } })
    }
    if (goalDialog) AlertDialog(onDismissRequest = { if (!viewModel.saving) goalDialog = false },
        title = { Text(stringResource(R.string.weight_goal)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            QuotaFitTextField(goalInput, { goalInput = it }, stringResource(R.string.settings_weight_label),
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
            Text(stringResource(R.string.weight_goal_hint), style = MaterialTheme.typography.bodySmall)
            viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        } },
        confirmButton = { TextButton(enabled = !viewModel.saving, onClick = {
            viewModel.saveGoal(goalInput) { goalDialog = false }
        }) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = { goalDialog = false }) { Text(stringResource(R.string.action_cancel)) } })
}

@Composable
private fun WeightSummary(current: Double?, entries: List<WeightEntry>, goal: Double?, onGoal: () -> Unit) {
    val change = weeklyWeightChange(entries)
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.weight_current).uppercase(), fontSize = 10.sp, letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                if (change != null) Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)) {
                    Text(stringResource(R.string.weight_change_value, change), color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(current?.let { weightNumber(it) } ?: "—", fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.weight_kg), Modifier.padding(start = 5.dp, bottom = 6.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val latest = entries.firstOrNull()?.log
            Text(if (latest != null) stringResource(R.string.weight_updated,
                weightDate(latest.timestamp), InputValues.local(latest.timestamp).format(InputValues.timeFormat))
                else stringResource(R.string.weight_no_recent_entry), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryStat(stringResource(R.string.weight_week), change?.let { stringResource(R.string.weight_change_value, it) } ?: "—",
                    Modifier.weight(1f), MaterialTheme.colorScheme.primary)
                SummaryStat(stringResource(R.string.weight_goal), goal?.let { stringResource(R.string.weight_value, it) }
                    ?: stringResource(R.string.weight_set_goal), Modifier.weight(1f).clickable(onClick = onGoal))
                SummaryStat(stringResource(R.string.weight_to_goal),
                    if (current != null && goal != null) stringResource(R.string.weight_value, abs(current - goal)) else "—",
                    Modifier.weight(1f), WeightPurple)
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, modifier: Modifier, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Surface(modifier, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.padding(horizontal = 5.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(5.dp))
            Text(value, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = valueColor)
        }
    }
}

@Composable
private fun WeightHistoryCard(entry: WeightEntry, enabled: Boolean, onClick: () -> Unit) {
    val labels = BodyMeasure.entries.associateWith { stringResource(it.labelRes()) }
    val cm = stringResource(R.string.measure_cm)
    Card(onClick = onClick, enabled = enabled, shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(weightNumber(entry.log.weightKg), fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.weight_kg), fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(weightDate(entry.log.timestamp), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Text(InputValues.local(entry.log.timestamp).format(InputValues.timeFormat), fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (entry.measurements.isEmpty()) {
                Text(stringResource(R.string.weight_only), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
            } else {
                val text = buildAnnotatedString {
                    BodyMeasure.entries.filter { entry.measurements.containsKey(it.name) }.forEachIndexed { i, type ->
                        if (i > 0) append(" · ")
                        append(labels[type] + ": ")
                        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                        append(java.text.DecimalFormat("0.##").format(entry.measurements[type.name]) + " " + cm)
                        pop()
                    }
                }
                Text(text, fontSize = 12.sp, lineHeight = 19.sp)
            }
        }
    }
}

@Composable
fun WeightDashboardCard(onClick: () -> Unit, viewModel: WeightViewModel = hiltViewModel()) {
    val entries by viewModel.history.collectAsState()
    val profile by viewModel.profileWeight.collectAsState()
    val latest = entries.firstOrNull()?.log
    val current = latest?.weightKg ?: profile
    Card(onClick = onClick, shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.weight_current).uppercase(), fontSize = 10.sp,
                        letterSpacing = 0.7.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (latest != null) Surface(shape = RoundedCornerShape(5.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)) {
                        Text(weightDate(latest.timestamp), fontSize = 9.sp, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(current?.let { stringResource(R.string.weight_value, it) } ?: "—", fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.weight_dashboard_hint), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(color = WeightPurple.copy(alpha = 0.08f), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Default.MonitorWeight, contentDescription = null, tint = WeightPurple, modifier = Modifier.padding(10.dp).size(23.dp))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.padding(start = 6.dp))
        }
    }
}
