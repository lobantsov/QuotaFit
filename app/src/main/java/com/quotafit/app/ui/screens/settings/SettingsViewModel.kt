package com.quotafit.app.ui.screens.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.quotafit.app.domain.repository.UserRepository
import com.quotafit.app.data.local.entity.UserEntity
import com.quotafit.app.data.repository.AppPreferencesRepository

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val appPreferences: AppPreferencesRepository
) : ViewModel() {

    private val _user = MutableStateFlow<UserEntity?>(null)
    val user = _user.asStateFlow()

    // Слухаємо налаштування з DataStore
    val currentTheme = appPreferences.themeFlow.stateIn(viewModelScope, SharingStarted.Eagerly, "System")
    val currentLanguage = appPreferences.languageFlow.stateIn(viewModelScope, SharingStarted.Eagerly, "System")

    init {
        loadUser()
    }

    private fun loadUser() {
        viewModelScope.launch {
            userRepository.getUser().collect { currentUser ->
                _user.value = currentUser
            }
        }
    }

    fun updateUserData(
        newName: String, newGender: String, newHeight: String,
        newWeight: String, newActivityLevel: String, newGoal: String
    ) {
        val height = newHeight.toFloatOrNull()
        val weight = newWeight.toFloatOrNull()

        if (height != null && weight != null) {
            viewModelScope.launch {
                _user.value?.let { currentUser ->
                    val updatedUser = currentUser.copy(
                        name = newName, gender = newGender, heightCm = height,
                        currentWeightKg = weight, activityLevel = newActivityLevel, goal = newGoal
                    )
                    userRepository.updateUser(updatedUser)
                }
            }
        }
    }

    fun updateAppPreferences(newTheme: String, newLang: String) {
        viewModelScope.launch {
            appPreferences.saveTheme(newTheme)
            appPreferences.saveLanguage(newLang)

            val localeList = if (newLang == "System") {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(newLang)
            }
            AppCompatDelegate.setApplicationLocales(localeList)
        }
    }
}