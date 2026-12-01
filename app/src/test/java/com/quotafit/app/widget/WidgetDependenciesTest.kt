package com.quotafit.app.widget

import com.quotafit.app.domain.usecase.QuickAddWaterUseCase
import io.mockk.mockk
import org.junit.After
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/** Widgets and receivers are created by Android, so they take their dependencies from the running Koin graph. */
class WidgetDependenciesTest {
    private val nutritionSource = mockk<NutritionWidgetSource>()
    private val waterSource = mockk<WaterWidgetSource>()
    private val nutritionUpdater = mockk<NutritionWidgetUpdater>()
    private val waterUpdater = mockk<WaterWidgetUpdater>()
    private val quickAdd = mockk<QuickAddWaterUseCase>()

    @Before
    fun start() {
        stopKoin()
        startKoin {
            modules(module {
                single { nutritionSource }
                single { waterSource }
                single { nutritionUpdater }
                single { waterUpdater }
                single { quickAdd }
            })
        }
    }

    @After
    fun stop() = stopKoin()

    @Test
    fun widgetsUseTheAppGraph() {
        assertSame(nutritionSource, WidgetDependencies.nutritionSource())
        assertSame(waterSource, WidgetDependencies.waterSource())
        assertSame(nutritionUpdater, WidgetDependencies.nutritionUpdater())
        assertSame(waterUpdater, WidgetDependencies.waterUpdater())
        assertSame(quickAdd, WidgetDependencies.quickAddWater())
    }
}
