package com.quotafit.app.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class RecipeTest {

    @Test
    fun testRecipe() {
        val ingredient = RecipeIngredient(1L, "Chicken Breast", 200.0)
        val recipe = Recipe(
            id = 1L,
            name = "Grilled Chicken",
            cookedWeight = 300.0,
            ingredients = listOf(ingredient)
        )

        assertEquals(1L, recipe.id)
        assertEquals("Grilled Chicken", recipe.name)
        assertEquals(300.0, recipe.cookedWeight, 0.001)
        assertEquals(1, recipe.ingredients.size)
        assertEquals("Chicken Breast", recipe.ingredients[0].productName)
    }
}
