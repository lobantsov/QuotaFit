package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.repository.WaterVolumeSettings
import com.quotafit.app.data.local.entity.WaterLogEntity
import com.quotafit.app.domain.model.WaterVolumeCycle
import com.quotafit.app.domain.repository.WaterRepository
import kotlinx.coroutines.flow.first

/** Logs the currently selected quick-add volume, the same one the dashboard button shows. Returns the ml added. */
class QuickAddWaterUseCase(
    private val water: WaterRepository,
    private val preferences: WaterVolumeSettings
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
