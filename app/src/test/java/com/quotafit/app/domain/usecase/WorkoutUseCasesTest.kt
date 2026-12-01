package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutException
import com.quotafit.app.domain.model.PlannedExercise
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.repository.WorkoutRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class WorkoutUseCasesTest {
    private lateinit var repository: WorkoutRepository

    private val active = WorkoutSessionEntity(id = 5, name = "Legs", startTime = 1_000)
    private val finished = WorkoutSessionEntity(id = 6, name = "Old", startTime = 10, endTime = 20)
    private val template = WorkoutSessionEntity(id = 7, name = "Push", isTemplate = true)
    private val squat = ExerciseEntity(id = 1, name = "Squat", category = "Legs", equipment = "Barbell")

    @Before
    fun setUp() {
        repository = mockk(relaxed = true)
        every { repository.getActiveSession() } returns flowOf(null)
        coEvery { repository.getSessionById(5) } returns active
        coEvery { repository.getSessionById(6) } returns finished
        coEvery { repository.getSessionById(7) } returns template
        coEvery { repository.getSessionById(99) } returns null
        coEvery { repository.getExerciseById(1) } returns squat
        coEvery { repository.getExerciseById(99) } returns null
        coEvery { repository.getExerciseLogById(11) } returns ExerciseLogEntity(11, sessionId = 5, exerciseId = 1)
        coEvery { repository.getExerciseLogById(12) } returns ExerciseLogEntity(12, sessionId = 6, exerciseId = 1)
        coEvery { repository.getExerciseLogById(99) } returns null
    }

    private fun Result<*>.error() = (exceptionOrNull() as WorkoutException).error

    // Start

    private val plan = listOf(PlannedExercise(exerciseId = 1, plannedSets = 4))

    @Test
    fun `start creates a started workout with trimmed name and its planned exercises`() = runTest {
        coEvery { repository.createWorkout(any(), any()) } returns 42

        val result = StartWorkoutSessionUseCase(repository)("  Legs day ", plan, startTime = 500)

        assertEquals(42L, result.getOrThrow())
        coVerify { repository.createWorkout(WorkoutSessionEntity(name = "Legs day", startTime = 500), plan) }
    }

    @Test
    fun `start is refused while another workout is active`() = runTest {
        every { repository.getActiveSession() } returns flowOf(active)

        val result = StartWorkoutSessionUseCase(repository)("Legs", plan, startTime = 500)

        assertEquals(WorkoutError.ACTIVE_SESSION_EXISTS, result.error())
        coVerify(exactly = 0) { repository.createWorkout(any(), any()) }
    }

    @Test
    fun `start rejects blank name, negative time, empty plan and wrong set counts`() = runTest {
        val start = StartWorkoutSessionUseCase(repository)

        assertEquals(WorkoutError.INVALID_NAME, start("   ", plan, startTime = 500).error())
        assertEquals(WorkoutError.INVALID_TIME, start("Legs", plan, startTime = -1).error())
        assertEquals(WorkoutError.NO_EXERCISES, start("Legs", emptyList(), startTime = 500).error())
        assertEquals(WorkoutError.INVALID_PLANNED_SETS,
            start("Legs", listOf(PlannedExercise(1, 0)), startTime = 500).error())
        assertEquals(WorkoutError.INVALID_PLANNED_SETS,
            start("Legs", listOf(PlannedExercise(1, WorkoutLimits.MAX_SETS + 1)), startTime = 500).error())
        coVerify(exactly = 0) { repository.createWorkout(any(), any()) }
    }

    @Test
    fun `start without explicit time uses the clock`() = runTest {
        coEvery { repository.createWorkout(any(), any()) } returns 42

        StartWorkoutSessionUseCase(repository, com.quotafit.app.utils.FixedClock(7_000))("Legs", plan)

        coVerify { repository.createWorkout(WorkoutSessionEntity(name = "Legs", startTime = 7_000), plan) }
    }

    @Test
    fun `finish without explicit time uses the clock`() = runTest {
        FinishWorkoutSessionUseCase(repository, com.quotafit.app.utils.FixedClock(9_000))(sessionId = 5)

        coVerify { repository.updateSession(active.copy(endTime = 9_000)) }
    }

    // Finish

    @Test
    fun `finish stores end time of active session`() = runTest {
        val result = FinishWorkoutSessionUseCase(repository)(sessionId = 5, endTime = 4_000)

        assertEquals(Unit, result.getOrThrow())
        coVerify { repository.updateSession(active.copy(endTime = 4_000)) }
    }

    @Test
    fun `finish rejects missing, finished and template sessions`() = runTest {
        val finish = FinishWorkoutSessionUseCase(repository)

        assertEquals(WorkoutError.SESSION_NOT_FOUND, finish(99, 4_000).error())
        assertEquals(WorkoutError.SESSION_NOT_ACTIVE, finish(6, 4_000).error())
        assertEquals(WorkoutError.SESSION_NOT_ACTIVE, finish(7, 4_000).error())
        coVerify(exactly = 0) { repository.updateSession(any()) }
    }

    @Test
    fun `finish rejects end time before start`() = runTest {
        assertEquals(WorkoutError.INVALID_TIME, FinishWorkoutSessionUseCase(repository)(5, 999).error())
    }

    // Add exercise

    @Test
    fun `exercise is added to active session or template`() = runTest {
        coEvery { repository.addExerciseToSession(5, 1, WorkoutLimits.DEFAULT_SETS) } returns 11
        coEvery { repository.addExerciseToSession(7, 1, WorkoutLimits.DEFAULT_SETS) } returns 13
        val add = AddExerciseToSessionUseCase(repository)

        assertEquals(11L, add(sessionId = 5, exerciseId = 1).getOrThrow())
        assertEquals(13L, add(sessionId = 7, exerciseId = 1).getOrThrow())
    }

    @Test
    fun `exercise is not added to finished or missing session or when exercise is missing`() = runTest {
        val add = AddExerciseToSessionUseCase(repository)

        assertEquals(WorkoutError.SESSION_NOT_FOUND, add(99, 1).error())
        assertEquals(WorkoutError.SESSION_NOT_ACTIVE, add(6, 1).error())
        assertEquals(WorkoutError.EXERCISE_NOT_FOUND, add(5, 99).error())
        coVerify(exactly = 0) { repository.addExerciseToSession(any(), any(), any()) }
    }

    // Log set

    @Test
    fun `set is logged with weight and reps`() = runTest {
        coEvery { repository.addSet(11, 62.5, 8) } returns 21

        assertEquals(21L, LogSetUseCase(repository)(exerciseLogId = 11, weight = 62.5, reps = 8).getOrThrow())
    }

    @Test
    fun `bodyweight set with zero weight is allowed`() = runTest {
        coEvery { repository.addSet(11, 0.0, 15) } returns 22

        assertEquals(22L, LogSetUseCase(repository)(11, 0.0, 15).getOrThrow())
    }

    @Test
    fun `set rejects invalid weight and reps`() = runTest {
        val log = LogSetUseCase(repository)

        assertEquals(WorkoutError.INVALID_WEIGHT, log(11, -1.0, 8).error())
        assertEquals(WorkoutError.INVALID_WEIGHT, log(11, Double.NaN, 8).error())
        assertEquals(WorkoutError.INVALID_WEIGHT, log(11, Double.POSITIVE_INFINITY, 8).error())
        assertEquals(WorkoutError.INVALID_REPS, log(11, 60.0, 0).error())
        assertEquals(WorkoutError.INVALID_REPS, log(11, 60.0, -3).error())
        coVerify(exactly = 0) { repository.addSet(any(), any(), any()) }
    }

    @Test
    fun `set is not logged into missing exercise or finished workout`() = runTest {
        val log = LogSetUseCase(repository)

        assertEquals(WorkoutError.EXERCISE_LOG_NOT_FOUND, log(99, 60.0, 8).error())
        assertEquals(WorkoutError.SESSION_NOT_ACTIVE, log(12, 60.0, 8).error())
        coVerify(exactly = 0) { repository.addSet(any(), any(), any()) }
    }

    // Planned sets

    @Test
    fun `planned sets change within limits`() = runTest {
        val change = ChangePlannedSetsUseCase(repository)

        assertEquals(Unit, change(exerciseLogId = 11, plannedSets = 5).getOrThrow())
        coVerify { repository.updatePlannedSets(11, 5) }
        assertEquals(WorkoutError.INVALID_PLANNED_SETS, change(11, 0).error())
        assertEquals(WorkoutError.INVALID_PLANNED_SETS, change(11, WorkoutLimits.MAX_SETS + 1).error())
        assertEquals(WorkoutError.EXERCISE_LOG_NOT_FOUND, change(99, 4).error())
        assertEquals(WorkoutError.SESSION_NOT_ACTIVE, change(12, 4).error())
        coVerify(exactly = 1) { repository.updatePlannedSets(any(), any()) }
    }

    // Create exercise

    @Test
    fun `new exercise is saved with trimmed name and chosen category`() = runTest {
        coEvery { repository.findExerciseByName("Hip thrust") } returns null
        coEvery { repository.addExercise(any()) } returns 30

        val result = CreateExerciseUseCase(repository)("  Hip thrust ", ExerciseCategory.LEGS, Equipment.BARBELL)

        assertEquals(30L, result.getOrThrow())
        coVerify { repository.addExercise(ExerciseEntity(name = "Hip thrust", category = "LEGS", equipment = "BARBELL")) }
    }

    @Test
    fun `new exercise needs a unique non blank name`() = runTest {
        coEvery { repository.findExerciseByName("Squat") } returns squat
        val create = CreateExerciseUseCase(repository)

        assertEquals(WorkoutError.INVALID_NAME, create(" ", ExerciseCategory.LEGS, Equipment.BARBELL).error())
        assertEquals(WorkoutError.DUPLICATE_NAME, create("Squat", ExerciseCategory.LEGS, Equipment.BARBELL).error())
        coVerify(exactly = 0) { repository.addExercise(any()) }
    }

    @Test
    fun `new exercise keeps an optional working weight and rejects a negative one`() = runTest {
        coEvery { repository.findExerciseByName(any()) } returns null
        coEvery { repository.addExercise(any()) } returns 31
        val create = CreateExerciseUseCase(repository)

        assertEquals(31L, create("Deadlift", ExerciseCategory.BACK, Equipment.BARBELL, workingWeight = 100.0).getOrThrow())
        coVerify { repository.addExercise(ExerciseEntity(name = "Deadlift", category = "BACK", equipment = "BARBELL", workingWeight = 100.0)) }
        assertEquals(WorkoutError.INVALID_WEIGHT,
            create("Row", ExerciseCategory.BACK, Equipment.BARBELL, workingWeight = -1.0).error())
    }
}
