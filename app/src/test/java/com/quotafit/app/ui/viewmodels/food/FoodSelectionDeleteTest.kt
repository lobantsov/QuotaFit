package com.quotafit.app.ui.viewmodels.food

import com.quotafit.shared.resources.*

import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.domain.model.Dish
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.domain.usecase.DeleteDishUseCase
import com.quotafit.app.domain.usecase.DeleteRecipeUseCase
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@ExperimentalCoroutinesApi
class FoodSelectionDeleteTest {
    @get:Rule val main = MainDispatcherRule()

    private lateinit var products: ProductRepository
    private lateinit var deleteDish: DeleteDishUseCase
    private lateinit var deleteRecipe: DeleteRecipeUseCase
    private lateinit var vm: AddFoodViewModel

    private val rice = ProductEntity(1, "Rice", 100.0, 10.0, 2.0, 20.0)
    private val oats = ProductEntity(2, "Oats", 300.0, 12.0, 6.0, 60.0)
    private val milk = ProductEntity(3, "Milk", 60.0, 3.0, 3.0, 5.0)
    private val soup = Dish(7, "Soup", 1000.0, 600.0, null, 0, 50.0, 2.0, 1.0, 6.0)
    private val stew = Dish(8, "Stew", 1000.0, 800.0, null, 0, 90.0, 6.0, 4.0, 5.0)

    @Before
    fun setUp() {
        products = mockk(relaxed = true)
        deleteDish = mockk(relaxed = true)
        deleteRecipe = mockk(relaxed = true)
        vm = AddFoodViewModel(products, mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true),
            mockk(relaxed = true), deleteRecipe, deleteDish, mockk(relaxed = true))
    }

    @Test
    fun `selected unused products are deleted and selection closes`() = runTest {
        coEvery { products.isProductInUse(any()) } returns false
        vm.productSelection.onLongPress(1)
        vm.productSelection.onTap(3)
        vm.deleteSelectedProducts(listOf(rice, oats, milk))
        coVerify { products.deleteProduct(rice) }
        coVerify { products.deleteProduct(milk) }
        coVerify(exactly = 0) { products.deleteProduct(oats) }
        assertFalse(vm.productSelection.active)
        assertNull(vm.productDeleteError)
    }

    @Test
    fun `products used in dishes are kept and reported`() = runTest {
        coEvery { products.isProductInUse(1) } returns true
        coEvery { products.isProductInUse(2) } returns false
        vm.productSelection.onLongPress(1)
        vm.productSelection.onTap(2)
        vm.deleteSelectedProducts(listOf(rice, oats))
        coVerify(exactly = 0) { products.deleteProduct(rice) }
        coVerify { products.deleteProduct(oats) }
        assertEquals(Res.string.selection_products_in_use, vm.productDeleteError)
    }

    @Test
    fun `storage failure on bulk delete is reported`() = runTest {
        coEvery { products.isProductInUse(any()) } returns false
        coEvery { products.deleteProduct(rice) } throws IllegalStateException("constraint")
        vm.productSelection.onLongPress(1)
        vm.deleteSelectedProducts(listOf(rice))
        assertEquals(Res.string.storage_error, vm.productDeleteError)
        assertFalse(vm.productSelection.active)
    }

    @Test
    fun `selected dishes are deleted`() = runTest {
        vm.dishSelection.onLongPress(8)
        vm.deleteSelectedDishes(listOf(soup, stew))
        coVerify(exactly = 1) { deleteDish(stew) }
        coVerify(exactly = 0) { deleteDish(soup) }
        assertFalse(vm.dishSelection.active)
    }

    @Test
    fun `selected recipes are deleted`() = runTest {
        vm.recipeSelection.onLongPress(4)
        vm.recipeSelection.onTap(5)
        vm.deleteSelectedRecipes()
        coVerify { deleteRecipe(4) }
        coVerify { deleteRecipe(5) }
        coVerify(exactly = 0) { deleteRecipe(6) }
        assertFalse(vm.recipeSelection.active)
    }

    @Test
    fun `remnant dishes are deleted and the open portion form is reset`() = runTest {
        val remnants = LogDishPortionViewModel(mockk(relaxed = true), mockk(relaxed = true), deleteDish)
        remnants.selectedDish = soup
        remnants.portionWeight = "100"
        remnants.dishSelection.onLongPress(7)
        remnants.deleteSelectedDishes(listOf(soup, stew))
        coVerify { deleteDish(soup) }
        coVerify(exactly = 0) { deleteDish(stew) }
        assertNull(remnants.selectedDish)
        assertEquals("", remnants.portionWeight)
        assertFalse(remnants.dishSelection.active)
    }
}
