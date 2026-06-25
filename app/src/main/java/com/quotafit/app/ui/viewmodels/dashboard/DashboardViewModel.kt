package com.quotafit.app.ui.viewmodels.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.domain.repository.UserRepository
import com.quotafit.app.domain.repository.WaterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val productDao: ProductDao,
    private val waterRepository: WaterRepository
) : ViewModel() {

    private val _targetCalories = MutableStateFlow(0)
    val targetCalories = _targetCalories.asStateFlow()

    private val _targetProtein = MutableStateFlow(0)
    val targetProtein = _targetProtein.asStateFlow()

    private val _targetFats = MutableStateFlow(0)
    val targetFats = _targetFats.asStateFlow()

    private val _targetCarbs = MutableStateFlow(0)
    val targetCarbs = _targetCarbs.asStateFlow()

    private val dayBounds = flow<Pair<Long, Long>> {
        val calendar = Calendar.getInstance()

        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val start = calendar.timeInMillis

        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        val end = calendar.timeInMillis

        emit(Pair(start, end))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val todaysLogs = dayBounds.flatMapLatest { (start, end) ->
        productDao.getMealLogsForDay(start, end)
    }

    private val allProducts = productDao.getAllProducts()

    private val consumedNutrition = todaysLogs.combine(allProducts) { logs, products ->
        var calories = 0.0
        var proteins = 0.0
        var fats = 0.0
        var carbs = 0.0

        logs.forEach { log ->
            if (log.productId != null) {
                val product = products.find { it.id == log.productId }
                if (product != null) {
                    val ratio = log.weightGrams / 100.0
                    calories += product.calories * ratio
                    proteins += product.proteins * ratio
                    fats += product.fats * ratio
                    carbs += product.carbohydrates * ratio
                }
            } else {
                calories += log.customCalories ?: 0.0
                proteins += log.customProteins ?: 0.0
                fats += log.customFats ?: 0.0
                carbs += log.customCarbohydrates ?: 0.0
            }
        }

        NutritionSummary(calories.toInt(), proteins.toInt(), fats.toInt(), carbs.toInt())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NutritionSummary(0, 0, 0, 0))

    val consumedCalories = consumedNutrition.map { it.calories }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val consumedProtein = consumedNutrition.map { it.proteins }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val consumedFats = consumedNutrition.map { it.fats }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val consumedCarbs = consumedNutrition.map { it.carbohydrates }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val consumedWater = dayBounds.flatMapLatest { (start, _) ->
        waterRepository.getWaterLogsForDay(start)
    }.map { logs ->
        logs.sumOf { it.amountMl }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val targetWater = MutableStateFlow(2000).asStateFlow()

    init {
        loadUserData()
    }

    private fun loadUserData() {
        viewModelScope.launch {
            userRepository.getUser().collect { user ->
                user?.let {
                    val calories = userRepository.calculateDailyCalories(it)
                    _targetCalories.value = calories

                    _targetProtein.value = ((calories * 0.30) / 4).toInt()
                    _targetFats.value = ((calories * 0.30) / 9).toInt()
                    _targetCarbs.value = ((calories * 0.40) / 4).toInt()
                }
            }
        }
    }
}

data class NutritionSummary(
    val calories: Int,
    val proteins: Int,
    val fats: Int,
    val carbohydrates: Int
)