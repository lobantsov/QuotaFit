package com.quotafit.app.ui.viewmodels.food

import com.quotafit.app.data.local.entity.MealLogEntity
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.utils.DateUtils

private data class MappedLog(
    val logId: Long,
    val timeString: String,
    val calories: Int,
    val carbs: Int,
    val fats: Int,
    val protein: Int,
    val name: String,
    val isQuickLog: Boolean
)

internal fun buildMealGroups(logs: List<MealLogEntity>, products: List<ProductEntity>): List<MealGroupUiItem> {
        val mappedLogs = logs.mapNotNull { log ->
            if (log.productId != null || log.productNameSnapshot != null) {
                val product = products.find { it.id == log.productId }
                val ratio = log.weightGrams / 100.0

                MappedLog(
                    logId = log.id,
                    timeString = DateUtils.formatTime(log.timestamp),
                    calories = (log.customCalories ?: ((product?.calories ?: 0.0) * ratio)).coerceIn(0.0, 1000000.0).toInt(),
                    carbs = (log.customCarbohydrates ?: ((product?.carbohydrates ?: 0.0) * ratio)).coerceIn(0.0, 100000.0).toInt(),
                    fats = (log.customFats ?: ((product?.fats ?: 0.0) * ratio)).coerceIn(0.0, 100000.0).toInt(),
                    protein = (log.customProteins ?: ((product?.proteins ?: 0.0) * ratio)).coerceIn(0.0, 100000.0).toInt(),
                    name = log.productNameSnapshot ?: product?.name.orEmpty(),
                    isQuickLog = false
                )
            } else {
                MappedLog(
                    logId = log.id,
                    timeString = DateUtils.formatTime(log.timestamp),
                    calories = (log.customCalories ?: 0.0).coerceIn(0.0, 1000000.0).toInt(),
                    carbs = (log.customCarbohydrates ?: 0.0).coerceIn(0.0, 100000.0).toInt(),
                    fats = (log.customFats ?: 0.0).coerceIn(0.0, 100000.0).toInt(),
                    protein = (log.customProteins ?: 0.0).coerceIn(0.0, 100000.0).toInt(),
                    name = "",
                    isQuickLog = true
                )
            }
        }

        return mappedLogs.groupBy {
            if (it.isQuickLog) "${it.timeString}_quick_${it.logId}" else "${it.timeString}_normal"
        }.map { (key, items) ->
            MealGroupUiItem(
                groupId = key,
                timeString = items.first().timeString,
                totalCalories = items.sumOf { it.calories },
                totalCarbs = items.sumOf { it.carbs },
                totalFats = items.sumOf { it.fats },
                totalProtein = items.sumOf { it.protein },
                foodsList = items.map { it.name }.distinct().joinToString(", "),
                logIds = items.map { it.logId },
                isQuickLogGroup = items.first().isQuickLog
            )
        }.sortedByDescending { it.timeString }
}
