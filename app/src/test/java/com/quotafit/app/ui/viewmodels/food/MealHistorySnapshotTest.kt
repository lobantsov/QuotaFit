package com.quotafit.app.ui.viewmodels.food

import com.quotafit.app.data.local.entity.*
import org.junit.Assert.*
import org.junit.Test

class MealHistorySnapshotTest {
    @Test
    fun `journal retains recorded nutrition and name after product edit or deletion`() {
        val product = ProductEntity(1, "Rice", 100.0, 10.0, 2.0, 20.0)
        val log = MealLogEntity(id = 1, timestamp = 1000, weightGrams = 50.0, productId = 1)
            .withProductSnapshot(product)
        val changed = product.copy(name = "Changed", calories = 900.0)
        val existing = buildMealGroups(listOf(log), listOf(changed)).single()
        assertEquals(50.0, existing.totalCalories, 0.0)
        assertEquals("Rice", existing.foodsList)
        val deleted = buildMealGroups(listOf(log.copy(productId = null)), emptyList()).single()
        assertEquals(50.0, deleted.totalCalories, 0.0)
        assertEquals("Rice", deleted.foodsList)
        assertFalse(deleted.isQuickLogGroup)
    }
}
