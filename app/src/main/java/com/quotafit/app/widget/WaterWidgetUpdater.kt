package com.quotafit.app.widget

import android.content.Context
import kotlinx.datetime.LocalDate

/** Redraws the water widget on every water add or delete, on a quick-add volume change and at midnight. */
class WaterWidgetUpdater(
    context: Context,
    private val source: WaterWidgetSource
) : LiveWidgetUpdater<WaterWidgetModel>(context, "WaterWidget") {
    override fun widget() = WaterWidget()
    override fun modelFor(date: LocalDate) = source.modelFor(date)
}
