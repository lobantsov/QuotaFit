package com.quotafit.app.ui.viewmodels.food

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.utils.NutritionFormat
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateFoodViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val productId: Long = savedStateHandle["productId"] ?: -1L
    val isEditMode = productId != -1L

    private val _saveSuccess = MutableSharedFlow<Boolean>()
    val saveSuccess = _saveSuccess.asSharedFlow()

    private val _error = MutableSharedFlow<Int?>()
    val error = _error.asSharedFlow()

    var foodName by mutableStateOf("")
    var calories by mutableStateOf("")
    var protein by mutableStateOf("")
    var fats by mutableStateOf("")
    var carbs by mutableStateOf("")
    /** Product being edited; an untouched field keeps its exact stored value. */
    private var original: ProductEntity? = null

    init {
        if (isEditMode) {
            loadProductData()
        }
    }

    private fun loadProductData() {
        viewModelScope.launch {
            val product = productRepository.getProductById(productId)

            product?.let {
                original = it
                foodName = it.name
                calories = NutritionFormat.editable(it.calories, EDIT_DECIMALS)
                protein = NutritionFormat.editable(it.proteins, EDIT_DECIMALS)
                fats = NutritionFormat.editable(it.fats, EDIT_DECIMALS)
                carbs = NutritionFormat.editable(it.carbohydrates, EDIT_DECIMALS)
            }
        }
    }

    fun saveProduct() {
        if (foodName.isBlank()) return

        val calVal = value(calories, original?.calories)
        val protVal = value(protein, original?.proteins)
        val fatVal = value(fats, original?.fats)
        val carbVal = value(carbs, original?.carbohydrates)

        viewModelScope.launch {
            if (!isEditMode && productRepository.existsProductByName(foodName.trim())) {
                _error.emit(com.quotafit.app.R.string.error_duplicate_name)
                return@launch
            }

            if (isEditMode) {
                val updatedProduct = ProductEntity(
                    id = productId,
                    name = foodName.trim(),
                    calories = calVal,
                    proteins = protVal,
                    fats = fatVal,
                    carbohydrates = carbVal
                )
                productRepository.updateProduct(updatedProduct)
            } else {
                val newProduct = ProductEntity(
                    name = foodName.trim(),
                    calories = calVal,
                    proteins = protVal,
                    fats = fatVal,
                    carbohydrates = carbVal
                )
                productRepository.insertProduct(newProduct)
            }
            _saveSuccess.emit(true)
        }
    }

    private fun value(text: String, exact: Double?): Double =
        if (exact != null && text == NutritionFormat.editable(exact, EDIT_DECIMALS)) exact
        else NutritionFormat.parse(text) ?: 0.0
}

private const val EDIT_DECIMALS = 2
