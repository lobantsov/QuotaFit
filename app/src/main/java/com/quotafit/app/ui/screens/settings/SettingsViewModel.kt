package com.quotafit.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.quotafit.app.domain.repository.UserRepository
import com.quotafit.app.data.local.entity.UserEntity

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: UserRepository
) : ViewModel() {

    private val _user = MutableStateFlow<UserEntity?>(null)
    val user = _user.asStateFlow()

    init {
        loadUser()
    }

    private fun loadUser() {
        viewModelScope.launch {
            repository.getUser().collect { currentUser ->
                _user.value = currentUser
            }
        }
    }

    fun updateUserData(
        newName: String,
        newGender: String,
        newHeight: String,
        newWeight: String,
        newActivityLevel: String,
        newGoal: String
    ) {
        val height = newHeight.toFloatOrNull()
        val weight = newWeight.toFloatOrNull()

        if (height != null && weight != null) {
            viewModelScope.launch {
                _user.value?.let { currentUser ->
                    val updatedUser = currentUser.copy(
                        name = newName,
                        gender = newGender,
                        heightCm = height,
                        currentWeightKg = weight,
                        activityLevel = newActivityLevel,
                        goal = newGoal
                    )
                    repository.updateUser(updatedUser)
                }
            }
        }
    }
}