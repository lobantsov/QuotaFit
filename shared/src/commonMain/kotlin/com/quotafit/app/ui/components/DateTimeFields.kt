package com.quotafit.app.ui.components

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp

@Composable
fun DateTimeFields(date: String, onDateChange: (String) -> Unit, time: String, onTimeChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = date, onValueChange = onDateChange, singleLine = true,
            label = { Text(stringResource(Res.string.entry_date)) },
            placeholder = { Text("31.12.2026") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = time, onValueChange = onTimeChange, singleLine = true,
            label = { Text(stringResource(Res.string.entry_time)) },
            placeholder = { Text("14:30") }, modifier = Modifier.fillMaxWidth())
    }
}
