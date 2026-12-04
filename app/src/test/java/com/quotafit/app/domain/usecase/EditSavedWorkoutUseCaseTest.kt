package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.PlannedSetEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutException
import com.quotafit.app.domain.model.WorkoutLimits
import com.quotafit.app.domain.repository.WorkoutRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class EditSavedWorkoutUseCaseTest {
    private val planned = WorkoutSessionEntity(8, "Friday")
    private val running = WorkoutSessionEntity(5, "Legs", startTime = 1_000)
    private val log = ExerciseLogEntity(11, 8, 1, plannedSets = 3)
    private val runningLog = ExerciseLogEntity(21, 5, 1, plannedSets = 3)
    private val set = PlannedSetEntity(1, 11, 1, 60.0, 8)
    private val repository = mockk<WorkoutRepository>(relaxed = true).also {
        coEvery { it.getSessionById(8) } returns planned
        coEvery { it.getSessionById(5) } returns running
        coEvery { it.getExerciseLogById(11) } returns log
        coEvery { it.getExerciseLogById(21) } returns runningLog
        coEvery { it.getExerciseById(1) } returns ExerciseEntity(1, "Squat", "LEGS", "BARBELL")
    }
    private val edit = EditSavedWorkoutUseCase(repository, AddExerciseToSessionUseCase(repository))

    private fun Result<*>.error() = (exceptionOrNull() as WorkoutException).error

    @Test
    fun `a saved workout is renamed with a clean name and deleted`() = runTest {
        edit.rename(8, "  Day  B ").getOrThrow()
        coVerify { repository.updateSession(planned.copy(name = "Day B")) }
        assertEquals(WorkoutError.INVALID_NAME, edit.rename(8, " ").error())

        edit.delete(8).getOrThrow()
        coVerify { repository.deleteSession(planned) }
    }

    @Test
    fun `a started or finished workout is not changed here`() = runTest {
        assertEquals(WorkoutError.SESSION_NOT_ACTIVE, edit.rename(5, "Other").error())
        assertEquals(WorkoutError.SESSION_NOT_ACTIVE, edit.delete(5).error())
        assertEquals(WorkoutError.SESSION_NOT_ACTIVE, edit.setRest(21, 90).error())
        assertEquals(WorkoutError.SESSION_NOT_ACTIVE, edit.changeSets(21, 4).error())
        coVerify(exactly = 0) { repository.updateSession(any()); repository.deleteSession(any()) }
    }

    @Test
    fun `exercises are added, removed and ordered`() = runTest {
        edit.addExercises(8, listOf(1, 1)).getOrThrow()
        coVerify(exactly = 1) { repository.addExerciseToSession(8, 1, WorkoutLimits.DEFAULT_SETS) }
        edit.removeExercise(11).getOrThrow()
        coVerify { repository.removeExerciseFromSession(11) }
        edit.reorder(8, listOf(12, 11)).getOrThrow()
        coVerify { repository.reorderSessionExercises(listOf(12, 11)) }
    }

    @Test
    fun `set count, rest and planned sets stay within bounds`() = runTest {
        edit.changeSets(11, 4).getOrThrow()
        coVerify { repository.updatePlannedSets(11, 4) }
        assertEquals(WorkoutError.INVALID_PLANNED_SETS, edit.changeSets(11, WorkoutLimits.MAX_SETS + 1).error())

        edit.setRest(11, 90).getOrThrow()
        edit.setRest(11, null).getOrThrow()
        coVerify { repository.updateExerciseRest(11, 90); repository.updateExerciseRest(11, null) }
        assertEquals(WorkoutError.INVALID_REST, edit.setRest(11, 4000).error())

        edit.updatePlannedSet(set, 62.5, 6, null, null, 150).getOrThrow()
        coVerify { repository.updatePlannedSet(set.copy(weight = 62.5, reps = 6, restSeconds = 150)) }
        assertEquals(WorkoutError.INVALID_REST, edit.updatePlannedSet(set, 60.0, 6, null, null, -1).error())
        assertEquals(WorkoutError.INVALID_WEIGHT, edit.updatePlannedSet(set, -1.0, 6, null, null, null).error())
        assertEquals(WorkoutError.INVALID_REPS, edit.updatePlannedSet(set, 60.0, 0, null, null, null).error())

        edit.addPlannedSet(11).getOrThrow()
        coVerify { repository.addPlannedSet(11) }
        coEvery { repository.getExerciseLogById(11) } returns log.copy(plannedSets = WorkoutLimits.MAX_SETS)
        assertEquals(WorkoutError.INVALID_PLANNED_SETS, edit.addPlannedSet(11).error())

        edit.deletePlannedSet(set).getOrThrow()
        coVerify { repository.deletePlannedSet(set) }
    }
}
