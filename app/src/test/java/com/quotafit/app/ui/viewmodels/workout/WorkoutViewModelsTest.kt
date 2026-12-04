package com.quotafit.app.ui.viewmodels.workout

import com.quotafit.shared.resources.*

import androidx.lifecycle.SavedStateHandle
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.ExerciseLogWithSets
import com.quotafit.app.data.local.entity.SetLogEntity
import com.quotafit.app.data.local.entity.PlannedSetEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.model.PlannedExercise
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.usecase.AddExerciseToSessionUseCase
import com.quotafit.app.domain.usecase.ChangePlannedSetsUseCase
import com.quotafit.app.domain.usecase.CreateExerciseUseCase
import com.quotafit.app.domain.usecase.FinishWorkoutSessionUseCase
import com.quotafit.app.domain.usecase.EditSetUseCase
import com.quotafit.app.domain.usecase.LogSetUseCase
import com.quotafit.app.domain.usecase.StartWorkoutSessionUseCase
import com.quotafit.app.domain.usecase.SaveWorkoutPlanUseCase
import com.quotafit.app.domain.usecase.StartSavedWorkoutUseCase
import com.quotafit.app.domain.model.SavedWorkout
import com.quotafit.app.utils.MainDispatcherRule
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
class WorkoutViewModelsTest {
    @get:Rule val main = MainDispatcherRule()
    private lateinit var repository: WorkoutRepository

    private val squat = ExerciseEntity(1, "Squat", "LEGS", "BARBELL", workingWeight = 80.0)
    private val row = ExerciseEntity(2, "Row", "BACK", "BARBELL")
    private val plank = ExerciseEntity(3, "Plank", "CORE", "BODYWEIGHT")
    private val active = WorkoutSessionEntity(5, "Legs", startTime = 1_000)

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        every { repository.getActiveSession() } returns flowOf(null)
        every { repository.getExercises() } returns flowOf(listOf(plank, row, squat))
        coEvery { repository.getExerciseById(1) } returns squat
        coEvery { repository.getExerciseById(2) } returns row
        coEvery { repository.getSessionById(5) } returns active
    }

    // New workout

    private fun newWorkout() = NewWorkoutViewModel(repository, StartWorkoutSessionUseCase(repository),
        SaveWorkoutPlanUseCase(repository))

    @Test
    fun `plan collects picked exercises once with default sets and set count stays in limits`() = runTest {
        val vm = newWorkout()

        vm.addExercises(listOf(1, 2))
        vm.addExercises(listOf(1))
        vm.changeSets(1, +1)
        vm.changeSets(2, -5)
        repeat(30) { vm.changeSets(1, +1) }

        assertEquals(listOf("Squat", "Row"), vm.items.map { it.name })
        assertEquals(listOf(WorkoutLimits.MAX_SETS, WorkoutLimits.MIN_SETS), vm.items.map { it.plannedSets })
        vm.remove(2)
        assertEquals(listOf(1L), vm.items.map { it.exerciseId })
    }

    @Test
    fun `start needs a name and exercises and opens the new workout`() = runTest {
        coEvery { repository.createWorkout(any(), any()) } returns 42
        val vm = newWorkout()
        assertFalse(vm.canStart)
        vm.name = "Legs"
        assertFalse(vm.canStart)
        vm.addExercises(listOf(1))
        assertTrue(vm.canStart)

        var opened: Long? = null
        vm.start { opened = it }

        assertEquals(42L, opened)
        coVerify { repository.createWorkout(match { it.name == "Legs" }, listOf(PlannedExercise(1, WorkoutLimits.DEFAULT_SETS))) }
    }

    @Test
    fun `start shows why it failed and keeps the plan`() = runTest {
        every { repository.getActiveSession() } returns flowOf(active)
        val vm = newWorkout()
        vm.name = "Legs"
        vm.addExercises(listOf(1))

        vm.start { fail("Must not open a second workout") }

        assertEquals(Res.string.workout_error_active_exists, vm.error)
        assertEquals(1, vm.items.size)
        assertFalse(vm.busy)
    }

    @Test
    fun `plan is saved as a template or for later and the screen closes`() = runTest {
        coEvery { repository.createWorkout(any(), any()) } returns 50
        val vm = newWorkout()
        vm.name = "Push"
        vm.addExercises(listOf(1, 2))
        vm.changeSets(1, +1)

        var closed = 0
        vm.save(asTemplate = true) { closed++ }
        vm.save(asTemplate = false) { closed++ }

        assertEquals(2, closed)
        val plan = listOf(PlannedExercise(1, 4), PlannedExercise(2, 3))
        coVerify { repository.createWorkout(WorkoutSessionEntity(name = "Push", isTemplate = true), plan) }
        coVerify { repository.createWorkout(WorkoutSessionEntity(name = "Push"), plan) }
    }

    @Test
    fun `saved workouts are listed`() = runTest {
        val saved = listOf(SavedWorkout(8, "Friday", false, 2, 7), SavedWorkout(7, "Push", true, 3, 10))
        every { repository.getSavedWorkouts() } returns flowOf(saved)
        val vm = newWorkout()

        assertEquals(saved, vm.saved.value)
    }

    @Test
    fun `selected saved workouts are deleted but never a running one`() = runTest {
        every { repository.getActiveSession() } returns flowOf(active)
        val friday = WorkoutSessionEntity(8, "Friday")
        coEvery { repository.getSessionById(8) } returns friday
        val vm = newWorkout()

        vm.savedSelection.onLongPress(8)
        vm.savedSelection.onTap(5)
        vm.deleteSelectedSaved()

        coVerify { repository.deleteSession(friday) }
        coVerify(exactly = 0) { repository.deleteSession(active) }
        assertFalse(vm.savedSelection.active)
    }



    private fun picker() = ExercisePickerViewModel(repository, CreateExerciseUseCase(repository))

    @Test
    fun `catalog filters by search text and category and remembers picks`() = runTest {
        val vm = picker()
        assertEquals(listOf("Plank", "Row", "Squat"), vm.exercises.value.map { it.name })

        vm.query = "qu"
        assertEquals(listOf("Squat"), vm.exercises.value.map { it.name })
        vm.query = ""
        vm.category = ExerciseCategory.BACK
        assertEquals(listOf("Row"), vm.exercises.value.map { it.name })

        vm.toggle(2)
        vm.toggle(3)
        vm.toggle(3)
        assertEquals(setOf(2L), vm.selected)
    }

    @Test
    fun `created exercise is picked right away and duplicate name is explained`() = runTest {
        coEvery { repository.findExerciseByName("Hip thrust") } returns null
        coEvery { repository.findExerciseByName("Squat") } returns squat
        coEvery { repository.addExercise(any()) } returns 30
        val vm = picker()

        var created = false
        vm.createExercise("Hip thrust", ExerciseCategory.LEGS, Equipment.BARBELL,
            muscles = listOf(MuscleTarget(Muscle.GLUTES, Involvement.PRIMARY))) { created = true }
        assertTrue(created)
        assertTrue(30L in vm.selected)

        vm.createExercise("Squat", ExerciseCategory.LEGS, Equipment.BARBELL,
            muscles = listOf(MuscleTarget(Muscle.QUADS, Involvement.PRIMARY))) { fail("Duplicate must stay open") }
        assertEquals(Res.string.workout_error_duplicate_exercise, vm.error)
    }

    // Workout plan

    private val plan = MutableStateFlow(listOf(
        ExerciseLogWithSets(ExerciseLogEntity(11, 5, 1, plannedSets = 4), squat, listOf(
            SetLogEntity(2, 11, 2, 70.0, 8), SetLogEntity(1, 11, 1, 60.0, 10))),
        ExerciseLogWithSets(ExerciseLogEntity(12, 5, 2, plannedSets = 3), row, emptyList())
    ))

    private fun workoutPlan(): WorkoutPlanViewModel {
        every { repository.getSessionExercises(5) } returns plan
        return WorkoutPlanViewModel(repository, AddExerciseToSessionUseCase(repository),
            FinishWorkoutSessionUseCase(repository), SavedStateHandle(mapOf("sessionId" to 5L)))
    }

    @Test
    fun `plan shows done of planned sets and the latest set of each exercise`() = runTest {
        val vm = workoutPlan()

        val rows = vm.rows.value
        assertEquals(listOf(2 to 4, 0 to 3), rows.map { it.doneSets to it.plannedSets })
        assertEquals(70.0 to 8, rows[0].lastSet!!.weight to rows[0].lastSet!!.reps)
        assertNull(rows[1].lastSet)
        assertEquals(2 to 7, vm.totals.value)
        assertEquals("Legs", vm.session.value?.name)
    }

    @Test
    fun `exercises of a running workout can be put in another order`() = runTest {
        val vm = workoutPlan()

        vm.moveExercise(from = 1, to = 0)

        coVerify { repository.reorderSessionExercises(listOf(12L, 11L)) }
    }

    @Test
    fun `exercises of a new plan can be put in another order`() = runTest {
        coEvery { repository.getExerciseById(3) } returns plank
        val vm = newWorkout()
        vm.addExercises(listOf(1, 2, 3))

        vm.move(from = 0, to = 2)

        assertEquals(listOf(2L, 3L, 1L), vm.items.map { it.exerciseId })
    }

    @Test
    fun `adding exercises to a running workout and finishing it`() = runTest {
        coEvery { repository.getExerciseById(3) } returns plank
        coEvery { repository.addExerciseToSession(5, 3, any()) } returns 13
        val vm = workoutPlan()

        vm.addExercises(listOf(3))
        coVerify { repository.addExerciseToSession(5, 3, WorkoutLimits.DEFAULT_SETS) }

        var finished = false
        vm.finish { finished = true }
        assertTrue(finished)
        coVerify { repository.updateSession(match { it.id == 5L && it.endTime != null }) }
    }

    // Sets of one exercise

    private val exerciseFlow = MutableStateFlow<ExerciseLogWithSets?>(plan.value[0])

    private fun sets(): ExerciseSetsViewModel {
        every { repository.observeSessionExercise(11) } returns exerciseFlow
        coEvery { repository.getExerciseLogById(11) } returns plan.value[0].log
        coEvery { repository.getLastFinishedSet(1) } returns SetLogEntity(9, 99, 3, 75.0, 6)
        return ExerciseSetsViewModel(repository, LogSetUseCase(repository), ChangePlannedSetsUseCase(repository),
            EditSetUseCase(repository), SavedStateHandle(mapOf("exerciseLogId" to 11L)))
    }

    @Test
    fun `planned sets go down but not below the sets already done`() = runTest {
        val vm = sets()
        assertTrue(vm.canRemovePlannedSet)

        vm.removePlannedSet()
        coVerify { repository.updatePlannedSets(11, 3) }

        exerciseFlow.value = plan.value[0].copy(log = plan.value[0].log.copy(plannedSets = 2))
        assertFalse(vm.canRemovePlannedSet)
        vm.removePlannedSet()
        coVerify(exactly = 0) { repository.updatePlannedSets(11, 1) }
    }

    @Test
    fun `one-sided exercise copies left to right until right is changed`() = runTest {
        exerciseFlow.value = plan.value[0].copy(exercise = squat.copy(isUnilateral = true))
        coEvery { repository.addSet(11, 21.0, 10, 22.5, 10) } returns 3
        val vm = sets()
        assertTrue(vm.state.value!!.oneSided)

        vm.weight = "20"
        assertEquals("20", vm.weightRight)
        vm.reps = "10"
        assertEquals("10", vm.repsRight)
        vm.weightRight = "22,5"
        vm.weight = "21"
        assertEquals("22,5", vm.weightRight)
        vm.logSet()

        coVerify { repository.addSet(11, 21.0, 10, 22.5, 10) }
        assertEquals("", vm.repsRight)
    }

    @Test
    fun `rest comes from the plan, else from the exercise`() = runTest {
        exerciseFlow.value = plan.value[0].copy(exercise = squat.copy(restSeconds = 180))
        val vm = sets()
        assertEquals(180, vm.state.value!!.restSeconds)
        exerciseFlow.value = plan.value[0].copy(exercise = squat.copy(restSeconds = 180),
            log = plan.value[0].log.copy(restSeconds = 120))
        assertEquals(120, vm.state.value!!.restSeconds)
        exerciseFlow.value = plan.value[0]
        assertNull(vm.state.value!!.restSeconds)
    }

    @Test
    fun `rest shown is the one after the latest set when the plan sets it`() = runTest {
        val base = plan.value[0].copy(exercise = squat.copy(restSeconds = 90), sets = emptyList(), plan = listOf(
            PlannedSetEntity(1, 11, 1, 60.0, 8, restSeconds = 180), PlannedSetEntity(2, 11, 2, 60.0, 8)))
        exerciseFlow.value = base
        val vm = sets()
        assertEquals(180, vm.state.value!!.restNow)
        exerciseFlow.value = base.copy(sets = listOf(SetLogEntity(1, 11, 1, 60.0, 8)))
        assertEquals(180, vm.state.value!!.restNow)
        exerciseFlow.value = base.copy(sets = listOf(SetLogEntity(1, 11, 1, 60.0, 8), SetLogEntity(2, 11, 2, 60.0, 8)))
        assertEquals(90, vm.state.value!!.restNow)
    }

    @Test
    fun `a logged set can be corrected`() = runTest {
        val vm = sets()
        val set = vm.state.value!!.sets.first()
        var done = false

        vm.updateSet(set, "62,5", "9") { done = true }

        coVerify { repository.updateSet(set.copy(weight = 62.5, reps = 9)) }
        assertTrue(done)
        assertNull(vm.editError)
    }

    @Test
    fun `a wrong correction is not saved`() = runTest {
        val vm = sets()
        val set = vm.state.value!!.sets.first()
        var done = false

        vm.updateSet(set, "60", "0") { done = true }
        assertEquals(Res.string.workout_error_reps, vm.editError)
        vm.updateSet(set, "abc", "5") { done = true }
        assertEquals(Res.string.workout_error_weight, vm.editError)

        coVerify(exactly = 0) { repository.updateSet(any()) }
        assertFalse(done)
    }

    @Test
    fun `a logged set can be deleted`() = runTest {
        val vm = sets()
        val set = vm.state.value!!.sets.first()
        var done = false

        vm.deleteSet(set) { done = true }

        coVerify { repository.deleteSet(set) }
        assertTrue(done)
    }

    @Test
    fun `planned weight and reps fill each next set`() = runTest {
        val third = PlannedSetEntity(1, 11, 3, 80.0, 6, isWarmup = true)
        exerciseFlow.value = plan.value[0].copy(plan = listOf(third, PlannedSetEntity(2, 11, 4, 85.0, 5)))
        coEvery { repository.addSet(11, 80.0, 6) } returns 3
        val vm = sets()
        assertEquals(third, vm.state.value!!.plannedFor(3))
        assertEquals("80" to "6", vm.weight to vm.reps)

        vm.logSet()
        val current = exerciseFlow.value!!
        exerciseFlow.value = current.copy(sets = current.sets + SetLogEntity(3, 11, 3, 80.0, 6))
        assertEquals("85" to "5", vm.weight to vm.reps)
    }

    @Test
    fun `screen shows sets in order, last time and prefills weight from the previous set`() = runTest {
        val vm = sets()

        val state = vm.state.value!!
        assertEquals("Squat", state.exerciseName)
        assertEquals(listOf(1, 2), state.sets.map { it.setNumber })
        assertEquals(4, state.plannedSets)
        assertEquals(3, state.nextSetNumber)
        assertEquals(75.0 to 6, state.lastTime!!.weight to state.lastTime!!.reps)
        assertEquals("70", vm.weight)
        assertEquals("", vm.reps)
    }

    @Test
    fun `logging a set parses comma decimals, clears reps and keeps weight`() = runTest {
        coEvery { repository.addSet(11, 72.5, 7) } returns 3
        val vm = sets()
        assertFalse(vm.canLog)

        vm.weight = "72,5"
        vm.reps = "7"
        assertTrue(vm.canLog)
        vm.logSet()

        coVerify { repository.addSet(11, 72.5, 7) }
        assertEquals("72.5", vm.weight)
        assertEquals("", vm.reps)
        assertNull(vm.error)
    }

    @Test
    fun `invalid input is not logged and extra set raises the plan`() = runTest {
        val vm = sets()
        vm.weight = "-5"
        vm.reps = "8"
        vm.logSet()
        assertEquals(Res.string.workout_error_weight, vm.error)
        coVerify(exactly = 0) { repository.addSet(any(), any(), any()) }

        vm.addPlannedSet()
        coVerify { repository.updatePlannedSets(11, 5) }
    }

    // Dashboard card

    @Test
    fun `dashboard card shows the running workout with its progress or nothing`() = runTest {
        val running = MutableStateFlow<WorkoutSessionEntity?>(null)
        every { repository.getActiveSession() } returns running
        every { repository.getSessionExercises(5) } returns plan
        val vm = WorkoutDashboardViewModel(repository, FinishWorkoutSessionUseCase(repository))
        assertNull(vm.active.value)

        running.value = active

        assertEquals(ActiveWorkoutSummary(5, "Legs", 1_000, doneSets = 2, plannedSets = 7), vm.active.value)
    }

    @Test
    fun `a forgotten running workout can be finished from outside its screen`() = runTest {
        every { repository.getActiveSession() } returns MutableStateFlow(active)
        every { repository.getSessionExercises(5) } returns plan
        coEvery { repository.getSessionById(5) } returns active
        val vm = WorkoutDashboardViewModel(repository, FinishWorkoutSessionUseCase(repository))

        vm.finishActive()

        coVerify { repository.updateSession(match { it.id == 5L && it.endTime != null }) }
    }

    // Working weight

    @Test
    fun `working weight is pulled into the plan when an exercise is added`() = runTest {
        val vm = newWorkout()
        vm.addExercises(listOf(1, 2))

        assertEquals(listOf(80.0, null), vm.items.map { it.workingWeight })
        val planVm = workoutPlan()
        assertEquals(listOf(80.0, null), planVm.rows.value.map { it.workingWeight })
    }

    @Test
    fun `first set of an exercise is prefilled with its working weight`() = runTest {
        exerciseFlow.value = plan.value[0].copy(sets = emptyList())

        val vm = sets()

        assertEquals("80", vm.weight)
        assertEquals(80.0, vm.state.value!!.workingWeight!!, 0.0)
    }
}
