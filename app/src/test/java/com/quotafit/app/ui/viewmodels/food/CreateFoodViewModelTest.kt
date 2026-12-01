package com.quotafit.app.ui.viewmodels.food

import androidx.lifecycle.SavedStateHandle
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CreateFoodViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val exact = ProductEntity(3, "Egg", 195.65217391304347, 13.695652173913043, 14.782608695652174, 0.8695652173913044)

    @Test
    fun `unchanged edit keeps exact values`() = runTest {
        val repository = mockk<ProductRepository>(relaxed = true)
        coEvery { repository.getProductById(3) } returns exact
        val vm = CreateFoodViewModel(repository, SavedStateHandle(mapOf("productId" to 3L)))
        vm.foodName = "Egg boiled"
        vm.saveProduct()
        coVerify { repository.updateProduct(exact.copy(name = "Egg boiled")) }
    }

    @Test
    fun `comma input is parsed`() = runTest {
        val repository = mockk<ProductRepository>(relaxed = true)
        coEvery { repository.getProductById(3) } returns exact
        val vm = CreateFoodViewModel(repository, SavedStateHandle(mapOf("productId" to 3L)))
        vm.protein = "12,5"
        vm.carbs = "0.25"
        vm.saveProduct()
        coVerify { repository.updateProduct(exact.copy(proteins = 12.5, carbohydrates = 0.25)) }
    }
}
