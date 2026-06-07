package com.quotafit.app.ui.navigation

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding_screen")
    object Dashboard : Screen("dashboard_screen")
    object Settings : Screen("settings")
}