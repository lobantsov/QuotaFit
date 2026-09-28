package com.quotafit.app.data.repository

import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.data.local.entity.ProductEntity
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ProductRepositoryImplTest {

    private lateinit var productDao: ProductDao
    private lateinit var productRepository: ProductRepositoryImpl

    @Before
    fun setUp() {
        productDao = mockk()
        productRepository = ProductRepositoryImpl(productDao)
    }

    @Test
    fun `insertProduct should return id on success`() = runTest {
        val product = ProductEntity(
            id = 0L,
            name = "Test Product",
            calories = 100.0,
            proteins = 10.0,
            fats = 5.0,
            carbohydrates = 10.0,
            barcode = null
        )
        coEvery { productDao.insert(product) } returns 1L

        val result = productRepository.insertProduct(product)

        assertEquals(1L, result)
    }
}