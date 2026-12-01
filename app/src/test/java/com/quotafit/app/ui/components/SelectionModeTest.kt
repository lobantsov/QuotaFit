package com.quotafit.app.ui.components

import kotlinx.coroutines.runBlocking

import org.jetbrains.compose.resources.StringResource

import com.quotafit.shared.resources.*

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.quotafit.app.ui.selection.MultiSelection
import com.quotafit.app.ui.theme.QuotaFitTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class, qualifiers = "uk-rUA-w360dp-h800dp")
class SelectionModeTest {
    @get:Rule val compose = createComposeRule()
    private fun text(id: StringResource, vararg args: Any) = runBlocking { org.jetbrains.compose.resources.getString(id, *args) }

    @Test
    fun `long press selects, taps add more, delete asks first`() {
        val selection = MultiSelection<Long>()
        val opened = mutableListOf<Long>()
        var deleted: Set<Long> = emptySet()
        compose.setContent { QuotaFitTheme(themePreference = "Light") {
            Column {
                if (selection.active) SelectionTopBar(selection.count, selection::clear,
                    { deleted = selection.selected; selection.clear() })
                listOf(1L to "Гречка", 2L to "Рис", 3L to "Овес").forEach { (id, name) ->
                    Text(name, Modifier.selectionClickable(selection, id) { opened += id })
                }
            }
        } }

        compose.onNodeWithText("Гречка").performClick()
        assertEquals(listOf(1L), opened)

        compose.onNodeWithText("Рис").performTouchInput { longClick() }
        compose.onNodeWithText(text(Res.string.selection_count, 1)).assertIsDisplayed()
        compose.onNodeWithText("Овес").performClick()
        compose.onNodeWithText(text(Res.string.selection_count, 2)).assertIsDisplayed()
        assertEquals(listOf(1L), opened)

        compose.onNodeWithContentDescription(text(Res.string.selection_delete)).performClick()
        assertEquals(emptySet<Long>(), deleted)
        compose.onNode(androidx.compose.ui.test.hasText(text(Res.string.action_delete)) and
            androidx.compose.ui.test.hasClickAction()).performClick()
        assertEquals(setOf(2L, 3L), deleted)
    }

    @Test
    fun `close button leaves selection mode without deleting`() {
        val selection = MultiSelection<Long>()
        selection.onLongPress(5)
        compose.setContent { QuotaFitTheme(themePreference = "Light") {
            if (selection.active) SelectionTopBar(selection.count, selection::clear, { error("must not delete") })
        } }
        compose.onNodeWithContentDescription(text(Res.string.selection_close)).performClick()
        compose.runOnIdle { assertEquals(false, selection.active) }
    }
}
