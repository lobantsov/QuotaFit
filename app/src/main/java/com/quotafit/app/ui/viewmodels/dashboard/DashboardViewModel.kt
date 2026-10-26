package com.quotafit.app.ui.viewmodels.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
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
    private val waterRepository: WaterRepository,
    private val prefsRepository: AppPreferencesRepository,
    private val getTargets: com.quotafit.app.domain.usecase.GetNutritionTargetsUseCase
) : ViewModel() {
    val currentWeight = userRepository.getUser().map { it?.currentWeightKg }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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

        NutritionSummary(
            calories.coerceIn(0.0, 1000000.0).toInt(),
            proteins.coerceIn(0.0, 100000.0).toInt(),
            fats.coerceIn(0.0, 100000.0).toInt(),
            carbs.coerceIn(0.0, 100000.0).toInt()
        )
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

    val currentQuickWaterAmount = combine(
        prefsRepository.waterVolumesFlow,
        prefsRepository.currentWaterIndexFlow
    ) { volumes, index ->
        volumes.getOrNull(index) ?: volumes.firstOrNull() ?: 250
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 250)

    fun quickAddWater() {
        viewModelScope.launch {
            val amount = currentQuickWaterAmount.value
            val calendar = Calendar.getInstance()
            val timestamp = calendar.timeInMillis
            waterRepository.insertWaterLog(
                com.quotafit.app.data.local.entity.WaterLogEntity(
                    amountMl = amount,
                    timestamp = timestamp
                )
            )
        }
    }

    fun cycleWaterAmount() {
        viewModelScope.launch {
            val currentVolumes = prefsRepository.waterVolumesFlow.first()
            if (currentVolumes.isNotEmpty()) {
                val currentIndex = prefsRepository.currentWaterIndexFlow.first()
                val nextIndex = (currentIndex + 1) % currentVolumes.size
                prefsRepository.saveCurrentWaterIndex(nextIndex)
            }
        }
    }

    init {
        loadUserData()
    }

    private fun loadUserData() {
        viewModelScope.launch {
            getTargets().collect { targets ->
                _targetCalories.value = targets.calories
                _targetProtein.value = targets.protein
                _targetFats.value = targets.fats
                _targetCarbs.value = targets.carbs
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
