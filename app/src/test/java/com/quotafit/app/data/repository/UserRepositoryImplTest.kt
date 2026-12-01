package com.quotafit.app.data.repository

import com.quotafit.app.data.local.dao.UserDao
import com.quotafit.app.data.local.entity.UserEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Calendar

class UserRepositoryImplTest {

    private lateinit var userDao: UserDao
    private lateinit var userRepository: UserRepositoryImpl

    @Before
    fun setUp() {
        userDao = mockk()
        userRepository = UserRepositoryImpl(userDao)
    }

    @Test
    fun `getUser should return flow from dao`() = runTest {
        val user = UserEntity(1, "John", "Male", 0L, 180.0f, 80.0f, "Medium", "Maintain")
        every { userDao.getUser() } returns flowOf(user)

        val result = userRepository.getUser().toList().first()

        assertEquals(user, result)
        verify(exactly = 1) { userDao.getUser() }
    }

    @Test
    fun `saveUser should save profile and weight atomically`() = runTest {
        val user = UserEntity(1, "John", "Male", 0L, 180.0f, 80.0f, "Medium", "Maintain")
        coEvery { userDao.saveProfile(user) } returns Unit

        userRepository.saveUser(user)

        coVerify(exactly = 1) { userDao.saveProfile(user) }
    }

    @Test
    fun `updateUser should save profile and weight atomically`() = runTest {
        val user = UserEntity(1, "John", "Male", 0L, 180.0f, 80.0f, "Medium", "Maintain")
        coEvery { userDao.saveProfile(user) } returns Unit

        userRepository.updateUser(user)

        coVerify(exactly = 1) { userDao.saveProfile(user) }
    }

    @Test
    fun `calculateDailyCalories should calculate correctly for male medium maintain`() {
        val today = Calendar.getInstance()
        val dob = Calendar.getInstance().apply {
            set(Calendar.YEAR, today.get(Calendar.YEAR) - 30) // 30 years old
        }
        val user = UserEntity(1, "John", "Male", dob.timeInMillis, 180.0f, 80.0f, "Medium", "Maintain")
        
        // bmr = (10 * 80) + (6.25 * 180) - (5 * 30) + 5 = 800 + 1125 - 150 + 5 = 1780
        // tdee = 1780 * 1.55 = 2759
        
        val calories = userRepository.calculateDailyCalories(user)
        
        assertEquals(2759, calories)
    }
}