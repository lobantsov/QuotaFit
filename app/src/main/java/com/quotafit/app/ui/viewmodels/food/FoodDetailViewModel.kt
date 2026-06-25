package com.quotafit.app.ui.viewmodels.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.domain.repository.UserRepository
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

private data class MappedLog(
    val logId: Long,
    val timeString: String,
    val calories: Int,
    val carbs: Int,
    val fats: Int,
    val protein: Int,
    val name: String,
    val isQuickLog: Boolean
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
    private val userRepository: UserRepository
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate = _selectedDate.asStateFlow()

    private val _targetSummary = MutableStateFlow(DailyNutritionSummary())

    init {
        loadUserTargets()
    }

    private fun loadUserTargets() {
        viewModelScope.launch {
            userRepository.getUser().collect { user ->
                user?.let {
                    val calories = userRepository.calculateDailyCalories(it)
                    val protein = ((calories * 0.30) / 4).toInt()
                    val fats = ((calories * 0.30) / 9).toInt()
                    val carbs = ((calories * 0.40) / 4).toInt()

                    _targetSummary.value = DailyNutritionSummary(
                        targetCalories = calories,
                        targetProtein = protein,
                        targetFats = fats,
                        targetCarbs = carbs
                    )
                }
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

    private val dailyLogs = dayBounds.flatMapLatest { (start, end) ->
        productDao.getMealLogsForDay(start, end)
    }

    private val allProducts = productDao.getAllProducts()

    @OptIn(ExperimentalCoroutinesApi::class)
    val mealGroupsUiList = dailyLogs.combine(allProducts) { logs, products ->
        val mappedLogs = logs.mapNotNull { log ->
            if (log.productId != null) {
                val product = products.find { it.id == log.productId } ?: return@mapNotNull null
                val ratio = log.weightGrams / 100.0

                MappedLog(
                    logId = log.id,
                    timeString = DateUtils.formatTime(log.timestamp),
                    calories = (product.calories * ratio).coerceIn(0.0, 1000000.0).toInt(),
                    carbs = (product.carbohydrates * ratio).coerceIn(0.0, 100000.0).toInt(),
                    fats = (product.fats * ratio).coerceIn(0.0, 100000.0).toInt(),
                    protein = (product.proteins * ratio).coerceIn(0.0, 100000.0).toInt(),
                    name = product.name,
                    isQuickLog = false
                )
            } else {
                MappedLog(
                    logId = log.id,
                    timeString = DateUtils.formatTime(log.timestamp),
                    calories = (log.customCalories ?: 0.0).coerceIn(0.0, 1000000.0).toInt(),
                    carbs = (log.customCarbohydrates ?: 0.0).coerceIn(0.0, 100000.0).toInt(),
                    fats = (log.customFats ?: 0.0).coerceIn(0.0, 100000.0).toInt(),
                    protein = (log.customProteins ?: 0.0).coerceIn(0.0, 100000.0).toInt(),
                    name = "",
                    isQuickLog = true
                )
            }
        }

        mappedLogs.groupBy {
            if (it.isQuickLog) "${it.timeString}_quick_${it.logId}" else "${it.timeString}_normal"
        }.map { (key, items) ->
            MealGroupUiItem(
                groupId = key,
                timeString = items.first().timeString,
                totalCalories = items.sumOf { it.calories },
                totalCarbs = items.sumOf { it.carbs },
                totalFats = items.sumOf { it.fats },
                totalProtein = items.sumOf { it.protein },
                foodsList = items.map { it.name }.distinct().joinToString(", "),
                logIds = items.map { it.logId },
                isQuickLogGroup = items.first().isQuickLog
            )
        }.sortedByDescending { it.timeString }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyNutritionSummary =
        combine(dailyLogs, allProducts, _targetSummary) { logs, products, targets ->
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

            targets.copy(
                consumedCalories = calories.coerceIn(0.0, 1000000.0).toInt(),
                consumedCarbs = carbs.coerceIn(0.0, 100000.0).toInt(),
                consumedFats = fats.coerceIn(0.0, 100000.0).toInt(),
                consumedProtein = proteins.coerceIn(0.0, 100000.0).toInt()
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyNutritionSummary())

    fun deleteMealGroups(logIdsToDelete: List<Long>) {
        viewModelScope.launch {
            logIdsToDelete.forEach { id ->
                productDao.deleteMealLog(id)
            }
        }
    }
}