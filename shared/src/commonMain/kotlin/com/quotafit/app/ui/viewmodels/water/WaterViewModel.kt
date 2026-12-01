package com.quotafit.app.ui.viewmodels.water

import com.quotafit.shared.resources.*
import org.jetbrains.compose.resources.StringResource

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.domain.model.WaterGoal
import com.quotafit.app.domain.repository.WaterRepository
import kotlinx.coroutines.CancellationException
import com.quotafit.app.utils.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

data class WaterHistoryItem(
    val id: Long,
    val timeString: String,
    val amountMl: Int,
    val timestamp: Long
)

class WaterViewModel(
    private val waterRepository: WaterRepository,
    private val preferences: AppPreferencesRepository,
    private val clock: kotlin.time.Clock = kotlin.time.Clock.System
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(DateUtils.today(clock))
    val selectedDate = _selectedDate.asStateFlow()

    val targetWaterMl = preferences.waterGoalFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WaterGoal.DEFAULT_ML)

    var goalError by mutableStateOf<StringResource?>(null)
        private set
    var savingGoal by mutableStateOf(false)
        private set

    fun clearGoalError() { goalError = null }

    /** Saves the daily goal typed by the user; [onSaved] closes the editor. */
    fun saveWaterGoal(text: String, onSaved: () -> Unit) {
        val ml = WaterGoal.parse(text)
        if (ml == null) { goalError = Res.string.water_goal_invalid; return }
        if (savingGoal) return
        savingGoal = true
        goalError = null
        viewModelScope.launch {
            try {
                preferences.saveWaterGoal(ml)
                onSaved()
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { goalError = Res.string.storage_error
            } finally { savingGoal = false }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val waterLogs = _selectedDate.flatMapLatest { date ->
        val timestamp = DateUtils.getStartOfDay(date)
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
