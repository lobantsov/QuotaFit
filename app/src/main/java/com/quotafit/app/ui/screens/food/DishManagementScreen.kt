package com.quotafit.app.ui.screens.food

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.quotafit.app.R
import com.quotafit.app.ui.components.QuotaFitSlidingTabs
import com.quotafit.app.ui.viewmodels.food.AddFoodViewModel
import com.quotafit.app.ui.viewmodels.food.CreateDishViewModel
import com.quotafit.app.ui.viewmodels.food.LogDishPortionViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DishManagementScreen(
    navController: NavController,
    onNavigateBack: () -> Unit,
    onNavigateToAddIngredient: () -> Unit,
    initialTab: Int = 0,
    createDishViewModel: CreateDishViewModel = hiltViewModel()
) {
    val pagerState = rememberPagerState(pageCount = { 3 }, initialPage = initialTab)
    val coroutineScope = rememberCoroutineScope()
    
    val logDishPortionViewModel: LogDishPortionViewModel = hiltViewModel()

    // Retrieve added ingredient from SavedStateHandle
    val entry = remember(navController) { navController.currentBackStackEntry }
    val addedId by entry?.savedStateHandle?.getStateFlow<Long?>("added_ingredient_id", null)?.collectAsState() ?: remember { mutableStateOf(null) }
    val addedWeight by entry?.savedStateHandle?.getStateFlow<Double?>("added_ingredient_weight", null)?.collectAsState() ?: remember { mutableStateOf(null) }

    LaunchedEffect(addedId, addedWeight) {
        val id = addedId
        val weight = addedWeight
        if (id != null && weight != null) {
            createDishViewModel.addIngredient(id, weight)
            entry?.savedStateHandle?.remove<Long>("added_ingredient_id")
            entry?.savedStateHandle?.remove<Double>("added_ingredient_weight")
        }
    }

    LaunchedEffect(key1 = true) {
        createDishViewModel.saveSuccess.collectLatest { success ->
            if (success) {
                onNavigateBack()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.create_custom), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            QuotaFitSlidingTabs(
                pagerState = pagerState,
                coroutineScope = coroutineScope,
                titles = listOf(
                    stringResource(id = R.string.tab_create_dish),
                    stringResource(id = R.string.tab_recipes),
                    stringResource(id = R.string.tab_remnants)
                )
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> CreateDishContent(
                        onNavigateToAddIngredient = onNavigateToAddIngredient,
                        viewModel = createDishViewModel
                    )
                    1 -> RecipesContent(
                        onUseAsTemplate = { recipe: com.quotafit.app.domain.model.Recipe ->
                            createDishViewModel.loadFromRecipe(recipe.id)
                            coroutineScope.launch { pagerState.animateScrollToPage(0) }
                        },
                        viewModel = hiltViewModel<AddFoodViewModel>()
                    )
                    2 -> RemnantsManagementContent(
                        onEditDish = { dish: com.quotafit.app.domain.model.Dish ->
                            createDishViewModel.loadFromDish(dish.id)
                            coroutineScope.launch { pagerState.animateScrollToPage(0) }
                        },
                        viewModel = logDishPortionViewModel
                    )
                }
            }
        }
    }
}
