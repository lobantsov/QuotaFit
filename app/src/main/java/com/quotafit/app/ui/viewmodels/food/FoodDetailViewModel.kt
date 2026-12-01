package com.quotafit.app.ui.viewmodels.food

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class MealGroupUiItem(
    val groupId: String,
    val timeString: String,
    val totalCalories: Int,
    val totalCarbs: Int,
    val totalFats: Int,
    val totalProtein: Int,
    val foodsList: String,
    val logIds: List<Long>,
    val isQuickLogGroup: Boolean = false
)

data class DailyNutritionSummary(
    val consumedCalories: Int = 0,
    val consumedCarbs: Int = 0,
    val consumedFats: Int = 0,
    val consumedProtein: Int = 0,
    val targetCalories: Int = 2000,
    val targetCarbs: Int = 250,
    val targetFats: Int = 70,
    val targetProtein: Int = 150
)

@HiltViewModel
class FoodDetailViewModel @Inject constructor(
    private val productDao: ProductDao,
    private val mealLogDao: com.quotafit.app.data.local.dao.MealLogDao,
    private val getTargets: com.quotafit.app.domain.usecase.GetNutritionTargetsUseCase
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate = _selectedDate.asStateFlow()

    private val _targetSummary = MutableStateFlow(DailyNutritionSummary())

    init {
        loadUserTargets()
    }

    private fun loadUserTargets() {
        viewModelScope.launch {
            getTargets().collect { targets ->
                    _targetSummary.value = DailyNutritionSummary(
                        targetCalories = targets.calories,
                        targetProtein = targets.protein,
                        targetFats = targets.fats,
                        targetCarbs = targets.carbs
                    )
            }
        }
    }

    fun setSelectedDate(date: LocalDate) {
        _selectedDate.value = date
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dayBounds = _selectedDate.map { date ->
        Pair(DateUtils.getStartOfDay(date), DateUtils.getEndOfDay(date))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dailyLogs = dayBounds.flatMapLatest { (start, end) ->
        productDao.getMealLogsForDay(start, end)
    }

    private val allProducts = productDao.getAllProducts()

    @OptIn(ExperimentalCoroutinesApi::class)
    val mealGroupsUiList = dailyLogs.combine(allProducts) { logs, products ->
        buildMealGroups(logs, products)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyNutritionSummary =
        combine(dailyLogs, allProducts, _targetSummary) { logs, products, targets ->
            var calories = 0.0
            var proteins = 0.0
            var fats = 0.0
            var carbs = 0.0

            logs.forEach { log ->
                if (log.productId != null && log.customCalories == null) {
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

            targets.copy(
                consumedCalories = calories.coerceIn(0.0, 1000000.0).toInt(),
                consumedCarbs = carbs.coerceIn(0.0, 100000.0).toInt(),
                consumedFats = fats.coerceIn(0.0, 100000.0).toInt(),
                consumedProtein = proteins.coerceIn(0.0, 100000.0).toInt()
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyNutritionSummary())

    var deleteError by androidx.compose.runtime.mutableStateOf<Int?>(null)
        private set

    fun deleteMealGroups(logIdsToDelete: List<Long>) {
        viewModelScope.launch {
            deleteError = null
            try {
                if (!mealLogDao.replaceMealLogs(logIdsToDelete, emptyList())) deleteError = com.quotafit.app.R.string.meal_stock_error
            } catch (e: kotlinx.coroutines.CancellationException) { throw e
            } catch (_: Exception) { deleteError = com.quotafit.app.R.string.storage_error }
        }
    }
}
