package com.quotafit.app.ui.viewmodels.onboarding

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.R
import com.quotafit.app.data.local.entity.UserEntity
import com.quotafit.app.domain.repository.UserRepository
import com.quotafit.app.utils.InputValues
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(private val userRepository: UserRepository) : ViewModel() {
    var name = MutableStateFlow("")
    var birthDate = MutableStateFlow("")
    var gender = MutableStateFlow("Male")
    var heightCm = MutableStateFlow("175")
    var weightKg = MutableStateFlow("70")
    var activityLevel = MutableStateFlow("Medium")
    var goal = MutableStateFlow("Maintain")
    var error by mutableStateOf<Int?>(null)
        private set
    var saving by mutableStateOf(false)
        private set

    fun saveProfile(onFinished: () -> Unit) {
        if (saving) return
        val dob = InputValues.birthDate(birthDate.value)
        val height = InputValues.positiveNumber(heightCm.value)
        val weight = InputValues.positiveNumber(weightKg.value)
        if (name.value.isBlank() || dob == null || height == null || height > 300 || weight == null || weight > 1000) {
            error = R.string.profile_invalid
            return
        }
        val user = UserEntity(1, name.value.trim(), gender.value,
            dob.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            height.toFloat(), weight.toFloat(), activityLevel.value, goal.value)
        saving = true
        error = null
        viewModelScope.launch {
            try {
                userRepository.saveUser(user)
                onFinished()
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error
            } finally { saving = false }
        }
    }
}
