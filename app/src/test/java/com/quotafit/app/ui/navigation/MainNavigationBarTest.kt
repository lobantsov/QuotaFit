package com.quotafit.app.ui.navigation

import com.quotafit.shared.resources.*

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.quotafit.app.ui.theme.QuotaFitTheme
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], application = Application::class, qualifiers = "uk-rUA-w390dp-h844dp")
class MainNavigationBarTest {
    @get:Rule val compose = createComposeRule()
    private fun text(id: StringResource) = runBlocking { org.jetbrains.compose.resources.getString(id) }

    @Test
    fun `bar marks the current tab and reports taps`() {
        var picked: MainTab? = null
        compose.setContent {
            QuotaFitTheme(themePreference = "Light") {
                Box(Modifier.fillMaxSize()) { MainNavigationBar(position = 0f) { picked = it } }
            }
        }
        exportScreen("main_navigation_bar")

        compose.onNodeWithContentDescription(text(Res.string.nav_home)).assertIsSelected()
        compose.onNodeWithContentDescription(text(Res.string.nav_food)).assertIsNotSelected()
        compose.onNodeWithContentDescription(text(Res.string.nav_workouts)).performClick()
        assertEquals(MainTab.WORKOUTS, picked)
    }

    @Test
    fun `tabs are pages that follow the finger and the bar`() {
        lateinit var state: PagerState
        compose.setContent {
            QuotaFitTheme(themePreference = "Light") {
                state = rememberPagerState { MainTab.entries.size }
                MainTabsPager(state, Modifier.testTag("pages")) { tab -> Text("page ${tab.name}") }
            }
        }
        compose.onNodeWithText("page HOME").assertIsDisplayed()

        compose.onNodeWithTag("pages").performTouchInput { swipeLeft() }
        compose.runOnIdle { assertEquals(1, state.currentPage) }
        compose.onNodeWithText("page WORKOUTS").assertIsDisplayed()

        compose.onNodeWithContentDescription(text(Res.string.nav_food)).performClick()
        compose.runOnIdle { assertEquals(2, state.currentPage) }
        compose.onNodeWithContentDescription(text(Res.string.nav_food)).assertIsSelected()

        compose.onNodeWithTag("pages").performTouchInput { swipeRight() }
        compose.runOnIdle { assertEquals(1, state.currentPage) }
    }

    @Test
    fun `droplet stretches only while a page is half turned`() {
        assertEquals(0f, dropletStretch(0f))
        assertEquals(0f, dropletStretch(1f))
        assertTrue(dropletStretch(1.5f) > dropletStretch(1.2f))
    }

    private fun exportScreen(name: String) {
        compose.runOnIdle {
            val activity = androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(androidx.test.runner.lifecycle.Stage.RESUMED).first()
            val view = activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            val folder = File("build/reports/workout-design")
            folder.mkdirs()
            File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
