package com.quotafit.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.quotafit.app.domain.usecase.QuickAddWaterUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** Hilt access for widget code, which Android creates outside the app's injection. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun source(): NutritionWidgetSource
    fun updater(): NutritionWidgetUpdater
    fun waterSource(): WaterWidgetSource
    fun waterUpdater(): WaterWidgetUpdater
    fun quickAddWater(): QuickAddWaterUseCase
}

internal fun widgetEntryPoint(context: Context): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)

/** True while at least one QuotaFit widget sits on a home screen. */
internal fun anyWidgetPlaced(context: Context): Boolean {
    val manager = AppWidgetManager.getInstance(context) ?: return false
    return listOf(NutritionWidgetReceiver::class.java, WaterWidgetReceiver::class.java).any {
        manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty()
    }
}
