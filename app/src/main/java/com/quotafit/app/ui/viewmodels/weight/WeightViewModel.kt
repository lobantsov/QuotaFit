package com.quotafit.app.ui.viewmodels.weight

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.R
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.data.repository.WeightRepository
import com.quotafit.app.domain.model.BodyMeasure
import com.quotafit.app.domain.model.WeightEntry
import com.quotafit.app.utils.InputValues
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WeightViewModel @Inject constructor(
    private val repository: WeightRepository,
    private val preferences: AppPreferencesRepository,
    private val clock: kotlin.time.Clock = kotlin.time.Clock.System
) : ViewModel() {
    var error by mutableStateOf<Int?>(null)
        private set
    val history = repository.entries().catch { error = R.string.storage_error }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val profileWeight = repository.profileWeight().catch { error = R.string.storage_error }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val goal = preferences.weightGoalFlow.catch { error = R.string.storage_error }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    var editing by mutableStateOf(false)
        private set
    var editingId by mutableLongStateOf(0L)
        private set
    var weight by mutableStateOf("")
    var date by mutableStateOf("")
    var time by mutableStateOf("")
    val measurements = mutableStateMapOf<BodyMeasure, String>()
    var saving by mutableStateOf(false)
        private set

    fun edit(id: Long? = null) {
        if (saving) return
        if (id == null) openForm(null)
        else execute {
            val entry = repository.getEntry(id)
            if (entry == null) error = R.string.weight_not_found else openForm(entry)
        }
    }

    private fun openForm(entry: WeightEntry?) {
        val local = InputValues.local(entry?.log?.timestamp ?: clock.now().toEpochMilliseconds())
        editingId = entry?.log?.id ?: 0L
        weight = entry?.log?.weightKg?.toString() ?: ""
        date = local.format(InputValues.dateFormat)
        time = local.format(InputValues.timeFormat)
        measurements.clear()
        BodyMeasure.entries.forEach { measurements[it] = entry?.measurements?.get(it.name)?.toString() ?: "" }
        error = null
        editing = true
    }

    fun cancel() { if (!saving) editing = false }

    fun save() {
        if (saving) return
        val value = InputValues.positiveNumber(weight)
        val timestamp = InputValues.timestamp(date, time)
        if (value == null || value > 1000 || timestamp == null || timestamp < 0 || timestamp > clock.now().toEpochMilliseconds()) {
            error = R.string.weight_invalid
            return
        }
        val values = mutableMapOf<String, Double>()
        for ((type, input) in measurements) {
            if (input.isBlank()) continue
            val cm = InputValues.positiveNumber(input)
            if (cm == null || cm > 500) { error = R.string.measurement_invalid; return }
            values[type.name] = cm
        }
        val id = editingId
        execute {
            repository.save(value, timestamp, id, values)
            editing = false
        }
    }

    fun delete(id: Long) = execute {
        repository.delete(id)
        editing = false
    }

    fun saveGoal(input: String, onSaved: () -> Unit) {
        val value = if (input.isBlank()) null else InputValues.positiveNumber(input)
        if (input.isNotBlank() && (value == null || value > 1000)) { error = R.string.weight_invalid; return }
        execute { preferences.saveWeightGoal(value); onSaved() }
    }

    private fun execute(action: suspend () -> Unit) {
        if (saving) return
        saving = true
        error = null
        viewModelScope.launch {
            try { action()
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { error = R.string.storage_error
            } finally { saving = false }
        }
    }
}
