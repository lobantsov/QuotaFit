package com.quotafit.app.data.repository

import com.quotafit.app.data.local.dao.UserDao
import com.quotafit.app.data.local.entity.UserEntity
import com.quotafit.app.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import com.quotafit.app.domain.model.ageInYears
import com.quotafit.app.utils.DateUtils
import kotlin.time.Clock

class UserRepositoryImpl(
    private val userDao: UserDao,
    private val clock: Clock = Clock.System
) : UserRepository {
    override fun getUser(): Flow<UserEntity?> {
        return userDao.getUser()
    }

    override suspend fun saveUser(user: UserEntity) {
        userDao.saveProfile(user)
    }

    override fun calculateDailyCalories(user: UserEntity): Int {
        val age = ageInYears(DateUtils.toLocalDate(user.birthDateTimestamp), DateUtils.today(clock))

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
