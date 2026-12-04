@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.quotafit.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.backhandler.BackHandler
import kotlinx.coroutines.launch
import androidx.navigation.NavHostController
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.quotafit.app.ui.screens.dashboard.DashboardScreen
import com.quotafit.app.ui.screens.food.AddFoodScreen
import com.quotafit.app.ui.screens.food.CreateFoodScreen
import com.quotafit.app.ui.screens.food.DishManagementScreen
import com.quotafit.app.ui.screens.food.EditRecipeScreen
import com.quotafit.app.ui.screens.food.FoodDetailScreen
import com.quotafit.app.ui.screens.food.LogMealScreen
import com.quotafit.app.ui.screens.food.QuickAddMacroScreen
import com.quotafit.app.ui.screens.food.SetPortionScreen
import com.quotafit.app.ui.screens.onboarding.OnboardingScreen
import com.quotafit.app.ui.screens.settings.SettingsScreen
import com.quotafit.app.ui.screens.target.EditTargetScreen
import com.quotafit.app.ui.screens.water.AddWaterScreen
import com.quotafit.app.ui.screens.water.WaterMainScreen
import com.quotafit.app.ui.screens.weight.WeightScreen
import com.quotafit.app.ui.screens.workout.ExerciseProgressScreen
import com.quotafit.app.ui.screens.workout.ExerciseSetsScreen
import com.quotafit.app.ui.screens.workout.NewWorkoutScreen
import com.quotafit.app.ui.screens.workout.SavedWorkoutPreviewScreen
import com.quotafit.app.ui.screens.workout.WorkoutImportScreen
import com.quotafit.app.ui.screens.workout.WorkoutDashboardCard
import com.quotafit.app.ui.screens.workout.WorkoutsScreen
import com.quotafit.app.ui.screens.workout.WorkoutSessionHistoryScreen
import com.quotafit.app.ui.screens.workout.WorkoutPlanScreen
import com.quotafit.app.ui.viewmodels.food.AddFoodViewModel
import com.quotafit.app.ui.viewmodels.workout.WorkoutDashboardViewModel
import com.quotafit.app.ui.viewmodels.food.CreateDishViewModel
import com.quotafit.app.ui.viewmodels.food.EditRecipeViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * The app's screens and how they connect.
 * [widgetRoute] is a screen a home-screen widget asked for; it opens over the dashboard.
 * [dataSection] is the platform part of the settings data card (backup and import on Android).
 */
@Composable
fun AppNavigation(
    mainViewModel: MainViewModel = koinViewModel(),
    widgetRoute: Any? = null,
    onWidgetRouteOpened: () -> Unit = {},
    dataSection: @Composable () -> Unit = {}
) {
    val isLoading by mainViewModel.isLoading.collectAsState()
    val startDestination by mainViewModel.startDestination.collectAsState()

    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = NavTransitions.enter,
        exitTransition = NavTransitions.exit,
        popEnterTransition = NavTransitions.popEnter,
        popExitTransition = NavTransitions.popExit
    ) {

        composable<Onboarding> {
            OnboardingScreen(
                onNavigateToDashboard = {
                    navController.navigate(Dashboard) { popUpTo<Onboarding> { inclusive = true } }
                }
            )
        }

        // Home, workouts and food are pages of one screen that follow the finger.
        composable<Dashboard> { entry ->
            val pages = rememberPagerState { MainTab.entries.size }
            val scope = rememberCoroutineScope()
            val handle = entry.savedStateHandle
            val requestedTab by handle.getStateFlow(MAIN_TAB, -1).collectAsState()
            val foodDate by handle.getStateFlow(FOOD_DATE, -1L).collectAsState()
            LaunchedEffect(requestedTab) {
                if (requestedTab >= 0) { pages.scrollToPage(requestedTab); handle[MAIN_TAB] = -1 }
            }
            fun open(tab: MainTab) { scope.launch { pages.animateScrollToPage(tab.ordinal) } }
            BackHandler(enabled = pages.currentPage != MainTab.HOME.ordinal) { open(MainTab.HOME) }
            MainTabsPager(pages) { tab ->
                when (tab) {
                    MainTab.HOME -> DashboardScreen(
                        onNavigateToSettings = { navController.navigate(Settings) },
                        onNavigateToAddFood = { date -> handle[FOOD_DATE] = date; open(MainTab.FOOD) },
                        onNavigateToWater = { navController.navigate(Water) },
                        onNavigateToWeight = { navController.navigate(WeightHistory) },
                        workoutCard = {
                            WorkoutDashboardCard(
                                onOpenWorkouts = { open(MainTab.WORKOUTS) },
                                onOpenWorkout = { id -> navController.navigate(WorkoutPlan(id)) },
                                onNewWorkout = { navController.navigate(WorkoutNew) }
                            )
                        }
                    )
                    MainTab.WORKOUTS -> WorkoutsScreen(
                        onOpenSession = { id -> navController.navigate(WorkoutHistorySession(id)) },
                        onOpenExercise = { id -> navController.navigate(WorkoutExerciseProgress(id)) },
                        onNewWorkout = { navController.navigate(WorkoutNew) },
                        onOpenWorkout = { id -> navController.navigate(WorkoutPlan(id)) },
                        onOpenSaved = { id -> navController.navigate(WorkoutPreview(id)) }
                    )
                    MainTab.FOOD -> FoodDetailScreen(
                        initialDateMillis = foodDate,
                        onNavigateToSettings = { navController.navigate(Settings) },
                        onNavigateToEditTarget = { navController.navigate(EditTarget) },
                        onNavigateToAddFood = { timestamp -> navController.navigate(AddFood(date = timestamp)) },
                        onAddFoodToMeal = { timestamp, time, logIds ->
                            navController.navigate(AddFood(timestamp, time, logIds.joinToString(",")))
                        },
                        onEditMeal = { timestamp, time, logIds ->
                            navController.navigate(AddFood(timestamp, time, logIds.joinToString(",")))
                        },
                        onEditQuickMacro = { logId -> navController.navigate(QuickAddMacro(logId = logId)) }
                    )
                }
            }
        }

        composable<WorkoutNew> {
            val activeViewModel: WorkoutDashboardViewModel = koinViewModel()
            val running by activeViewModel.active.collectAsState()
            NewWorkoutScreen(
                onBack = { navController.popBackStack() },
                onStarted = { id ->
                    navController.navigate(WorkoutPlan(id)) { popUpTo<WorkoutNew> { inclusive = true } }
                },
                running = running,
                onFinishRunning = activeViewModel::finishActive,
                onImport = { navController.navigate(WorkoutImport) },
                onOpenSaved = { id -> navController.navigate(WorkoutPreview(id)) }
            )
        }

        composable<WorkoutPreview> {
            SavedWorkoutPreviewScreen(
                onBack = { navController.popBackStack() },
                onStarted = { id ->
                    // The running workout replaces the preview and, when it was opened from there, the new workout screen.
                    navController.popBackStack()
                    navController.popBackStack<WorkoutNew>(inclusive = true)
                    navController.navigate(WorkoutPlan(id))
                }
            )
        }

        composable<WorkoutImport> {
            // The imported workout is saved for later and shows up in the saved workouts on the previous screen.
            WorkoutImportScreen(onBack = { navController.popBackStack() }, onSaved = { navController.popBackStack() })
        }

        composable<WorkoutPlan> {
            WorkoutPlanScreen(
                onBack = { navController.popBackStack() },
                onOpenExercise = { logId -> navController.navigate(WorkoutExercise(logId)) },
                onFinished = { navController.popBackStack<Dashboard>(inclusive = false) }
            )
        }

        composable<WorkoutExercise> {
            ExerciseSetsScreen(onBack = { navController.popBackStack() })
        }

        composable<WorkoutHistorySession> {
            WorkoutSessionHistoryScreen(onBack = { navController.popBackStack() })
        }

        composable<WorkoutExerciseProgress> {
            ExerciseProgressScreen(onBack = { navController.popBackStack() })
        }

        composable<WeightHistory> {
            WeightScreen(onBack = { navController.popBackStack() })
        }

        composable<Settings> {
            SettingsScreen(onNavigateBack = { navController.popBackStack() }, dataSection = dataSection)
        }

        composable<QuickAddMacro> { entry ->
            val route = entry.toRoute<QuickAddMacro>()
            val viewModel: AddFoodViewModel = koinViewModel()
            QuickAddMacroScreen(
                logId = route.logId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onSave = { cal, p, f, c, time ->
                    viewModel.saveQuickMacrosLog(cal, p, f, c, time, route.logId, route.date) { savedTimestamp ->
                        navController.showFood(savedTimestamp)
                    }
                }
            )
        }

        composable<AddFood> { backStackEntry ->
            val route = backStackEntry.toRoute<AddFood>()
            val logIds = route.logIds?.split(",")?.mapNotNull { it.toLongOrNull() } ?: emptyList()
            val viewModel: AddFoodViewModel = koinViewModel(viewModelStoreOwner = backStackEntry)
            val savedStateHandle = backStackEntry.savedStateHandle

            LaunchedEffect(logIds) {
                if (logIds.isNotEmpty()) viewModel.loadMealLogs(logIds)
            }

            val returnedId by savedStateHandle.getStateFlow<Long?>(RETURNED_PRODUCT_ID, null).collectAsState()
            val returnedServings by savedStateHandle.getStateFlow<Double?>(RETURNED_SERVINGS, null).collectAsState()

            LaunchedEffect(returnedId, returnedServings) {
                val id = returnedId
                val servings = returnedServings
                if (id != null && servings != null) {
                    viewModel.selectProduct(id, servings)
                    savedStateHandle[RETURNED_PRODUCT_ID] = null
                    savedStateHandle[RETURNED_SERVINGS] = null
                }
            }

            AddFoodScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToCreateFood = { id -> navController.navigate(CreateFood(id)) },
                onNavigateToSetPortion = { id ->
                    val current = viewModel.selectedProducts.value[id] ?: 0.0
                    navController.navigate(SetPortion(id, (current * 100.0).toString()))
                },
                onNavigateToLogMeal = { navController.navigate(LogMeal(route.date, route.time)) },
                onNavigateToQuickAdd = { navController.navigate(QuickAddMacro(date = route.date)) },
                onNavigateToDishManagement = { navController.navigate(DishManagement()) },
                viewModel = viewModel,
                initialDateMillis = route.date,
                initialTime = route.time,
                onNavigateToSettings = { navController.navigate(Settings) }
            )
        }

        composable<DishManagement> { backStackEntry ->
            val viewModel: CreateDishViewModel = koinViewModel(viewModelStoreOwner = backStackEntry)
            DishManagementScreen(
                navController = navController,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToAddIngredient = {
                    val weights = viewModel.ingredients.joinToString(",") { "${it.productId}:${it.weightGrams}" }
                    navController.navigate(SelectIngredient(weights))
                },
                onEditIngredient = { id, weight -> navController.navigate(SetIngredientPortion(id, weight.toString())) },
                initialTab = backStackEntry.toRoute<DishManagement>().tab,
                createDishViewModel = viewModel
            )
        }

        composable<EditRecipe> { entry ->
            val id = entry.toRoute<EditRecipe>().recipeId
            EditRecipeScreen(
                onBack = { navController.popBackStack() },
                onAddIngredient = { navController.navigate(SelectRecipeIngredient(id)) }
            )
        }

        composable<SelectRecipeIngredient> { entry ->
            val editorEntry = remember(entry) { navController.getBackStackEntry<EditRecipe>() }
            val editor: EditRecipeViewModel = koinViewModel(viewModelStoreOwner = editorEntry)
            AddFoodScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToCreateFood = { id -> navController.navigate(CreateFood(id)) },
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

        composable<SelectIngredient> { backStackEntry ->
            val dishEntry = remember(backStackEntry) { navController.getBackStackEntry<DishManagement>() }
            val draft: CreateDishViewModel = koinViewModel(viewModelStoreOwner = dishEntry)
            val selectedWeightsMap = draft.ingredients.associate { it.productId to it.weightGrams }
            val viewModel: AddFoodViewModel = koinViewModel()

            AddFoodScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToCreateFood = { id -> navController.navigate(CreateFood(id)) },
                onNavigateToSetPortion = { id ->
                    navController.navigate(SetIngredientPortion(id, (selectedWeightsMap[id] ?: 0.0).toString()))
                },
                onNavigateToLogMeal = {},
                onNavigateToQuickAdd = {},
                onNavigateToDishManagement = { navController.popBackStack<DishManagement>(inclusive = false) },
                viewModel = viewModel,
                isIngredientSelection = true,
                existingIngredientIds = selectedWeightsMap.keys,
                onSaveIngredients = { navController.popBackStack() },
                onNavigateToSettings = { navController.navigate(Settings) }
            )
        }

        composable<SetIngredientPortion> { portionEntry ->
            val dishEntry = remember(portionEntry) { navController.getBackStackEntry<DishManagement>() }
            val draft: CreateDishViewModel = koinViewModel(viewModelStoreOwner = dishEntry)
            SetPortionScreen(
                onNavigateBack = { navController.popBackStack() },
                onConfirmSelection = { prodId, servings ->
                    draft.addIngredient(prodId, servings * 100.0) { navController.popBackStack() }
                }
            )
        }

        composable<LogMeal> { backStackEntry ->
            val route = backStackEntry.toRoute<LogMeal>()
            val previousEntry = remember(backStackEntry) { navController.previousBackStackEntry }
            if (previousEntry != null) {
                val sharedViewModel: AddFoodViewModel = koinViewModel(viewModelStoreOwner = previousEntry)
                LogMealScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onAddMoreFood = { navController.popBackStack() },
                    onDone = {
                        navController.showFood(route.date)
                    },
                    viewModel = sharedViewModel,
                    initialTime = route.time,
                    dateMillis = route.date
                )
            }
        }

        composable<CreateFood> {
            CreateFoodScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable<SetPortion> {
            SetPortionScreen(
                onNavigateBack = { navController.popBackStack() },
                onConfirmSelection = { prodId, servings ->
                    navController.previousBackStackEntry?.savedStateHandle?.let {
                        it[RETURNED_PRODUCT_ID] = prodId
                        it[RETURNED_SERVINGS] = servings
                    }
                    navController.popBackStack()
                }
            )
        }

        composable<EditTarget> {
            EditTargetScreen(
                onNavigateToSettings = { navController.navigate(Settings) },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable<Water> {
            WaterMainScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToAddWater = { date -> navController.navigate(AddWater(date)) },
                onNavigateToEditWater = { id, date -> navController.navigate(AddWater(date, id)) }
            )
        }

        composable<AddWater> { backStackEntry ->
            val route = backStackEntry.toRoute<AddWater>()
            AddWaterScreen(
                onNavigateBack = { navController.popBackStack() },
                selectedDateMillis = route.date,
                editingLogId = route.logId.takeIf { it != -1L }
            )
        }
    }

    // Home-screen widget tap: its screen (add food for today, water), with the dashboard underneath.
    LaunchedEffect(widgetRoute, startDestination) {
        val route = widgetRoute ?: return@LaunchedEffect
        if (startDestination == Dashboard) {
            navController.popBackStack<Dashboard>(inclusive = false)
            navController.navigate(route)
        }
        onWidgetRouteOpened()
    }
}

/** Back to the main pages, on the food page for [date] (start of day in millis, or -1 for today). */
private fun NavHostController.showFood(date: Long) {
    popBackStack<Dashboard>(inclusive = false)
    currentBackStackEntry?.savedStateHandle?.let {
        it[FOOD_DATE] = date
        it[MAIN_TAB] = MainTab.FOOD.ordinal
    }
}

private const val MAIN_TAB = "main_tab"
private const val FOOD_DATE = "food_date"

private const val RETURNED_PRODUCT_ID = "returned_product_id"
private const val RETURNED_SERVINGS = "returned_servings"
