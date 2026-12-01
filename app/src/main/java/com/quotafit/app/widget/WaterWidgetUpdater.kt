package com.quotafit.app.widget

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.datetime.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Redraws the water widget on every water add or delete, on a quick-add volume change and at midnight. */
@Singleton
class WaterWidgetUpdater @Inject constructor(
    @ApplicationContext context: Context,
    private val source: WaterWidgetSource
) : LiveWidgetUpdater<WaterWidgetModel>(context, "WaterWidget") {
    override fun widget() = WaterWidget()
    override fun modelFor(date: LocalDate) = source.modelFor(date)
}
