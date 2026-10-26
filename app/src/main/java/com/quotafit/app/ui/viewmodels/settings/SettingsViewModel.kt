package com.quotafit.app.ui.viewmodels.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.runtime.*
import com.quotafit.app.R
import com.quotafit.app.utils.InputValues
import kotlinx.coroutines.CancellationException
import java.time.ZoneId
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.data.local.entity.UserEntity
import com.quotafit.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: UserRepository,
    private val appPreferences: AppPreferencesRepository
) : ViewModel() {

    private val _user = MutableStateFlow<UserEntity?>(null)
    val user = _user.asStateFlow()

    val currentTheme = appPreferences.themeFlow.stateIn(viewModelScope, SharingStarted.Eagerly, "System")
    val weightGoal = appPreferences.weightGoalFlow.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val currentLanguage = appPreferences.languageFlow.stateIn(viewModelScope, SharingStarted.Eagerly, "System")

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

    var saving by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set

    fun saveProfile(
        newName: String, newGender: String, newHeight: String,
        newWeight: String, newActivityLevel: String, newGoal: String,
        birthDate: String, theme: String, language: String, weightGoalInput: String? = null, onSaved: () -> Unit
    ) {
        if (saving) return
        val height = InputValues.positiveNumber(newHeight)
        val weight = InputValues.positiveNumber(newWeight)
        val dob = InputValues.birthDate(birthDate)
        val currentUser = _user.value ?: return
        if (newName.isBlank() || height == null || height > 300 || weight == null || weight > 1000 || dob == null) {
            error = R.string.profile_invalid
            return
        }
        val targetWeight = if (weightGoalInput.isNullOrBlank()) null else InputValues.positiveNumber(weightGoalInput)
        if (!weightGoalInput.isNullOrBlank() && (targetWeight == null || targetWeight > 1000)) {
            error = R.string.weight_goal_invalid
            return
        }
        val updated = currentUser.copy(name = newName.trim(), gender = newGender, heightCm = height.toFloat(),
            currentWeightKg = weight.toFloat(), activityLevel = newActivityLevel, goal = newGoal,
            birthDateTimestamp = dob.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
        saving = true
        error = null
        viewModelScope.launch {
            try {
                repository.updateUser(updated)
                if (weightGoalInput != null) appPreferences.saveWeightGoal(targetWeight)
                appPreferences.saveTheme(theme)
                appPreferences.saveLanguage(language)
                onSaved()
                AppCompatDelegate.setApplicationLocales(if (language == "System") LocaleListCompat.getEmptyLocaleList()
                    else LocaleListCompat.forLanguageTags(language))
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error
            } finally { saving = false }
        }
    }

}
