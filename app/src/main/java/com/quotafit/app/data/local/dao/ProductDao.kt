package com.quotafit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.quotafit.app.data.local.entity.MealLogEntity
import com.quotafit.app.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao : BaseDao<ProductEntity> {
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun getProductCount(): Int

    @Query("SELECT * FROM products WHERE name LIKE '%' || :searchQuery || '%'")
    fun searchProducts(searchQuery: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): ProductEntity?

    @Query("""SELECT EXISTS(SELECT 1 FROM dish_ingredients WHERE productId = :id)
        OR EXISTS(SELECT 1 FROM recipe_ingredients WHERE productId = :id)""")
    suspend fun isProductInUse(id: Long): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM products WHERE name = :name LIMIT 1)")
    suspend fun existsProductByName(name: String): Boolean

    @Query("SELECT * FROM meal_logs WHERE timestamp >= :startOfDay AND timestamp <= :endOfDay ORDER BY id DESC")
    fun getMealLogsForDay(startOfDay: Long, endOfDay: Long): Flow<List<MealLogEntity>>

    @Query("DELETE FROM meal_logs WHERE id = :logId")
    suspend fun deleteMealLog(logId: Long)

    @Query("SELECT * FROM meal_logs WHERE id IN (:logIds)")
    suspend fun getMealLogsByIds(logIds: List<Long>): List<MealLogEntity>

    @Query("SELECT * FROM meal_logs WHERE id = :logId LIMIT 1")
    suspend fun getMealLogById(logId: Long): MealLogEntity?
}
