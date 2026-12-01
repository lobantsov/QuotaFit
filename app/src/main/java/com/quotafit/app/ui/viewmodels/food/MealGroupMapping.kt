package com.quotafit.app.ui.viewmodels.food

import com.quotafit.app.data.local.entity.MealLogEntity
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.utils.DateUtils

/** Exact nutrition amounts. Values are never rounded here; formatting happens only on display. */
data class NutritionAmounts(
    val calories: Double = 0.0,
    val proteins: Double = 0.0,
    val fats: Double = 0.0,
    val carbohydrates: Double = 0.0
) {
    operator fun plus(other: NutritionAmounts) = NutritionAmounts(calories + other.calories,
        proteins + other.proteins, fats + other.fats, carbohydrates + other.carbohydrates)
}

/** Nutrition of one log: its recorded snapshot, or the live product for legacy logs without one. */
internal fun nutritionOf(log: MealLogEntity, products: List<ProductEntity>): NutritionAmounts {
    if (log.productId != null && log.customCalories == null) {
        val product = products.find { it.id == log.productId } ?: return NutritionAmounts()
        val ratio = log.weightGrams / 100.0
        return NutritionAmounts(product.calories * ratio, product.proteins * ratio,
            product.fats * ratio, product.carbohydrates * ratio)
    }
    return NutritionAmounts(log.customCalories ?: 0.0, log.customProteins ?: 0.0,
        log.customFats ?: 0.0, log.customCarbohydrates ?: 0.0)
}

/** Sums exact values of all logs; nothing is rounded before the total is shown. */
internal fun sumNutrition(logs: List<MealLogEntity>, products: List<ProductEntity>): NutritionAmounts =
    logs.fold(NutritionAmounts()) { total, log -> total + nutritionOf(log, products) }.nonNegative()

private fun NutritionAmounts.nonNegative() = NutritionAmounts(calories.coerceAtLeast(0.0),
    proteins.coerceAtLeast(0.0), fats.coerceAtLeast(0.0), carbohydrates.coerceAtLeast(0.0))

private data class MappedLog(
    val logId: Long,
    val timeString: String,
    val nutrition: NutritionAmounts,
    val name: String,
    val isQuickLog: Boolean
)

internal fun buildMealGroups(logs: List<MealLogEntity>, products: List<ProductEntity>): List<MealGroupUiItem> {
    val mappedLogs = logs.map { log ->
        val isQuickLog = log.productId == null && log.productNameSnapshot == null
        MappedLog(
            logId = log.id,
            timeString = DateUtils.formatTime(log.timestamp),
            nutrition = nutritionOf(log, products),
            name = if (isQuickLog) "" else log.productNameSnapshot ?: products.find { it.id == log.productId }?.name.orEmpty(),
            isQuickLog = isQuickLog
        )
    }

    return mappedLogs.groupBy {
        if (it.isQuickLog) "${it.timeString}_quick_${it.logId}" else "${it.timeString}_normal"
    }.map { (key, items) ->
        val total = items.fold(NutritionAmounts()) { sum, item -> sum + item.nutrition }.nonNegative()
        MealGroupUiItem(
            groupId = key,
            timeString = items.first().timeString,
            totalCalories = total.calories,
            totalCarbs = total.carbohydrates,
            totalFats = total.fats,
            totalProtein = total.proteins,
            foodsList = items.map { it.name }.distinct().joinToString(", "),
            logIds = items.map { it.logId },
            isQuickLogGroup = items.first().isQuickLog
        )
    }.sortedByDescending { it.timeString }
}
