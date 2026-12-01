package com.quotafit.app.ui.screens.food

import com.quotafit.app.utils.NutritionFormat

import com.quotafit.shared.resources.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.viewmodels.food.AddFoodViewModel
import com.quotafit.app.ui.viewmodels.food.LogDishPortionViewModel
import kotlinx.coroutines.launch
import java.text.DecimalFormat

@Composable
fun AddFoodScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCreateFood: (Long) -> Unit,
    onNavigateToSetPortion: (Long) -> Unit,
    onNavigateToLogMeal: () -> Unit,
    onNavigateToQuickAdd: () -> Unit,
    onNavigateToDishManagement: () -> Unit,
    viewModel: AddFoodViewModel = koinViewModel(),
    logDishPortionViewModel: LogDishPortionViewModel = koinViewModel(),
    isIngredientSelection: Boolean = false,
    initialDateMillis: Long = -1L,
    initialTime: String? = null,
    onNavigateToSettings: (() -> Unit)? = null,
    existingIngredientIds: Set<Long> = emptySet(),
    onSaveIngredients: () -> Unit = onNavigateBack,
    ingredientSaveEnabled: Boolean = true
) {
    LaunchedEffect(initialDateMillis, initialTime) { logDishPortionViewModel.initializeDate(initialDateMillis, initialTime) }
    val preferredTime by viewModel.preferredMealTime.collectAsState()
    var defaultTimeApplied by remember { mutableStateOf(false) }
    val products by viewModel.filteredProducts.collectAsState()
    val dishes by viewModel.availableDishes.collectAsState()
    val selected by viewModel.selectedProducts.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val productSelection = viewModel.productSelection
    val dishSelection = viewModel.dishSelection
    val pager = rememberPagerState { if (isIngredientSelection) 1 else 2 }
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(preferredTime) {
        if (initialTime == null && preferredTime != null && !defaultTimeApplied && expanded == null) {
            logDishPortionViewModel.time = preferredTime!!
            defaultTimeApplied = true
        }
    }
    var sortMenu by remember { mutableStateOf(false) }
    var byCalories by remember { mutableStateOf(false) }
    val visibleDishes = dishes.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
    val visibleProducts = if (byCalories) products.sortedBy { it.calories } else products.sortedBy { it.name.lowercase() }
    LaunchedEffect(visibleProducts) { productSelection.retain(visibleProducts.map { it.id }) }
    LaunchedEffect(visibleDishes) { dishSelection.retain(visibleDishes.map { it.id }) }
    LaunchedEffect(pager.currentPage) { productSelection.clear(); dishSelection.clear() }
    LaunchedEffect(dishSelection.active) { if (dishSelection.active) expanded = null }
    LaunchedEffect(Unit) {
        logDishPortionViewModel.saveSuccess.collect { success ->
            if (success) { expanded = null; logDishPortionViewModel.portionWeight = ""; onNavigateBack() }
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val productDeleteError = viewModel.productDeleteError?.let { stringResource(it) }
    LaunchedEffect(productDeleteError) {
        if (productDeleteError != null) {
            snackbarHostState.showSnackbar(productDeleteError)
            viewModel.clearProductDeleteError()
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (productSelection.active) SelectionTopBar(productSelection.count, productSelection::clear,
                { viewModel.deleteSelectedProducts(visibleProducts) }, enabled = !viewModel.deletingSelection)
            else if (dishSelection.active) SelectionTopBar(dishSelection.count, dishSelection::clear,
                { viewModel.deleteSelectedDishes(visibleDishes) })
            else NutritionTopBar(stringResource(Res.string.add_food_title), onNavigateBack, onNavigateToSettings)
        },
        bottomBar = {
            if (isIngredientSelection) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    NutritionButton(stringResource(Res.string.action_save), onSaveIngredients,
                        Modifier.navigationBarsPadding().padding(16.dp), enabled = ingredientSaveEnabled,
                        icon = Icons.Default.Check)
                }
            } else if (selected.isNotEmpty() && pager.currentPage == 0 && !productSelection.active)
                Surface(color = MaterialTheme.colorScheme.background) {
                    NutritionButton(stringResource(Res.string.btn_next), onNavigateToLogMeal,
                        Modifier.navigationBarsPadding().padding(16.dp), icon = Icons.AutoMirrored.Filled.ArrowForward)
                }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onNavigateToCreateFood(-1L) }) {
                    Icon(Icons.Default.AddCircleOutline, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.design_new_product), fontWeight = FontWeight.Bold)
                }
            }
            TextField(value = query, onValueChange = viewModel::onSearchQueryChanged, singleLine = true,
                placeholder = { Text(stringResource(if (pager.currentPage == 0) Res.string.search_products else Res.string.search_meals), fontSize = 13.sp, lineHeight = 17.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                    Icon(Icons.Default.Close, stringResource(Res.string.design_clear_search))
                } },
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(focusedContainerColor = NutritionColors.Soft, unfocusedContainerColor = NutritionColors.Soft,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            if (!isIngredientSelection) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(onClick = onNavigateToDishManagement, shape = RoundedCornerShape(16.dp),
                        color = NutritionColors.Protein.copy(alpha = 0.05f), modifier = Modifier.weight(1f)) {
                        Row(Modifier.heightIn(min = 58.dp).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SoupKitchen, null, tint = NutritionColors.DeepGreen, modifier = Modifier.size(20.dp))
                            Text(stringResource(Res.string.action_add_custom), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(onClick = onNavigateToQuickAdd, shape = RoundedCornerShape(16.dp),
                        color = NutritionColors.Protein.copy(alpha = 0.05f), modifier = Modifier.weight(1f)) {
                        Row(Modifier.heightIn(min = 58.dp).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Bolt, null, tint = NutritionColors.Carbs, modifier = Modifier.size(20.dp))
                            Text(stringResource(Res.string.quick_add_title), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(shape = RoundedCornerShape(18.dp), color = NutritionColors.Protein.copy(alpha = 0.08f)) {
                    Row(Modifier.fillMaxWidth().padding(4.dp)) {
                        listOf(stringResource(Res.string.tab_my_foods) to products.size, stringResource(Res.string.tab_my_meals) to visibleDishes.size)
                            .forEachIndexed { index, (label, count) ->
                                Surface(onClick = { scope.launch { pager.animateScrollToPage(index) } },
                                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp),
                                    color = if (pager.currentPage == index) MaterialTheme.colorScheme.surface else Color.Transparent) {
                                    Row(Modifier.padding(vertical = 13.dp), horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Text(label, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold)
                                        Text(" $count", color = if (pager.currentPage == index) NutritionColors.DeepGreen else NutritionColors.Protein)
                                    }
                                }
                            }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.selection_hint), fontSize = 10.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                if (pager.currentPage == 0) Box {
                    TextButton(onClick = { sortMenu = true }, contentPadding = PaddingValues(4.dp)) {
                        Text(stringResource(if (byCalories) Res.string.design_sort_calories else Res.string.design_sort_name), fontSize = 10.sp, lineHeight = 14.sp)
                    }
                    DropdownMenu(sortMenu, { sortMenu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(Res.string.design_sort_name)) }, onClick = { byCalories = false; sortMenu = false })
                        DropdownMenuItem(text = { Text(stringResource(Res.string.design_sort_calories)) }, onClick = { byCalories = true; sortMenu = false })
                    }
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f),
                userScrollEnabled = !productSelection.active && !dishSelection.active) { page ->
                if (page == 0) {
                    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                        if (visibleProducts.isEmpty()) item { Text(stringResource(if (query.isBlank()) Res.string.empty_my_foods else Res.string.no_search_results),
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp)) }
                        items(visibleProducts, key = { it.id }) { product ->
                            ProductCatalogCard(product, selected[product.id],
                                modifier = Modifier.selectionClickable(productSelection, product.id) {
                                    if (product.id !in existingIngredientIds) onNavigateToSetPortion(product.id)
                                },
                                selecting = productSelection.active,
                                markedForDelete = productSelection.isSelected(product.id),
                                onCheck = { checked -> if (checked) onNavigateToSetPortion(product.id) else viewModel.deselectProduct(product.id) },
                                onEdit = { onNavigateToCreateFood(product.id) },
                                alreadyAdded = product.id in existingIngredientIds)
                        }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
                        if (visibleDishes.isEmpty()) item { Text(stringResource(if (query.isBlank()) Res.string.empty_my_meals else Res.string.no_search_results)) }
                        items(visibleDishes, key = { it.id }) { dish ->
                            val marked = dishSelection.isSelected(dish.id)
                            Card(modifier = Modifier.fillMaxWidth().selectionClickable(dishSelection, dish.id) {
                                expanded = if (expanded == dish.id) null else dish.id
                                logDishPortionViewModel.selectedDish = dish
                            },
                                shape = RoundedCornerShape(18.dp), border = selectionBorder(marked, BorderStroke(1.dp, NutritionColors.Border)),
                                colors = CardDefaults.cardColors(containerColor = selectionTint(marked, MaterialTheme.colorScheme.surface))) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (dishSelection.active) {
                                            SelectionMark(marked)
                                            Spacer(Modifier.width(12.dp))
                                        }
                                        Column(Modifier.weight(1f)) {
                                            Text(dish.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 21.sp)
                                            Text(stringResource(Res.string.remaining_weight_format, NutritionFormat.fixed(dish.remainingWeight, 1)), fontSize = 12.sp, lineHeight = 16.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (!dishSelection.active) IconButton(onClick = {
                                            expanded = if (expanded == dish.id) null else dish.id; logDishPortionViewModel.selectedDish = dish
                                        }) { Icon(Icons.Default.ExpandMore, stringResource(Res.string.design_show_portion)) }
                                    }
                                    if (expanded == dish.id) {
                                        QuotaFitTextField(logDishPortionViewModel.portionWeight, { logDishPortionViewModel.portionWeight = it },
                                            stringResource(Res.string.portion_weight_label), keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                                        DateTimeFields(logDishPortionViewModel.date, { logDishPortionViewModel.date = it },
                                            logDishPortionViewModel.time, { logDishPortionViewModel.time = it })
                                        logDishPortionViewModel.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
                                        NutritionButton(stringResource(Res.string.log_portion_action), logDishPortionViewModel::logPortion,
                                            enabled = !logDishPortionViewModel.saving && logDishPortionViewModel.portionWeight.isNotBlank())
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductCatalogCard(product: ProductEntity, servings: Double?, modifier: Modifier,
    selecting: Boolean, markedForDelete: Boolean, onCheck: (Boolean) -> Unit, onEdit: () -> Unit,
    alreadyAdded: Boolean = false) {
    val selected = servings != null || alreadyAdded
    val format = remember { DecimalFormat("0.#") }
    Card(modifier = Modifier.fillMaxWidth().then(modifier),
        shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = selectionTint(markedForDelete, MaterialTheme.colorScheme.surface)),
        border = selectionBorder(markedForDelete, BorderStroke(1.dp, NutritionColors.Border)),
        elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                if (selecting) Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { SelectionMark(markedForDelete) }
                else Checkbox(selected, onCheckedChange = onCheck, enabled = !alreadyAdded, modifier = Modifier.size(36.dp))
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(product.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 21.sp)
                    Text(stringResource(Res.string.design_per_100, kcalText(product.calories)), fontSize = 12.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (selected) Surface(shape = RoundedCornerShape(12.dp), color = NutritionColors.Emerald.copy(alpha = 0.08f)) {
                        Text(if (alreadyAdded) stringResource(Res.string.ingredient_already_added)
                            else stringResource(Res.string.design_selected_portion, format.format(servings), format.format((servings ?: 0.0) * 100)),
                            color = NutritionColors.DeepGreen, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                    }
                }
                if (!selecting) IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Edit, stringResource(Res.string.design_edit_product),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }
            MacroPills(product.proteins, product.fats, product.carbohydrates)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.Bottom) {
                Text(kcalText(product.calories * (servings ?: 1.0)), fontSize = 23.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
                Text(" " + stringResource(Res.string.calories_suffix), fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
    }
}
