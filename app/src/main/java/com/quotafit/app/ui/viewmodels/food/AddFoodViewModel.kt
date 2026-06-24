package com.quotafit.app.ui.viewmodels.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.dao.MealLogDao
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
    private val productDao: ProductDao,
    private val mealLogDao: MealLogDao
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedProducts = MutableStateFlow<Map<Long, Double>>(emptyMap())
    val selectedProducts: StateFlow<Map<Long, Double>> = _selectedProducts.asStateFlow()

    private var editingLogIds: List<Long> = emptyList()
    private var isLoaded = false

    val allProducts: StateFlow<List<ProductEntity>> = productDao.getAllProducts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredProducts: StateFlow<List<ProductEntity>> = _searchQuery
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

            val newSelected = mutableMapOf<Long, Double>()

            logs.forEach { log ->
                log.productId?.let { id ->
                    val servings = log.weightGrams / 100.0
                    newSelected[id] = (newSelected[id] ?: 0.0) + servings
                }
            }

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
                logsToSave.forEach { log -> mealLogDao.insert(log) }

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

    suspend fun getQuickMacroLog(logId: Long): MealLogEntity? {
        return productDao.getMealLogById(logId)
    }

    fun saveQuickMacrosLog(
        cal: Double,
        p: Double,
        f: Double,
        c: Double,
        timeString: String,
        logId: Long?
    ) {
        viewModelScope.launch {
            val parts = timeString.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

            if (logId != null) {
                val existingLog = productDao.getMealLogById(logId)
                if (existingLog != null) {
                    val calendar = Calendar.getInstance()
                    calendar.timeInMillis = existingLog.timestamp
                    calendar.set(Calendar.HOUR_OF_DAY, hour)
                    calendar.set(Calendar.MINUTE, minute)

                    val updatedLog = existingLog.copy(
                        timestamp = calendar.timeInMillis,
                        customCalories = cal,
                        customProteins = p,
                        customFats = f,
                        customCarbohydrates = c
                    )
                    mealLogDao.update(updatedLog)
                }
            } else {
                val calendar = Calendar.getInstance()
                calendar.set(Calendar.HOUR_OF_DAY, hour)
                calendar.set(Calendar.MINUTE, minute)
                calendar.set(Calendar.SECOND, 0)

                val newLog = MealLogEntity(
                    timestamp = calendar.timeInMillis,
                    weightGrams = 1.0,
                    productId = null,
                    recipeId = null,
                    customCalories = cal,
                    customProteins = p,
                    customFats = f,
                    customCarbohydrates = c
                )
                mealLogDao.insert(newLog)
            }
        }
    }
}