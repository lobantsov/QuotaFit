package com.quotafit.app

import android.app.Application
import com.quotafit.app.widget.NutritionWidgetUpdater
import com.quotafit.app.widget.WaterWidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class QuotaFitApplication : Application() {
    @Inject
    lateinit var widgetUpdater: NutritionWidgetUpdater

    @Inject
    lateinit var waterWidgetUpdater: WaterWidgetUpdater

    override fun onCreate() {
        super.onCreate()
        widgetUpdater.start()
        waterWidgetUpdater.start()
    }
}
