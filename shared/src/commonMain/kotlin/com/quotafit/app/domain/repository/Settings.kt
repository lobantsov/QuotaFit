package com.quotafit.app.domain.repository

import com.quotafit.app.domain.model.NutritionTargets
import kotlinx.coroutines.flow.Flow

/** Quick-add water volumes and which one is selected. */
interface WaterVolumeSettings {
    val waterVolumesFlow: Flow<List<Int>>
    val currentWaterIndexFlow: Flow<Int>
}

/** Nutrition goals the user set by hand; null means the automatic ones. */
interface NutritionTargetsSettings {
    val nutritionTargetsFlow: Flow<NutritionTargets?>
}
