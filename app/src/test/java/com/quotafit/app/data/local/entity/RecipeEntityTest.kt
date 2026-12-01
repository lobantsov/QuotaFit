package com.quotafit.app.data.local.entity

import org.junit.Test
import org.junit.Assert.assertEquals

class RecipeEntityTest {

    @Test
    fun testRecipeEntity() {
        val recipeEntity = RecipeEntity(
            id = 1L,
            name = "Grilled Chicken",
            totalCookedWeight = 300.0
        )

        assertEquals(1L, recipeEntity.id)
        assertEquals("Grilled Chicken", recipeEntity.name)
        assertEquals(300.0, recipeEntity.totalCookedWeight, 0.001)
    }
}
