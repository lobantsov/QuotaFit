package com.quotafit.app.ui.screens.workout

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.stats.ExerciseDay
import com.quotafit.app.domain.stats.ExerciseProgress
import com.quotafit.app.domain.stats.GroupProgress
import com.quotafit.app.domain.stats.ProgressPeriod
import com.quotafit.app.domain.stats.ProgressPoint
import com.quotafit.app.ui.theme.QuotaFitTheme
import com.quotafit.app.ui.viewmodels.workout.MuscleProgressState
import com.quotafit.app.ui.viewmodels.workout.MuscleProgressViewModel
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class, qualifiers = "uk-rUA-w390dp-h1600dp")
class MuscleProgressSectionTest {
    @get:Rule val compose = createComposeRule()

    private val points = listOf(ProgressPoint(LocalDate(2026, 11, 2), 0.0, false), ProgressPoint(LocalDate(2026, 11, 9), 0.05, false))

    private fun exercise(id: Long, name: String) = ExerciseProgress(id, name, ExerciseRole.MAIN, false, points, 0.05,
        ExerciseDay(LocalDate(2026, 11, 9), 100.0, 80.0, 8))

    private fun section(selected: List<ExerciseCategory>, groups: Map<ExerciseCategory, GroupProgress>): Long? {
        val vm = mockk<MuscleProgressViewModel>(relaxed = true)
        every { vm.state } returns MutableStateFlow(MuscleProgressState(selected, ProgressPeriod.QUARTER, groups))
        var opened: Long? = null
        compose.setContent { QuotaFitTheme(themePreference = "Light") { MuscleProgressSection(vm, onOpenExercise = { opened = it }) } }
        compose.onNodeWithText("Тяга Т-грифа").performClick()
        return opened
    }

    @Test
    fun `an exercise under the chart opens its own chart`() {
        val back = GroupProgress(points, listOf(exercise(7, "Тяга Т-грифа")))
        assertEquals(7L, section(listOf(ExerciseCategory.BACK), mapOf(ExerciseCategory.BACK to back)))
    }

    @Test
    fun `several groups list the exercises of each group`() {
        val back = GroupProgress(points, listOf(exercise(7, "Тяга Т-грифа")))
        val chest = GroupProgress(points, listOf(exercise(9, "Жим лежачи")))
        val opened = section(listOf(ExerciseCategory.CHEST, ExerciseCategory.BACK),
            mapOf(ExerciseCategory.CHEST to chest, ExerciseCategory.BACK to back))
        compose.onNodeWithText("Жим лежачи").assertExists()
        assertEquals(7L, opened)
    }
}
