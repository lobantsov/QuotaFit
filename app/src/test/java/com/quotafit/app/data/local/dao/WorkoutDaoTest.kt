package com.quotafit.app.data.local.dao

import android.database.sqlite.SQLiteConstraintException
import com.quotafit.app.data.local.RoomTest
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.ExerciseMuscleEntity
import com.quotafit.app.data.local.entity.SetLogEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class WorkoutDaoTest : RoomTest() {
    private val exercises get() = database.exerciseDao()
    private val sessions get() = database.workoutSessionDao()
    private val exerciseLogs get() = database.exerciseLogDao()
    private val sets get() = database.setLogDao()

    @Test
    fun `exercise catalog is sorted by name ignoring case`() = runBlocking {
        exercises.insertAll(listOf(
            ExerciseEntity(name = "squat", category = "Legs", equipment = "Barbell"),
            ExerciseEntity(name = "Bench press", category = "Chest", equipment = "Barbell"),
            ExerciseEntity(name = "Deadlift", category = "Back", equipment = "Barbell")
        ))
        assertEquals(listOf("Bench press", "Deadlift", "squat"),
            exercises.getAllExercises().first().map { it.name })
    }

    @Test
    fun `muscles are replaced and go with their exercise`() = runBlocking {
        val id = exercises.insert(ExerciseEntity(name = "Squat", category = "LEGS", equipment = "BARBELL"))
        exercises.replaceMuscles(id, listOf(ExerciseMuscleEntity(id, "QUADS", "PRIMARY"), ExerciseMuscleEntity(id, "GLUTES", "SECONDARY")))
        exercises.replaceMuscles(id, listOf(ExerciseMuscleEntity(id, "QUADS", "PRIMARY")))
        assertEquals(listOf(ExerciseMuscleEntity(id, "QUADS", "PRIMARY")), exercises.getAllMuscles().first())
        exercises.delete(exercises.getExerciseById(id)!!)
        assertTrue(exercises.getAllMuscles().first().isEmpty())
    }

    @Test
    fun `logged exercise is in use and cannot be deleted`() = runBlocking {
        val exerciseId = exercises.insert(ExerciseEntity(name = "Squat", category = "Legs", equipment = "Barbell"))
        val unusedId = exercises.insert(ExerciseEntity(name = "Plank", category = "Core", equipment = "None"))
        val sessionId = sessions.insert(WorkoutSessionEntity(name = "Legs", startTime = 100))
        exerciseLogs.insert(ExerciseLogEntity(sessionId = sessionId, exerciseId = exerciseId))

        assertTrue(exercises.isExerciseInUse(exerciseId))
        assertFalse(exercises.isExerciseInUse(unusedId))
        try {
            exercises.delete(exercises.getExerciseById(exerciseId)!!)
            fail("Deleting a logged exercise must fail")
        } catch (_: SQLiteConstraintException) {
            // RESTRICT keeps workout history intact.
        }
        assertNotNull(exercises.getExerciseById(exerciseId))
    }

    @Test
    fun `hidden exercises leave the catalog`() = runBlocking {
        val squat = exercises.insert(ExerciseEntity(name = "Squat", category = "LEGS", equipment = "BARBELL"))
        exercises.insert(ExerciseEntity(name = "Row", category = "BACK", equipment = "BARBELL"))
        sessions.createWithExercises(WorkoutSessionEntity(name = "Legs", startTime = 1, endTime = 2),
            listOf(ExerciseLogEntity(sessionId = 0, exerciseId = squat)))

        exercises.setArchived(squat, true)

        assertEquals(listOf("Row"), exercises.getAllExercises().first().map { it.name })
        assertEquals(listOf("Squat"), exercises.getArchivedExercises().first().map { it.name })
        assertEquals(mapOf(squat to 1), exercises.getUsage().first().associate { it.exerciseId to it.workouts })
        exercises.setArchived(squat, false)
        assertEquals(listOf("Row", "Squat"), exercises.getAllExercises().first().map { it.name })
    }

    @Test
    fun `exercise order is kept`() = runBlocking {
        val squat = exercises.insert(ExerciseEntity(name = "Squat", category = "Legs", equipment = "Barbell"))
        val row = exercises.insert(ExerciseEntity(name = "Row", category = "Back", equipment = "Barbell"))
        val press = exercises.insert(ExerciseEntity(name = "Press", category = "Chest", equipment = "Barbell"))
        val sessionId = sessions.createWithExercises(WorkoutSessionEntity(name = "Full", startTime = 100), listOf(
            ExerciseLogEntity(sessionId = 0, exerciseId = squat), ExerciseLogEntity(sessionId = 0, exerciseId = row)))
        val ids = exerciseLogs.getSessionExercises(sessionId).first().map { it.log.id }

        exerciseLogs.reorder(listOf(ids[1], ids[0]))
        exerciseLogs.insertLast(ExerciseLogEntity(sessionId = sessionId, exerciseId = press))

        assertEquals(listOf("Row", "Squat", "Press"),
            exerciseLogs.getSessionExercises(sessionId).first().map { it.exercise.name })
    }

    @Test
    fun `deleted set renumbers rest`() = runBlocking {
        val exerciseId = exercises.insert(ExerciseEntity(name = "Squat", category = "Legs", equipment = "Barbell"))
        val sessionId = sessions.insert(WorkoutSessionEntity(name = "Legs", startTime = 100))
        val logId = exerciseLogs.insert(ExerciseLogEntity(sessionId = sessionId, exerciseId = exerciseId))
        sets.insertNextSet(logId, 60.0, 10)
        val second = sets.getSetById(sets.insertNextSet(logId, 70.0, 8))!!
        sets.insertNextSet(logId, 80.0, 6)

        sets.deleteAndRenumber(second)

        val left = exerciseLogs.getSessionExercises(sessionId).first().single().sortedSets
        assertEquals(listOf(1 to 60.0, 2 to 80.0), left.map { it.setNumber to it.weight })
    }

    @Test
    fun `active session is started unfinished and not a template`() = runBlocking {
        assertNull(sessions.getActiveSession().first())
        sessions.insert(WorkoutSessionEntity(name = "Template", startTime = 50, isTemplate = true))
        sessions.insert(WorkoutSessionEntity(name = "Done", startTime = 10, endTime = 20))
        sessions.insert(WorkoutSessionEntity(name = "Planned"))
        val activeId = sessions.insert(WorkoutSessionEntity(name = "Now", startTime = 100))

        assertEquals(activeId, sessions.getActiveSession().first()?.id)
    }

    @Test
    fun `history holds only finished workouts newest first and templates are listed by name`() = runBlocking {
        sessions.insertAll(listOf(
            WorkoutSessionEntity(name = "Old", startTime = 10, endTime = 20),
            WorkoutSessionEntity(name = "New", startTime = 30, endTime = 40),
            WorkoutSessionEntity(name = "Active", startTime = 50),
            WorkoutSessionEntity(name = "Push", isTemplate = true),
            WorkoutSessionEntity(name = "legs", isTemplate = true)
        ))

        assertEquals(listOf("New", "Old"), sessions.getFinishedSessions().first().map { it.name })
        assertEquals(listOf("legs", "Push"), sessions.getTemplates().first().map { it.name })
    }

    @Test
    fun `session exercises come with exercise and sets in order`() = runBlocking {
        val squat = exercises.insert(ExerciseEntity(name = "Squat", category = "Legs", equipment = "Barbell"))
        val bench = exercises.insert(ExerciseEntity(name = "Bench", category = "Chest", equipment = "Barbell"))
        val sessionId = sessions.insert(WorkoutSessionEntity(name = "Full body", startTime = 100))
        val otherSession = sessions.insert(WorkoutSessionEntity(name = "Other", startTime = 1, endTime = 2))
        val squatLog = exerciseLogs.insert(ExerciseLogEntity(sessionId = sessionId, exerciseId = squat))
        val benchLog = exerciseLogs.insert(ExerciseLogEntity(sessionId = sessionId, exerciseId = bench))
        exerciseLogs.insert(ExerciseLogEntity(sessionId = otherSession, exerciseId = squat))
        sets.insert(SetLogEntity(exerciseLogId = squatLog, setNumber = 2, weight = 60.0, reps = 8))
        sets.insert(SetLogEntity(exerciseLogId = squatLog, setNumber = 1, weight = 50.0, reps = 10))

        val result = exerciseLogs.getSessionExercises(sessionId).first()

        assertEquals(listOf(squatLog, benchLog), result.map { it.log.id })
        assertEquals(listOf("Squat", "Bench"), result.map { it.exercise.name })
        assertEquals(listOf(1, 2), result[0].sortedSets.map { it.setNumber })
        assertTrue(result[1].sets.isEmpty())
    }

    @Test
    fun `next set number starts at one and follows the highest set`() = runBlocking {
        val exerciseId = exercises.insert(ExerciseEntity(name = "Squat", category = "Legs", equipment = "Barbell"))
        val sessionId = sessions.insert(WorkoutSessionEntity(name = "Legs", startTime = 100))
        val logId = exerciseLogs.insert(ExerciseLogEntity(sessionId = sessionId, exerciseId = exerciseId))

        assertEquals(1, sets.getNextSetNumber(logId))
        sets.insert(SetLogEntity(exerciseLogId = logId, setNumber = 1, weight = 50.0, reps = 10))
        sets.insert(SetLogEntity(exerciseLogId = logId, setNumber = 3, weight = 60.0, reps = 6))
        assertEquals(4, sets.getNextSetNumber(logId))
    }

    @Test
    fun `removing an exercise from a session removes its sets`() = runBlocking {
        val exerciseId = exercises.insert(ExerciseEntity(name = "Squat", category = "Legs", equipment = "Barbell"))
        val sessionId = sessions.insert(WorkoutSessionEntity(name = "Legs", startTime = 100))
        val logId = exerciseLogs.insert(ExerciseLogEntity(sessionId = sessionId, exerciseId = exerciseId))
        sets.insert(SetLogEntity(exerciseLogId = logId, setNumber = 1, weight = 50.0, reps = 10))

        exerciseLogs.deleteById(logId)

        assertTrue(exerciseLogs.getSessionExercises(sessionId).first().isEmpty())
        assertEquals(1, sets.getNextSetNumber(logId))
    }

    @Test
    fun `workout is created with planned exercises in one step`() = runBlocking {
        val squat = exercises.insert(ExerciseEntity(name = "Squat", category = "LEGS", equipment = "BARBELL"))
        val row = exercises.insert(ExerciseEntity(name = "Row", category = "BACK", equipment = "BARBELL"))

        val sessionId = sessions.createWithExercises(
            WorkoutSessionEntity(name = "Legs", startTime = 100),
            listOf(ExerciseLogEntity(sessionId = 0, exerciseId = squat, plannedSets = 4),
                ExerciseLogEntity(sessionId = 0, exerciseId = row, plannedSets = 3))
        )

        val plan = exerciseLogs.getSessionExercises(sessionId).first()
        assertEquals(listOf("Squat" to 4, "Row" to 3), plan.map { it.exercise.name to it.log.plannedSets })
    }

    @Test
    fun `failed workout creation leaves nothing behind`() = runBlocking {
        try {
            sessions.createWithExercises(WorkoutSessionEntity(name = "Legs", startTime = 100),
                listOf(ExerciseLogEntity(sessionId = 0, exerciseId = 999)))
            fail("Missing exercise must reject the workout")
        } catch (_: SQLiteConstraintException) {
            // The session insert is rolled back together with the plan.
        }
        assertNull(sessions.getActiveSession().first())
    }

    @Test
    fun `last set comes from the latest finished workout of that exercise`() = runBlocking {
        val squat = exercises.insert(ExerciseEntity(name = "Squat", category = "LEGS", equipment = "BARBELL"))
        val older = sessions.insert(WorkoutSessionEntity(name = "A", startTime = 10, endTime = 20))
        val newer = sessions.insert(WorkoutSessionEntity(name = "B", startTime = 30, endTime = 40))
        val active = sessions.insert(WorkoutSessionEntity(name = "C", startTime = 50))
        val olderLog = exerciseLogs.insert(ExerciseLogEntity(sessionId = older, exerciseId = squat))
        val newerLog = exerciseLogs.insert(ExerciseLogEntity(sessionId = newer, exerciseId = squat))
        val activeLog = exerciseLogs.insert(ExerciseLogEntity(sessionId = active, exerciseId = squat))
        sets.insert(SetLogEntity(exerciseLogId = olderLog, setNumber = 1, weight = 100.0, reps = 5))
        sets.insert(SetLogEntity(exerciseLogId = newerLog, setNumber = 1, weight = 70.0, reps = 8))
        sets.insert(SetLogEntity(exerciseLogId = newerLog, setNumber = 2, weight = 75.0, reps = 6))
        sets.insert(SetLogEntity(exerciseLogId = activeLog, setNumber = 1, weight = 90.0, reps = 3))

        val last = sets.getLastFinishedSet(squat)!!
        assertEquals(75.0 to 6, last.weight to last.reps)
        assertNull(sets.getLastFinishedSet(exercises.insert(ExerciseEntity(name = "New", category = "CORE", equipment = "NONE"))))
    }

    @Test
    fun `one exercise of a workout is observed with its sets and plan can grow`() = runBlocking {
        val squat = exercises.insert(ExerciseEntity(name = "Squat", category = "LEGS", equipment = "BARBELL"))
        val sessionId = sessions.insert(WorkoutSessionEntity(name = "Legs", startTime = 100))
        val logId = exerciseLogs.insert(ExerciseLogEntity(sessionId = sessionId, exerciseId = squat, plannedSets = 3))
        sets.insert(SetLogEntity(exerciseLogId = logId, setNumber = 1, weight = 60.0, reps = 10))

        exerciseLogs.updatePlannedSets(logId, 4)

        val item = exerciseLogs.observeExerciseLog(logId).first()!!
        assertEquals(4, item.log.plannedSets)
        assertEquals("Squat", item.exercise.name)
        assertEquals(1, item.sets.size)
        assertNull(exerciseLogs.observeExerciseLog(999).first())
    }

    @Test
    fun `exercise name lookup ignores case and surrounding spaces are trimmed by caller`() = runBlocking {
        exercises.insert(ExerciseEntity(name = "Bench press", category = "CHEST", equipment = "BARBELL"))

        assertNotNull(exercises.findByName("bench PRESS"))
        assertNull(exercises.findByName("Bench"))
    }

    @Test
    fun `logging a set numbers it and remembers its weight as the working weight`() = runBlocking {
        val squat = exercises.insert(ExerciseEntity(name = "Squat", category = "LEGS", equipment = "BARBELL", workingWeight = 60.0))
        val sessionId = sessions.insert(WorkoutSessionEntity(name = "Legs", startTime = 100))
        val logId = exerciseLogs.insert(ExerciseLogEntity(sessionId = sessionId, exerciseId = squat))

        sets.insertNextSet(logId, 72.5, 6)
        sets.insertNextSet(logId, 75.0, 5)

        val logged = exerciseLogs.getSessionExercises(sessionId).first().single().sortedSets
        assertEquals(listOf(1 to 72.5, 2 to 75.0), logged.map { it.setNumber to it.weight })
        assertEquals(75.0, exercises.getExerciseById(squat)!!.workingWeight!!, 0.0)
    }

    @Test
    fun `saved workouts are not started plans first then templates with exercise and set counts`() = runBlocking {
        val squat = exercises.insert(ExerciseEntity(name = "Squat", category = "LEGS", equipment = "BARBELL"))
        val row = exercises.insert(ExerciseEntity(name = "Row", category = "BACK", equipment = "BARBELL"))
        sessions.createWithExercises(WorkoutSessionEntity(name = "push", isTemplate = true),
            listOf(ExerciseLogEntity(sessionId = 0, exerciseId = squat, plannedSets = 4),
                ExerciseLogEntity(sessionId = 0, exerciseId = row, plannedSets = 3)))
        sessions.createWithExercises(WorkoutSessionEntity(name = "Friday legs"),
            listOf(ExerciseLogEntity(sessionId = 0, exerciseId = squat, plannedSets = 5)))
        sessions.insert(WorkoutSessionEntity(name = "Arms", isTemplate = true))
        sessions.insert(WorkoutSessionEntity(name = "Running", startTime = 100))
        sessions.insert(WorkoutSessionEntity(name = "Done", startTime = 10, endTime = 20))

        val saved = sessions.getSavedWorkouts().first()

        assertEquals(listOf("Friday legs", "Arms", "push"), saved.map { it.name })
        assertEquals(listOf(false, true, true), saved.map { it.isTemplate })
        assertEquals(listOf(1, 0, 2), saved.map { it.exerciseCount })
        assertEquals(listOf(5, 0, 7), saved.map { it.plannedSets })
    }
}
