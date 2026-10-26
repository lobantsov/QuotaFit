package com.quotafit.app.ui.navigation

import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.quotafit.app.ui.screens.dashboard.DashboardScreen
import com.quotafit.app.ui.screens.food.AddFoodScreen
import com.quotafit.app.ui.screens.food.CreateFoodScreen
import com.quotafit.app.ui.viewmodels.food.CreateDishViewModel
import com.quotafit.app.ui.screens.food.DishManagementScreen
import com.quotafit.app.ui.screens.food.FoodDetailScreen
import com.quotafit.app.ui.screens.food.LogMealScreen
import com.quotafit.app.ui.screens.food.QuickAddMacroScreen
import com.quotafit.app.ui.screens.food.SetPortionScreen
import com.quotafit.app.ui.screens.onboarding.OnboardingScreen
import com.quotafit.app.ui.screens.settings.SettingsScreen
import com.quotafit.app.ui.screens.target.EditTargetScreen
import com.quotafit.app.ui.screens.water.AddWaterScreen
import com.quotafit.app.ui.screens.water.WaterMainScreen
import com.quotafit.app.ui.viewmodels.food.AddFoodViewModel

@Composable
fun AppNavigation(
    mainViewModel: MainViewModel = hiltViewModel()
) {
    val isLoading by mainViewModel.isLoading.collectAsState()
    val startDestination by mainViewModel.startDestination.collectAsState()

    if (isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    } else {
        val navController = rememberNavController()

        NavHost(
            navController = navController,
            startDestination = startDestination
        ) {

            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    onNavigateToDashboard = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings.route)
                    },
                    onNavigateToAddFood = {
                        navController.navigate("food_detail")
                    },
                    onNavigateToWater = {
                        navController.navigate(Screen.Water.route)
                    },
                    onNavigateToWeight = { navController.navigate("weight_history") }
                )
            }

            composable("weight_history") {
                com.quotafit.app.ui.screens.weight.WeightScreen(onBack = { navController.popBackStack() })
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable("food_detail") {
                FoodDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToEditTarget = { navController.navigate("edit_target") },
                    onNavigateToAddFood = { timestamp ->
                        navController.navigate("add_food?date=$timestamp")
                    },
                    onAddFoodToMeal = { timestamp, time, logIds ->
                        val idsStr = logIds.joinToString(",")
                        navController.navigate("add_food?date=$timestamp&time=$time&logIds=$idsStr")
                    },
                    onEditMeal = { timestamp, time, logIds ->
                        val idsStr = logIds.joinToString(",")
                        navController.navigate("add_food?date=$timestamp&time=$time&logIds=$idsStr")
                    },
                    onEditQuickMacro = { logId ->
                        navController.navigate("quick_add_macro?logId=$logId")
                    }
                )
            }

            composable(
                route = "quick_add_macro?logId={logId}",
                arguments = listOf(
                    navArgument("logId") { type = NavType.StringType; nullable = true }
                )
            ) { backStackEntry ->
                val logIdStr = backStackEntry.arguments?.getString("logId")
                val logId = logIdStr?.toLongOrNull()

                val viewModel: AddFoodViewModel = hiltViewModel()

                QuickAddMacroScreen(
                    logId = logId,
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onSave = { cal, p, f, c, time ->
                        viewModel.saveQuickMacrosLog(cal, p, f, c, time, logId)
                        navController.popBackStack("food_detail", inclusive = false)
                    }
                )
            }

            composable(
                route = "add_food?date={date}&time={time}&logIds={logIds}",
                arguments = listOf(
                    navArgument("date") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("time") { type = NavType.StringType; nullable = true },
                    navArgument("logIds") { type = NavType.StringType; nullable = true }
                )
            ) { backStackEntry ->
                val dateMillis = backStackEntry.arguments?.getLong("date") ?: -1L
                val time = backStackEntry.arguments?.getString("time")
                val logIdsStr = backStackEntry.arguments?.getString("logIds")

                val logIds = logIdsStr?.split(",")?.mapNotNull { it.toLongOrNull() } ?: emptyList()

                val viewModel: AddFoodViewModel = hiltViewModel(backStackEntry)
                val savedStateHandle = backStackEntry.savedStateHandle

                LaunchedEffect(logIds) {
                    if (logIds.isNotEmpty()) {
                        viewModel.loadMealLogs(logIds)
                    }
                }

                val returnedId by savedStateHandle.getStateFlow<Long?>("returned_product_id", null)
                    .collectAsState()
                val returnedServings by savedStateHandle.getStateFlow<Double?>(
                    "returned_servings",
                    null
                ).collectAsState()

                LaunchedEffect(returnedId, returnedServings) {
                    val id = returnedId
                    val servings = returnedServings
                    if (id != null && servings != null) {
                        viewModel.selectProduct(id, servings)
                        savedStateHandle["returned_product_id"] = null
                        savedStateHandle["returned_servings"] = null
                    }
                }

                AddFoodScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToCreateFood = { id -> navController.navigate("create_food?productId=$id") },
                    onNavigateToSetPortion = { id -> navController.navigate("set_portion/$id") },
                    onNavigateToLogMeal = {
                        if (time != null) {
                            navController.navigate("log_meal?date=$dateMillis&time=$time")
                        } else {
                            navController.navigate("log_meal?date=$dateMillis")
                        }
                    },
                    onNavigateToQuickAdd = {
                        navController.navigate("quick_add_macro")
                    },
                    onNavigateToDishManagement = {
                        navController.navigate("dish_management")
                    },
                    viewModel = viewModel,
                    initialDateMillis = dateMillis,
                    initialTime = time
                )
            }

            composable(
                route = "dish_management?tab={tab}",
                arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })
            ) { backStackEntry ->
                val initialTab = backStackEntry.arguments?.getInt("tab") ?: 0
                val viewModel: CreateDishViewModel = hiltViewModel(backStackEntry)

                DishManagementScreen(
                    navController = navController,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAddIngredient = {
                        val weightsParam = viewModel.ingredients.joinToString(",") { "${it.productId}:${it.weightGrams}" }
                        navController.navigate("select_ingredient?selectedWeights=$weightsParam")
                    },
                    initialTab = initialTab,
                    createDishViewModel = viewModel
                )
            }

            composable("select_ingredient?selectedWeights={selectedWeights}") { backStackEntry ->
                val selectedWeightsStr = backStackEntry.arguments?.getString("selectedWeights")
                // Format: id:weight,id:weight
                val selectedWeightsMap = selectedWeightsStr?.split(",")?.mapNotNull { 
                    val parts = it.split(":")
                    if (parts.size == 2) {
                        val id = parts[0].toLongOrNull()
                        val weight = parts[1].toDoubleOrNull()
                        if (id != null && weight != null) id to weight else null
                    } else null
                }?.toMap() ?: emptyMap()

                val viewModel: AddFoodViewModel = hiltViewModel()

                LaunchedEffect(selectedWeightsMap) {
                    if (selectedWeightsMap.isNotEmpty()) {
                        selectedWeightsMap.forEach { (id, weight) ->
                            val servings = weight / 100.0
                            viewModel.selectProduct(id, servings)
                        }
                    }
                }

                AddFoodScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToCreateFood = { id -> navController.navigate("create_food?productId=$id") },
                    onNavigateToSetPortion = { id -> navController.navigate("set_ingredient_portion/$id") },
                    onNavigateToLogMeal = { /* Not needed */ },
                    onNavigateToQuickAdd = { /* Not needed */ },
                    onNavigateToDishManagement = {
                        navController.popBackStack("dish_management?tab={tab}", inclusive = false)
                    },
                    viewModel = viewModel,
                    isIngredientSelection = true
                )
            }

            composable(
                route = "set_ingredient_portion/{productId}",
                arguments = listOf(
                    navArgument("productId") { type = NavType.LongType }
                )
            ) {
                SetPortionScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onConfirmSelection = { prodId, servings ->
                        val previousEntry = navController.getBackStackEntry("dish_management?tab={tab}")
                        previousEntry.savedStateHandle["added_ingredient_id"] = prodId
                        previousEntry.savedStateHandle["added_ingredient_weight"] = servings * 100.0
                        navController.popBackStack("dish_management?tab={tab}", inclusive = false)
                    }
                )
            }

            composable(
                route = "log_meal?date={date}&time={time}",
                arguments = listOf(
                    navArgument("date") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("time") {
                        type = NavType.StringType
                        nullable = true
                    }
                )
            ) { backStackEntry ->
                val dateMillis = backStackEntry.arguments?.getLong("date") ?: -1L
                val time = backStackEntry.arguments?.getString("time")
                val previousEntry =
                    remember(backStackEntry) { navController.previousBackStackEntry }

                if (previousEntry != null) {
                    val sharedViewModel: AddFoodViewModel = hiltViewModel(previousEntry)

                    LogMealScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onAddMoreFood = { navController.popBackStack() },
                        onDone = {
                            navController.popBackStack("food_detail", inclusive = false)
                        },
                        viewModel = sharedViewModel,
                        initialTime = time,
                        dateMillis = dateMillis
                    )
                }
            }

            composable(
                route = "create_food?productId={productId}",
                arguments = listOf(
                    navArgument("productId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) {
                CreateFoodScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = "set_portion/{productId}",
                arguments = listOf(
                    navArgument("productId") { type = NavType.LongType }
                )
            ) { _ ->

                SetPortionScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onConfirmSelection = { prodId, servings ->
                        val previousEntry = navController.previousBackStackEntry
                        if (previousEntry != null) {
                            previousEntry.savedStateHandle["returned_product_id"] = prodId
                            previousEntry.savedStateHandle["returned_servings"] = servings
                        }
                        navController.popBackStack()
                    }
                )
            }

            composable("edit_target") {
                EditTargetScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Screen.Water.route) {
                WaterMainScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAddWater = { date ->
                        navController.navigate(Screen.AddWater.createRoute(date))
                    },
                    onNavigateToEditWater = { id, date ->
                        navController.navigate(Screen.AddWater.createRoute(date, id))
                    }
                )
            }

            composable(
                route = Screen.AddWater.route,
                arguments = listOf(
                    navArgument("date") { type = NavType.LongType },
                    navArgument("logId") { type = NavType.LongType; defaultValue = -1L }
                )
            ) { backStackEntry ->
                val date = backStackEntry.arguments?.getLong("date") ?: System.currentTimeMillis()
                val logId = backStackEntry.arguments?.getLong("logId")

                AddWaterScreen(
                    onNavigateBack = { navController.popBackStack() },
                    selectedDateMillis = date,
                    editingLogId = if (logId == -1L) null else logId
                )
            }
        }
    }
}