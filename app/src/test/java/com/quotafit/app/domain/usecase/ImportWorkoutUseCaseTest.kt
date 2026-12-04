package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutException
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.workoutimport.ImportPlan
import com.quotafit.app.domain.workoutimport.ImportPlanExercise
import com.quotafit.app.domain.workoutimport.NewExercise
import com.quotafit.app.domain.workoutimport.PlannedSet
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ImportWorkoutUseCaseTest {
    private val squat = ExerciseEntity(1, "Squat", "LEGS", "BARBELL")
    private val lunge = ExerciseEntity(2, "Lunge", "LEGS", "DUMBBELL", isUnilateral = true)
    private val repository = mockk<WorkoutRepository>(relaxed = true).also {
        coEvery { it.getExerciseById(1) } returns squat
        coEvery { it.getExerciseById(2) } returns lunge
        coEvery { it.getExerciseById(99) } returns null
        coEvery { it.findExerciseByName(any()) } returns null
        coEvery { it.findExerciseByName("squat") } returns squat
        coEvery { it.importWorkout(any()) } returns 7
    }
    private val import = ImportWorkoutUseCase(repository)

    private fun new(name: String = "Step-up", muscles: List<MuscleTarget> = listOf(MuscleTarget(Muscle.QUADS, Involvement.PRIMARY))) =
        NewExercise(name, ExerciseCategory.LEGS, Equipment.DUMBBELL, false, ExerciseRole.MAIN, false, muscles)
    private fun existing(id: Long, vararg sets: PlannedSet) = ImportPlanExercise(existingId = id, sets = sets.toList())
    private val ok = PlannedSet(60.0, 8)

    private suspend fun error(plan: ImportPlan) = (import(plan).exceptionOrNull() as WorkoutException).error

    @Test
    fun `valid plan is saved`() = runTest {
        assertEquals(7L, import(ImportPlan(" Day A ", listOf(existing(1, ok)))).getOrThrow())
        coVerify { repository.importWorkout(ImportPlan("Day A", listOf(existing(1, ok)))) }
    }

    @Test
    fun `workout name and size are checked`() = runTest {
        assertEquals(WorkoutError.INVALID_NAME, error(ImportPlan("  ", listOf(existing(1, ok)))))
        assertEquals(WorkoutError.INVALID_NAME, error(ImportPlan("x".repeat(101), listOf(existing(1, ok)))))
        assertEquals(WorkoutError.NO_EXERCISES, error(ImportPlan("Day", emptyList())))
        assertEquals(WorkoutError.INVALID_PLANNED_SETS, error(ImportPlan("Day", listOf(existing(1)))))
        assertEquals(WorkoutError.INVALID_PLANNED_SETS, error(ImportPlan("Day", listOf(existing(1, *Array(21) { ok })))))
    }

    @Test
    fun `set values use the manual input bounds`() = runTest {
        assertEquals(WorkoutError.INVALID_WEIGHT, error(ImportPlan("Day", listOf(existing(1, PlannedSet(1e300, 8))))))
        assertEquals(WorkoutError.INVALID_WEIGHT, error(ImportPlan("Day", listOf(existing(1, PlannedSet(-1.0, 8))))))
        assertEquals(WorkoutError.INVALID_WEIGHT, error(ImportPlan("Day", listOf(existing(1, PlannedSet(Double.NaN, 8))))))
        assertEquals(WorkoutError.INVALID_REPS, error(ImportPlan("Day", listOf(existing(1, PlannedSet(20.0, 0))))))
        assertEquals(WorkoutError.INVALID_REPS, error(ImportPlan("Day", listOf(existing(1, PlannedSet(20.0, 1001))))))
    }

    @Test
    fun `every exercise is either a catalog one or a valid new one`() = runTest {
        assertEquals(WorkoutError.EXERCISE_NOT_FOUND, error(ImportPlan("Day", listOf(existing(99, ok)))))
        assertEquals(WorkoutError.EXERCISE_NOT_FOUND, error(ImportPlan("Day", listOf(ImportPlanExercise(sets = listOf(ok))))))
        assertEquals(WorkoutError.NO_MUSCLE, error(ImportPlan("Day", listOf(ImportPlanExercise(newExercise = new(muscles = emptyList()), sets = listOf(ok))))))
        assertEquals(WorkoutError.INVALID_NAME, error(ImportPlan("Day", listOf(ImportPlanExercise(newExercise = new(" "), sets = listOf(ok))))))
        assertEquals(WorkoutError.DUPLICATE_NAME, error(ImportPlan("Day", listOf(ImportPlanExercise(newExercise = new("squat"), sets = listOf(ok))))))
        coVerify(exactly = 0) { repository.importWorkout(any()) }
    }

    @Test
    fun `sides follow the exercise`() = runTest {
        import(ImportPlan("Day", listOf(
            existing(2, PlannedSet(10.0, 12), PlannedSet(10.0, 12, 12.5, 10)),
            existing(1, PlannedSet(60.0, 8, 70.0, 5))
        ))).getOrThrow()
        coVerify { repository.importWorkout(ImportPlan("Day", listOf(
            existing(2, PlannedSet(10.0, 12, 10.0, 12), PlannedSet(10.0, 12, 12.5, 10)),
            existing(1, PlannedSet(60.0, 8))
        ))) }
    }

    @Test
    fun `rest between sets is kept and checked like manual input`() = runTest {
        val withRest = ImportPlanExercise(existingId = 1, sets = listOf(ok), restSeconds = 120)
        import(ImportPlan("Day", listOf(withRest))).getOrThrow()
        coVerify { repository.importWorkout(ImportPlan("Day", listOf(withRest))) }
        assertEquals(WorkoutError.INVALID_REST, error(ImportPlan("Day", listOf(withRest.copy(restSeconds = -5)))))
        assertEquals(WorkoutError.INVALID_REST, error(ImportPlan("Day", listOf(withRest.copy(sets = listOf(ok.copy(restSeconds = 9999)))))))
        assertEquals(WorkoutError.INVALID_REST, error(ImportPlan("Day", listOf(
            ImportPlanExercise(newExercise = new().copy(restSeconds = 4000), sets = listOf(ok))))))
    }

    @Test
    fun `a race on a new name is a failure, not a crash`() = runTest {
        coEvery { repository.importWorkout(any()) } throws WorkoutException(WorkoutError.DUPLICATE_NAME)
        assertEquals(WorkoutError.DUPLICATE_NAME, error(ImportPlan("Day", listOf(ImportPlanExercise(newExercise = new(), sets = listOf(ok))))))
    }
}
