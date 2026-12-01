package com.quotafit.app.ui.screens.water

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quotafit.app.R
import com.quotafit.app.domain.model.WaterGoal

/** Edits the daily water goal: type a value or move it by one glass with −/+. */
@Composable
fun WaterGoalDialog(
    currentMl: Int,
    busy: Boolean,
    error: Int?,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by rememberSaveable { mutableStateOf(currentMl.toString()) }
    val field = stringResource(R.string.water_goal_field)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.water_goal_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { text = WaterGoal.stepped(text, -1).toString() }, enabled = !busy) {
                        Icon(Icons.Default.Remove, stringResource(R.string.design_decrease, field))
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { input -> if (input.length <= 5 && input.all(Char::isDigit)) text = input },
                        label = { Text(field) },
                        suffix = { Text(stringResource(R.string.ml_suffix)) },
                        singleLine = true,
                        isError = error != null,
                        shape = RoundedCornerShape(12.dp),
                        textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { text = WaterGoal.stepped(text, 1).toString() }, enabled = !busy) {
                        Icon(Icons.Default.Add, stringResource(R.string.design_increase, field))
                    }
                }
                error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }, enabled = !busy && text.isNotBlank()) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
