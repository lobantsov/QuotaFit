package com.quotafit.app.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabaseConstructor
import androidx.room.RoomDatabase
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
import com.quotafit.app.data.local.entity.*

@Database(
    entities = [
        ProductEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        DishEntity::class,
        DishIngredientEntity::class,
        MealLogEntity::class,
        WaterLogEntity::class,
        WeightLogEntity::class,
        BodyMeasurementEntity::class,
        ExerciseEntity::class,
        ExerciseMuscleEntity::class,
        WorkoutSessionEntity::class,
        ExerciseLogEntity::class,
        SetLogEntity::class,
        PlannedSetEntity::class,
        UserEntity::class
    ],
    version = AppDatabase.VERSION,
    exportSchema = true
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    companion object {
        const val VERSION = 14
    }

    abstract fun weightLogDao(): com.quotafit.app.data.local.dao.WeightLogDao
    abstract fun quotaDao(): QuotaDao
    abstract fun userDao(): UserDao
    abstract fun productDao() : ProductDao
    abstract fun mealLogDao() : MealLogDao
    abstract fun waterLogDao() : WaterLogDao
    abstract fun dishDao(): DishDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun exerciseLogDao(): ExerciseLogDao
    abstract fun setLogDao(): SetLogDao
    abstract fun workoutImportDao(): com.quotafit.app.data.local.dao.WorkoutImportDao
}

/** Room generates the actual object for every platform. */
@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
