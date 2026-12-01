package com.quotafit.app.ui.components

import com.quotafit.shared.resources.*

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotaFitTimePicker(
    timeString: String,
    onTimeSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    displayLabel: String? = null,
    enabled: Boolean = true
) {
    var showDialog by remember { mutableStateOf(false) }

    val parts = remember(timeString) { timeString.split(":") }
    val initialHour = remember(parts) { parts.getOrNull(0)?.toIntOrNull() ?: com.quotafit.app.utils.DateUtils.local(kotlin.time.Clock.System.now().toEpochMilliseconds()).hour }
    val initialMinute = remember(parts) { parts.getOrNull(1)?.toIntOrNull() ?: com.quotafit.app.utils.DateUtils.local(kotlin.time.Clock.System.now().toEpochMilliseconds()).minute }

    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .clickable(enabled = enabled) { showDialog = true }
            .padding(horizontal = 32.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = displayLabel ?: timeString,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", timePickerState.hour, timePickerState.minute)
                    onTimeSelected(formattedTime)
                    showDialog = false
                }) {
                    Text(stringResource(Res.string.done))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(Res.string.action_cancel))
                }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }
}