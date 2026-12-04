package com.quotafit.app.di

import com.quotafit.app.ui.navigation.MainViewModel
import com.quotafit.app.ui.viewmodels.dashboard.DashboardViewModel
import com.quotafit.app.ui.viewmodels.food.AddFoodViewModel
import com.quotafit.app.ui.viewmodels.food.CreateDishViewModel
import com.quotafit.app.ui.viewmodels.food.CreateFoodViewModel
import com.quotafit.app.ui.viewmodels.food.EditRecipeViewModel
import com.quotafit.app.ui.viewmodels.food.FoodDetailViewModel
import com.quotafit.app.ui.viewmodels.food.LogDishPortionViewModel
import com.quotafit.app.ui.viewmodels.food.SetPortionViewModel
import com.quotafit.app.ui.viewmodels.onboarding.OnboardingViewModel
import com.quotafit.app.ui.viewmodels.settings.DataBackupViewModel
import com.quotafit.app.ui.viewmodels.settings.SamsungProductsImportViewModel
import com.quotafit.app.ui.viewmodels.settings.SettingsViewModel
import com.quotafit.app.ui.viewmodels.target.EditTargetViewModel
import com.quotafit.app.ui.viewmodels.water.AddWaterViewModel
import com.quotafit.app.ui.viewmodels.water.WaterViewModel
import com.quotafit.app.ui.viewmodels.weight.WeightViewModel
import com.quotafit.app.ui.viewmodels.workout.ExercisePickerViewModel
import com.quotafit.app.ui.viewmodels.workout.ExerciseCatalogViewModel
import com.quotafit.app.ui.viewmodels.workout.ExerciseSetsViewModel
import com.quotafit.app.ui.viewmodels.workout.NewWorkoutViewModel
import com.quotafit.app.ui.viewmodels.workout.SavedWorkoutPreviewViewModel
import com.quotafit.app.ui.viewmodels.workout.WorkoutImportViewModel
import com.quotafit.app.ui.viewmodels.workout.WorkoutDashboardViewModel
import com.quotafit.app.ui.viewmodels.workout.WorkoutHistoryViewModel
import com.quotafit.app.ui.viewmodels.workout.WorkoutSessionHistoryViewModel
import com.quotafit.app.ui.viewmodels.workout.ExerciseProgressViewModel
import com.quotafit.app.ui.viewmodels.workout.MuscleProgressViewModel
import com.quotafit.app.ui.viewmodels.workout.WorkoutPlanViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Screens get these through koinViewModel(); a SavedStateHandle carries the navigation arguments. */
val viewModelModule = module {
    viewModel { MainViewModel(get()) }
    viewModel { DashboardViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { AddFoodViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { CreateDishViewModel(get(), get(), get(), get(), get()) }
    viewModel { CreateFoodViewModel(get(), get()) }
    viewModel { EditRecipeViewModel(get(), get(), get()) }
    viewModel { FoodDetailViewModel(get(), get(), get(), get()) }
    viewModel { LogDishPortionViewModel(get(), get(), get(), get()) }
    viewModel { SetPortionViewModel(get(), get()) }
    viewModel { OnboardingViewModel(get()) }
    viewModel { DataBackupViewModel(get(), get()) }
    viewModel { SamsungProductsImportViewModel(get(), get()) }
    viewModel { SettingsViewModel(get(), get()) }
    viewModel { EditTargetViewModel(get(), get()) }
    viewModel { AddWaterViewModel(get(), get(), get()) }
    viewModel { WaterViewModel(get(), get(), get()) }
    viewModel { WeightViewModel(get(), get(), get()) }
    viewModel { ExercisePickerViewModel(get(), get()) }
    viewModel { ExerciseCatalogViewModel(get(), get(), get()) }
    viewModel { ExerciseSetsViewModel(get(), get(), get(), get(), get()) }
    viewModel { NewWorkoutViewModel(get(), get(), get()) }
    viewModel { SavedWorkoutPreviewViewModel(get(), get(), get(), get()) }
    viewModel { WorkoutImportViewModel(get(), get()) }
    viewModel { WorkoutDashboardViewModel(get(), get()) }
    viewModel { WorkoutHistoryViewModel(get(), get()) }
    viewModel { WorkoutSessionHistoryViewModel(get(), get()) }
    viewModel { ExerciseProgressViewModel(get(), get(), get()) }
    viewModel { MuscleProgressViewModel(get(), get(), get(), get()) }
    viewModel { WorkoutPlanViewModel(get(), get(), get(), get()) }
}
