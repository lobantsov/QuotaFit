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
import kotlinx.datetime.LocalDate
import javax.inject.Inject

data class MealGroupUiItem(
    val groupId: String,
    val timeString: String,
    val totalCalories: Double,
    val totalCarbs: Double,
    val totalFats: Double,
    val totalProtein: Double,
    val foodsList: String,
    val logIds: List<Long>,
    val isQuickLogGroup: Boolean = false
)

data class DailyNutritionSummary(
    val consumedCalories: Double = 0.0,
    val consumedCarbs: Double = 0.0,
    val consumedFats: Double = 0.0,
    val consumedProtein: Double = 0.0,
    val targetCalories: Int = 2000,
    val targetCarbs: Double = 250.0,
    val targetFats: Double = 70.0,
    val targetProtein: Double = 150.0
)

@HiltViewModel
class FoodDetailViewModel @Inject constructor(
    private val productDao: ProductDao,
    private val mealLogDao: com.quotafit.app.data.local.dao.MealLogDao,
    private val getTargets: com.quotafit.app.domain.usecase.GetNutritionTargetsUseCase,
    private val clock: kotlin.time.Clock = kotlin.time.Clock.System
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(DateUtils.today(clock))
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
            val total = sumNutrition(logs, products)
            targets.copy(
                consumedCalories = total.calories,
                consumedCarbs = total.carbohydrates,
                consumedFats = total.fats,
                consumedProtein = total.proteins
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
