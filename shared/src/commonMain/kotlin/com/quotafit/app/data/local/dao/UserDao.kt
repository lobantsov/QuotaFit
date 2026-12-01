package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.quotafit.app.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao : BaseDao<UserEntity> {
    @Query("SELECT * FROM users WHERE id = 1")
    suspend fun getUserOnce(): UserEntity?

    @androidx.room.Insert
    suspend fun insertWeight(log: com.quotafit.app.data.local.entity.WeightLogEntity)

    @androidx.room.Transaction
    suspend fun saveProfile(user: UserEntity) {
        val previous = getUserOnce()
        insert(user)
        if (previous == null || previous.currentWeightKg != user.currentWeightKg) {
            insertWeight(com.quotafit.app.data.local.entity.WeightLogEntity(
                weightKg = user.currentWeightKg.toDouble(),
                timestamp = kotlin.time.Clock.System.now().toEpochMilliseconds() / 60000 * 60000
            ))
        }
    }
    @Query("SELECT * FROM users WHERE id = 1")
    fun getUser(): Flow<UserEntity?>

    @Query("DELETE FROM users")
    suspend fun deleteUser()
}
