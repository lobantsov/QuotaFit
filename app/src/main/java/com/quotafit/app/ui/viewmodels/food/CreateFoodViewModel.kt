package com.quotafit.app.ui.viewmodels.food

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.data.local.entity.ProductEntity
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

    init {
        if (isEditMode) {
            loadProductData()
        }
    }

    private fun loadProductData() {
        viewModelScope.launch {
            val product = productRepository.getProductById(productId)

            product?.let {
                foodName = it.name
                calories = String.format(java.util.Locale.US, "%.2f", it.calories).trimEnd('0').trimEnd('.')
                protein = String.format(java.util.Locale.US, "%.2f", it.proteins).trimEnd('0').trimEnd('.')
                fats = String.format(java.util.Locale.US, "%.2f", it.fats).trimEnd('0').trimEnd('.')
                carbs = String.format(java.util.Locale.US, "%.2f", it.carbohydrates).trimEnd('0').trimEnd('.')
            }
        }
    }

    fun saveProduct() {
        if (foodName.isBlank()) return

        val calVal = calories.toDoubleOrNull() ?: 0.0
        val protVal = protein.toDoubleOrNull() ?: 0.0
        val fatVal = fats.toDoubleOrNull() ?: 0.0
        val carbVal = carbs.toDoubleOrNull() ?: 0.0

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
}