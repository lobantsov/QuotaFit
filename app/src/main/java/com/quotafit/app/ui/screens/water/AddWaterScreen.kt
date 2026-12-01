package com.quotafit.app.ui.screens.water

import androidx.compose.foundation.background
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
import com.quotafit.app.ui.components.SelectionMark
import com.quotafit.app.ui.components.SelectionTopBar
import com.quotafit.app.ui.components.selectionClickable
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
    
    val volumeSelection = viewModel.volumeSelection
    LaunchedEffect(customVolumes) { volumeSelection.retain(customVolumes) }

    LaunchedEffect(editingLogId) {
        if (editingLogId != null && editingLogId != -1L) {
            viewModel.loadWaterLog(editingLogId)
        }
    }

    Scaffold(
        topBar = {
            if (volumeSelection.active) SelectionTopBar(volumeSelection.count, volumeSelection::clear,
                { viewModel.removeSelectedVolumes(customVolumes, currentQuickIndex) })
            else TopAppBar(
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

                Text(stringResource(R.string.selection_hint), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    customVolumes.forEach { amount ->
                        key(amount) {
                            QuickAddChip(amount, amount == selectedAmount,
                                clickModifier = Modifier.selectionClickable(volumeSelection, amount) {
                                    viewModel.onAmountChanged(amount.toString())
                                    viewModel.setCurrentQuickVolume(amount)
                                },
                                selecting = volumeSelection.active,
                                marked = volumeSelection.isSelected(amount),
                                modifier = Modifier.width(148.dp))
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
    clickModifier: Modifier,
    selecting: Boolean,
    marked: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp)),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = if (marked || (isSelected && !selecting)) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().then(clickModifier),
            contentAlignment = Alignment.Center
        ) {
            if (selecting) SelectionMark(marked, Modifier.align(Alignment.CenterStart).padding(start = 10.dp), size = 20.dp)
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
