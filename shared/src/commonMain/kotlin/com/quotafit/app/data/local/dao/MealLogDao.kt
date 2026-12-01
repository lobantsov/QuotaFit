package com.quotafit.app.data.local.dao

import androidx.room.*
import com.quotafit.app.data.local.entity.MealLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MealLogDao : BaseDao<MealLogEntity> {
    @Query("SELECT * FROM meal_logs WHERE timestamp >= :startOfDay AND timestamp <= :endOfDay ORDER BY timestamp ASC")
    fun getMealLogsForDay(startOfDay: Long, endOfDay: Long): Flow<List<MealLogEntity>>

    @Query("DELETE FROM meal_logs WHERE id IN (:ids)")
    suspend fun removeRows(ids: List<Long>)

    @Query("SELECT * FROM meal_logs WHERE id IN (:ids)")
    suspend fun rows(ids: List<Long>): List<MealLogEntity>

    @Query("SELECT * FROM dishes WHERE id = :id")
    suspend fun sourceDish(id: Long): com.quotafit.app.data.local.entity.DishEntity?

    @Query("UPDATE dishes SET remainingWeight = :weight WHERE id = :id")
    suspend fun setRemaining(id: Long, weight: Double)

    @Transaction
    suspend fun deleteMealLog(mealLogId: Long) {
        check(replaceMealLogs(listOf(mealLogId), emptyList()))
    }

    /** Replaces the selected rows and adjusts every affected batch in one transaction. */
    @Transaction
    suspend fun replaceMealLogs(ids: List<Long>, replacements: List<MealLogEntity>): Boolean {
        if (replacements.any { !it.weightGrams.isFinite() || it.weightGrams <= 0 }) return false
        val old = rows(ids.distinct())
        if (replacements.isNotEmpty() && old.size != ids.distinct().size) return false
        val result = replacements.flatMap { next ->
            val matching = old.filter { it.productId != null && it.productId == next.productId }
            val total = matching.sumOf { it.weightGrams }
            if (matching.isEmpty() || total <= 0) listOf(next.copy(id = 0)) else matching.map { previous ->
                val factor = next.weightGrams / total
                val share = previous.weightGrams / total
                previous.copy(id = 0, timestamp = next.timestamp, weightGrams = previous.weightGrams * factor,
                    customCalories = previous.customCalories?.times(factor) ?: next.customCalories?.times(share),
                    customProteins = previous.customProteins?.times(factor) ?: next.customProteins?.times(share),
                    customFats = previous.customFats?.times(factor) ?: next.customFats?.times(share),
                    customCarbohydrates = previous.customCarbohydrates?.times(factor) ?: next.customCarbohydrates?.times(share),
                    productNameSnapshot = previous.productNameSnapshot ?: next.productNameSnapshot,
                    sourceDishGrams = previous.sourceDishGrams?.times(factor))
            }
        }
        val affected = (old + result).mapNotNull { it.sourceDishId }.distinct()
        val remaining = affected.mapNotNull { id ->
            val dish = sourceDish(id) ?: return@mapNotNull null
            val restored = old.filter { it.sourceDishId == id }.sumOf { it.sourceDishGrams ?: 0.0 }
            val consumed = result.filter { it.sourceDishId == id }.sumOf { it.sourceDishGrams ?: 0.0 }
            val weight = dish.remainingWeight + restored - consumed
            if (!weight.isFinite() || weight < -0.000001 || weight > dish.initialWeight + 0.000001) return false
            id to weight.coerceIn(0.0, dish.initialWeight)
        }
        // All checks precede writes; a failure leaves both logs and stock intact.
        remaining.forEach { (id, weight) -> setRemaining(id, weight) }
        removeRows(ids)
        insertAll(result)
        return true
    }
}