package com.quotafit.app.di

import com.quotafit.app.data.backup.DataBackupRepositoryImpl
import com.quotafit.app.data.backup.DatabaseBackupManager
import com.quotafit.app.data.backup.ProcessRestarter
import com.quotafit.app.data.local.AppDatabase
import com.quotafit.app.data.local.QuotaFitDatabase
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.data.local.datastore.appPreferencesStore
import com.quotafit.app.data.repository.DishRepositoryImpl
import com.quotafit.app.data.repository.ProductRepositoryImpl
import com.quotafit.app.data.repository.UserRepositoryImpl
import com.quotafit.app.data.repository.WaterRepositoryImpl
import com.quotafit.app.data.repository.WeightRepository
import com.quotafit.app.data.repository.WorkoutRepositoryImpl
import com.quotafit.app.data.samsungimport.SamsungCsvFileReader
import com.quotafit.app.domain.repository.AppRestarter
import com.quotafit.app.domain.repository.DataBackupRepository
import com.quotafit.app.domain.repository.DishRepository
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.domain.repository.UserRepository
import com.quotafit.app.domain.repository.WaterRepository
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.domain.samsungimport.ImportSamsungProductsUseCase
import com.quotafit.app.domain.usecase.AddExerciseToSessionUseCase
import com.quotafit.app.domain.usecase.ChangePlannedSetsUseCase
import com.quotafit.app.domain.usecase.CreateDishUseCase
import com.quotafit.app.domain.usecase.CreateExerciseUseCase
import com.quotafit.app.domain.usecase.UpdateExerciseUseCase
import com.quotafit.app.domain.usecase.DeleteDishUseCase
import com.quotafit.app.domain.usecase.DeleteRecipeUseCase
import com.quotafit.app.domain.usecase.FinishWorkoutSessionUseCase
import com.quotafit.app.domain.usecase.GetAvailableDishesUseCase
import com.quotafit.app.domain.usecase.GetNutritionTargetsUseCase
import com.quotafit.app.domain.usecase.GetRecipeWithIngredientsUseCase
import com.quotafit.app.domain.usecase.GetRecipesUseCase
import com.quotafit.app.domain.usecase.LogDishPortionUseCase
import com.quotafit.app.domain.usecase.EditSetUseCase
import com.quotafit.app.domain.usecase.LogSetUseCase
import com.quotafit.app.domain.usecase.QuickAddWaterUseCase
import com.quotafit.app.domain.usecase.StartWorkoutSessionUseCase
import com.quotafit.app.domain.usecase.SaveWorkoutPlanUseCase
import com.quotafit.app.domain.usecase.ImportWorkoutUseCase
import com.quotafit.app.domain.usecase.StartSavedWorkoutUseCase
import com.quotafit.app.utils.DebugDbInitializer
import com.quotafit.app.widget.NutritionWidgetSource
import com.quotafit.app.widget.NutritionWidgetUpdater
import com.quotafit.app.widget.WaterWidgetSource
import com.quotafit.app.widget.WaterWidgetUpdater
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.binds
import org.koin.dsl.module
import com.quotafit.app.domain.repository.NutritionTargetsSettings
import com.quotafit.app.domain.repository.WaterVolumeSettings
import kotlin.time.Clock

val clockModule = module {
    single<Clock> { Clock.System }
}

val databaseModule = module {
    single<AppDatabase> { QuotaFitDatabase.build(androidContext()) }
    single { get<AppDatabase>().quotaDao() }
    single { get<AppDatabase>().userDao() }
    single { get<AppDatabase>().productDao() }
    single { get<AppDatabase>().mealLogDao() }
    single { get<AppDatabase>().waterLogDao() }
    single { get<AppDatabase>().dishDao() }
    single { get<AppDatabase>().exerciseDao() }
    single { get<AppDatabase>().workoutSessionDao() }
    single { get<AppDatabase>().exerciseLogDao() }
    single { get<AppDatabase>().setLogDao() }
    single { get<AppDatabase>().workoutImportDao() }
    single { AppPreferencesRepository(appPreferencesStore(androidContext())) } binds arrayOf(WaterVolumeSettings::class, NutritionTargetsSettings::class)
}

val repositoryModule = module {
    single<UserRepository> { UserRepositoryImpl(get(), get()) }
    single<WaterRepository> { WaterRepositoryImpl(get()) }
    single<ProductRepository> { ProductRepositoryImpl(get()) }
    single<DishRepository> { DishRepositoryImpl(get(), get(), get()) }
    single<WorkoutRepository> { WorkoutRepositoryImpl(get(), get(), get(), get(), get()) }
    single { WeightRepository(get(), get()) }
    single { DatabaseBackupManager(androidContext(), get(), get()) }
    single<DataBackupRepository> { DataBackupRepositoryImpl(androidContext(), get()) }
    single<AppRestarter> { ProcessRestarter(androidContext()) }
    factory { SamsungCsvFileReader(androidContext()) }
    factory { DebugDbInitializer(get()) }
}

val useCaseModule = module {
    factory { AddExerciseToSessionUseCase(get()) }
    factory { ChangePlannedSetsUseCase(get()) }
    factory { CreateDishUseCase(get(), get()) }
    factory { CreateExerciseUseCase(get()) }
    factory { UpdateExerciseUseCase(get()) }
    factory { DeleteDishUseCase(get()) }
    factory { DeleteRecipeUseCase(get()) }
    factory { FinishWorkoutSessionUseCase(get(), get()) }
    factory { GetAvailableDishesUseCase(get()) }
    factory { GetNutritionTargetsUseCase(get(), get()) }
    factory { GetRecipesUseCase(get()) }
    factory { GetRecipeWithIngredientsUseCase(get()) }
    factory { LogDishPortionUseCase(get()) }
    factory { LogSetUseCase(get()) }
    factory { EditSetUseCase(get()) }
    factory { QuickAddWaterUseCase(get(), get()) }
    factory { StartWorkoutSessionUseCase(get(), get()) }
    factory { SaveWorkoutPlanUseCase(get()) }
    factory { ImportWorkoutUseCase(get()) }
    factory { StartSavedWorkoutUseCase(get(), get()) }
    factory { com.quotafit.app.domain.usecase.EditSavedWorkoutUseCase(get(), get()) }
    factory { ImportSamsungProductsUseCase(get()) }
}

val widgetModule = module {
    single { NutritionWidgetSource(get(), get()) }
    single { WaterWidgetSource(get(), get()) }
    single { NutritionWidgetUpdater(androidContext(), get()) }
    single { WaterWidgetUpdater(androidContext(), get()) }
}

/** Every module the app starts with. */
val appModules = listOf(clockModule, databaseModule, repositoryModule, useCaseModule, widgetModule, viewModelModule)
