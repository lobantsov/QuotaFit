package com.quotafit.app.ui.viewmodels.food

import androidx.lifecycle.SavedStateHandle
import com.quotafit.app.domain.model.Recipe
import com.quotafit.app.domain.model.RecipeIngredient
import com.quotafit.app.domain.repository.DishRepository
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class EditRecipeViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val dishes = mockk<DishRepository>()
    private val products = mockk<ProductRepository>()
    private val recipe = Recipe(8, "Soup", 500.0, listOf(RecipeIngredient(1, "Carrot", 100.0)))

    private fun editor(): EditRecipeViewModel {
        coEvery { dishes.getRecipeWithIngredients(8) } returns recipe
        every { dishes.getAllRecipes() } returns flowOf(listOf(recipe))
        return EditRecipeViewModel(dishes, products, SavedStateHandle(mapOf("recipeId" to 8L)))
    }

    @Test
    fun `adds ingredient without weight saves only template and awaits persistence`() = runTest {
        coEvery { products.getProductById(2) } returns ProductEntity(2, "Potato", 100.0, 2.0, 0.1, 20.0)
        val vm = editor()
        assertEquals(0.0, vm.ingredients.single().weightGrams, 0.0)
        var added = false
        vm.addIngredient(2) { added = true }
        assertTrue(added)
        vm.addIngredient(2) {}
        assertEquals(2, vm.ingredients.size)
        assertTrue(vm.ingredients.all { it.weightGrams == 0.0 })
        vm.removeIngredient(1)
        val gate = CompletableDeferred<Unit>()
        coEvery { dishes.updateRecipe(any()) } coAnswers { gate.await() }
        var saved = false
        vm.save { saved = true }
        assertFalse(saved)
        assertTrue(vm.busy)
        gate.complete(Unit)
        assertTrue(saved)
        coVerify { dishes.updateRecipe(Recipe(8, "Soup", 0.0, listOf(RecipeIngredient(2, "Potato", 0.0)))) }
        coVerify(exactly = 0) { dishes.createDish(any(), any(), any()) }
        coVerify(exactly = 0) { dishes.updateDish(any(), any(), any()) }
    }

    @Test
    fun `empty template is blocked and failed save keeps edits for retry`() = runTest {
        val vm = editor()
        coEvery { dishes.updateRecipe(any()) } throws java.io.IOException("disk")
        vm.name = "Updated soup"
        vm.save { fail("Must stay open on failure") }
        assertNotNull(vm.error)
        assertFalse(vm.busy)
        assertEquals("Updated soup", vm.name)
        coEvery { dishes.updateRecipe(any()) } returns Unit
        var saved = false
        vm.save { saved = true }
        assertTrue(saved)
        vm.removeIngredient(1)
        assertFalse(vm.canSave)
        vm.save { fail("Empty template must not save") }
        coVerify(exactly = 2) { dishes.updateRecipe(any()) }
    }
}
