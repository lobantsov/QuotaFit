package com.quotafit.app

import android.app.Application
import com.quotafit.app.di.appModules
import com.quotafit.app.widget.NutritionWidgetUpdater
import com.quotafit.app.widget.WaterWidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin

@HiltAndroidApp
class QuotaFitApplication : Application() {
    override fun onCreate() {
        // Robolectric creates a new Application for every test in the same JVM, so drop any earlier graph.
        stopKoin()
        startKoin {
            androidContext(this@QuotaFitApplication)
            modules(appModules)
        }
        super.onCreate()
        get<NutritionWidgetUpdater>().start()
        get<WaterWidgetUpdater>().start()
    }
}
