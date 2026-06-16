package com.quotafit.app.ui.viewmodels.food

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.data.local.entity.ProductEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CreateFoodViewModel @Inject constructor(
    private val productDao: ProductDao,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val productId: Long = savedStateHandle["productId"] ?: -1L
    val isEditMode = productId != -1L

    private val _saveSuccess = MutableSharedFlow<Boolean>()
    val saveSuccess = _saveSuccess.asSharedFlow()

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
            val product = productDao.getProductById(productId)

            product?.let {
                foodName = it.name
                calories = it.calories.toInt().toString()
                protein = it.proteins.toInt().toString()
                fats = it.fats.toInt().toString()
                carbs = it.carbohydrates.toInt().toString()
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
            if (isEditMode) {
                val updatedProduct = ProductEntity(
                    id = productId,
                    name = foodName.trim(),
                    calories = calVal,
                    proteins = protVal,
                    fats = fatVal,
                    carbohydrates = carbVal
                )
                productDao.updateProduct(updatedProduct)
            } else {
                val newProduct = ProductEntity(
                    name = foodName.trim(),
                    calories = calVal,
                    proteins = protVal,
                    fats = fatVal,
                    carbohydrates = carbVal
                )
                productDao.insertProduct(newProduct)
            }
            _saveSuccess.emit(true)
        }
    }
}