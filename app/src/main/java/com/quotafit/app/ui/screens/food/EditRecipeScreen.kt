package com.quotafit.app.ui.screens.food

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.viewmodels.food.EditRecipeViewModel

@Composable
fun EditRecipeScreen(
    onBack: () -> Unit,
    onAddIngredient: () -> Unit,
    viewModel: EditRecipeViewModel = hiltViewModel()
) {
    var revealedId by remember { mutableStateOf<Long?>(null) }
    Scaffold(
        topBar = { NutritionTopBar(stringResource(R.string.edit_recipe_title), onBack = onBack) },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                NutritionButton(stringResource(R.string.action_save), { viewModel.save(onBack) },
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
                        label = { Text(stringResource(R.string.dish_name_label)) },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Text),
                        modifier = Modifier.fillMaxWidth())
                    Text(stringResource(R.string.recipe_template_hint), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { Text(stringResource(R.string.ingredients_label), style = MaterialTheme.typography.titleMedium,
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
                    Text(stringResource(R.string.add_ingredient_label))
                }
                viewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}
