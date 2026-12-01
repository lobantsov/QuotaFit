package com.quotafit.app.ui.navigation

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Screen changes must be as quick as before the multiplatform navigation (a 300 ms crossfade). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class NavTransitionsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun durationIsShort() {
        assertTrue(NavTransitions.DURATION_MS <= 300)
    }

    @Test
    fun nextScreenIsFullyShownRightAfterTheTransition() {
        lateinit var nav: NavHostController
        compose.setContent {
            nav = rememberNavController()
            NavHost(
                nav, startDestination = Dashboard,
                enterTransition = NavTransitions.enter, exitTransition = NavTransitions.exit,
                popEnterTransition = NavTransitions.popEnter, popExitTransition = NavTransitions.popExit
            ) {
                composable<Dashboard> { Text("first") }
                composable<Settings> { Text("second") }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { nav.navigate(Settings) }
        compose.mainClock.advanceTimeBy(NavTransitions.DURATION_MS + 100L)
        compose.onNodeWithText("second").assertIsDisplayed()
        compose.onNodeWithText("first").assertDoesNotExist()
    }
}
