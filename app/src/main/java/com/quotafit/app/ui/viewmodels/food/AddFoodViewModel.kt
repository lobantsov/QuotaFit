package com.quotafit.app.ui.viewmodels.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.data.local.entity.ProductEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@HiltViewModel
class AddFoodViewModel @Inject constructor(
    private val productDao: ProductDao
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedProducts = MutableStateFlow<Map<Long, Double>>(emptyMap())
    val selectedProducts: StateFlow<Map<Long, Double>> = _selectedProducts.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val products: StateFlow<List<ProductEntity>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                productDao.getAllProducts()
            } else {
                productDao.searchProducts(query)
            }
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
}