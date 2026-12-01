package com.quotafit.app.widget

import com.quotafit.app.domain.model.WaterVolumeCycle

/** What the water widget shows: today's ml against the goal, bar fill in 0..1, and the quick-add volume. */
data class WaterWidgetModel(
    val consumed: String,
    val goal: String,
    val progress: Float,
    val quickAddMl: Int
)

object WaterWidgetMapper {
    fun map(consumedMl: Int, goalMl: Int, volumes: List<Int>, index: Int): WaterWidgetModel = WaterWidgetModel(
        consumed = consumedMl.toString(),
        goal = goalMl.toString(),
        progress = NutritionWidgetMapper.progress(consumedMl.toDouble(), goalMl.toDouble()),
        quickAddMl = WaterVolumeCycle.selected(volumes, index)
    )
}
