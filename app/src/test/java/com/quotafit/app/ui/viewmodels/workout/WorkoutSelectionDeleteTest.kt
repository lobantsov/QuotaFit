package com.quotafit.app.ui.viewmodels.workout

import com.quotafit.shared.resources.*

import androidx.lifecycle.SavedStateHandle
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.ExerciseLogWithSets
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.AddExerciseToSessionUseCase
import com.quotafit.app.domain.usecase.CreateExerciseUseCase
import com.quotafit.app.domain.usecase.FinishWorkoutSessionUseCase
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class WorkoutSelectionDeleteTest {
    @get:Rule val main = MainDispatcherRule()
    private lateinit var repository: WorkoutRepository

    private val squat = ExerciseEntity(1, "Squat", "LEGS", "BARBELL")
    private val row = ExerciseEntity(2, "Row", "BACK", "BARBELL")
    private val plank = ExerciseEntity(3, "Plank", "CORE", "BODYWEIGHT")

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        every { repository.getExercises() } returns flowOf(listOf(plank, row, squat))
        coEvery { repository.getExerciseById(1) } returns squat
        coEvery { repository.getExerciseById(2) } returns row
        coEvery { repository.getExerciseById(3) } returns plank
        coEvery { repository.getSessionById(5) } returns WorkoutSessionEntity(5, "Legs", startTime = 1_000)
    }

    private fun picker() = ExercisePickerViewModel(repository, CreateExerciseUseCase(repository))

    @Test
    fun `selected catalog exercises are deleted and dropped from picks`() = runTest {
        coEvery { repository.deleteExercise(any()) } returns true
        val vm = picker()
        vm.toggle(1)
        vm.toggle(2)
        vm.deleteSelection.onLongPress(1)
        vm.deleteSelection.onTap(3)
        vm.deleteSelectedExercises()
        coVerify { repository.deleteExercise(squat) }
        coVerify { repository.deleteExercise(plank) }
        coVerify(exactly = 0) { repository.deleteExercise(row) }
        assertEquals(setOf(2L), vm.selected)
        assertFalse(vm.deleteSelection.active)
        assertNull(vm.error)
    }

    @Test
    fun `exercises used in workouts are kept and reported`() = runTest {
        coEvery { repository.deleteExercise(squat) } returns false
        coEvery { repository.deleteExercise(row) } returns true
        val vm = picker()
        vm.deleteSelection.onLongPress(1)
        vm.deleteSelection.onTap(2)
        vm.deleteSelectedExercises()
        assertEquals(Res.string.selection_exercises_in_use, vm.error)
        assertFalse(vm.deleteSelection.active)
    }

    @Test
    fun `selected exercises are removed from the current workout`() = runTest {
        every { repository.getSessionExercises(5) } returns flowOf(listOf(
            ExerciseLogWithSets(ExerciseLogEntity(11, 5, 1), squat, emptyList()),
            ExerciseLogWithSets(ExerciseLogEntity(12, 5, 2), row, emptyList())
        ))
        val vm = WorkoutPlanViewModel(repository, AddExerciseToSessionUseCase(repository),
            FinishWorkoutSessionUseCase(repository), SavedStateHandle(mapOf("sessionId" to 5L)))
        vm.selection.onLongPress(12)
        vm.removeSelectedExercises()
        coVerify { repository.removeExerciseFromSession(12) }
        coVerify(exactly = 0) { repository.removeExerciseFromSession(11) }
        assertFalse(vm.selection.active)
    }
}
