package com.quotafit.app.ui.viewmodels.food

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.domain.model.RecipeIngredient
import com.quotafit.app.domain.usecase.CreateDishUseCase
import com.quotafit.app.domain.usecase.GetRecipeWithIngredientsUseCase
import com.quotafit.app.domain.repository.ProductRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateDishViewModel @Inject constructor(
    private val createDishUseCase: CreateDishUseCase,
    private val getRecipeWithIngredientsUseCase: GetRecipeWithIngredientsUseCase,
    private val productRepository: ProductRepository,
    private val dishRepository: com.quotafit.app.domain.repository.DishRepository
) : ViewModel() {

    private val _saveSuccess = MutableSharedFlow<Boolean>()
    val saveSuccess = _saveSuccess.asSharedFlow()

    private val _error = MutableSharedFlow<Int?>()
    val error = _error.asSharedFlow()

    var dishId by mutableStateOf<Long?>(null)
    var recipeId by mutableStateOf<Long?>(null)
    var isFromRecipe by mutableStateOf(false)

    var dishName by mutableStateOf("")
    var cookedWeight by mutableStateOf("")
    var saveAsRecipe by mutableStateOf(true)
    
    // List of ingredients: ProductId to Weight
    var ingredients by mutableStateOf<List<RecipeIngredient>>(emptyList())
        private set

    fun addIngredient(productId: Long, weight: Double) {
        viewModelScope.launch {
            val product = productRepository.getProductById(productId)
            product?.let {
                val newList = ingredients.toMutableList()
                val index = newList.indexOfFirst { it.productId == productId }
                
                if (index != -1) {
                    // Update existing ingredient with new weight
                    newList[index] = newList[index].copy(weightGrams = weight)
                } else {
                    // Add new ingredient
                    newList.add(RecipeIngredient(productId, it.name, weight))
                }
                ingredients = newList
            }
        }
    }

    fun removeIngredient(productId: Long) {
        val newList = ingredients.toMutableList()
        newList.removeAll { it.productId == productId }
        ingredients = newList
    }

    fun loadFromRecipe(recipeId: Long) {
        viewModelScope.launch {
            val recipe = getRecipeWithIngredientsUseCase(recipeId)
            recipe?.let {
                this@CreateDishViewModel.dishId = null
                this@CreateDishViewModel.recipeId = it.id
                this@CreateDishViewModel.isFromRecipe = true
                dishName = it.name
                ingredients = it.ingredients
                cookedWeight = it.cookedWeight.toString()
                saveAsRecipe = false // Disable by default as it already exists
            }
        }
    }

    fun loadFromDish(dishId: Long) {
        viewModelScope.launch {
            val dish = dishRepository.getDishWithIngredients(dishId)
            dish?.let { d ->
                this@CreateDishViewModel.dishId = d.id
                this@CreateDishViewModel.recipeId = d.recipeId
                this@CreateDishViewModel.isFromRecipe = false
                dishName = d.name
                ingredients = d.ingredients
                cookedWeight = d.initialWeight.toString()
                saveAsRecipe = d.recipeId != null
            }
        }
    }

    fun saveDish() {
        if (dishName.isBlank() || cookedWeight.toDoubleOrNull() == null || ingredients.isEmpty()) return

        viewModelScope.launch {
            val currentDishId = dishId
            val currentRecipeId = recipeId

            // Duplicate checks: Only check if NOT editing existing
            // If we are creating a NEW batch from a recipe, currentDishId is null.
            // If a dish with this name already exists, we should probably allow overwriting it
            // or just showing the error. Given "Remnants" tab, usually you cook one batch at a time.
            
            /* 
            if (currentDishId == null && dishRepository.existsDishByName(dishName.trim())) {
                _error.emit(com.quotafit.app.R.string.error_duplicate_name)
                return@launch
            }
            */

            // FIX: Only check recipe name existence IF the toggle is actually ON.
            if (saveAsRecipe && currentRecipeId == null && dishRepository.existsRecipeByName(dishName.trim())) {
                _error.emit(com.quotafit.app.R.string.error_duplicate_name)
                return@launch
            }

            val cookedW = cookedWeight.toDoubleOrNull() ?: 0.0
            
            // Calculate total KBZH from ingredients
            var totalCal = 0.0
            var totalProt = 0.0
            var totalFat = 0.0
            var totalCarb = 0.0

            for (ing in ingredients) {
                val product = productRepository.getProductById(ing.productId)
                product?.let {
                    val ratio = ing.weightGrams / 100.0
                    totalCal += it.calories * ratio
                    totalProt += it.proteins * ratio
                    totalFat += it.fats * ratio
                    totalCarb += it.carbohydrates * ratio
                }
            }

            if (currentDishId != null) {
                // Editing existing dish
                val updatedDish = com.quotafit.app.domain.model.Dish(
                    id = currentDishId,
                    name = dishName,
                    initialWeight = cookedW,
                    remainingWeight = cookedW, // Reset remaining for simplicity during edit or keep?
                    // Let's assume editing resets or user adjusts. 
                    // To be safe, we'll use cookedW as new initial/remaining.
                    recipeId = currentRecipeId,
                    timestamp = System.currentTimeMillis(),
                    totalCalories = totalCal,
                    totalProteins = totalProt,
                    totalFats = totalFat,
                    totalCarbohydrates = totalCarb
                )
                dishRepository.updateDish(updatedDish, ingredients.map { it.productId to it.weightGrams })
                
                // If this dish belongs to a recipe, sync the recipe ingredients too
                if (currentRecipeId != null) {
                    val recipe = com.quotafit.app.domain.model.Recipe(
                        id = currentRecipeId,
                        name = dishName,
                        cookedWeight = cookedW,
                        ingredients = ingredients
                    )
                    dishRepository.updateRecipe(recipe)
                }
            } else {
                // Creating new dish
                createDishUseCase(
                    name = dishName,
                    cookedWeight = cookedW,
                    ingredients = ingredients.map { it.productId to it.weightGrams },
                    totalCalories = totalCal,
                    totalProteins = totalProt,
                    totalFats = totalFat,
                    totalCarbs = totalCarb,
                    saveAsRecipe = saveAsRecipe,
                    recipeId = currentRecipeId
                )
            }
            _saveSuccess.emit(true)
        }
    }
}
