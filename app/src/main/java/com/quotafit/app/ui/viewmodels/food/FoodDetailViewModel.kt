package com.quotafit.app.ui.viewmodels.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject

data class MealGroupUiItem(
    val timeString: String,
    val totalCalories: Int,
    val totalCarbs: Int,
    val totalFats: Int,
    val totalProtein: Int,
    val foodsList: String,
    val logIds: List<Long>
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
        val startOfDay = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val endOfDay = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
        Pair(startOfDay, endOfDay)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dailyLogs = dayBounds.flatMapLatest { (start, end) ->
        productDao.getMealLogsForDay(start, end)
    }

    private val allProducts = productDao.getAllProducts()
    private val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())

    val mealGroupsUiList = dailyLogs.combine(allProducts) { logs, products ->
        val mappedLogs = logs.mapNotNull { log ->
            val product = products.find { it.id == log.productId } ?: return@mapNotNull null
            val ratio = log.weightGrams / 100.0

            object {
                val logId = log.id
                val timeString = timeFormatter.format(log.timestamp)
                val calories = (product.calories * ratio).toInt()
                val carbs = (product.carbohydrates * ratio).toInt()
                val fats = (product.fats * ratio).toInt()
                val protein = (product.proteins * ratio).toInt()
                val name = product.name
            }
        }

        mappedLogs.groupBy { it.timeString }.map { (time, items) ->
            MealGroupUiItem(
                timeString = time,
                totalCalories = items.sumOf { it.calories },
                totalCarbs = items.sumOf { it.carbs },
                totalFats = items.sumOf { it.fats },
                totalProtein = items.sumOf { it.protein },
                foodsList = items.joinToString(", ") { it.name },
                logIds = items.map { it.logId }
            )
        }.sortedByDescending { it.timeString }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyNutritionSummary = combine(dailyLogs, allProducts, _targetSummary) { logs, products, targets ->
        var calories = 0.0
        var proteins = 0.0
        var fats = 0.0
        var carbs = 0.0

        logs.forEach { log ->
            val product = products.find { it.id == log.productId }
            if (product != null) {
                val ratio = log.weightGrams / 100.0
                calories += product.calories * ratio
                proteins += product.proteins * ratio
                fats += product.fats * ratio
                carbs += product.carbohydrates * ratio
            }
        }

        targets.copy(
            consumedCalories = calories.toInt(),
            consumedCarbs = carbs.toInt(),
            consumedFats = fats.toInt(),
            consumedProtein = proteins.toInt()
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