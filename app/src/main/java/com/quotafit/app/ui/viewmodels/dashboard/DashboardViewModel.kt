package com.quotafit.app.ui.viewmodels.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _targetCalories = MutableStateFlow(0)
    val targetCalories = _targetCalories.asStateFlow()

    private val _targetProtein = MutableStateFlow(0)
    val targetProtein = _targetProtein.asStateFlow()

    private val _targetFats = MutableStateFlow(0)
    val targetFats = _targetFats.asStateFlow()

    private val _targetCarbs = MutableStateFlow(0)
    val targetCarbs = _targetCarbs.asStateFlow()

    private val _consumedCalories = MutableStateFlow(0)
    val consumedCalories = _consumedCalories.asStateFlow()

    private val _consumedProtein = MutableStateFlow(0)
    val consumedProtein = _consumedProtein.asStateFlow()

    private val _consumedFats = MutableStateFlow(0)
    val consumedFats = _consumedFats.asStateFlow()

    private val _consumedCarbs = MutableStateFlow(0)
    val consumedCarbs = _consumedCarbs.asStateFlow()

    init {
        loadUserData()
    }

    private fun loadUserData() {
        viewModelScope.launch {
            userRepository.getUser().collect { user ->
                user?.let {
                    val calories = userRepository.calculateDailyCalories(it)
                    _targetCalories.value = calories

                    // Розрахунок БЖВ: Білки (30%), Жири (30%), Вуглеводи (40%)
                    _targetProtein.value = ((calories * 0.30) / 4).toInt()
                    _targetFats.value = ((calories * 0.30) / 9).toInt()
                    _targetCarbs.value = ((calories * 0.40) / 4).toInt()
                }
            }
        }
    }
}