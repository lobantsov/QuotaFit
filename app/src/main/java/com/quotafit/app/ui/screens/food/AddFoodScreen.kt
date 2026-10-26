package com.quotafit.app.ui.screens.food

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.quotafit.app.R
import com.quotafit.app.ui.components.ActionItem
import com.quotafit.app.ui.components.HighlightedText
import com.quotafit.app.ui.components.QuotaFitPrimaryButton
import com.quotafit.app.ui.components.QuotaFitSlidingTabs
import com.quotafit.app.ui.viewmodels.food.AddFoodViewModel
import com.quotafit.app.ui.viewmodels.food.LogDishPortionViewModel
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun AddFoodScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCreateFood: (Long) -> Unit,
    onNavigateToSetPortion: (Long) -> Unit,
    onNavigateToLogMeal: () -> Unit,
    onNavigateToQuickAdd: () -> Unit,
    onNavigateToDishManagement: () -> Unit,
    viewModel: AddFoodViewModel = hiltViewModel(),
    logDishPortionViewModel: LogDishPortionViewModel = hiltViewModel(),
    isIngredientSelection: Boolean = false,
    initialDateMillis: Long = -1L,
    initialTime: String? = null
) {
    LaunchedEffect(initialDateMillis, initialTime) {
        logDishPortionViewModel.initializeDate(initialDateMillis, initialTime)
    }
    val pagerState = rememberPagerState(pageCount = { if (isIngredientSelection) 1 else 2 })
    val coroutineScope = rememberCoroutineScope()

    var showMenu by remember { mutableStateOf(false) }

    var isSearchActive by remember { mutableStateOf(false) }
    val searchQuery by viewModel.searchQuery.collectAsState()
    val productsList by viewModel.filteredProducts.collectAsState()
    val availableDishes by viewModel.availableDishes.collectAsState()
    val selectedProducts by viewModel.selectedProducts.collectAsState()
    val deleteModeProductId by viewModel.deleteModeProductId.collectAsState()
    val deleteModeRecipeId by viewModel.deleteModeRecipeId.collectAsState()
    val deleteModeDishId by viewModel.deleteModeDishId.collectAsState()

    var expandedDishId by remember { mutableStateOf<Long?>(null) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(key1 = true) {
        logDishPortionViewModel.saveSuccess.collectLatest { success ->
            if (success) {
                expandedDishId = null
                logDishPortionViewModel.portionWeight = ""
                onNavigateBack()
            }
        }
    }

    BackHandler(enabled = isSearchActive) {
        isSearchActive = false
        viewModel.onSearchQueryChanged("")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedProducts.isNotEmpty()) {
                            stringResource(id = R.string.items_selected, selectedProducts.size)
                        } else {
                            stringResource(id = R.string.add_food_title)
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { onNavigateToCreateFood(-1L) }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(id = R.string.create_food_title),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(id = R.string.action_more),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.action_custom_target)) },
                                onClick = { showMenu = false }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = selectedProducts.isNotEmpty() && pagerState.currentPage == 0,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.background,
                    tonalElevation = 8.dp
                ) {
                    QuotaFitPrimaryButton(
                        text = stringResource(id = R.string.btn_next),
                        onClick = onNavigateToLogMeal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp)
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            AnimatedContent(
                targetState = isSearchActive,
                transitionSpec = {
                    if (targetState) {
                        (slideInHorizontally(animationSpec = tween(300)) { width -> width } + fadeIn()).togetherWith(
                            slideOutHorizontally(animationSpec = tween(300)) { width -> -width } + fadeOut())
                    } else {
                        (slideInHorizontally(animationSpec = tween(300)) { width -> -width } + fadeIn()).togetherWith(
                            slideOutHorizontally(animationSpec = tween(300)) { width -> width } + fadeOut())
                    }
                },
                label = "SearchAnimation"
            ) { searchActive ->
                if (searchActive) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(128.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.onSearchQueryChanged(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .focusRequester(focusRequester),
                                placeholder = {
                                    Text(
                                        text = if (pagerState.currentPage == 0) {
                                            stringResource(id = R.string.search_products)
                                        } else {
                                            stringResource(id = R.string.search_meals)
                                        }
                                    )
                                },
                                leadingIcon = {
                                    IconButton(onClick = {
                                        isSearchActive = false
                                        viewModel.onSearchQueryChanged("")
                                        keyboardController?.hide()
                                    }) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Back"
                                        )
                                    }
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                )
                            )

                            LaunchedEffect(Unit) {
                                focusRequester.requestFocus()
                            }
                        }
                    }
                } else {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(128.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = stringResource(id = R.string.add_food_hint),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ActionItem(
                                    icon = Icons.Default.Search,
                                    text = stringResource(id = R.string.action_search),
                                    onClick = { isSearchActive = true },
                                    modifier = Modifier.weight(1f)
                                )

                                ActionItem(
                                    icon = Icons.Default.Restaurant,
                                    text = stringResource(id = R.string.action_add_custom),
                                    onClick = { onNavigateToDishManagement() },
                                    modifier = Modifier.weight(1f)
                                )

                                ActionItem(
                                    icon = Icons.Default.Bolt,
                                    text = stringResource(id = R.string.quick_add_title),
                                    onClick = { onNavigateToQuickAdd() },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            QuotaFitSlidingTabs(
                pagerState = pagerState,
                coroutineScope = coroutineScope,
                titles = if (isIngredientSelection) {
                    listOf(stringResource(id = R.string.tab_my_foods))
                } else {
                    listOf(
                        stringResource(id = R.string.tab_my_foods),
                        stringResource(id = R.string.tab_my_meals)
                    )
                }
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) { page ->
                if (page == 0) {
                    if (productsList.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isNotEmpty()) stringResource(id = R.string.no_search_results) else stringResource(
                                    id = R.string.empty_my_foods
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 16.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(productsList, key = { it.id }) { product ->
                                val isSelected = selectedProducts.containsKey(product.id)
                                val servingSize = selectedProducts[product.id]

                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                        }
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {
                                                if (deleteModeProductId != null) {
                                                    viewModel.setDeleteMode(null)
                                                } else {
                                                    onNavigateToSetPortion(product.id)
                                                }
                                            },
                                            onLongClick = {
                                                viewModel.setDeleteMode(product.id)
                                            }
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Checkbox(
                                                checked = isSelected,
                                                onCheckedChange = { checked ->
                                                    if (checked) {
                                                        onNavigateToSetPortion(product.id)
                                                    } else {
                                                        viewModel.deselectProduct(product.id)
                                                    }
                                                },
                                                colors = CheckboxDefaults.colors(
                                                    checkedColor = colorResource(id = R.color.qf_green_primary),
                                                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )

                                            Spacer(modifier = Modifier.width(8.dp))

                                            Column {
                                                HighlightedText(
                                                    text = product.name,
                                                    query = searchQuery,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))

                                                Text(
                                                    text = if (isSelected && servingSize != null) {
                                                        stringResource(
                                                            id = R.string.food_selected_subtitle,
                                                            (product.calories * servingSize).toInt(),
                                                            stringResource(id = R.string.calories_suffix),
                                                            servingSize,
                                                            stringResource(id = R.string.serving_full)
                                                        )
                                                    } else {
                                                        stringResource(
                                                            id = R.string.food_unselected_subtitle,
                                                            product.calories.toInt(),
                                                            stringResource(id = R.string.calories_suffix),
                                                            product.proteins.toInt(),
                                                            product.fats.toInt(),
                                                            product.carbohydrates.toInt()
                                                        )
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        val isDeleteMode = deleteModeProductId == product.id

                                        IconButton(onClick = {
                                            if (isDeleteMode) {
                                                viewModel.deleteProduct(product)
                                            } else {
                                                onNavigateToCreateFood(product.id)
                                            }
                                        }) {
                                            Icon(
                                                imageVector = if (isDeleteMode) Icons.Default.Delete else Icons.Default.Edit,
                                                contentDescription = if (isDeleteMode) "Delete product" else "Edit product",
                                                tint = if (isDeleteMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (availableDishes.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (searchQuery.isNotEmpty()) stringResource(id = R.string.no_search_results) else stringResource(
                                    id = R.string.empty_my_meals
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 16.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(availableDishes, key = { it.id }) { dish ->
                                val isDeleteMode = deleteModeDishId == dish.id
                                val isExpanded = expandedDishId == dish.id

                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isDeleteMode) {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                        }
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {
                                                if (deleteModeDishId != null) {
                                                    viewModel.setDishDeleteMode(null)
                                                } else {
                                                    expandedDishId = if (isExpanded) null else dish.id
                                                    if (!isExpanded) {
                                                        logDishPortionViewModel.selectedDish = dish
                                                    }
                                                }
                                            },
                                            onLongClick = {
                                                viewModel.setDishDeleteMode(dish.id)
                                            }
                                        )
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = dish.name,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                )
                                                Text(
                                                    text = stringResource(id = R.string.remaining_weight_format, dish.remainingWeight),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            
                                            IconButton(onClick = {
                                                if (isDeleteMode) {
                                                    viewModel.deleteDish(dish)
                                                } else {
                                                    expandedDishId = if (isExpanded) null else dish.id
                                                    if (!isExpanded) {
                                                        logDishPortionViewModel.selectedDish = dish
                                                    }
                                                }
                                            }) {
                                                Icon(
                                                    imageVector = if (isDeleteMode) Icons.Default.Delete else if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    tint = if (isDeleteMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }

                                        if (isExpanded) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp)
                                                    .padding(bottom = 16.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = logDishPortionViewModel.portionWeight,
                                                    onValueChange = { logDishPortionViewModel.portionWeight = it },
                                                    label = { Text(stringResource(id = R.string.portion_weight_label)) },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                
                                                Spacer(modifier = Modifier.height(8.dp))
                                                
                                                com.quotafit.app.ui.components.DateTimeFields(
                                                    logDishPortionViewModel.date, { logDishPortionViewModel.date = it },
                                                    logDishPortionViewModel.time, { logDishPortionViewModel.time = it })
                                                logDishPortionViewModel.error?.let {
                                                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                                                }
                                                Button(
                                                    onClick = { logDishPortionViewModel.logPortion() },
                                                    enabled = !logDishPortionViewModel.saving && logDishPortionViewModel.portionWeight.isNotBlank(),
                                                    modifier = Modifier.align(Alignment.End),
                                                    shape = RoundedCornerShape(12.dp)
                                                ) {
                                                    Text(stringResource(id = R.string.log_portion_action))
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
        }
    }
}