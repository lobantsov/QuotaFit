package com.quotafit.app.ui.viewmodels.workout

import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.ImportWorkoutUseCase
import com.quotafit.app.domain.workoutimport.ImportError
import com.quotafit.app.domain.workoutimport.ImportPlan
import com.quotafit.app.domain.workoutimport.ImportPlanExercise
import com.quotafit.app.domain.workoutimport.NewExercise
import com.quotafit.app.domain.workoutimport.PlannedSet
import com.quotafit.app.domain.workoutimport.SetIssue
import com.quotafit.app.domain.workoutimport.WorkoutImportFormat
import com.quotafit.app.domain.workoutimport.WorkoutImportLimits
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class WorkoutImportViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val squat = ExerciseEntity(1, "Присідання зі штангою", "LEGS", "BARBELL")
    private val row = ExerciseEntity(2, "Тяга штанги в нахилі", "BACK", "BARBELL")
    private val curl = ExerciseEntity(3, "Підйом на біцепс", "ARMS", "DUMBBELL", isUnilateral = true)
    private val repository = mockk<WorkoutRepository>(relaxed = true).also {
        every { it.getExercises() } returns flowOf(listOf(squat, row, curl))
        coEvery { it.getExerciseById(1) } returns squat
        coEvery { it.getExerciseById(2) } returns row
        coEvery { it.getExerciseById(3) } returns curl
        coEvery { it.findExerciseByName(any()) } returns null
        coEvery { it.importWorkout(any()) } returns 42
    }

    private fun viewModel() = WorkoutImportViewModel(repository, ImportWorkoutUseCase(repository), UnconfinedTestDispatcher())

    private val planText = """
        Ось план:
        ```json
        {"format": "quotafit-workout", "version": 1, "name": "День А", "exercises": [
          {"name": "присідання зі штангою", "sets": [{"weight": 60, "reps": 8}, {"weight": 80, "reps": 6}]},
          {"name": "Тяга штанги в нахилі ", "sets": [{"weight": 400, "reps": 8}]},
          {"name": "Підйом на біцепс.", "sets": [{"weight": 12, "reps": 10}]},
          {"name": "Випади", "new": true, "group": "LEGS", "muscle": "QUADS", "sets": [{"weight": -5, "reps": 10}]}
        ]}
        ```
    """.trimIndent()

    private fun read(vm: WorkoutImportViewModel = viewModel()) = vm.apply { updateText(planText); read() }

    @Test
    fun `reading shows what was recognized with catalog matches`() = runTest {
        val vm = read()
        assertNull(vm.inputError)
        val review = vm.review!!
        assertEquals("День А", review.name)
        assertEquals(4, review.exercises.size)
        assertEquals(squat, (review.exercises[0].choice as ExerciseChoice.Catalog).exercise)
        assertEquals(curl, (review.exercises[2].choice as ExerciseChoice.Catalog).exercise)
        assertEquals(ExerciseChoice.Unresolved, review.exercises[3].choice)
        assertEquals(SetIssue.SUSPICIOUS, review.exercises[1].issues.single())
        assertEquals(SetIssue.INVALID, review.exercises[3].issues.single())
        assertEquals(2 + 1 + 1 + 1, review.setCount)
    }

    @Test
    fun `a broken text shows why and nothing is saved`() = runTest {
        val vm = viewModel()
        vm.updateText("""{"format": "other"}""")
        vm.read()
        assertNull(vm.review)
        assertEquals(ImportError.WRONG_FORMAT, vm.inputError)
        vm.updateText("x")
        assertNull(vm.inputError)
        coVerify(exactly = 0) { repository.importWorkout(any()) }
    }

    @Test
    fun `pasting reads the given text only and refuses a huge one`() = runTest {
        val vm = viewModel()
        vm.paste(null)
        assertEquals(ImportError.EMPTY, vm.inputError)
        vm.paste("a".repeat(WorkoutImportLimits.MAX_TEXT + 1))
        assertEquals(ImportError.TOO_LONG, vm.inputError)
        assertEquals("", vm.text)
        vm.paste(planText)
        assertEquals(planText, vm.text)
        assertNull(vm.inputError)
    }

    @Test
    fun `save waits until every exercise is resolved and every value is valid`() = runTest {
        val vm = read()
        assertFalse(vm.canSave)

        val lunge = NewExercise("Випади", ExerciseCategory.LEGS, Equipment.DUMBBELL, true, ExerciseRole.MAIN, false,
            listOf(MuscleTarget(Muscle.QUADS, Involvement.PRIMARY)))
        vm.createNew(3, lunge)
        assertFalse(vm.canSave)
        assertFalse(vm.updateSet(3, 0, "abc", "10", null, null))
        assertFalse(vm.updateSet(3, 0, "1001", "10", null, null))
        assertFalse(vm.updateSet(3, 0, "10", "10", "12,5", "9", rest = "abc"))
        assertTrue(vm.updateSet(3, 0, "10", "10", "12,5", "9", rest = "45"))
        assertTrue(vm.canSave)

        vm.rename("  ")
        assertFalse(vm.canSave)
        vm.rename("День Б")
        var saved: Long? = null
        vm.save { saved = it }

        assertEquals(42L, saved)
        coVerify(exactly = 1) { repository.importWorkout(ImportPlan("День Б", listOf(
            ImportPlanExercise(existingId = 1, sets = listOf(PlannedSet(60.0, 8), PlannedSet(80.0, 6))),
            ImportPlanExercise(existingId = 2, sets = listOf(PlannedSet(400.0, 8))),
            ImportPlanExercise(existingId = 3, sets = listOf(PlannedSet(12.0, 10, 12.0, 10))),
            ImportPlanExercise(newExercise = lunge, sets = listOf(PlannedSet(10.0, 10, 12.5, 9, restSeconds = 45)))
        ))) }
        assertEquals("", vm.text)
    }

    @Test
    fun `an exercise can be swapped, dropped, and its sets removed`() = runTest {
        val vm = read()
        vm.choose(1, squat)
        assertEquals(squat, (vm.review!!.exercises[1].choice as ExerciseChoice.Catalog).exercise)
        vm.removeExercise(3)
        vm.removeSet(0, 1)
        assertEquals(3, vm.review!!.exercises.size)
        assertEquals(1, vm.review!!.exercises[0].sets.size)
        assertTrue(vm.canSave)
        vm.removeSet(2, 0)
        assertFalse(vm.canSave)
    }

    @Test
    fun `rest is read per exercise, can be corrected and is saved with the plan`() = runTest {
        val vm = viewModel()
        vm.updateText("""{"name": "День", "exercises": [
            {"name": "Присідання зі штангою", "rest": 150, "sets": [{"weight": 60, "reps": 8}]},
            {"name": "Тяга штанги в нахилі", "sets": [{"weight": 50, "reps": 10}]}]}""")
        vm.read()
        assertEquals(listOf(150, null), vm.review!!.exercises.map { it.restSeconds })

        assertFalse(vm.updateRest(1, "abc"))
        assertFalse(vm.updateRest(1, "7200"))
        assertTrue(vm.updateRest(1, "1:30"))
        assertTrue(vm.updateRest(0, ""))
        assertEquals(listOf(null, 90), vm.review!!.exercises.map { it.restSeconds })

        vm.save {}
        coVerify { repository.importWorkout(ImportPlan("День", listOf(
            ImportPlanExercise(existingId = 1, sets = listOf(PlannedSet(60.0, 8))),
            ImportPlanExercise(existingId = 2, sets = listOf(PlannedSet(50.0, 10)), restSeconds = 90)))) }
    }

    @Test
    fun `a failed save keeps the review and explains`() = runTest {
        coEvery { repository.importWorkout(any()) } throws IllegalStateException("disk")
        val vm = read()
        vm.removeExercise(3)
        vm.save { fail("must not close") }
        assertNotNull(vm.review)
        assertNotNull(vm.saveError)
    }

    @Test
    fun `template lists catalog names only`() = runTest {
        val template = viewModel().template()
        assertTrue(WorkoutImportFormat.ID in template)
        listOf(squat, row, curl).forEach { assertTrue("\"${it.name}\"" in template) }
    }
}
