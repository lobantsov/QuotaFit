package com.quotafit.app.ui.screens.food

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.quotafit.app.R
import com.quotafit.app.ui.components.QuotaFitCard
import com.quotafit.app.ui.components.QuotaFitPrimaryButton
import com.quotafit.app.ui.components.QuotaFitTextField
import com.quotafit.app.ui.viewmodels.food.CreateDishViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun CreateDishContent(
    onNavigateToAddIngredient: () -> Unit,
    onEditIngredient: (Long, Double) -> Unit,
    viewModel: CreateDishViewModel
) {
    var revealedIngredient by remember { mutableStateOf<Long?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(key1 = true) {
        viewModel.error.collectLatest { errorRes ->
            errorRes?.let {
                snackbarHostState.showSnackbar(context.getString(it))
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Spacer(modifier = Modifier.height(16.dp))
                
                QuotaFitCard {
                    QuotaFitTextField(
                        value = viewModel.dishName,
                        onValueChange = { viewModel.dishName = it },
                        label = stringResource(id = R.string.dish_name_label),
                        keyboardType = KeyboardType.Text
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    QuotaFitTextField(
                        value = viewModel.cookedWeight,
                        onValueChange = { viewModel.cookedWeight = it },
                        label = stringResource(id = R.string.cooked_weight_label),
                        keyboardType = KeyboardType.Decimal
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(id = R.string.save_as_recipe_label),
                            modifier = Modifier.weight(1f),
                            color = if (viewModel.isFromRecipe) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = viewModel.saveAsRecipe,
                            onCheckedChange = { viewModel.saveAsRecipe = it },
                            enabled = !viewModel.isFromRecipe
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                
                Text(stringResource(id = R.string.ingredients_label), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                
                Spacer(modifier = Modifier.height(8.dp))
                
                if (viewModel.ingredients.any { it.weightGrams <= 0 }) {
                    Text(stringResource(R.string.dish_ingredients_required), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                }
                viewModel.ingredients.forEach { ingredient ->
                    key(ingredient.productId) {
                        com.quotafit.app.ui.components.ConfirmSwipeDelete(
                            revealed = revealedIngredient == ingredient.productId,
                            onRevealedChange = { revealedIngredient = if (it) ingredient.productId else null },
                            onDelete = { viewModel.removeIngredient(ingredient.productId) },
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Card(
                                onClick = {
                                    revealedIngredient = null
                                    onEditIngredient(ingredient.productId, ingredient.weightGrams)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ingredient.productName, fontWeight = FontWeight.SemiBold)
                                        Text(if (ingredient.weightGrams > 0) stringResource(id = R.string.grams_format, ingredient.weightGrams.toInt())
                                            else stringResource(R.string.ingredient_quantity_required), style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (ingredient.weightGrams <= 0) {
                                        Icon(Icons.Default.Add, contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(12.dp).size(24.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                
                OutlinedButton(
                    onClick = onNavigateToAddIngredient,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(id = R.string.add_ingredient_label))
                }
            }

            QuotaFitPrimaryButton(
                text = stringResource(id = R.string.action_save),
                enabled = viewModel.canSave,
                onClick = { viewModel.saveDish() },
                modifier = Modifier.padding(vertical = 24.dp)
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
