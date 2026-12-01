package com.quotafit.app.utils

import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.domain.repository.ProductRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class DebugDbInitializerTest {
    private val repository = mockk<ProductRepository>(relaxed = true)

    @Test
    fun `release build never seeds products`() = runTest {
        every { repository.getAllProducts() } returns flowOf(emptyList())
        DebugDbInitializer(repository, enabled = false).seedIfNeeded()
        coVerify(exactly = 0) { repository.insertProduct(any()) }
    }

    @Test
    fun `debug build does not reseed when the first product was deleted`() = runTest {
        coEvery { repository.getProductById(1L) } returns null
        every { repository.getAllProducts() } returns flowOf(listOf(ProductEntity(5, "Rice", 100.0, 2.0, 1.0, 20.0)))
        DebugDbInitializer(repository, enabled = true).seedIfNeeded()
        coVerify(exactly = 0) { repository.insertProduct(any()) }
    }

    @Test
    fun `debug build seeds an empty catalog once`() = runTest {
        every { repository.getAllProducts() } returns flowOf(emptyList())
        DebugDbInitializer(repository, enabled = true).seedIfNeeded()
        coVerify(exactly = 15) { repository.insertProduct(any()) }
    }
}
