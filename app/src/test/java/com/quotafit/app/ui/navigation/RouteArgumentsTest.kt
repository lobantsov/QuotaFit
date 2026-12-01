package com.quotafit.app.ui.navigation

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * View models read navigation arguments from SavedStateHandle by name ("productId", "recipeId", ...).
 * Type-safe routes must keep those names and types.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class RouteArgumentsTest {
    @get:Rule val compose = createComposeRule()

    private inline fun <reified T : Any> stateFor(route: T): SavedStateHandle {
        var handle: SavedStateHandle? = null
        compose.setContent {
            NavHost(rememberNavController(), startDestination = route) {
                composable<T> { handle = it.savedStateHandle }
            }
        }
        compose.waitForIdle()
        return handle!!
    }

    @Test fun createFood() = assertEquals(7L, stateFor(CreateFood(productId = 7)).get<Long>("productId"))
    @Test fun createFoodDefault() = assertEquals(-1L, stateFor(CreateFood()).get<Long>("productId"))
    @Test fun setPortion() = assertEquals(3L, stateFor(SetPortion(productId = 3)).get<Long>("productId"))

    @Test
    fun setIngredientPortion() {
        val state = stateFor(SetIngredientPortion(productId = 4, weight = "150.0"))
        assertEquals(4L, state.get<Long>("productId"))
        assertEquals("150.0", state.get<String>("weight"))
    }

    @Test fun editRecipe() = assertEquals(9L, stateFor(EditRecipe(recipeId = 9)).get<Long>("recipeId"))
    @Test fun workoutPlan() = assertEquals(5L, stateFor(WorkoutPlan(sessionId = 5)).get<Long>("sessionId"))
    @Test fun workoutExercise() = assertEquals(11L, stateFor(WorkoutExercise(exerciseLogId = 11)).get<Long>("exerciseLogId"))
}
