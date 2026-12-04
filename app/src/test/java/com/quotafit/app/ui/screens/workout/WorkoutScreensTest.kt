package com.quotafit.app.ui.screens.workout

import kotlinx.coroutines.runBlocking

import org.jetbrains.compose.resources.StringResource

import com.quotafit.shared.resources.*

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.SetLogEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.ui.theme.QuotaFitTheme
import com.quotafit.app.ui.viewmodels.workout.*
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28], application = Application::class, qualifiers = "uk-rUA-w390dp-h844dp")
class WorkoutScreensTest {
    @get:Rule val compose = createComposeRule()
    private fun text(id: StringResource, vararg args: Any) = runBlocking { org.jetbrains.compose.resources.getString(id, *args) }

    private fun export(name: String) {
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

    @Test
    fun `running workout card continues or finishes after confirmation`() {
        var continued = false
        var finished = false
        compose.setContent {
            QuotaFitTheme(themePreference = "Light") {
                ActiveWorkoutCard(ActiveWorkoutSummary(5, "Ноги", 1_000, 2, 7), { continued = true }, { finished = true })
            }
        }
        compose.onNodeWithText("Ноги").assertIsDisplayed()
        compose.onNodeWithText(text(Res.string.workout_continue_short)).performClick()
        assertTrue(continued)
        compose.onNodeWithText(text(Res.string.workout_finish_short)).performClick()
        assertFalse(finished)
        compose.onNodeWithText(text(Res.string.workout_finish)).performClick()
        assertTrue(finished)
    }

    @Test
    fun `new workout lists planned exercises with set steppers and starts`() {
        val vm = mockk<NewWorkoutViewModel>(relaxed = true)
        every { vm.name } returns "Ноги та спина"
        every { vm.items } returns listOf(
            PlanItem(1, "Присід зі штангою", ExerciseCategory.LEGS, 4),
            PlanItem(2, "Румунська тяга", ExerciseCategory.BACK, 3))
        every { vm.canStart } returns true
        every { vm.error } returns null
        every { vm.saved } returns MutableStateFlow(emptyList())
        every { vm.savedSelection } returns com.quotafit.app.ui.selection.MultiSelection()
        compose.setContent { QuotaFitTheme(themePreference = "Light") { NewWorkoutScreen({}, {}, vm) } }
        export("1_new_workout")

        compose.onNodeWithText("Присід зі штангою").assertIsDisplayed()
        compose.onNodeWithContentDescription(text(Res.string.workout_more_sets, "Присід зі штангою")).performClick()
        verify { vm.changeSets(1, 1) }
        compose.onNodeWithContentDescription(text(Res.string.workout_remove_exercise, "Румунська тяга")).performClick()
        verify { vm.remove(2) }
        compose.onNodeWithText(text(Res.string.workout_start)).performClick()
        verify { vm.start(any()) }
    }

    @Test
    fun `new workout offers saved templates and plans and saves the plan for later`() {
        val vm = mockk<NewWorkoutViewModel>(relaxed = true)
        every { vm.name } returns "Груди"
        every { vm.items } returns listOf(PlanItem(5, "Жим лежачи", ExerciseCategory.CHEST, 4))
        every { vm.canStart } returns true
        every { vm.error } returns null
        every { vm.saved } returns MutableStateFlow(listOf(
            com.quotafit.app.domain.model.SavedWorkout(8, "П'ятниця: ноги", false, 3, 10),
            com.quotafit.app.domain.model.SavedWorkout(7, "Спина та біцепс", true, 4, 14)))
        every { vm.savedSelection } returns com.quotafit.app.ui.selection.MultiSelection()
        var previewed = -1L
        var closed = false
        every { vm.save(any(), any()) } answers { secondArg<() -> Unit>()() }
        compose.setContent { QuotaFitTheme(themePreference = "Light") {
            NewWorkoutScreen({ closed = true }, { fail("A tap must only open the preview") }, vm, onOpenSaved = { previewed = it })
        } }
        export("5_saved_workouts")

        compose.onNodeWithText(text(Res.string.workout_saved_planned, 3, 10)).assertIsDisplayed()
        compose.onNodeWithText(text(Res.string.workout_saved_template, 4, 14)).assertIsDisplayed()
        compose.onNodeWithText("Спина та біцепс").performClick()
        assertEquals(7L, previewed)
        compose.onNodeWithText(text(Res.string.workout_save_template)).performClick()
        verify { vm.save(true, any()) }
        assertTrue(closed)
        compose.onNodeWithText(text(Res.string.workout_save_planned)).performClick()
        verify { vm.save(false, any()) }
    }

    @Test
    fun `saved workout preview shows exercises and sets and starts only on its button`() {
        val vm = mockk<SavedWorkoutPreviewViewModel>(relaxed = true)
        every { vm.preview } returns MutableStateFlow(SavedWorkoutPreview("П'ятниця: ноги", false, listOf(
            PreviewExercise("Присід зі штангою", ExerciseCategory.LEGS, 2, 80.0, false, listOf(
                com.quotafit.app.data.local.entity.PlannedSetEntity(1, 11, 1, 40.0, 10, isWarmup = true),
                com.quotafit.app.data.local.entity.PlannedSetEntity(2, 11, 2, 80.0, 8, restSeconds = 180)), logId = 11),
            PreviewExercise("Жим ногами", ExerciseCategory.LEGS, 3, 120.0, false, emptyList(), logId = 12))))
        every { vm.running } returns MutableStateFlow(false)
        every { vm.busy } returns false
        every { vm.error } returns null
        every { vm.editError } returns null
        every { vm.exerciseIds } returns setOf(1L, 2L)
        var started = -1L
        every { vm.start(any()) } answers { firstArg<(Long) -> Unit>()(8) }
        compose.setContent { QuotaFitTheme(themePreference = "Light") { SavedWorkoutPreviewScreen({}, { started = it }, vm) } }
        export("6_saved_workout_preview")

        compose.onNodeWithText("П'ятниця: ноги").assertIsDisplayed()
        compose.onNodeWithText("Присід зі штангою").assertIsDisplayed()
        compose.onNodeWithText(text(Res.string.workout_set_warmup)).assertIsDisplayed()
        compose.onNodeWithText(text(Res.string.workout_preview_sets_only, 3, "120")).assertIsDisplayed()
        compose.onNodeWithText(text(Res.string.workout_set_rest_after, "3:00")).assertIsDisplayed()
        compose.onNodeWithText("Присід зі штангою").performClick()
        assertEquals(-1L, started)
        compose.onNodeWithText(text(Res.string.workout_preview_start)).performClick()
        assertEquals(8L, started)

        compose.onNodeWithContentDescription(text(Res.string.workout_more_sets, "Жим ногами")).performClick()
        verify { vm.changeSets(12, 1) }
        compose.onNodeWithContentDescription(text(Res.string.workout_preview_add_set, "Присід зі штангою")).performClick()
        verify { vm.addPlannedSet(11) }
        compose.onNodeWithContentDescription(text(Res.string.workout_remove_exercise, "Жим ногами")).performClick()
        verify { vm.removeExercise(12) }
        compose.onNodeWithContentDescription(text(Res.string.workout_preview_delete)).performClick()
        compose.onNodeWithText(text(Res.string.action_delete)).performClick()
        verify { vm.delete(any()) }
    }

    @Test
    fun `saved workout preview cannot start while another workout runs`() {
        val vm = mockk<SavedWorkoutPreviewViewModel>(relaxed = true)
        every { vm.preview } returns MutableStateFlow(SavedWorkoutPreview("Спина", true,
            listOf(PreviewExercise("Тяга", ExerciseCategory.BACK, 3, null, false, emptyList()))))
        every { vm.running } returns MutableStateFlow(true)
        every { vm.busy } returns false
        every { vm.error } returns null
        compose.setContent { QuotaFitTheme(themePreference = "Light") { SavedWorkoutPreviewScreen({}, {}, vm) } }

        compose.onNodeWithText(text(Res.string.workout_preview_running)).assertIsDisplayed()
        compose.onNodeWithText(text(Res.string.workout_preview_start)).assertIsNotEnabled()
    }

    @Test
    fun `exercise screen shows the rest between sets`() {
        val vm = mockk<ExerciseSetsViewModel>(relaxed = true)
        every { vm.state } returns MutableStateFlow(ExerciseSetsState("Присід", emptyList(), 3, null, restSeconds = 90))
        // No planned rest per set here, so the exercise's rest is shown.
        every { vm.weight } returns ""
        every { vm.reps } returns ""
        every { vm.error } returns null
        every { vm.editError } returns null
        compose.setContent { QuotaFitTheme(themePreference = "Light") { ExerciseSetsScreen({}, vm) } }

        compose.onNodeWithText(text(Res.string.workout_rest_label)).assertIsDisplayed()
        compose.onNodeWithText("1:30").assertIsDisplayed()
    }

    @Test
    fun `picker marks exercises already in the plan and adds the picked ones`() {
        val vm = mockk<ExercisePickerViewModel>(relaxed = true)
        every { vm.exercises } returns MutableStateFlow(listOf(
            ExerciseEntity(1, "Присід зі штангою", "LEGS", "BARBELL"),
            ExerciseEntity(4, "Підтягування", "BACK", "BODYWEIGHT"),
            ExerciseEntity(5, "Жим лежачи", "CHEST", "BARBELL")))
        every { vm.query } returns ""
        every { vm.category } returns null
        every { vm.selected } returns setOf(4L)
        every { vm.busy } returns false
        every { vm.error } returns null
        var confirmed: List<Long>? = null
        compose.setContent { QuotaFitTheme(themePreference = "Light") {
            ExercisePickerDialog(excludedIds = setOf(1), onDismiss = {}, onConfirm = { confirmed = it }, viewModel = vm)
        } }
        export("2_exercise_picker")

        compose.onNodeWithText(text(Res.string.exercise_already_added)).assertIsDisplayed()
        compose.onNodeWithText("Жим лежачи").performClick()
        verify { vm.toggle(5) }
        compose.onNodeWithText(text(Res.string.exercise_add_selected, 1)).performClick()
        assertEquals(listOf(4L), confirmed)
    }

    @Test
    fun `plan shows progress per exercise and opens an exercise`() {
        val vm = mockk<WorkoutPlanViewModel>(relaxed = true)
        every { vm.session } returns MutableStateFlow(WorkoutSessionEntity(5, "Ноги та спина", startTime = System.currentTimeMillis() - 2_535_000))
        every { vm.rows } returns MutableStateFlow(listOf(
            PlanRow(11, 1, "Присід зі штангою", 2, 4, SetLogEntity(2, 11, 2, 70.0, 8)),
            PlanRow(12, 2, "Румунська тяга", 4, 4, SetLogEntity(6, 12, 4, 85.0, 8)),
            PlanRow(13, 3, "Жим ногами", 0, 3, null)))
        every { vm.totals } returns MutableStateFlow(6 to 11)
        every { vm.busy } returns false
        every { vm.error } returns null
        var opened = -1L
        compose.setContent { QuotaFitTheme(themePreference = "Light") { WorkoutPlanScreen({}, { opened = it }, {}, vm) } }
        export("3_workout_plan")

        compose.onNodeWithText(text(Res.string.workout_progress_total, 6, 11)).assertIsDisplayed()
        compose.onNodeWithText(text(Res.string.workout_progress_short, 2, 4)).assertIsDisplayed()
        compose.onNodeWithText(text(Res.string.workout_not_started)).assertIsDisplayed()
        compose.onNodeWithText("Присід зі штангою").performClick()
        assertEquals(11L, opened)
        compose.onNodeWithText(text(Res.string.workout_finish)).performClick()
        compose.onNodeWithText(text(Res.string.workout_finish_confirm_title)).assertIsDisplayed()
        compose.onAllNodesWithText(text(Res.string.workout_finish)).onLast().performClick()
        verify { vm.finish(any()) }
    }

    @Test
    fun `exercise screen lists logged, current and planned sets and logs the current one`() {
        val vm = mockk<ExerciseSetsViewModel>(relaxed = true)
        every { vm.state } returns MutableStateFlow(ExerciseSetsState("Присід зі штангою",
            listOf(SetLogEntity(1, 11, 1, 60.0, 10), SetLogEntity(2, 11, 2, 70.0, 8)), 4, SetLogEntity(9, 99, 3, 75.0, 6)))
        every { vm.weight } returns "75"
        every { vm.reps } returns ""
        every { vm.canLog } returns true
        every { vm.busy } returns false
        every { vm.error } returns null
        every { vm.editError } returns null
        every { vm.canRemovePlannedSet } returns true
        compose.setContent { QuotaFitTheme(themePreference = "Light") { ExerciseSetsScreen({}, vm) } }
        export("4_exercise_sets")

        compose.onNodeWithText(text(Res.string.workout_done_value, 2, 4)).assertIsDisplayed()
        compose.onNodeWithText(text(Res.string.workout_set_value, "75", 6)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(Res.string.workout_set_edit, 1)).assertIsDisplayed()
        compose.onNodeWithText(text(Res.string.workout_set_planned)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(Res.string.workout_log_set, 3)).performClick()
        verify { vm.logSet() }
        compose.onNodeWithContentDescription(text(Res.string.workout_more_sets, "Присід зі штангою")).performClick()
        verify { vm.addPlannedSet() }
        compose.onNodeWithContentDescription(text(Res.string.workout_fewer_sets, "Присід зі штангою")).performClick()
        verify { vm.removePlannedSet() }
        compose.onNodeWithContentDescription(text(Res.string.workout_set_edit, 2)).performClick()
        verify { vm.clearEditError() }
    }

}
