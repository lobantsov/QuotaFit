package com.quotafit.app.widget

import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.domain.model.WaterGoal
import com.quotafit.app.domain.repository.WaterRepository
import com.quotafit.app.utils.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import kotlinx.datetime.toKotlinLocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Today's water and the selected quick-add volume, from the same data the dashboard card uses. */
@Singleton
class WaterWidgetSource @Inject constructor(
    private val water: WaterRepository,
    private val preferences: AppPreferencesRepository
) {
    fun modelFor(date: LocalDate): Flow<WaterWidgetModel> = combine(
        water.getWaterLogsForDay(DateUtils.getStartOfDay(date.toKotlinLocalDate())),
        preferences.waterVolumesFlow,
        preferences.currentWaterIndexFlow
    ) { logs, volumes, index ->
        WaterWidgetMapper.map(logs.sumOf { it.amountMl }, WaterGoal.DEFAULT_ML, volumes, index)
    }
}
