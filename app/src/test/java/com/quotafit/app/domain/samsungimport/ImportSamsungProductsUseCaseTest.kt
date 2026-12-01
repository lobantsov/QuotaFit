package com.quotafit.app.domain.samsungimport

import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.domain.repository.ProductRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImportSamsungProductsUseCaseTest {

    private val repository = mockk<ProductRepository>(relaxed = true)
    private val useCase = ImportSamsungProductsUseCase(repository)
    private val csv = "Назва,Ккал/100,Білки,Жири,Вуглеводи,Од.\n" +
        "Banana,89,1.1,0.3,22.8,g\n" +
        "Rice,130,2.7,0.3,28,g\n" +
        "rice,1,1,1,1,g\n" +
        ",1,1,1,1,g\n"

    @Test
    fun `preview skips existing names`() = runTest {
        every { repository.getAllProducts() } returns flowOf(listOf(ProductEntity(name = " BANANA", calories = 1.0,
            proteins = 1.0, fats = 1.0, carbohydrates = 1.0)))
        val preview = useCase.preview(csv)!!
        assertEquals(listOf("Rice"), preview.toAdd.map { it.name })
        assertEquals(3, preview.skipped)
    }

    @Test
    fun `preview of foreign file is null`() = runTest {
        every { repository.getAllProducts() } returns flowOf(emptyList())
        assertNull(useCase.preview("a,b\n1,2\n"))
    }

    @Test
    fun `import inserts products`() = runTest {
        coEvery { repository.insertProduct(any()) } returns 1L
        val added = useCase.import(listOf(ImportedProduct("Rice", 130.0, 2.7, 0.3, 28.0)))
        assertEquals(1, added)
        coVerify { repository.insertProduct(ProductEntity(name = "Rice", calories = 130.0, proteins = 2.7,
            fats = 0.3, carbohydrates = 28.0)) }
    }
}
