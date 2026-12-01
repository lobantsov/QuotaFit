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
    private val dishRepository: com.quotafit.app.domain.repository.DishRepository,
    private val clock: kotlin.time.Clock = kotlin.time.Clock.System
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

    var saving by mutableStateOf(false)
        private set
    val canSave: Boolean get() = !saving && dishName.isNotBlank() &&
        cookedWeight.replace(',', '.').toDoubleOrNull()?.let { it.isFinite() && it > 0 } == true &&
        ingredients.isNotEmpty() && ingredients.all { it.weightGrams.isFinite() && it.weightGrams > 0 }

    fun addIngredient(productId: Long, weight: Double, onAdded: () -> Unit = {}) {
        if (!weight.isFinite() || weight <= 0 || saving) return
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
                onAdded()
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
                ingredients = it.ingredients.map { ingredient -> ingredient.copy(weightGrams = 0.0) }
                cookedWeight = ""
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
        if (!canSave) {
            viewModelScope.launch { _error.emit(com.quotafit.app.R.string.dish_ingredients_required) }
            return
        }
        saving = true
        viewModelScope.launch {
          try {
            val currentDishId = dishId
            val currentRecipeId = recipeId

            if (saveAsRecipe && currentRecipeId == null && dishRepository.existsRecipeByName(dishName.trim())) {
                _error.emit(com.quotafit.app.R.string.error_duplicate_name)
                return@launch
            }

            val cookedW = cookedWeight.replace(',', '.').toDouble()
            
            // Calculate total KBZH from ingredients
            var totalCal = 0.0
            var totalProt = 0.0
            var totalFat = 0.0
            var totalCarb = 0.0

            for (ing in ingredients) {
                val product = productRepository.getProductById(ing.productId)
                if (product == null) {
                    _error.emit(com.quotafit.app.R.string.dish_ingredients_required)
                    return@launch
                }
                product.let {
                    val ratio = ing.weightGrams / 100.0
                    totalCal += it.calories * ratio
                    totalProt += it.proteins * ratio
                    totalFat += it.fats * ratio
                    totalCarb += it.carbohydrates * ratio
                }
            }

            if (currentDishId != null) {
                val existing = dishRepository.getDishById(currentDishId) ?: return@launch
                val consumed = existing.initialWeight - existing.remainingWeight
                if (cookedW < consumed) {
                    _error.emit(com.quotafit.app.R.string.dish_weight_below_consumed)
                    return@launch
                }
                // Preserve portions already consumed when editing a batch.
                val updatedDish = com.quotafit.app.domain.model.Dish(
                    id = currentDishId,
                    name = dishName,
                    initialWeight = cookedW,
                    remainingWeight = cookedW - consumed,
                    recipeId = currentRecipeId,
                    timestamp = clock.now().toEpochMilliseconds(),
                    totalCalories = totalCal,
                    totalProteins = totalProt,
                    totalFats = totalFat,
                    totalCarbohydrates = totalCarb
                )
                dishRepository.updateDish(updatedDish, ingredients.map { it.productId to it.weightGrams }, saveAsRecipe)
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
          } catch (e: kotlinx.coroutines.CancellationException) { throw e
          } catch (_: Exception) { _error.emit(com.quotafit.app.R.string.storage_error)
          } finally { saving = false }
        }
    }
}
