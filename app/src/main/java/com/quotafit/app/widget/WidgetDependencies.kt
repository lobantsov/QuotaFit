package com.quotafit.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.quotafit.app.domain.usecase.QuickAddWaterUseCase
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

/** Koin access for widget code, which Android creates outside the app's injection. */
internal object WidgetDependencies : KoinComponent {
    fun nutritionSource(): NutritionWidgetSource = get()
    fun nutritionUpdater(): NutritionWidgetUpdater = get()
    fun waterSource(): WaterWidgetSource = get()
    fun waterUpdater(): WaterWidgetUpdater = get()
    fun quickAddWater(): QuickAddWaterUseCase = get()
}

/** True while at least one QuotaFit widget sits on a home screen. */
internal fun anyWidgetPlaced(context: Context): Boolean {
    val manager = AppWidgetManager.getInstance(context) ?: return false
    return listOf(NutritionWidgetReceiver::class.java, WaterWidgetReceiver::class.java).any {
        manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty()
    }
}
