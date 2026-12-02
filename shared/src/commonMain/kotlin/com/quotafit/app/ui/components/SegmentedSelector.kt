package com.quotafit.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A quiet row of equal options where exactly one is chosen, e.g. a period. */
@Composable
fun <T> SegmentedSelector(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit,
    modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(NutritionColors.Soft).padding(3.dp)
        .selectableGroup(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        options.forEach { option ->
            val chosen = option == selected
            Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                .background(if (chosen) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent)
                .selectable(chosen, role = Role.RadioButton, onClick = { onSelect(option) })
                .padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Text(label(option), fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
