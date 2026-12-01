package com.quotafit.app.di

import android.content.Context
import com.quotafit.app.data.local.AppDatabase
import com.quotafit.app.data.local.QuotaFitDatabase
import com.quotafit.app.data.local.dao.DishDao
import com.quotafit.app.data.local.dao.ExerciseDao
import com.quotafit.app.data.local.dao.ExerciseLogDao
import com.quotafit.app.data.local.dao.SetLogDao
import com.quotafit.app.data.local.dao.WorkoutSessionDao
import com.quotafit.app.data.local.dao.MealLogDao
import com.quotafit.app.data.local.dao.ProductDao
import com.quotafit.app.data.local.dao.QuotaDao
import com.quotafit.app.data.local.dao.UserDao
import com.quotafit.app.data.local.dao.WaterLogDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    // Widgets still reach the database through Hilt; share Koin's instance so Room change tracking stays in one place.
    fun provideAppDatabase(): AppDatabase = org.koin.core.context.GlobalContext.get().get()

    @Provides
    @Singleton
    fun provideQuotaDao(database: AppDatabase): QuotaDao {
        return database.quotaDao()
    }

    @Provides
    @Singleton
    fun provideUserDao(database: AppDatabase): UserDao {
        return database.userDao()
    }

    @Provides
    @Singleton
    fun provideProductDao(database: AppDatabase): ProductDao {
        return database.productDao()
    }

    @Provides
    @Singleton
    fun provideMealLogDao(database: AppDatabase): MealLogDao {
        return database.mealLogDao()
    }

    @Provides
    @Singleton
    fun provideWaterLogDao(database: AppDatabase): WaterLogDao {
        return database.waterLogDao()
    }

    @Provides
    @Singleton
    fun provideDishDao(database: AppDatabase): DishDao {
        return database.dishDao()
    }

    @Provides
    @Singleton
    fun provideExerciseDao(database: AppDatabase): ExerciseDao = database.exerciseDao()

    @Provides
    @Singleton
    fun provideWorkoutSessionDao(database: AppDatabase): WorkoutSessionDao = database.workoutSessionDao()

    @Provides
    @Singleton
    fun provideExerciseLogDao(database: AppDatabase): ExerciseLogDao = database.exerciseLogDao()

    @Provides
    @Singleton
    fun provideSetLogDao(database: AppDatabase): SetLogDao = database.setLogDao()
}
