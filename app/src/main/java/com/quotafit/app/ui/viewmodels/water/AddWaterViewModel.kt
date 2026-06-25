package com.quotafit.app.ui.viewmodels.water

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.entity.WaterLogEntity
import com.quotafit.app.domain.repository.WaterRepository
import com.quotafit.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class AddWaterViewModel @Inject constructor(
    private val waterRepository: WaterRepository
) : ViewModel() {

    private val _amountMl = MutableStateFlow("")
    val amountMl = _amountMl.asStateFlow()

    private val _selectedTime = MutableStateFlow(DateUtils.formatTime(System.currentTimeMillis()))
    val selectedTime = _selectedTime.asStateFlow()

    private var editingLogId: Long? = null

    fun onAmountChanged(amount: String) {
        _amountMl.value = amount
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
                _amountMl.value = it.amountMl.toString()
                _selectedTime.value = DateUtils.formatTime(it.timestamp)
            }
        }
    }

    fun saveWaterLog(selectedDateMillis: Long) {
        viewModelScope.launch {
            val amount = _amountMl.value.toIntOrNull() ?: 0
            if (amount <= 0) return@launch

            val timeParts = _selectedTime.value.split(":")
            val hour = timeParts.getOrNull(0)?.toIntOrNull() ?: 0
            val minute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0

            val calendar = Calendar.getInstance().apply {
                timeInMillis = selectedDateMillis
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
        }
    }
}
