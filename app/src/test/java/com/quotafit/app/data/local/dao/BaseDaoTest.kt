package com.quotafit.app.data.local.dao

import com.quotafit.app.data.local.RoomTest
import com.quotafit.app.data.local.entity.ProductEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class BaseDaoTest : RoomTest() {
    @Test
    fun `insert update and delete persist through the real database`() = runBlocking {
        val dao = database.productDao()
        val product = ProductEntity(name = "Rice", calories = 130.0, proteins = 2.7,
            fats = 0.3, carbohydrates = 28.0)
        val id = dao.insert(product)
        assertTrue(id > 0)
        assertEquals(product.copy(id = id), dao.getProductById(id))
        val updated = product.copy(id = id, name = "Brown rice", calories = 123.0)
        dao.update(updated)
        assertEquals(updated, dao.getProductById(id))
        dao.delete(updated)
        assertNull(dao.getProductById(id))
    }

    @Test
    fun `insertAll replaces existing primary key without duplicating rows`() = runBlocking {
        val dao = database.productDao()
        val product = ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0)
        dao.insert(product)
        val changed = product.copy(calories = 150.0)
        dao.insertAll(listOf(changed, product.copy(id = 2, name = "Oats")))
        assertEquals(2, dao.getProductCount())
        assertEquals(changed, dao.getProductById(1))
    }
}
