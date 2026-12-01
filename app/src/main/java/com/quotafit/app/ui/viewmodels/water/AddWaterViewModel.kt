package com.quotafit.app.ui.viewmodels.water

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.data.local.entity.WaterLogEntity
import com.quotafit.app.domain.repository.WaterRepository
import com.quotafit.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class AddWaterViewModel @Inject constructor(
    private val waterRepository: WaterRepository,
    private val prefsRepository: AppPreferencesRepository,
    private val clock: kotlin.time.Clock = kotlin.time.Clock.System
) : ViewModel() {

    private val _amountMl = MutableStateFlow("")
    val amountMl = _amountMl.asStateFlow()

    private val _selectedTime = MutableStateFlow(DateUtils.formatTime(clock.now().toEpochMilliseconds()))
    val selectedTime = _selectedTime.asStateFlow()

    val customVolumes = prefsRepository.waterVolumesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf(250, 500, 750))

    val currentQuickWaterIndex = prefsRepository.currentWaterIndexFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private var editingLogId: Long? = null
    private var originalTimestamp: Long? = null
    var saving by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set

    fun onAmountChanged(amount: String) {
        _amountMl.value = amount
    }

    fun setCurrentQuickVolume(amount: Int) {
        viewModelScope.launch {
            val index = customVolumes.value.indexOf(amount)
            if (index != -1) {
                prefsRepository.saveCurrentWaterIndex(index)
            }
        }
    }

    fun addCustomVolume(amount: Int) {
        viewModelScope.launch {
            val current = customVolumes.value.toMutableList()
            if (current.size < 10 && !current.contains(amount)) {
                current.add(amount)
                current.sort()
                prefsRepository.saveWaterVolumes(current)
                
                // Keep the current selection correctly indexed
                val selectedAmount = customVolumes.value.getOrNull(currentQuickWaterIndex.value) ?: 250
                val newIndex = current.indexOf(selectedAmount)
                if (newIndex != -1) prefsRepository.saveCurrentWaterIndex(newIndex)
            }
        }
    }

    val volumeSelection = com.quotafit.app.ui.selection.MultiSelection<Int>()

    /** Removes the selected quick volumes; at least one volume always stays. */
    fun removeSelectedVolumes(volumes: List<Int>, currentIndex: Int) {
        val picked = volumeSelection.pick(volumes) { it }.toSet()
        if (picked.isEmpty()) return
        val left = volumes.filterNot { it in picked }
        if (left.isEmpty()) {
            error = com.quotafit.app.R.string.selection_keep_one_volume
            return
        }
        error = null
        volumeSelection.clear()
        val current = volumes.getOrNull(currentIndex)
        val newIndex = left.indexOf(current).coerceAtLeast(0)
        viewModelScope.launch {
            try {
                prefsRepository.saveWaterVolumes(left)
                prefsRepository.saveCurrentWaterIndex(newIndex)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e
            } catch (_: Exception) { error = com.quotafit.app.R.string.storage_error }
        }
    }

    fun removeCustomVolume(amount: Int) {
        viewModelScope.launch {
            val current = customVolumes.value.toMutableList()
            if (current.size > 1 && current.contains(amount)) {
                val selectedAmount = customVolumes.value.getOrNull(currentQuickWaterIndex.value) ?: 250
                
                current.remove(amount)
                prefsRepository.saveWaterVolumes(current)

                // Update index to point to the same amount or the first one if deleted
                val newIndex = if (selectedAmount == amount) 0 else current.indexOf(selectedAmount).coerceAtLeast(0)
                prefsRepository.saveCurrentWaterIndex(newIndex)
            }
        }
    }

    fun onTimeChanged(time: String) {
        _selectedTime.value = time
    }

    fun loadWaterLog(id: Long) {
        if (editingLogId == id) return
        editingLogId = id
        viewModelScope.launch {
            val log = waterRepository.getWaterLogById(id)
            log?.let {
                originalTimestamp = it.timestamp
                _amountMl.value = it.amountMl.toString()
                _selectedTime.value = DateUtils.formatTime(it.timestamp)
            }
        }
    }

    fun saveWaterLog(selectedDateMillis: Long, onSaved: () -> Unit = {}) {
        val amount = _amountMl.value.toIntOrNull() ?: 0
        if (saving || amount <= 0 || (editingLogId != null && originalTimestamp == null)) return
        saving = true
        error = null
        viewModelScope.launch {
          try {

            val timeParts = _selectedTime.value.split(":")
            val hour = timeParts.getOrNull(0)?.toIntOrNull() ?: 0
            val minute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0

            val calendar = Calendar.getInstance().apply {
                timeInMillis = originalTimestamp ?: selectedDateMillis
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            val timestamp = calendar.timeInMillis

            if (editingLogId != null) {
                waterRepository.updateWaterLog(
                    WaterLogEntity(id = editingLogId!!, amountMl = amount, timestamp = timestamp)
                )
            } else {
                waterRepository.insertWaterLog(
                    WaterLogEntity(amountMl = amount, timestamp = timestamp)
                )
            }
            onSaved()
          } catch (e: kotlinx.coroutines.CancellationException) { throw e
          } catch (_: Exception) { error = com.quotafit.app.R.string.storage_error
          } finally { saving = false }
        }
    }
}
