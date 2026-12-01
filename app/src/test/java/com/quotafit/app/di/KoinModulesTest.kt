package com.quotafit.app.di

import android.app.Application
import com.quotafit.app.data.backup.DatabaseBackupManager
import com.quotafit.app.data.local.AppDatabase
import com.quotafit.app.data.local.dao.*
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.data.repository.WeightRepository
import com.quotafit.app.data.samsungimport.SamsungCsvFileReader
import com.quotafit.app.domain.repository.*
import com.quotafit.app.domain.samsungimport.ImportSamsungProductsUseCase
import com.quotafit.app.domain.usecase.*
import com.quotafit.app.utils.DebugDbInitializer
import com.quotafit.app.widget.NutritionWidgetSource
import com.quotafit.app.widget.NutritionWidgetUpdater
import com.quotafit.app.widget.WaterWidgetSource
import com.quotafit.app.widget.WaterWidgetUpdater
import org.junit.After
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.reflect.KClass
import kotlin.time.Clock

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class KoinModulesTest {
    private lateinit var koin: Koin

    @Before
    fun start() {
        koin = koinApplication {
            androidContext(RuntimeEnvironment.getApplication())
            modules(appModules)
        }.koin
    }

    @After
    fun stop() {
        koin.get<AppDatabase>().close()
        koin.close()
    }

    private val singletons: List<KClass<*>> = listOf(
        AppDatabase::class, QuotaDao::class, UserDao::class, ProductDao::class, MealLogDao::class,
        WaterLogDao::class, DishDao::class, ExerciseDao::class, WorkoutSessionDao::class,
        ExerciseLogDao::class, SetLogDao::class, AppPreferencesRepository::class,
        UserRepository::class, WaterRepository::class, ProductRepository::class, DishRepository::class,
        WorkoutRepository::class, WeightRepository::class, DataBackupRepository::class, AppRestarter::class,
        DatabaseBackupManager::class, NutritionWidgetSource::class, WaterWidgetSource::class,
        NutritionWidgetUpdater::class, WaterWidgetUpdater::class
    )

    private val factories: List<KClass<*>> = listOf(
        SamsungCsvFileReader::class, DebugDbInitializer::class, ImportSamsungProductsUseCase::class,
        AddExerciseToSessionUseCase::class, ChangePlannedSetsUseCase::class, CreateDishUseCase::class,
        CreateExerciseUseCase::class, DeleteDishUseCase::class, DeleteRecipeUseCase::class,
        FinishWorkoutSessionUseCase::class, GetAvailableDishesUseCase::class, GetNutritionTargetsUseCase::class,
        GetRecipesUseCase::class, GetRecipeWithIngredientsUseCase::class, LogDishPortionUseCase::class,
        LogSetUseCase::class, QuickAddWaterUseCase::class, StartWorkoutSessionUseCase::class
    )

    @Test
    fun singletonsResolveOnce() {
        for (type in singletons) assertSame(type.simpleName, koin.get<Any>(type), koin.get<Any>(type))
    }

    @Test
    fun factoriesResolveFresh() {
        for (type in factories) assertNotSame(type.simpleName, koin.get<Any>(type), koin.get<Any>(type))
    }

    @Test
    fun clockIsSystemClock() {
        assertSame(Clock.System, koin.get<Clock>())
    }
}
