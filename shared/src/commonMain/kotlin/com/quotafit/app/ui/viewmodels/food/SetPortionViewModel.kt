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
import com.quotafit.app.utils.PortionInput
import com.quotafit.app.utils.decimalSeparator

class SetPortionViewModel(
    private val productRepository: ProductRepository,
    savedStateHandle: SavedStateHandle,
    private val separator: Char = decimalSeparator()
) : ViewModel() {

    val productId: Long = savedStateHandle["productId"] ?: -1L

    var product by mutableStateOf<ProductEntity?>(null)
        private set

    private val initialServings = savedStateHandle.get<String>("weight")?.toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0 }?.div(100.0)?.coerceAtMost(PortionInput.MAX_SERVINGS)
        ?.let(PortionInput::exact) ?: 1.0

    /** Last valid number of servings; the text below may be mid-edit. */
    var servings by mutableStateOf(initialServings)
        private set
    var servingsInputText by mutableStateOf(PortionInput.format(initialServings, separator))
        private set

    val canSave: Boolean get() = PortionInput.canSave(servingsInputText)

    init {
        viewModelScope.launch {
            product = productRepository.getProductById(productId)
        }
    }

    fun onSliderChanged(newValue: Double) {
        servings = newValue.coerceIn(0.0, PortionInput.MAX_SERVINGS)
        servingsInputText = PortionInput.format(servings, separator)
    }

    /** Keeps the text exactly as typed; invalid edits are ignored. */
    fun onTextChanged(newValue: String) {
        val accepted = PortionInput.accept(newValue) ?: return
        servingsInputText = accepted
        PortionInput.parse(accepted)?.let { servings = it }
    }

    /** Called when the field loses focus or the keyboard is closed. */
    fun onInputFinished() {
        PortionInput.parse(servingsInputText)?.let { servings = it }
        servingsInputText = PortionInput.format(servings, separator)
    }
}
