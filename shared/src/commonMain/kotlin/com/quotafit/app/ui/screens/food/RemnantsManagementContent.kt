package com.quotafit.app.ui.screens.food

import com.quotafit.app.utils.NutritionFormat

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quotafit.app.domain.model.Dish
import com.quotafit.app.ui.components.SelectionMark
import com.quotafit.app.ui.components.selectionBorder
import com.quotafit.app.ui.components.selectionClickable
import com.quotafit.app.ui.components.selectionTint
import com.quotafit.app.ui.viewmodels.food.LogDishPortionViewModel

@Composable
fun RemnantsManagementContent(
    onEditDish: (Dish) -> Unit,
    viewModel: LogDishPortionViewModel
) {
    val dishes by viewModel.availableDishes.collectAsState()
    val selection = viewModel.dishSelection
    LaunchedEffect(dishes) { selection.retain(dishes.map { it.id }) }

    if (dishes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(Res.string.empty_my_meals), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { SelectionHint() }
            items(dishes, key = { it.id }) { dish ->
                val selected = selection.isSelected(dish.id)
                Card(
                    modifier = Modifier.fillMaxWidth().selectionClickable(selection, dish.id) {},
                    border = selectionBorder(selected),
                    colors = CardDefaults.cardColors(containerColor = selectionTint(selected,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selection.active) {
                            SelectionMark(selected)
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dish.name, fontWeight = FontWeight.Bold)
                            Text(stringResource(Res.string.remaining_weight_format, NutritionFormat.fixed(dish.remainingWeight, 1)), style = MaterialTheme.typography.bodySmall)
                        }
                        if (!selection.active) IconButton(onClick = { onEditDish(dish) }) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.action_edit),
                                tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
