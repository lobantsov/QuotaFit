package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.data.local.entity.WaterLogEntity
import com.quotafit.app.domain.model.WaterVolumeCycle
import com.quotafit.app.domain.repository.WaterRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Logs the currently selected quick-add volume, the same one the dashboard button shows. Returns the ml added. */
class QuickAddWaterUseCase @Inject constructor(
    private val water: WaterRepository,
    private val preferences: AppPreferencesRepository
) {
    suspend operator fun invoke(timestamp: Long): Int {
        val amount = WaterVolumeCycle.selected(
            preferences.waterVolumesFlow.first(),
            preferences.currentWaterIndexFlow.first()
        )
        water.insertWaterLog(WaterLogEntity(amountMl = amount, timestamp = timestamp))
        return amount
    }
}
