package com.quotafit.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A wrapping row of filter chips, one per item; [leading] draws an optional mark before each label. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChipFlow(
    items: List<T>,
    selected: (T) -> Boolean,
    label: @Composable (T) -> String,
    onClick: (T) -> Unit,
    spacing: Dp = 8.dp,
    leading: (@Composable (T) -> Unit)? = null
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing)) {
        items.forEach { item ->
            FilterChip(selected = selected(item), onClick = { onClick(item) }, label = { Text(label(item)) },
                leadingIcon = leading?.let { { it(item) } })
        }
    }
}
