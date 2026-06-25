package com.quotafit.app.ui.screens.water

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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

    LaunchedEffect(editingLogId) {
        if (editingLogId != null && editingLogId != -1L) {
            viewModel.loadWaterLog(editingLogId)
        }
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
                Text(
                    stringResource(id = R.string.water_amount_label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                OutlinedTextField(
                    value = amountMl,
                    onValueChange = { if (it.all { char -> char.isDigit() }) viewModel.onAmountChanged(it) },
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(250, 500, 750).forEach { amount ->
                        QuickAddChip(
                            amount = amount,
                            onClick = { viewModel.onAmountChanged(amount.toString()) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.height(32.dp))

            QuotaFitPrimaryButton(
                text = stringResource(id = R.string.save_action),
                onClick = {
                    viewModel.saveWaterLog(selectedDateMillis)
                    onNavigateBack()
                },
                enabled = amountMl.isNotEmpty() && (amountMl.toIntOrNull() ?: 0) > 0
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun QuickAddChip(
    amount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp)),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "$amount ${stringResource(id = R.string.ml_suffix)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
