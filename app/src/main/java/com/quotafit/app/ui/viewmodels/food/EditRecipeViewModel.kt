package com.quotafit.app.ui.viewmodels.food

import androidx.compose.runtime.*
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.R
import com.quotafit.app.domain.model.Recipe
import com.quotafit.app.domain.model.RecipeIngredient
import com.quotafit.app.domain.repository.DishRepository
import com.quotafit.app.domain.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditRecipeViewModel @Inject constructor(
    private val dishes: DishRepository,
    private val products: ProductRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val recipeId: Long = savedStateHandle["recipeId"] ?: -1L
    var name by mutableStateOf("")
    var ingredients by mutableStateOf<List<RecipeIngredient>>(emptyList())
        private set
    var ready by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set
    val canSave get() = ready && !busy && name.isNotBlank() && ingredients.isNotEmpty()

    init {
        viewModelScope.launch {
            try {
                val recipe = dishes.getRecipeWithIngredients(recipeId)
                if (recipe == null) { error = R.string.storage_error; return@launch }
                name = recipe.name
                ingredients = recipe.ingredients.map { it.copy(weightGrams = 0.0) }
                ready = true
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error }
        }
    }

    fun addIngredient(id: Long, onAdded: () -> Unit) {
        if (!ready || busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                val product = products.getProductById(id)
                if (product == null) { error = R.string.storage_error; return@launch }
                if (ingredients.none { it.productId == id }) {
                    ingredients = ingredients + RecipeIngredient(id, product.name, 0.0)
                }
                onAdded()
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error
            } finally { busy = false }
        }
    }

    fun removeIngredient(id: Long) {
        if (!busy) ingredients = ingredients.filterNot { it.productId == id }
    }

    fun save(onSaved: () -> Unit) {
        if (!canSave) return
        val recipe = Recipe(recipeId, name.trim(), 0.0, ingredients.map { it.copy(weightGrams = 0.0) })
        busy = true
        error = null
        viewModelScope.launch {
            try {
                if (dishes.getAllRecipes().first().any { it.id != recipeId && it.name.equals(recipe.name, ignoreCase = true) }) {
                    error = R.string.error_duplicate_name
                    return@launch
                }
                dishes.updateRecipe(recipe)
                onSaved()
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error
            } finally { busy = false }
        }
    }
}
