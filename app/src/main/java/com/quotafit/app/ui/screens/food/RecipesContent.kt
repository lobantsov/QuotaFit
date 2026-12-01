package com.quotafit.app.ui.screens.food

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quotafit.app.R
import com.quotafit.app.domain.model.Recipe
import com.quotafit.app.ui.viewmodels.food.AddFoodViewModel

@Composable
fun RecipesContent(
    onUseAsTemplate: (Recipe) -> Unit,
    onEditRecipe: (Recipe) -> Unit,
    viewModel: AddFoodViewModel
) {
    var revealedId by remember { mutableStateOf<Long?>(null) }
    val recipes by viewModel.recipes.collectAsState()
    var recipeToDelete by remember { mutableStateOf<Recipe?>(null) }

    if (recipeToDelete != null) {
        AlertDialog(
            onDismissRequest = { recipeToDelete = null },
            title = { Text(stringResource(id = R.string.action_delete)) },
            text = { Text(stringResource(id = R.string.delete_recipe_confirmation)) },
            confirmButton = {
                TextButton(onClick = {
                    recipeToDelete?.let { viewModel.deleteRecipe(it.id) }
                    recipeToDelete = null
                }) {
                    Text(stringResource(id = R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { recipeToDelete = null }) {
                    Text(stringResource(id = R.string.action_cancel))
                }
            }
        )
    }

    if (recipes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(id = R.string.empty_my_meals), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(recipes, key = { it.id }) { recipe ->
                com.quotafit.app.ui.components.SwipeRevealDelete(
                    revealed = revealedId == recipe.id,
                    onRevealedChange = { revealedId = if (it) recipe.id else null },
                    onDelete = { revealedId = null; recipeToDelete = recipe }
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
                            Text(recipe.name, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.recipe_template_hint), style = MaterialTheme.typography.bodySmall)
                        }
                        
                        IconButton(onClick = { onUseAsTemplate(recipe) }) {
                            Icon(Icons.Default.RestaurantMenu, contentDescription = "Use template", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onEditRecipe(recipe) }) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit_recipe_title),
                                tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                }
            }
        }
    }
}
