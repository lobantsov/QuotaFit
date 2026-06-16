package com.quotafit.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

import com.quotafit.app.ui.screens.onboarding.OnboardingScreen
import com.quotafit.app.ui.screens.settings.SettingsScreen
import com.quotafit.app.ui.screens.dashboard.DashboardScreen
import com.quotafit.app.ui.screens.food.AddFoodScreen
import com.quotafit.app.ui.screens.food.FoodDetailScreen
import com.quotafit.app.ui.screens.food.CreateFoodScreen
import com.quotafit.app.ui.screens.target.EditTargetScreen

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
                    }
                )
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
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onNavigateToEditTarget = {
                        navController.navigate("edit_target")
                    },
                    onNavigateToAddFood = {
                        navController.navigate("add_food")
                    }
                )
            }

            composable("add_food") {
                AddFoodScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onNavigateToCreateFood = { id ->
                        navController.navigate("create_food?productId=$id")
                    }
                )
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

            composable("edit_target") {
                EditTargetScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}