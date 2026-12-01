package com.quotafit.app.ui.navigation

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding_screen")
    object Dashboard : Screen("dashboard_screen")
    object Settings : Screen("settings")
    object Water : Screen("water_main")
    object AddWater : Screen("add_water?date={date}&logId={logId}") {
        fun createRoute(date: Long, logId: Long? = null) = "add_water?date=$date&logId=${logId ?: -1L}"
    }
}