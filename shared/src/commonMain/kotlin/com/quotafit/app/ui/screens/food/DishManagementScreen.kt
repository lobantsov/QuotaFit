package com.quotafit.app.ui.screens.food

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import org.koin.compose.viewmodel.koinViewModel
import androidx.navigation.NavController
import com.quotafit.app.ui.components.QuotaFitSlidingTabs
import com.quotafit.app.ui.components.SelectionTopBar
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
    onEditIngredient: (Long, Double) -> Unit,
    initialTab: Int = 0,
    createDishViewModel: CreateDishViewModel = koinViewModel()
) {
    val pagerState = rememberPagerState(pageCount = { 3 }, initialPage = initialTab)
    val coroutineScope = rememberCoroutineScope()
    
    val logDishPortionViewModel: LogDishPortionViewModel = koinViewModel()
    val recipesViewModel: AddFoodViewModel = koinViewModel()
    val recipeSelection = recipesViewModel.recipeSelection
    val remnantSelection = logDishPortionViewModel.dishSelection
    val selecting = recipeSelection.active || remnantSelection.active
    LaunchedEffect(pagerState.currentPage) {
        recipeSelection.clear()
        remnantSelection.clear()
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
            if (recipeSelection.active) SelectionTopBar(recipeSelection.count, recipeSelection::clear,
                recipesViewModel::deleteSelectedRecipes)
            else if (remnantSelection.active) SelectionTopBar(remnantSelection.count, remnantSelection::clear,
                { logDishPortionViewModel.deleteSelectedDishes(logDishPortionViewModel.availableDishes.value) })
            else TopAppBar(
                title = { Text(stringResource(Res.string.create_custom), fontWeight = FontWeight.Bold) },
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
                    stringResource(Res.string.tab_create_dish),
                    stringResource(Res.string.tab_recipes),
                    stringResource(Res.string.tab_remnants)
                )
            )

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !selecting,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> CreateDishContent(
                        onNavigateToAddIngredient = onNavigateToAddIngredient,
                        onEditIngredient = onEditIngredient,
                        viewModel = createDishViewModel
                    )
                    1 -> RecipesContent(
                        onEditRecipe = { recipe -> navController.navigate(com.quotafit.app.ui.navigation.EditRecipe(recipe.id)) },
                        onUseAsTemplate = { recipe: com.quotafit.app.domain.model.Recipe ->
                            createDishViewModel.loadFromRecipe(recipe.id)
                            coroutineScope.launch { pagerState.animateScrollToPage(0) }
                        },
                        viewModel = recipesViewModel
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
