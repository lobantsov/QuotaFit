package com.quotafit.app.ui.viewmodels.food

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.domain.model.Dish
import com.quotafit.app.domain.usecase.GetAvailableDishesUseCase
import com.quotafit.app.domain.usecase.LogDishPortionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LogDishPortionViewModel @Inject constructor(
    private val getAvailableDishesUseCase: GetAvailableDishesUseCase,
    private val logDishPortionUseCase: LogDishPortionUseCase,
    private val deleteDishUseCase: com.quotafit.app.domain.usecase.DeleteDishUseCase
) : ViewModel() {

    private val _saveSuccess = MutableSharedFlow<Boolean>()
    val saveSuccess = _saveSuccess.asSharedFlow()

    val availableDishes = getAvailableDishesUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var selectedDish by mutableStateOf<Dish?>(null)
    var portionWeight by mutableStateOf("")

    fun logPortion() {
        val dish = selectedDish ?: return
        val weight = portionWeight.toDoubleOrNull() ?: return

        viewModelScope.launch {
            val success = logDishPortionUseCase(dish, weight, System.currentTimeMillis())
            if (success) {
                _saveSuccess.emit(true)
            }
        }
    }

    fun deleteDish(dish: Dish) {
        viewModelScope.launch {
            deleteDishUseCase(dish)
            if (selectedDish?.id == dish.id) {
                selectedDish = null
                portionWeight = ""
            }
        }
    }
}
