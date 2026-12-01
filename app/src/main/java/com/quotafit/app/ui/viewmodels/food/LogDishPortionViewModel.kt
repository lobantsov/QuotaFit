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
import com.quotafit.app.R
import com.quotafit.app.utils.InputValues
import kotlinx.coroutines.CancellationException

@HiltViewModel
class LogDishPortionViewModel @Inject constructor(
    private val getAvailableDishesUseCase: GetAvailableDishesUseCase,
    private val logDishPortionUseCase: LogDishPortionUseCase,
    private val deleteDishUseCase: com.quotafit.app.domain.usecase.DeleteDishUseCase,
    private val clock: kotlin.time.Clock = kotlin.time.Clock.System
) : ViewModel() {

    private val _saveSuccess = MutableSharedFlow<Boolean>()
    val saveSuccess = _saveSuccess.asSharedFlow()

    val availableDishes = getAvailableDishesUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var selectedDish by mutableStateOf<Dish?>(null)
    var portionWeight by mutableStateOf("")

    private var initialized = false
    private val now = InputValues.local(clock.now().toEpochMilliseconds())
    var date by mutableStateOf(now.format(InputValues.dateFormat))
    var time by mutableStateOf(now.format(InputValues.timeFormat))
    var error by mutableStateOf<Int?>(null)
        private set
    var saving by mutableStateOf(false)
        private set

    fun initializeDate(timestamp: Long, initialTime: String?) {
        if (initialized) return
        initialized = true
        if (timestamp >= 0) date = InputValues.local(timestamp).format(InputValues.dateFormat)
        if (initialTime != null) time = initialTime
    }

    fun logPortion() {
        if (saving) return
        val dish = selectedDish ?: return
        val weight = InputValues.positiveNumber(portionWeight)
        val timestamp = InputValues.timestamp(date, time)
        if (weight == null || weight > dish.remainingWeight || timestamp == null || timestamp < 0 || timestamp > clock.now().toEpochMilliseconds()) {
            error = R.string.portion_invalid
            return
        }
        saving = true
        error = null
        viewModelScope.launch {
            try {
                if (logDishPortionUseCase(dish, weight, timestamp)) _saveSuccess.emit(true)
                else error = R.string.portion_invalid
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error
            } finally { saving = false }
        }
    }

    val dishSelection = com.quotafit.app.ui.selection.MultiSelection<Long>()

    fun deleteSelectedDishes(dishes: List<Dish>) {
        val picked = dishSelection.pick(dishes) { it.id }
        dishSelection.clear()
        picked.forEach(::deleteDish)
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
