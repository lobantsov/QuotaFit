package com.quotafit.app.ui.viewmodels.target

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.R
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.domain.model.NutritionTargets
import com.quotafit.app.domain.usecase.GetNutritionTargetsUseCase
import com.quotafit.app.utils.NutritionFormat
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
    /** Loaded goals; a field left untouched keeps its exact value instead of the rounded text. */
    private var initial: NutritionTargets? = null

    init {
        viewModelScope.launch {
            try {
                val initial = targets().first()
                this@EditTargetViewModel.initial = initial
                calories = initial.calories.toString()
                protein = NutritionFormat.editable(initial.protein, MACRO_DECIMALS)
                fats = NutritionFormat.editable(initial.fats, MACRO_DECIMALS)
                carbs = NutritionFormat.editable(initial.carbs, MACRO_DECIMALS)
                ready = true
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error }
        }
    }

    fun save(onSaved: () -> Unit) {
        val energy = calories.trim().toIntOrNull()
        val p = macroValue(protein, initial?.protein)
        val f = macroValue(fats, initial?.fats)
        val c = macroValue(carbs, initial?.carbs)
        if (energy == null || p == null || f == null || c == null) { error = R.string.targets_invalid; return }
        val value = NutritionTargets(energy, p, f, c)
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
        val p = macroValue(protein, initial?.protein) ?: return
        val f = macroValue(fats, initial?.fats) ?: return
        val c = macroValue(carbs, initial?.carbs) ?: return
        calories = NutritionFormat.kcal(p * 4 + f * 9 + c * 4)
    }

    fun step(field: String, delta: Int) {
        when (field) {
            "calories" -> calories = ((calories.toIntOrNull() ?: 1) + delta).coerceIn(1, 100000).toString()
            "protein" -> updateMacro("protein", stepped(macroValue(protein, initial?.protein), delta))
            "fats" -> updateMacro("fats", stepped(macroValue(fats, initial?.fats), delta))
            "carbs" -> updateMacro("carbs", stepped(macroValue(carbs, initial?.carbs), delta))
        }
    }

    private fun macroValue(text: String, exact: Double?): Double? =
        if (exact != null && text == NutritionFormat.editable(exact, MACRO_DECIMALS)) exact else NutritionFormat.parse(text)

    private fun stepped(value: Double?, delta: Int): String =
        NutritionFormat.editable(((value ?: 0.0) + delta).coerceIn(0.0, 10000.0), MACRO_DECIMALS)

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

private const val MACRO_DECIMALS = 1
