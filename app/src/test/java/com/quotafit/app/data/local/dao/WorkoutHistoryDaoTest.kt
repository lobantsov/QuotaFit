package com.quotafit.app.data.local.dao

import com.quotafit.app.data.local.RoomTest
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.SetLogEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutHistoryDaoTest : RoomTest() {

    @Test
    fun `history sets come only from finished workouts newest first in plan and set order`() = runBlocking {
        val squat = database.exerciseDao().insert(ExerciseEntity(name = "Squat", category = "LEGS", equipment = "BARBELL"))
        val bench = database.exerciseDao().insert(ExerciseEntity(name = "Bench", category = "CHEST", equipment = "BARBELL"))
        val sessions = database.workoutSessionDao()
        val old = sessions.insert(WorkoutSessionEntity(name = "Legs", startTime = 100, endTime = 200))
        val new = sessions.insert(WorkoutSessionEntity(name = "Push", startTime = 300, endTime = 400))
        val active = sessions.insert(WorkoutSessionEntity(name = "Now", startTime = 500))
        val template = sessions.insert(WorkoutSessionEntity(name = "Plan", startTime = 50, endTime = 60, isTemplate = true))
        val logs = database.exerciseLogDao()
        val oldSquat = logs.insert(ExerciseLogEntity(sessionId = old, exerciseId = squat))
        val newBench = logs.insert(ExerciseLogEntity(sessionId = new, exerciseId = bench))
        val newSquat = logs.insert(ExerciseLogEntity(sessionId = new, exerciseId = squat))
        val activeSquat = logs.insert(ExerciseLogEntity(sessionId = active, exerciseId = squat))
        val templateSquat = logs.insert(ExerciseLogEntity(sessionId = template, exerciseId = squat))
        val sets = database.setLogDao()
        sets.insert(SetLogEntity(exerciseLogId = newSquat, setNumber = 1, weight = 90.0, reps = 5))
        sets.insert(SetLogEntity(exerciseLogId = newBench, setNumber = 2, weight = 65.0, reps = 8))
        sets.insert(SetLogEntity(exerciseLogId = newBench, setNumber = 1, weight = 60.0, reps = 10))
        sets.insert(SetLogEntity(exerciseLogId = oldSquat, setNumber = 1, weight = 80.0, reps = 8))
        sets.insert(SetLogEntity(exerciseLogId = activeSquat, setNumber = 1, weight = 100.0, reps = 1))
        sets.insert(SetLogEntity(exerciseLogId = templateSquat, setNumber = 1, weight = 10.0, reps = 1))

        val records = sets.getFinishedSetRecords().first()

        assertEquals(listOf("Push/Bench/1", "Push/Bench/2", "Push/Squat/1", "Legs/Squat/1"),
            records.map { "${it.sessionName}/${it.exerciseName}/${it.setNumber}" })
        val first = records.first()
        assertEquals(300L, first.startTime)
        assertEquals("CHEST", first.category)
        assertEquals(60.0, first.weight, 0.0)
        assertEquals(10, first.reps)
        assertEquals(newBench, first.exerciseLogId)
    }

    @Test
    fun `history sets carry role and bodyweight`() = runBlocking {
        val pullUp = database.exerciseDao().insert(ExerciseEntity(name = "Pull-up", category = "BACK",
            equipment = "BODYWEIGHT", role = "ACCESSORY", isBodyweight = true))
        val session = database.workoutSessionDao().insert(WorkoutSessionEntity(name = "Back", startTime = 1, endTime = 2))
        val log = database.exerciseLogDao().insert(ExerciseLogEntity(sessionId = session, exerciseId = pullUp))
        database.setLogDao().insert(SetLogEntity(exerciseLogId = log, setNumber = 1, weight = 10.0, reps = 8))

        val record = database.setLogDao().getFinishedSetRecords().first().single()

        assertEquals("ACCESSORY", record.role)
        assertEquals(true, record.isBodyweight)
    }
}
