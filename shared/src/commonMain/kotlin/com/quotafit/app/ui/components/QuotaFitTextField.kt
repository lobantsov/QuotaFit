package com.quotafit.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun QuotaFitTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Number,
    onDone: (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            when (keyboardType) {
                KeyboardType.Number, KeyboardType.NumberPassword -> {
                    if (input.all { it.isDigit() }) onValueChange(input)
                }
                KeyboardType.Decimal -> {
                    val sanitized = input.replace(',', '.')
                    if (sanitized.isEmpty()) {
                        onValueChange("")
                    } else {
                        // Regex: optional digits, optional dot, up to 2 decimal places
                        val regex = Regex("^\\d*\\.?\\d{0,2}$")
                        if (sanitized.matches(regex)) {
                            onValueChange(sanitized)
                        }
                    }
                }
                else -> onValueChange(input)
            }
        },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = if (onDone != null) ImeAction.Done else ImeAction.Default
        ),
        keyboardActions = KeyboardActions(onDone = onDone?.let { done -> { done() } }),
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            focusedLabelColor = MaterialTheme.colorScheme.primary
        )
    )
}