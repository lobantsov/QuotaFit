package com.quotafit.app.ui.screens.water

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.components.QuotaFitCard
import com.quotafit.app.ui.components.QuotaFitPrimaryButton
import com.quotafit.app.ui.components.QuotaFitTimePicker
import com.quotafit.app.ui.viewmodels.water.AddWaterViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWaterScreen(
    onNavigateBack: () -> Unit,
    selectedDateMillis: Long,
    editingLogId: Long? = null,
    viewModel: AddWaterViewModel = hiltViewModel()
) {
    val amountMl by viewModel.amountMl.collectAsState()
    val selectedTime by viewModel.selectedTime.collectAsState()
    
    val customVolumes by viewModel.customVolumes.collectAsState()
    val currentQuickIndex by viewModel.currentQuickWaterIndex.collectAsState()
    
    var revealedVolume by remember { mutableStateOf<Int?>(null) }
    var volumeToDelete by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(editingLogId) {
        if (editingLogId != null && editingLogId != -1L) {
            viewModel.loadWaterLog(editingLogId)
        }
    }

    if (volumeToDelete != null) {
        AlertDialog(
            onDismissRequest = { volumeToDelete = null },
            title = { Text(stringResource(id = R.string.delete_volume_title)) },
            text = { Text(stringResource(id = R.string.delete_volume_message, volumeToDelete!!)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeCustomVolume(volumeToDelete!!)
                    volumeToDelete = null
                }) {
                    Text(stringResource(id = R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { volumeToDelete = null }) {
                    Text(stringResource(id = R.string.action_cancel))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (editingLogId == null || editingLogId == -1L)
                            stringResource(id = R.string.add_water_title)
                        else
                            stringResource(id = R.string.edit_water_title),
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
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            QuotaFitTimePicker(
                timeString = selectedTime,
                onTimeSelected = { viewModel.onTimeChanged(it) }
            )

            Spacer(modifier = Modifier.height(32.dp))

            QuotaFitCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(id = R.string.water_amount_label),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    IconButton(onClick = {
                        val amount = amountMl.toIntOrNull() ?: 0
                        if (amount > 0) viewModel.addCustomVolume(amount)
                    }) {
                        Icon(Icons.Default.Add, "Add custom volume")
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = amountMl,
                    onValueChange = { if (it.all { char -> char.isDigit() } && it.length <= 4) viewModel.onAmountChanged(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("0") },
                    suffix = { Text(stringResource(id = R.string.ml_suffix)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                val selectedAmount = customVolumes.getOrNull(currentQuickIndex) ?: -1

                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    customVolumes.forEach { amount ->
                        key(amount) {
                            com.quotafit.app.ui.components.SwipeRevealDelete(
                                revealed = revealedVolume == amount,
                                onRevealedChange = { revealedVolume = if (it) amount else null },
                                onDelete = { revealedVolume = null; volumeToDelete = amount },
                                modifier = Modifier.width(148.dp)
                            ) {
                                QuickAddChip(amount, amount == selectedAmount, onClick = {
                                    viewModel.onAmountChanged(amount.toString())
                                    viewModel.setCurrentQuickVolume(amount)
                                }, onLongClick = {}, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(32.dp))

            viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            QuotaFitPrimaryButton(
                text = stringResource(id = R.string.save_action),
                onClick = {
                    viewModel.saveWaterLog(selectedDateMillis, onSaved = onNavigateBack)
                },
                enabled = !viewModel.saving && amountMl.isNotEmpty() && (amountMl.toIntOrNull() ?: 0) > 0
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun QuickAddChip(
    amount: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp)),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier.combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$amount ${stringResource(id = R.string.ml_suffix)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}
