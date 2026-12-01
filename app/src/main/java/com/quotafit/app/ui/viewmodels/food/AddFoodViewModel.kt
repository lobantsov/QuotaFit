package com.quotafit.app.ui.viewmodels.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.dao.MealLogDao
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.data.local.entity.MealLogEntity
import com.quotafit.app.data.local.entity.withProductSnapshot
import androidx.compose.runtime.*
import com.quotafit.app.R
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Calendar
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

    @HiltViewModel
class AddFoodViewModel @Inject constructor(
    private val productRepository: ProductRepository,
    private val productDao: ProductDao,
    private val mealLogDao: MealLogDao,
    private val getRecipesUseCase: com.quotafit.app.domain.usecase.GetRecipesUseCase,
    private val getAvailableDishesUseCase: com.quotafit.app.domain.usecase.GetAvailableDishesUseCase,
    private val deleteRecipeUseCase: com.quotafit.app.domain.usecase.DeleteRecipeUseCase,
    private val deleteDishUseCase: com.quotafit.app.domain.usecase.DeleteDishUseCase,
    preferences: com.quotafit.app.data.local.datastore.AppPreferencesRepository,
    private val clock: kotlin.time.Clock = kotlin.time.Clock.System
) : ViewModel() {

    var savingMeal by mutableStateOf(false)
        private set
    var mealError by mutableStateOf<Int?>(null)
        private set
    var productDeleteError by mutableStateOf<Int?>(null)
        private set
    var quickMacroError by mutableStateOf<Int?>(null)
        private set
    private var savingQuickMacros = false

    val preferredMealTime = preferences.preferredMealTimeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedProducts = MutableStateFlow<Map<Long, Double>>(emptyMap())
    val selectedProducts: StateFlow<Map<Long, Double>> = _selectedProducts.asStateFlow()

    val productSelection = com.quotafit.app.ui.selection.MultiSelection<Long>()
    val dishSelection = com.quotafit.app.ui.selection.MultiSelection<Long>()
    val recipeSelection = com.quotafit.app.ui.selection.MultiSelection<Long>()
    var deletingSelection by mutableStateOf(false)
        private set

    private var editingLogs: List<MealLogEntity> = emptyList()
    private var editingLogIds: List<Long> = emptyList()
    private var isLoaded = false

    val allProducts: StateFlow<List<ProductEntity>> = productRepository.getAllProducts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recipes: StateFlow<List<com.quotafit.app.domain.model.Recipe>> = getRecipesUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val availableDishes: StateFlow<List<com.quotafit.app.domain.model.Dish>> = getAvailableDishesUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredProducts: StateFlow<List<ProductEntity>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) productRepository.getAllProducts() else productRepository.searchProducts(query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredRecipes: StateFlow<List<com.quotafit.app.domain.model.Recipe>> = _searchQuery
        .flatMapLatest { query ->
            recipes.map { list ->
                if (query.isBlank()) list else list.filter { it.name.contains(query, ignoreCase = true) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    /** Deletes the selected products; ones used in dishes or recipes stay and are reported. */
    fun deleteSelectedProducts(products: List<ProductEntity>) {
        if (deletingSelection) return
        val picked = productSelection.pick(products) { it.id }
        productSelection.clear()
        if (picked.isEmpty()) return
        deletingSelection = true
        productDeleteError = null
        viewModelScope.launch {
            try {
                var kept = 0
                picked.forEach { product ->
                    if (productRepository.isProductInUse(product.id)) kept++
                    else productRepository.deleteProduct(product)
                }
                if (kept > 0) productDeleteError = R.string.selection_products_in_use
            } catch (e: kotlinx.coroutines.CancellationException) { throw e
            } catch (_: Exception) { productDeleteError = R.string.storage_error
            } finally { deletingSelection = false }
        }
    }

    fun deleteSelectedDishes(dishes: List<com.quotafit.app.domain.model.Dish>) {
        val picked = dishSelection.pick(dishes) { it.id }
        dishSelection.clear()
        viewModelScope.launch { picked.forEach { deleteDishUseCase(it) } }
    }

    fun deleteSelectedRecipes() {
        val ids = recipeSelection.selected.toList()
        recipeSelection.clear()
        viewModelScope.launch { ids.forEach { deleteRecipeUseCase(it) } }
    }

    fun deleteProduct(product: ProductEntity) {
        productDeleteError = null
        viewModelScope.launch {
            try {
                // Dish and recipe ingredients restrict deletion; check first instead of failing in SQLite.
                if (productRepository.isProductInUse(product.id)) {
                    productDeleteError = R.string.product_in_use_error
                } else {
                    productRepository.deleteProduct(product)
                }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e
            } catch (_: Exception) { productDeleteError = R.string.storage_error }
        }
    }

    fun clearProductDeleteError() {
        productDeleteError = null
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
            editingLogs = logs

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

    fun nutritionForSelection(product: ProductEntity, servings: Double): MealLogEntity {
        val weight = servings * 100.0
        val original = editingLogs.filter { it.productId == product.id }
        val originalWeight = original.sumOf { it.weightGrams }
        val current = MealLogEntity(timestamp = 0, weightGrams = weight, productId = product.id).withProductSnapshot(product)
        if (originalWeight <= 0) return current
        val snapshots = original.map { if (it.customCalories == null) it.withProductSnapshot(product) else it }
        val factor = weight / originalWeight
        return current.copy(customCalories = snapshots.sumOf { it.customCalories ?: 0.0 } * factor,
            customProteins = snapshots.sumOf { it.customProteins ?: 0.0 } * factor,
            customFats = snapshots.sumOf { it.customFats ?: 0.0 } * factor,
            customCarbohydrates = snapshots.sumOf { it.customCarbohydrates ?: 0.0 } * factor)
    }

    fun saveLoggedMeal(timeString: String, dateMillis: Long = -1L, onSaved: () -> Unit = {}) {
        if (savingMeal) return
        savingMeal = true
        mealError = null
        viewModelScope.launch {
          try {
            val timeParts = timeString.split(":")
            val hour = timeParts.getOrNull(0)?.toIntOrNull() ?: 0
            val minute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0

            val calendar = DateUtils.getCalendarWithTime(hour, minute)
            if (dateMillis != -1L) {
                val dateCal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                calendar.set(Calendar.YEAR, dateCal.get(Calendar.YEAR))
                calendar.set(Calendar.DAY_OF_YEAR, dateCal.get(Calendar.DAY_OF_YEAR))
            }
            val targetTimestamp = calendar.timeInMillis

            val logsToSave = _selectedProducts.value.mapNotNull { (productId, servings) ->
                if (!servings.isFinite() || servings <= 0.0) return@mapNotNull null
                val product = productDao.getProductById(productId) ?: error("Missing product")
                val calculatedWeight = (servings * 100.0).coerceIn(0.0, 1000000.0)
                MealLogEntity(
                    timestamp = targetTimestamp,
                    weightGrams = calculatedWeight,
                    productId = productId
                ).withProductSnapshot(product)
            }

            if (!mealLogDao.replaceMealLogs(editingLogIds, logsToSave)) {
                mealError = R.string.meal_stock_error
                return@launch
            }
            _selectedProducts.value = emptyMap()
            editingLogIds = emptyList()
            editingLogs = emptyList()
            isLoaded = false
            onSaved()
          } catch (e: kotlinx.coroutines.CancellationException) { throw e
          } catch (_: Exception) { mealError = R.string.storage_error
          } finally { savingMeal = false }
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
        logId: Long?,
        dateMillis: Long = -1L,
        onSaved: (Long) -> Unit = {}
    ) {
        val macros = listOf(cal, p, f, c)
        if (macros.any { !it.isFinite() || it < 0 } || macros.all { it == 0.0 }) {
            quickMacroError = R.string.quick_macro_invalid
            return
        }
        if (savingQuickMacros) return
        savingQuickMacros = true
        quickMacroError = null
        viewModelScope.launch {
          try {
            var savedTimestamp = dateMillis
            val parts = timeString.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

            if (logId != null) {
                val existingLog = productDao.getMealLogById(logId)
                if (existingLog != null) {
                    val calendar = DateUtils.getCalendarWithTime(hour, minute).apply {
                        timeInMillis = existingLog.timestamp
                        set(Calendar.HOUR_OF_DAY, hour)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }

                    val updatedLog = existingLog.copy(
                        timestamp = calendar.timeInMillis,
                        customCalories = cal,
                        customProteins = p,
                        customFats = f,
                        customCarbohydrates = c
                    )
                    if (updatedLog.timestamp > clock.now().toEpochMilliseconds()) {
                        quickMacroError = R.string.quick_macro_invalid
                        return@launch
                    }
                    mealLogDao.update(updatedLog)
                    savedTimestamp = updatedLog.timestamp
                } else {
                    quickMacroError = R.string.storage_error
                    return@launch
                }
            } else {
                val calendar = DateUtils.getCalendarWithTime(hour, minute)
                if (dateMillis >= 0) {
                    val chosen = Calendar.getInstance().apply { timeInMillis = dateMillis }
                    calendar.set(Calendar.YEAR, chosen.get(Calendar.YEAR))
                    calendar.set(Calendar.DAY_OF_YEAR, chosen.get(Calendar.DAY_OF_YEAR))
                }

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
                if (newLog.timestamp > clock.now().toEpochMilliseconds()) {
                    quickMacroError = R.string.quick_macro_invalid
                    return@launch
                }
                mealLogDao.insert(newLog)
                savedTimestamp = newLog.timestamp
            }
            onSaved(savedTimestamp)
          } catch (e: kotlinx.coroutines.CancellationException) { throw e
          } catch (_: Exception) { quickMacroError = R.string.storage_error
          } finally { savingQuickMacros = false }
        }
    }
}