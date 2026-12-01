package com.quotafit.app.ui.viewmodels.food

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.data.local.entity.ProductEntity
import kotlinx.coroutines.launch
import com.quotafit.app.utils.NutritionFormat

class SetPortionViewModel(
    private val productRepository: ProductRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val productId: Long = savedStateHandle["productId"] ?: -1L

    var product by mutableStateOf<ProductEntity?>(null)
        private set

    private val initialServings = savedStateHandle.get<String>("weight")?.toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0 }?.div(100.0) ?: 1.0
    var servings by mutableStateOf(initialServings)
    var servingsInputText by mutableStateOf(NutritionFormat.fixed(initialServings, 2, '.'))

    init {
        viewModelScope.launch {
            product = productRepository.getProductById(productId)
        }
    }

    fun onSliderChanged(newValue: Float) {
        val rounded = NutritionFormat.fixed(newValue.toDouble(), 2, '.').toDouble()
        servings = rounded.coerceIn(0.0, 1000.0)
        servingsInputText = NutritionFormat.fixed(servings, 2, '.')
    }

    fun onTextChanged(newValue: String) {
        servingsInputText = newValue
        val parsed = newValue.replace(',', '.').toDoubleOrNull()
        if (parsed != null && parsed.isFinite() && parsed >= 0) {
            servings = parsed.coerceIn(0.0, 1000.0)
        }
    }
}