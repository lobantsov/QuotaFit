package com.quotafit.app.data.repository

import com.quotafit.app.data.local.dao.ExerciseDao
import com.quotafit.app.data.local.dao.ExerciseLogDao
import com.quotafit.app.data.local.dao.SetLogDao
import com.quotafit.app.data.local.dao.WorkoutSessionDao
import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.data.local.entity.ExerciseLogEntity
import com.quotafit.app.data.local.entity.SetLogEntity
import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.domain.model.PlannedExercise
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WorkoutRepositoryImplTest {
    private lateinit var exerciseDao: ExerciseDao
    private lateinit var sessionDao: WorkoutSessionDao
    private lateinit var exerciseLogDao: ExerciseLogDao
    private lateinit var setLogDao: SetLogDao
    private lateinit var repository: WorkoutRepositoryImpl

    private val squat = ExerciseEntity(id = 1, name = "Squat", category = "Legs", equipment = "Barbell")

    @Before
    fun setUp() {
        exerciseDao = mockk(relaxed = true)
        sessionDao = mockk(relaxed = true)
        exerciseLogDao = mockk(relaxed = true)
        setLogDao = mockk(relaxed = true)
        repository = WorkoutRepositoryImpl(exerciseDao, sessionDao, exerciseLogDao, setLogDao, mockk(relaxed = true))
    }

    @Test
    fun `exercise catalog and active session come from dao`() = runTest {
        val active = WorkoutSessionEntity(id = 5, name = "Now", startTime = 100)
        every { exerciseDao.getAllExercises() } returns flowOf(listOf(squat))
        every { sessionDao.getActiveSession() } returns flowOf(active)

        assertEquals(listOf(squat), repository.getExercises().first())
        assertEquals(active, repository.getActiveSession().first())
    }

    @Test
    fun `exercise in use is not deleted`() = runTest {
        coEvery { exerciseDao.isExerciseInUse(1) } returns true

        assertFalse(repository.deleteExercise(squat))
        coVerify(exactly = 0) { exerciseDao.delete(any()) }
        // Used exercises are hidden from the catalog instead, so their history stays.
        coVerify { exerciseDao.setArchived(1, true) }
    }

    @Test
    fun `unused exercise is deleted`() = runTest {
        coEvery { exerciseDao.isExerciseInUse(1) } returns false
        coEvery { exerciseDao.delete(squat) } just runs

        assertTrue(repository.deleteExercise(squat))
        coVerify(exactly = 1) { exerciseDao.delete(squat) }
    }

    @Test
    fun `adding exercise to session stores a log row`() = runTest {
        coEvery { exerciseLogDao.insertLast(ExerciseLogEntity(sessionId = 5, exerciseId = 1, plannedSets = 4)) } returns 9

        assertEquals(9L, repository.addExerciseToSession(sessionId = 5, exerciseId = 1, plannedSets = 4))
    }

    @Test
    fun `new set is numbered and updates working weight in the dao`() = runTest {
        coEvery { setLogDao.insertNextSet(9, 62.5, 8) } returns 42

        assertEquals(42L, repository.addSet(exerciseLogId = 9, weight = 62.5, reps = 8))
        coVerify(exactly = 1) { setLogDao.insertNextSet(9, 62.5, 8) }
    }

    @Test
    fun `removing exercise from session deletes its log`() = runTest {
        repository.removeExerciseFromSession(9)

        coVerify(exactly = 1) { exerciseLogDao.deleteById(9) }
    }

    @Test
    fun `workout is created with its plan in one dao call`() = runTest {
        val session = WorkoutSessionEntity(name = "Legs", startTime = 100)
        coEvery { sessionDao.createWithExercises(any(), any()) } returns 7

        val id = repository.createWorkout(session, listOf(PlannedExercise(1, 4), PlannedExercise(2, 3)))

        assertEquals(7L, id)
        coVerify { sessionDao.createWithExercises(session, listOf(
            ExerciseLogEntity(sessionId = 0, exerciseId = 1, plannedSets = 4),
            ExerciseLogEntity(sessionId = 0, exerciseId = 2, plannedSets = 3))) }
    }
}
