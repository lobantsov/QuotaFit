package com.quotafit.app.data.local.entity

import org.junit.Test
import org.junit.Assert.assertEquals

class ProductEntityTest {

    @Test
    fun testProductEntity() {
        val productEntity = ProductEntity(
            id = 1L,
            name = "Apple",
            calories = 52.0,
            proteins = 0.3,
            fats = 0.2,
            carbohydrates = 14.0,
            barcode = null
        )

        assertEquals(1L, productEntity.id)
        assertEquals("Apple", productEntity.name)
        assertEquals(52.0, productEntity.calories, 0.001)
    }
}
