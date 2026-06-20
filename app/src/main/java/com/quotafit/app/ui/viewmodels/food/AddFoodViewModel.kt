package com.quotafit.app.ui.viewmodels.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.data.local.entity.MealLogEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

@HiltViewModel
class AddFoodViewModel @Inject constructor(
    private val productDao: ProductDao
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedProducts = MutableStateFlow<Map<Long, Double>>(emptyMap())
    val selectedProducts: StateFlow<Map<Long, Double>> = _selectedProducts.asStateFlow()

    private var editingLogIds: List<Long> = emptyList()
    private var isLoaded = false

    @OptIn(ExperimentalCoroutinesApi::class)
    val products: StateFlow<List<ProductEntity>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) productDao.getAllProducts() else productDao.searchProducts(query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun selectProduct(productId: Long, servings: Double) {
        val current = _selectedProducts.value.toMutableMap()
        current[productId] = servings
        _selectedProducts.value = current
    }

    fun deselectProduct(productId: Long) {
        val current = _selectedProducts.value.toMutableMap()
        current.remove(productId)
        _selectedProducts.value = current
    }

    fun loadMealLogs(logIds: List<Long>) {
        if (isLoaded || logIds.isEmpty()) return
        editingLogIds = logIds
        isLoaded = true

        viewModelScope.launch {
            val logs = productDao.getMealLogsByIds(logIds)
            val newSelected = logs.mapNotNull { log ->
                log.productId?.let { id -> id to (log.weightGrams / 100.0) }
            }.toMap()
            _selectedProducts.value = newSelected
        }
    }

    fun saveLoggedMeal(timeString: String) {
        viewModelScope.launch {
            val timeParts = timeString.split(":")
            val hour = timeParts.getOrNull(0)?.toIntOrNull() ?: 0
            val minute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0

            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val targetTimestamp = calendar.timeInMillis

            val logsToSave = _selectedProducts.value.mapNotNull { (productId, servings) ->
                val calculatedWeight = servings * 100.0
                MealLogEntity(
                    timestamp = targetTimestamp,
                    weightGrams = calculatedWeight,
                    productId = productId
                )
            }

            if (logsToSave.isNotEmpty()) {
                editingLogIds.forEach { productDao.deleteMealLog(it) }
                logsToSave.forEach { log -> productDao.insertMealLog(log) }

                _selectedProducts.value = emptyMap()
                editingLogIds = emptyList()
                isLoaded = false
            } else if (editingLogIds.isNotEmpty()) {
                editingLogIds.forEach { productDao.deleteMealLog(it) }
                editingLogIds = emptyList()
                isLoaded = false
            }
        }
    }

    fun saveQuickMacrosLog(
        calories: Double,
        protein: Double,
        fats: Double,
        carbs: Double,
    ) {
        viewModelScope.launch {
            val quickLog = MealLogEntity(
                timestamp = System.currentTimeMillis(),
                weightGrams = 1.0,
                productId = null,
                recipeId = null,
                customCalories = calories,
                customProteins = protein,
                customFats = fats,
                customCarbohydrates = carbs
            )
            productDao.insertMealLog(quickLog)
        }
    }
}