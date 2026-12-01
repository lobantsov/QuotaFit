package com.quotafit.app.widget

import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.domain.repository.WaterRepository
import com.quotafit.app.utils.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate

/** Today's water and the selected quick-add volume and goal, from the same data the dashboard card uses. */
class WaterWidgetSource(
    private val water: WaterRepository,
    private val preferences: AppPreferencesRepository
) {
    fun modelFor(date: LocalDate): Flow<WaterWidgetModel> = combine(
        water.getWaterLogsForDay(DateUtils.getStartOfDay(date)),
        preferences.waterVolumesFlow,
        preferences.currentWaterIndexFlow,
        preferences.waterGoalFlow
    ) { logs, volumes, index, goal ->
        WaterWidgetMapper.map(logs.sumOf { it.amountMl }, goal, volumes, index)
    }
}
