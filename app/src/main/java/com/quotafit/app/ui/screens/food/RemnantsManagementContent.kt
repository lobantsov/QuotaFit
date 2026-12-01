package com.quotafit.app.ui.screens.food

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quotafit.app.R
import com.quotafit.app.domain.model.Dish
import com.quotafit.app.ui.viewmodels.food.LogDishPortionViewModel

@Composable
fun RemnantsManagementContent(
    onEditDish: (Dish) -> Unit,
    viewModel: LogDishPortionViewModel
) {
    var revealedId by remember { mutableStateOf<Long?>(null) }
    val dishes by viewModel.availableDishes.collectAsState()
    var dishToDelete by remember { mutableStateOf<Dish?>(null) }

    if (dishToDelete != null) {
        AlertDialog(
            onDismissRequest = { dishToDelete = null },
            title = { Text(stringResource(id = R.string.action_delete)) },
            text = { Text(stringResource(id = R.string.delete_dish_confirmation)) },
            confirmButton = {
                TextButton(onClick = {
                    dishToDelete?.let { viewModel.deleteDish(it) }
                    dishToDelete = null
                }) {
                    Text(stringResource(id = R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { dishToDelete = null }) {
                    Text(stringResource(id = R.string.action_cancel))
                }
            }
        )
    }

    if (dishes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(id = R.string.empty_my_meals), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(dishes, key = { it.id }) { dish ->
                com.quotafit.app.ui.components.SwipeRevealDelete(
                    revealed = revealedId == dish.id,
                    onRevealedChange = { revealedId = if (it) dish.id else null },
                    onDelete = { revealedId = null; dishToDelete = dish }
                ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dish.name, fontWeight = FontWeight.Bold)
                            Text(stringResource(id = R.string.remaining_weight_format, dish.remainingWeight), style = MaterialTheme.typography.bodySmall)
                        }
                        
                        IconButton(onClick = { onEditDish(dish) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                        }


                    }
                }
                }
            }
        }
    }
}
