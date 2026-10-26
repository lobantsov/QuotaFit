package com.quotafit.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quotafit.app.R

@Composable
fun DateTimeFields(date: String, onDateChange: (String) -> Unit, time: String, onTimeChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = date, onValueChange = onDateChange, singleLine = true,
            label = { Text(stringResource(R.string.entry_date)) },
            placeholder = { Text("31.12.2026") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = time, onValueChange = onTimeChange, singleLine = true,
            label = { Text(stringResource(R.string.entry_time)) },
            placeholder = { Text("14:30") }, modifier = Modifier.fillMaxWidth())
    }
}
