package com.quotafit.app.ui.viewmodels.target

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.R
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.domain.model.NutritionTargets
import com.quotafit.app.domain.usecase.GetNutritionTargetsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EditTargetViewModel @Inject constructor(
    private val preferences: AppPreferencesRepository,
    private val targets: GetNutritionTargetsUseCase
) : ViewModel() {
    var calories by mutableStateOf("")
    var protein by mutableStateOf("")
    var fats by mutableStateOf("")
    var carbs by mutableStateOf("")
    var ready by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set

    init {
        viewModelScope.launch {
            try {
                val initial = targets().first()
                calories = initial.calories.toString()
                protein = initial.protein.toString()
                fats = initial.fats.toString()
                carbs = initial.carbs.toString()
                ready = true
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error }
        }
    }

    fun save(onSaved: () -> Unit) {
        val values = listOf(calories, protein, fats, carbs).map { it.toIntOrNull() }
        if (values.any { it == null }) { error = R.string.targets_invalid; return }
        val value = NutritionTargets(values[0]!!, values[1]!!, values[2]!!, values[3]!!)
        if (!value.isValid()) { error = R.string.targets_invalid; return }
        persist(value, onSaved)
    }

    fun reset(onSaved: () -> Unit) = persist(null, onSaved)

    private fun persist(value: NutritionTargets?, onSaved: () -> Unit) {
        if (!ready || saving) return
        saving = true
        error = null
        viewModelScope.launch {
            try {
                preferences.saveNutritionTargets(value)
                onSaved()
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error
            } finally { saving = false }
        }
    }
}
