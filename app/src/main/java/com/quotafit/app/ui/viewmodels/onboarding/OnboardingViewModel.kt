package com.quotafit.app.ui.viewmodels.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.entity.UserEntity
import com.quotafit.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    var name = MutableStateFlow("")
    var gender = MutableStateFlow("Male")
    var heightCm = MutableStateFlow("175")
    var weightKg = MutableStateFlow("70")
    var activityLevel = MutableStateFlow("Medium")
    var goal = MutableStateFlow("Maintain")

    fun saveProfile(onFinished: () -> Unit) {
        viewModelScope.launch {
            val dob = Calendar.getInstance().apply { add(Calendar.YEAR, -21) }.timeInMillis
            val newUser = UserEntity(
                id = 1,
                name = name.value,
                gender = gender.value,
                birthDateTimestamp = dob,
                heightCm = heightCm.value.toFloatOrNull() ?: 175f,
                currentWeightKg = weightKg.value.toFloatOrNull() ?: 70f,
                activityLevel = activityLevel.value,
                goal = goal.value
            )
            userRepository.saveUser(newUser)
            onFinished()
        }
    }
}
