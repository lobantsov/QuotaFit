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
import org.koin.compose.viewmodel.koinViewModel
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
    mainViewModel: MainViewModel = koinViewModel(),
    widgetRoute: String? = null,
    onWidgetRouteOpened: () -> Unit = {}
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
                    onNavigateToAddFood = { date -> navController.navigate("food_detail?date=$date") },
                    onNavigateToWater = {
                        navController.navigate(Screen.Water.route)
                    },
                    onNavigateToWeight = { navController.navigate("weight_history") },
                    workoutCard = {
                        com.quotafit.app.ui.screens.workout.WorkoutDashboardCard(
                            onOpenWorkout = { id -> navController.navigate("workout_plan/$id") },
                            onNewWorkout = { navController.navigate("workout_new") }
                        )
                    }
                )
            }

            composable("workout_new") {
                com.quotafit.app.ui.screens.workout.NewWorkoutScreen(
                    onBack = { navController.popBackStack() },
                    onStarted = { id ->
                        navController.navigate("workout_plan/$id") { popUpTo("workout_new") { inclusive = true } }
                    }
                )
            }

            composable("workout_plan/{sessionId}", arguments = listOf(navArgument("sessionId") { type = NavType.LongType })) {
                com.quotafit.app.ui.screens.workout.WorkoutPlanScreen(
                    onBack = { navController.popBackStack() },
                    onOpenExercise = { logId -> navController.navigate("workout_exercise/$logId") },
                    onFinished = { navController.popBackStack(Screen.Dashboard.route, inclusive = false) }
                )
            }

            composable("workout_exercise/{exerciseLogId}", arguments = listOf(navArgument("exerciseLogId") { type = NavType.LongType })) {
                com.quotafit.app.ui.screens.workout.ExerciseSetsScreen(onBack = { navController.popBackStack() })
            }

            composable("weight_history") {
                com.quotafit.app.ui.screens.weight.WeightScreen(onBack = { navController.popBackStack() })
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    dataSection = { com.quotafit.app.ui.screens.settings.DataBackupSettings() },
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable("food_detail?date={date}", arguments = listOf(navArgument("date") { type = NavType.LongType; defaultValue = -1L })) { entry ->
                FoodDetailScreen(
                    initialDateMillis = entry.arguments?.getLong("date") ?: -1L,
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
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
                route = "quick_add_macro?logId={logId}&date={date}",
                arguments = listOf(
                    navArgument("logId") { type = NavType.StringType; nullable = true },
                    navArgument("date") { type = NavType.LongType; defaultValue = -1L }
                )
            ) { backStackEntry ->
                val logIdStr = backStackEntry.arguments?.getString("logId")
                val logId = logIdStr?.toLongOrNull()

                val viewModel: AddFoodViewModel = koinViewModel()

                QuickAddMacroScreen(
                    logId = logId,
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onSave = { cal, p, f, c, time ->
                        viewModel.saveQuickMacrosLog(cal, p, f, c, time, logId, backStackEntry.arguments?.getLong("date") ?: -1L) { savedTimestamp ->
                            if (!navController.popBackStack("food_detail?date={date}", inclusive = false)) {
                                navController.navigate("food_detail?date=$savedTimestamp") { popUpTo(Screen.Dashboard.route) }
                            }
                        }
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

                val viewModel: AddFoodViewModel = koinViewModel(viewModelStoreOwner = backStackEntry)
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
                        navController.navigate("quick_add_macro?date=$dateMillis")
                    },
                    onNavigateToDishManagement = {
                        navController.navigate("dish_management")
                    },
                    viewModel = viewModel,
                    initialDateMillis = dateMillis,
                    initialTime = time,
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
                )
            }

            composable(
                route = "dish_management?tab={tab}",
                arguments = listOf(navArgument("tab") { type = NavType.IntType; defaultValue = 0 })
            ) { backStackEntry ->
                val initialTab = backStackEntry.arguments?.getInt("tab") ?: 0
                val viewModel: CreateDishViewModel = koinViewModel(viewModelStoreOwner = backStackEntry)

                DishManagementScreen(
                    navController = navController,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAddIngredient = {
                        val weightsParam = viewModel.ingredients.joinToString(",") { "${it.productId}:${it.weightGrams}" }
                        navController.navigate("select_ingredient?selectedWeights=$weightsParam")
                    },
                    onEditIngredient = { id, weight -> navController.navigate("set_ingredient_portion/$id?weight=$weight") },
                    initialTab = initialTab,
                    createDishViewModel = viewModel
                )
            }

            composable("edit_recipe/{recipeId}", arguments = listOf(navArgument("recipeId") { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong("recipeId") ?: -1L
                com.quotafit.app.ui.screens.food.EditRecipeScreen(
                    onBack = { navController.popBackStack() },
                    onAddIngredient = { navController.navigate("select_recipe_ingredient/$id") }
                )
            }

            composable("select_recipe_ingredient/{recipeId}", arguments = listOf(navArgument("recipeId") { type = NavType.LongType })) { entry ->
                val editorEntry = remember(entry) { navController.getBackStackEntry("edit_recipe/{recipeId}") }
                val editor: com.quotafit.app.ui.viewmodels.food.EditRecipeViewModel = koinViewModel(viewModelStoreOwner = editorEntry)
                AddFoodScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToCreateFood = { id -> navController.navigate("create_food?productId=$id") },
                    onNavigateToSetPortion = { id -> editor.addIngredient(id) {} },
                    onNavigateToLogMeal = {},
                    onNavigateToQuickAdd = {},
                    onNavigateToDishManagement = {},
                    isIngredientSelection = true,
                    existingIngredientIds = editor.ingredients.map { it.productId }.toSet(),
                    onSaveIngredients = { navController.popBackStack() },
                    ingredientSaveEnabled = !editor.busy
                )
            }

            composable("select_ingredient?selectedWeights={selectedWeights}") { backStackEntry ->
                val dishEntry = remember(backStackEntry) { navController.getBackStackEntry("dish_management?tab={tab}") }
                val draft: CreateDishViewModel = koinViewModel(viewModelStoreOwner = dishEntry)
                val selectedWeightsMap = draft.ingredients.associate { it.productId to it.weightGrams }
                val viewModel: AddFoodViewModel = koinViewModel()

                AddFoodScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToCreateFood = { id -> navController.navigate("create_food?productId=$id") },
                    onNavigateToSetPortion = { id -> navController.navigate("set_ingredient_portion/$id?weight=${selectedWeightsMap[id] ?: 0.0}") },
                    onNavigateToLogMeal = { /* Not needed */ },
                    onNavigateToQuickAdd = { /* Not needed */ },
                    onNavigateToDishManagement = {
                        navController.popBackStack("dish_management?tab={tab}", inclusive = false)
                    },
                    viewModel = viewModel,
                    isIngredientSelection = true,
                    existingIngredientIds = selectedWeightsMap.keys,
                    onSaveIngredients = { navController.popBackStack() },
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
                )
            }

            composable(
                route = "set_ingredient_portion/{productId}?weight={weight}",
                arguments = listOf(
                    navArgument("productId") { type = NavType.LongType },
                    navArgument("weight") { type = NavType.StringType; defaultValue = "0" }
                )
            ) { portionEntry ->
                val dishEntry = remember(portionEntry) { navController.getBackStackEntry("dish_management?tab={tab}") }
                val draft: CreateDishViewModel = koinViewModel(viewModelStoreOwner = dishEntry)
                SetPortionScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onConfirmSelection = { prodId, servings ->
                        draft.addIngredient(prodId, servings * 100.0) {
                            navController.popBackStack()
                        }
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
                    val sharedViewModel: AddFoodViewModel = koinViewModel(viewModelStoreOwner = previousEntry)

                    LogMealScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onAddMoreFood = { navController.popBackStack() },
                        onDone = {
                            if (!navController.popBackStack("food_detail?date={date}", inclusive = false)) {
                                navController.navigate("food_detail?date=$dateMillis") { popUpTo(Screen.Dashboard.route) }
                            }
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
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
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
                val date = backStackEntry.arguments?.getLong("date") ?: kotlin.time.Clock.System.now().toEpochMilliseconds()
                val logId = backStackEntry.arguments?.getLong("logId")

                AddWaterScreen(
                    onNavigateBack = { navController.popBackStack() },
                    selectedDateMillis = date,
                    editingLogId = if (logId == -1L) null else logId
                )
            }
        }

        // Home-screen widget tap: its screen (add food for today, water), with the dashboard underneath.
        LaunchedEffect(widgetRoute, startDestination) {
            val route = widgetRoute ?: return@LaunchedEffect
            if (startDestination == Screen.Dashboard.route) {
                navController.popBackStack(Screen.Dashboard.route, inclusive = false)
                navController.navigate(route)
            }
            onWidgetRouteOpened()
        }
    }
}