package com.quotafit.app.domain.repository

import com.quotafit.app.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    fun getUser(): Flow<UserEntity?>
    suspend fun saveUser(user: UserEntity)
    fun calculateDailyCalories(user: UserEntity): Int

    suspend fun updateUser(user: UserEntity)
}