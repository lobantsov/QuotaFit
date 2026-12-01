package com.quotafit.app.ui.screens.food

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.viewmodels.food.EditRecipeViewModel

@Composable
fun EditRecipeScreen(
    onBack: () -> Unit,
    onAddIngredient: () -> Unit,
    viewModel: EditRecipeViewModel = koinViewModel()
) {
    var revealedId by remember { mutableStateOf<Long?>(null) }
    Scaffold(
        topBar = { NutritionTopBar(stringResource(Res.string.edit_recipe_title), onBack = onBack) },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                NutritionButton(stringResource(Res.string.action_save), { viewModel.save(onBack) },
                    Modifier.navigationBarsPadding().imePadding().padding(16.dp), enabled = viewModel.canSave)
            }
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                NutritionCard {
                    OutlinedTextField(value = viewModel.name, onValueChange = { viewModel.name = it },
                        enabled = viewModel.ready && !viewModel.busy, singleLine = true,
                        label = { Text(stringResource(Res.string.dish_name_label)) },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Text),
                        modifier = Modifier.fillMaxWidth())
                    Text(stringResource(Res.string.recipe_template_hint), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { Text(stringResource(Res.string.ingredients_label), style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold) }
            items(viewModel.ingredients, key = { it.productId }) { ingredient ->
                ConfirmSwipeDelete(revealedId == ingredient.productId,
                    { revealedId = if (it) ingredient.productId else null },
                    { viewModel.removeIngredient(ingredient.productId) }) {
                    Card(modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                        Text(ingredient.productName, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(16.dp))
                    }
                }
            }
            item {
                OutlinedButton(onClick = onAddIngredient, enabled = viewModel.ready && !viewModel.busy,
                    modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.add_ingredient_label))
                }
                viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}
