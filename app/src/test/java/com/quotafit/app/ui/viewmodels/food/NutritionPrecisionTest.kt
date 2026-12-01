package com.quotafit.app.ui.viewmodels.food

import com.quotafit.app.data.local.entity.MealLogEntity
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.data.local.entity.withProductSnapshot
import com.quotafit.app.domain.model.NutritionTargets
import org.junit.Assert.assertEquals
import org.junit.Test

class NutritionPrecisionTest {
    private val product = ProductEntity(1, "Spinach", 23.0, 2.9, 0.4, 3.6)

    private fun log(id: Long, grams: Double) =
        MealLogEntity(id = id, timestamp = 1000, weightGrams = grams, productId = 1).withProductSnapshot(product)

    @Test
    fun `group sums exact values`() {
        val logs = (1L..3L).map { log(it, 10.0) }
        val group = buildMealGroups(logs, listOf(product)).single()
        assertEquals(0.12, group.totalFats, 1e-9)
        assertEquals(0.87, group.totalProtein, 1e-9)
        assertEquals(1.08, group.totalCarbs, 1e-9)
        assertEquals(6.9, group.totalCalories, 1e-9)
    }

    @Test
    fun `day total does not truncate`() {
        val quick = MealLogEntity(id = 9, timestamp = 2000, weightGrams = 0.0, customCalories = 0.6,
            customProteins = 0.45, customFats = 0.25, customCarbohydrates = 0.75)
        val live = MealLogEntity(id = 10, timestamp = 3000, weightGrams = 15.0, productId = 1)
        val total = sumNutrition(listOf(log(1, 10.0), quick, live), listOf(product))
        assertEquals(2.3 + 0.6 + 3.45, total.calories, 1e-9)
        assertEquals(0.29 + 0.45 + 0.435, total.proteins, 1e-9)
        assertEquals(0.04 + 0.25 + 0.06, total.fats, 1e-9)
        assertEquals(0.36 + 0.75 + 0.54, total.carbohydrates, 1e-9)
    }

    @Test
    fun `automatic targets stay exact`() {
        val targets = NutritionTargets.automatic(2000)
        assertEquals(2000 * 0.30 / 9, targets.fats, 0.0)
        assertEquals(150.0, targets.protein, 0.0)
        assertEquals(200.0, targets.carbs, 0.0)
    }
}
