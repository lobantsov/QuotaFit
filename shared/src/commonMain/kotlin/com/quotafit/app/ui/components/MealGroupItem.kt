package com.quotafit.app.ui.components

import com.quotafit.shared.resources.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.ui.viewmodels.food.MealGroupUiItem

@Composable
fun MealGroupItem(group: MealGroupUiItem, isSelected: Boolean, isSelectionModeActive: Boolean,
    onLongClick: () -> Unit, onClick: () -> Unit, onAddClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors = CardDefaults.cardColors(containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isSelected) NutritionColors.Emerald else NutritionColors.Border),
        shape = RoundedCornerShape(18.dp), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (group.isQuickLogGroup) Icons.Default.Bolt else Icons.Default.Schedule,
                    null, tint = if (group.isQuickLogGroup) NutritionColors.Carbs else NutritionColors.DeepGreen, modifier = Modifier.size(18.dp))
                Text(group.timeString, fontSize = 21.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
                if (group.isQuickLogGroup) Surface(shape = CircleShape, color = NutritionColors.Carbs.copy(alpha = 0.12f), modifier = Modifier.padding(start = 6.dp)) {
                    Text(stringResource(Res.string.design_quick_tag), fontSize = 9.sp, lineHeight = 13.sp, color = NutritionColors.Carbs,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                }
                Spacer(Modifier.weight(1f))
                Text(kcalText(group.totalCalories), fontSize = 23.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(Res.string.calories_suffix), fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(start = 4.dp))
                if (!group.isQuickLogGroup) IconButton(onClick = onAddClick, enabled = !isSelectionModeActive,
                    modifier = Modifier.padding(start = 4.dp).size(40.dp)) {
                    Icon(Icons.Default.Add, stringResource(Res.string.action_add_to_meal))
                }
            }
            MacroPills(group.totalProtein, group.totalFats, group.totalCarbs)
            if (!group.isQuickLogGroup && group.foodsList.isNotBlank()) {
                HorizontalDivider(color = NutritionColors.Border)
                Text(group.foodsList, fontSize = 13.sp, lineHeight = 19.sp)
            }
        }
    }
}
