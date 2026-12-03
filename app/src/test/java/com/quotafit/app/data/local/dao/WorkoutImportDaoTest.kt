package com.quotafit.app.data.local.dao

import com.quotafit.app.data.local.RoomTest
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseMuscleEntity
import com.quotafit.app.data.local.entity.PlannedSetEntity
import com.quotafit.app.data.repository.WorkoutRepositoryImpl
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutException
import com.quotafit.app.domain.workoutimport.ImportPlan
import com.quotafit.app.domain.workoutimport.ImportPlanExercise
import com.quotafit.app.domain.workoutimport.NewExercise
import com.quotafit.app.domain.workoutimport.PlannedSet
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** Importing a plan writes everything in one go, or nothing. */
class WorkoutImportDaoTest : RoomTest() {
    private val repository get() = WorkoutRepositoryImpl(database.exerciseDao(), database.workoutSessionDao(),
        database.exerciseLogDao(), database.setLogDao(), database.workoutImportDao())

    private fun lunge(name: String = "Lunge") = NewExercise(name, ExerciseCategory.LEGS, Equipment.DUMBBELL, oneSided = true,
        role = ExerciseRole.MAIN, bodyweight = false, muscles = listOf(MuscleTarget(Muscle.QUADS, Involvement.PRIMARY)))

    private fun count(table: String) = database.openHelper.writableDatabase.query("SELECT COUNT(*) FROM $table")
        .use { it.moveToFirst(); it.getInt(0) }

    @Test
    fun `import saves a planned workout`() = runBlocking {
        val squat = database.exerciseDao().insert(ExerciseEntity(name = "Squat", category = "LEGS", equipment = "BARBELL"))
        val id = repository.importWorkout(ImportPlan("Day A", listOf(
            ImportPlanExercise(existingId = squat, sets = listOf(PlannedSet(40.0, 10, warmup = true), PlannedSet(80.0, 8))),
            ImportPlanExercise(newExercise = lunge(), sets = listOf(PlannedSet(12.5, 10, 15.0, 9)))
        )))

        val session = database.workoutSessionDao().getSessionById(id)!!
        assertEquals("Day A", session.name)
        assertNull(session.startTime)
        assertFalse(session.isTemplate)
        val items = database.exerciseLogDao().getSessionExercises(id).first()
        assertEquals(listOf("Squat", "Lunge"), items.map { it.exercise.name })
        assertEquals(listOf(2, 1), items.map { it.log.plannedSets })
        assertEquals(listOf(PlannedSetEntity(0, items[0].log.id, 1, 40.0, 10, isWarmup = true),
            PlannedSetEntity(0, items[0].log.id, 2, 80.0, 8)), items[0].sortedPlan.map { it.copy(id = 0) })
        assertEquals(PlannedSetEntity(0, items[1].log.id, 1, 12.5, 10, 15.0, 9), items[1].sortedPlan.single().copy(id = 0))
        assertTrue(items[1].exercise.isUnilateral)
        assertEquals(listOf(ExerciseMuscleEntity(items[1].exercise.id, "QUADS", "PRIMARY")),
            database.exerciseDao().getMuscles(items[1].exercise.id))
        assertEquals(listOf(id), database.workoutSessionDao().getSavedWorkouts().first().map { it.id })
    }

    @Test
    fun `a new exercise named twice is created once`() = runBlocking {
        val id = repository.importWorkout(ImportPlan("Day", listOf(
            ImportPlanExercise(newExercise = lunge(), sets = listOf(PlannedSet(10.0, 10))),
            ImportPlanExercise(newExercise = lunge("lunge"), sets = listOf(PlannedSet(12.0, 8)))
        )))
        assertEquals(1, count("exercises"))
        assertEquals(2, database.exerciseLogDao().getSessionExercises(id).first().size)
    }

    @Test
    fun `failed import leaves nothing behind`() = runBlocking {
        database.exerciseDao().insert(ExerciseEntity(name = "Lunge", category = "LEGS", equipment = "DUMBBELL"))
        val error = try {
            repository.importWorkout(ImportPlan("Day", listOf(
                ImportPlanExercise(newExercise = lunge("Step-up"), sets = listOf(PlannedSet(10.0, 10))),
                ImportPlanExercise(newExercise = lunge("LUNGE"), sets = listOf(PlannedSet(10.0, 10)))
            )))
            null
        } catch (e: WorkoutException) { e.error }
        assertEquals(WorkoutError.DUPLICATE_NAME, error)
        assertEquals(1, count("exercises"))
        assertEquals(0, count("exercise_muscles"))
        assertEquals(0, count("workout_sessions"))
        assertEquals(0, count("exercise_logs"))
        assertEquals(0, count("planned_sets"))
    }

    @Test
    fun `plan goes with its workout`() = runBlocking {
        val id = repository.importWorkout(ImportPlan("Day", listOf(
            ImportPlanExercise(newExercise = lunge(), sets = listOf(PlannedSet(10.0, 10))))))
        database.workoutSessionDao().delete(database.workoutSessionDao().getSessionById(id)!!)
        assertEquals(0, count("planned_sets"))
    }
}
