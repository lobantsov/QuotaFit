package com.quotafit.app.data.repository

import com.quotafit.app.data.local.RoomTest
import com.quotafit.app.data.local.entity.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class WeightRepositoryTest : RoomTest() {
    private val now get() = System.currentTimeMillis() / 60000 * 60000
    private suspend fun seed(timestamp: Long): Long {
        database.userDao().insert(UserEntity(1, "Test", "Male", 0, 180f, 80f, "Medium", "Maintain"))
        return database.weightLogDao().insert(WeightLogEntity(weightKg = 80.0, timestamp = timestamp))
    }

    @Test
    fun `backdated entry does not change current weight or automatic calories`() = runBlocking {
        val time = now
        seed(time)
        val users = UserRepositoryImpl(database.userDao())
        val before = users.calculateDailyCalories(database.userDao().getUserOnce()!!)
        val repository = WeightRepository(database)
        repository.save(95.0, time - 86400000)
        assertEquals(80f, database.userDao().getUserOnce()!!.currentWeightKg)
        assertEquals(before, users.calculateDailyCalories(database.userDao().getUserOnce()!!))
        assertEquals(listOf(80.0, 95.0), repository.history().first().map { it.weightKg })
    }

    @Test
    fun `editing latest date and deleting resynchronize profile with latest remaining entry`() = runBlocking {
        val time = now
        val original = seed(time - 86400000)
        val repository = WeightRepository(database)
        repository.save(78.5, time)
        val newest = database.weightLogDao().latest()!!.id
        assertEquals(78.5f, database.userDao().getUserOnce()!!.currentWeightKg)
        repository.save(77.0, time - 172800000, newest)
        assertEquals(80f, database.userDao().getUserOnce()!!.currentWeightKg)
        repository.delete(original)
        assertEquals(77f, database.userDao().getUserOnce()!!.currentWeightKg)
        repository.delete(newest)
        assertTrue(repository.history().first().isEmpty())
        assertEquals(77f, database.userDao().getUserOnce()!!.currentWeightKg)
    }

    @Test
    fun `same timestamp uses most recently inserted entry and deleting it restores previous weight`() = runBlocking {
        val time = now
        seed(time)
        val repository = WeightRepository(database)
        repository.save(79.0, time)
        val latest = database.weightLogDao().latest()!!
        assertEquals(79f, database.userDao().getUserOnce()!!.currentWeightKg)
        repository.delete(latest.id)
        assertEquals(80f, database.userDao().getUserOnce()!!.currentWeightKg)
    }

    @Test
    fun `empty history preserves profile baseline when adding older weight`() = runBlocking {
        database.userDao().insert(UserEntity(1, "Test", "Male", 0, 180f, 80f, "Medium", "Maintain"))
        WeightRepository(database).save(90.0, now - 86400000)
        assertEquals(80f, database.userDao().getUserOnce()!!.currentWeightKg)
    }

    @Test
    fun `invalid weight future date and missing edit do not change data`() = runBlocking {
        val time = now
        seed(time)
        val repository = WeightRepository(database)
        for ((weight, timestamp, id) in listOf(
            Triple(Double.NaN, time, 0L), Triple(Double.POSITIVE_INFINITY, time, 0L),
            Triple(0.0, time, 0L), Triple(-1.0, time, 0L), Triple(1001.0, time, 0L),
            Triple(75.0, time + 86400000, 0L), Triple(75.0, time, 999L)
        )) {
            try { repository.save(weight, timestamp, id); fail("Must reject invalid entry")
            } catch (_: IllegalArgumentException) { }
        }
        assertEquals(1, repository.history().first().size)
        assertEquals(80f, database.userDao().getUserOnce()!!.currentWeightKg)
    }

    @Test
    fun `profile saves create weight history only when weight changes`() = runBlocking {
        val dao = database.userDao()
        val user = UserEntity(1, "Test", "Male", 0, 180f, 80f, "Medium", "Maintain")
        dao.saveProfile(user)
        dao.saveProfile(user.copy(name = "Changed"))
        assertEquals(1, database.weightLogDao().getAll().first().size)
        dao.saveProfile(user.copy(currentWeightKg = 78f))
        assertEquals(listOf(78.0, 80.0), database.weightLogDao().getAll().first().map { it.weightKg })
    }

    @Test
    fun `measurements are loaded replaced and deleted with their own weight entry`() = runBlocking {
        val time = now
        seed(time - 86400000)
        val repository = WeightRepository(database)
        repository.save(79.0, time, measurements = mapOf("WAIST" to 90.0, "CHEST" to 110.0))
        val id = database.weightLogDao().latest()!!.id
        assertEquals(mapOf("WAIST" to 90.0, "CHEST" to 110.0), repository.getEntry(id)!!.measurements)
        repository.save(78.0, time - 120000, id, mapOf("WAIST" to 89.5))
        assertEquals(mapOf("WAIST" to 89.5), repository.getEntry(id)!!.measurements)
        assertEquals(time - 120000, database.weightLogDao().measurementsFor(id).single().timestamp)
        assertEquals(78f, database.userDao().getUserOnce()!!.currentWeightKg)
        repository.delete(id)
        assertNull(repository.getEntry(id))
        assertTrue(database.weightLogDao().measurementsFor(id).isEmpty())
        assertEquals(80f, database.userDao().getUserOnce()!!.currentWeightKg)
    }

    @Test
    fun `invalid measurements leave existing entry unchanged`() = runBlocking {
        val time = now
        val id = seed(time)
        val repository = WeightRepository(database)
        for (values in listOf(mapOf("WAIST" to Double.NaN), mapOf("WAIST" to 0.0), mapOf("CHEST" to 501.0), mapOf("UNKNOWN" to 10.0))) {
            try { repository.save(75.0, time, id, values); fail("Invalid measurement")
            } catch (_: IllegalArgumentException) { }
        }
        assertEquals(80.0, repository.getEntry(id)!!.log.weightKg, 0.001)
        assertTrue(repository.getEntry(id)!!.measurements.isEmpty())
    }

    @Test
    fun `entry later than the clock is rejected`() = runBlocking {
        val clockTime = now - 2 * 86400000L
        val repository = WeightRepository(database, com.quotafit.app.utils.FixedClock(clockTime))
        assertTrue(runCatching { repository.save(80.0, clockTime + 60000) }.exceptionOrNull() is IllegalArgumentException)
        repository.save(80.0, clockTime)
        assertEquals(1, repository.history().first().size)
    }
}
