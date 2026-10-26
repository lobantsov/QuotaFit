package com.quotafit.app.data.repository

import com.quotafit.app.data.local.dao.UserDao
import com.quotafit.app.data.local.entity.UserEntity
import com.quotafit.app.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val userDao: UserDao
) : UserRepository {
    override fun getUser(): Flow<UserEntity?> {
        return userDao.getUser()
    }

    override suspend fun saveUser(user: UserEntity) {
        userDao.saveProfile(user)
    }

    override fun calculateDailyCalories(user: UserEntity): Int {
        val dob = Calendar.getInstance().apply { timeInMillis = user.birthDateTimestamp }
        val today = Calendar.getInstance()
        var age = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
        
        val todayMonth = today.get(Calendar.MONTH)
        val dobMonth = dob.get(Calendar.MONTH)
        if (todayMonth < dobMonth || (todayMonth == dobMonth && today.get(Calendar.DAY_OF_MONTH) < dob.get(Calendar.DAY_OF_MONTH))) {
            age--
        }

        val bmr = if (user.gender == "Male") {
            (10 * user.currentWeightKg) + (6.25 * user.heightCm) - (5 * age) + 5
        } else {
            (10 * user.currentWeightKg) + (6.25 * user.heightCm) - (5 * age) - 161
        }

        val activityMultiplier = when (user.activityLevel) {
            "Low" -> 1.2
            "Medium" -> 1.55
            "High" -> 1.725
            else -> 1.2
        }

        val tdee = bmr * activityMultiplier

        return when (user.goal) {
            "LoseWeight" -> (tdee - 500).toInt()
            "GainMuscle" -> (tdee + 300).toInt()
            else -> tdee.toInt()
        }
    }

    override suspend fun updateUser(user: UserEntity) {
        userDao.saveProfile(user)
    }
}
