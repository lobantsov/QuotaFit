package com.quotafit.app.di

import com.quotafit.app.data.repository.UserRepositoryImpl
import com.quotafit.app.data.repository.WaterRepositoryImpl
import com.quotafit.app.data.repository.ProductRepositoryImpl
import com.quotafit.app.data.repository.DishRepositoryImpl
import com.quotafit.app.data.repository.WorkoutRepositoryImpl
import com.quotafit.app.domain.repository.UserRepository
import com.quotafit.app.domain.repository.WaterRepository
import com.quotafit.app.domain.repository.ProductRepository
import com.quotafit.app.domain.repository.DishRepository
import com.quotafit.app.domain.repository.WorkoutRepository
import com.quotafit.app.data.backup.DataBackupRepositoryImpl
import com.quotafit.app.data.backup.ProcessRestarter
import com.quotafit.app.domain.repository.AppRestarter
import com.quotafit.app.domain.repository.DataBackupRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        userRepositoryImpl: UserRepositoryImpl
    ): UserRepository

    @Binds
    @Singleton
    abstract fun bindWaterRepository(
        waterRepositoryImpl: WaterRepositoryImpl
    ): WaterRepository

    @Binds
    @Singleton
    abstract fun bindProductRepository(
        productRepositoryImpl: ProductRepositoryImpl
    ): ProductRepository

    @Binds
    @Singleton
    abstract fun bindDishRepository(
        dishRepositoryImpl: DishRepositoryImpl
    ): DishRepository

    @Binds
    @Singleton
    abstract fun bindWorkoutRepository(
        workoutRepositoryImpl: WorkoutRepositoryImpl
    ): WorkoutRepository

    @Binds
    @Singleton
    abstract fun bindDataBackupRepository(impl: DataBackupRepositoryImpl): DataBackupRepository

    @Binds
    @Singleton
    abstract fun bindAppRestarter(impl: ProcessRestarter): AppRestarter
}
