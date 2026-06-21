package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.quotafit.app.data.local.entity.MealLogEntity
import com.quotafit.app.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE name LIKE '%' || :searchQuery || '%'")
    fun searchProducts(searchQuery: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealLog(mealLog: MealLogEntity)

    @Query("SELECT * FROM meal_logs WHERE timestamp >= :startOfDay AND timestamp <= :endOfDay ORDER BY id DESC")
    fun getMealLogsForDay(startOfDay: Long, endOfDay: Long): Flow<List<MealLogEntity>>

    @Query("DELETE FROM meal_logs WHERE id = :logId")
    suspend fun deleteMealLog(logId: Long)

    @Query("SELECT * FROM meal_logs WHERE id IN (:logIds)")
    suspend fun getMealLogsByIds(logIds: List<Long>): List<MealLogEntity>

    @Query("SELECT * FROM meal_logs WHERE id = :logId LIMIT 1")
    suspend fun getMealLogById(logId: Long): MealLogEntity?

    @Update
    suspend fun updateMealLog(mealLog: MealLogEntity)
}