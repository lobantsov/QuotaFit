package com.quotafit.app.ui.screens.food

import com.quotafit.shared.resources.*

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
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quotafit.app.domain.model.Recipe
import com.quotafit.app.ui.components.SelectionMark
import com.quotafit.app.ui.components.selectionBorder
import com.quotafit.app.ui.components.selectionClickable
import com.quotafit.app.ui.components.selectionTint
import com.quotafit.app.ui.viewmodels.food.AddFoodViewModel

@Composable
fun RecipesContent(
    onUseAsTemplate: (Recipe) -> Unit,
    onEditRecipe: (Recipe) -> Unit,
    viewModel: AddFoodViewModel
) {
    val recipes by viewModel.recipes.collectAsState()
    val selection = viewModel.recipeSelection
    LaunchedEffect(recipes) { selection.retain(recipes.map { it.id }) }

    if (recipes.isEmpty()) {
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
            items(recipes, key = { it.id }) { recipe ->
                val selected = selection.isSelected(recipe.id)
                Card(
                    modifier = Modifier.fillMaxWidth().selectionClickable(selection, recipe.id) {},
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
                            Text(recipe.name, fontWeight = FontWeight.Bold)
                            Text(stringResource(Res.string.recipe_template_hint), style = MaterialTheme.typography.bodySmall)
                        }
                        if (!selection.active) {
                            IconButton(onClick = { onUseAsTemplate(recipe) }) {
                                Icon(Icons.Default.RestaurantMenu, contentDescription = stringResource(Res.string.recipe_template_hint),
                                    tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onEditRecipe(recipe) }) {
                                Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.edit_recipe_title),
                                    tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Short line above a list that tells how to start selecting items for deletion. */
@Composable
internal fun SelectionHint(modifier: Modifier = Modifier) {
    Text(stringResource(Res.string.selection_hint), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
}
