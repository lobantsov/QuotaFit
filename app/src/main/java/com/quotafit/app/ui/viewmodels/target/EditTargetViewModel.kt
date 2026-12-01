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

    fun updateMacro(field: String, value: String) {
        when (field) {
            "protein" -> protein = value
            "fats" -> fats = value
            "carbs" -> carbs = value
            else -> return
        }
        val p = protein.toLongOrNull() ?: return
        val f = fats.toLongOrNull() ?: return
        val c = carbs.toLongOrNull() ?: return
        calories = (p * 4 + f * 9 + c * 4).toString()
    }

    fun step(field: String, delta: Int) {
        when (field) {
            "calories" -> calories = ((calories.toIntOrNull() ?: 1) + delta).coerceIn(1, 100000).toString()
            "protein" -> updateMacro("protein", ((protein.toIntOrNull() ?: 0) + delta).coerceIn(0, 10000).toString())
            "fats" -> updateMacro("fats", ((fats.toIntOrNull() ?: 0) + delta).coerceIn(0, 10000).toString())
            "carbs" -> updateMacro("carbs", ((carbs.toIntOrNull() ?: 0) + delta).coerceIn(0, 10000).toString())
        }
    }

    private fun persist(value: NutritionTargets?, onSaved: () -> Unit) {
        if (!ready || saving) return
        saving = true
        error = null
        viewModelScope.launch {
            try {
                preferences.saveNutritionSettings(value, null)
                onSaved()
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error
            } finally { saving = false }
        }
    }
}
