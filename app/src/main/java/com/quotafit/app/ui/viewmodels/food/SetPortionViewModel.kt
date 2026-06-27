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
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class SetPortionViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val productId: Long = savedStateHandle["productId"] ?: -1L

    var product by mutableStateOf<ProductEntity?>(null)
        private set

    var servings by mutableStateOf(1.0)
    var servingsInputText by mutableStateOf("1.00")

    init {
        viewModelScope.launch {
            product = productRepository.getProductById(productId)
        }
    }

    fun onSliderChanged(newValue: Float) {
        val rounded = String.format(Locale.US, "%.2f", newValue.toDouble()).toDouble()
        servings = rounded.coerceIn(0.0, 1000.0)
        servingsInputText = String.format(Locale.US, "%.2f", servings)
    }

    fun onTextChanged(newValue: String) {
        servingsInputText = newValue
        val parsed = newValue.toDoubleOrNull()
        if (parsed != null && parsed >= 0) {
            servings = parsed.coerceIn(0.0, 1000.0)
        }
    }
}