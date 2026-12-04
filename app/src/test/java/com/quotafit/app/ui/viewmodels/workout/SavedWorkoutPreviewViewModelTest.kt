package com.quotafit.app.ui.viewmodels.workout

import androidx.lifecycle.SavedStateHandle
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.ExerciseLogWithSets
import com.quotafit.app.data.local.entity.PlannedSetEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.StartSavedWorkoutUseCase
import com.quotafit.app.domain.usecase.AddExerciseToSessionUseCase
import com.quotafit.app.domain.usecase.EditSavedWorkoutUseCase
import com.quotafit.app.utils.MainDispatcherRule
import com.quotafit.shared.resources.Res
import com.quotafit.shared.resources.workout_error_active_exists
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SavedWorkoutPreviewViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private lateinit var repository: WorkoutRepository
    private val active = MutableStateFlow<WorkoutSessionEntity?>(null)

    private val squat = ExerciseEntity(1, "Squat", "LEGS", "BARBELL", workingWeight = 80.0)
    private val lunge = ExerciseEntity(2, "Lunge", "LEGS", "DUMBBELL", isUnilateral = true, restSeconds = 60)
    private val friday = WorkoutSessionEntity(8, "Friday")

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        every { repository.getActiveSession() } returns active
        coEvery { repository.getSessionById(8) } returns friday
        every { repository.getSessionExercises(8) } returns flowOf(listOf(
            ExerciseLogWithSets(ExerciseLogEntity(11, 8, 1, plannedSets = 2, position = 0, restSeconds = 150), squat, emptyList(), listOf(
                PlannedSetEntity(2, 11, 2, 80.0, 8), PlannedSetEntity(1, 11, 1, 40.0, 10, isWarmup = true))),
            ExerciseLogWithSets(ExerciseLogEntity(12, 8, 2, plannedSets = 3, position = 1), lunge, emptyList())))
    }

    private fun preview() = SavedWorkoutPreviewViewModel(repository, StartSavedWorkoutUseCase(repository),
        EditSavedWorkoutUseCase(repository, AddExerciseToSessionUseCase(repository)), SavedStateHandle(mapOf("sessionId" to 8L)))

    @Test
    fun `preview lists exercises with their planned sets without starting`() = runTest {
        val vm = preview()

        val state = vm.preview.value!!
        assertEquals("Friday", state.name)
        assertFalse(state.isTemplate)
        assertEquals(listOf("Squat", "Lunge"), state.exercises.map { it.name })
        assertEquals(listOf(1, 2), state.exercises[0].sets.map { it.setNumber })
        assertEquals(ExerciseCategory.LEGS, state.exercises[1].category)
        assertEquals(3, state.exercises[1].plannedSets)
        assertTrue(state.exercises[1].oneSided)
        assertEquals(80.0, state.exercises[0].workingWeight!!, 0.0)
        assertEquals(5, state.setCount)
        assertEquals(listOf(150, 60), state.exercises.map { it.restSeconds })
        coVerify(exactly = 0) { repository.updateSession(any()) }
    }

    @Test
    fun `start opens the workout and is refused while another runs`() = runTest {
        active.value = WorkoutSessionEntity(5, "Legs", startTime = 1_000)
        val vm = preview()
        assertTrue(vm.running.value)
        vm.start { fail("Must not open a second workout") }
        assertEquals(Res.string.workout_error_active_exists, vm.error)

        active.value = null
        assertFalse(vm.running.value)
        var opened: Long? = null
        vm.start { opened = it }
        assertEquals(8L, opened)
        coVerify { repository.updateSession(match { it.id == 8L && it.startTime != null }) }
    }

    @Test
    fun `the saved workout is edited in place`() = runTest {
        coEvery { repository.getExerciseLogById(11) } returns ExerciseLogEntity(11, 8, 1, plannedSets = 2)
        coEvery { repository.getExerciseLogById(12) } returns ExerciseLogEntity(12, 8, 2, plannedSets = 3)
        coEvery { repository.getExerciseById(3) } returns ExerciseEntity(3, "Row", "BACK", "BARBELL")
        val vm = preview()
        assertEquals(listOf(11L, 12L), vm.preview.value!!.exercises.map { it.logId })
        assertEquals(setOf(1L, 2L), vm.exerciseIds)

        var renamed = false
        vm.rename("Saturday") { renamed = true }
        assertTrue(renamed)
        assertEquals("Saturday", vm.preview.value!!.name)
        coVerify { repository.updateSession(friday.copy(name = "Saturday")) }

        vm.addExercises(listOf(3))
        coVerify { repository.addExerciseToSession(8, 3, 3) }
        vm.moveExercise(0, 1)
        coVerify { repository.reorderSessionExercises(listOf(12, 11)) }
        vm.changeSets(12, +1)
        coVerify { repository.updatePlannedSets(12, 4) }
        vm.removeExercise(12)
        coVerify { repository.removeExerciseFromSession(12) }

        assertFalse(vm.setRest(11, "abc"))
        assertTrue(vm.setRest(11, "2:00"))
        coVerify { repository.updateExerciseRest(11, 120) }

        val first = vm.preview.value!!.exercises[0].sets[0]
        var saved = false
        vm.updatePlannedSet(first, "42,5", "9", null, null, "1:45") { saved = true }
        assertTrue(saved)
        coVerify { repository.updatePlannedSet(first.copy(weight = 42.5, reps = 9, restSeconds = 105)) }
        vm.updatePlannedSet(first, "x", "9", null, null, "") { fail("must not close") }
        assertNotNull(vm.editError)
        vm.updatePlannedSet(first, "40", "9", null, null, "abc") { fail("must not close") }
        assertNotNull(vm.editError)
        vm.addPlannedSet(11)
        coVerify { repository.addPlannedSet(11) }
        vm.deletePlannedSet(first)
        coVerify { repository.deletePlannedSet(first) }

        var deleted = false
        vm.delete { deleted = true }
        assertTrue(deleted)
        coVerify { repository.deleteSession(match { it.id == 8L }) }
    }
}
