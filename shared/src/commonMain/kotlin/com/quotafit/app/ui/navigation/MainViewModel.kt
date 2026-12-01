package com.quotafit.app.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainViewModel(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    private val _startDestination = MutableStateFlow(Screen.Onboarding.route)
    val startDestination = _startDestination.asStateFlow()

    init {
        viewModelScope.launch {
            val user = userRepository.getUser().first()

            if (user != null) {
                _startDestination.value = Screen.Dashboard.route
            } else {
                _startDestination.value = Screen.Onboarding.route
            }

            _isLoading.value = false
        }
    }
}