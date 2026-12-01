package com.quotafit.app.ui.viewmodels.water

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.domain.repository.WaterRepository
import com.quotafit.app.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class WaterHistoryItem(
    val id: Long,
    val timeString: String,
    val amountMl: Int,
    val timestamp: Long
)

@HiltViewModel
class WaterViewModel @Inject constructor(
    private val waterRepository: WaterRepository
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate = _selectedDate.asStateFlow()

    private val _targetWaterMl = MutableStateFlow(com.quotafit.app.domain.model.WaterGoal.DEFAULT_ML)
    val targetWaterMl = _targetWaterMl.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val waterLogs = _selectedDate.flatMapLatest { date ->
        val timestamp = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        waterRepository.getWaterLogsForDay(timestamp)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalWaterConsumed = waterLogs.map { logs ->
        logs.sumOf { it.amountMl }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val waterHistory = waterLogs.map { logs ->
        logs.map { log ->
            WaterHistoryItem(
                id = log.id,
                timeString = DateUtils.formatTime(log.timestamp),
                amountMl = log.amountMl,
                timestamp = log.timestamp
            )
        }.sortedByDescending { it.timestamp }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSelectedDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun deleteWaterLog(id: Long) {
        viewModelScope.launch {
            val log = waterLogs.value.find { it.id == id }
            log?.let { waterRepository.deleteWaterLog(it) }
        }
    }
}
