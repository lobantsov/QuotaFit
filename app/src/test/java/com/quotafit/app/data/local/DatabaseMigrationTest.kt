package com.quotafit.app.data.local

import androidx.room.Room
import com.quotafit.app.data.local.entity.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import java.util.UUID

class DatabaseMigrationTest : RoomTest() {
    @Test
    fun `version 3 to 6 preserves existing data and seeds current weight`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "migration-${UUID.randomUUID()}.db"
        try {
            // Restore the historical measurement schema before exercising the complete migration chain.
            val old = Room.databaseBuilder(context, AppDatabase::class.java, name).allowMainThreadQueries().build()
            try {
                old.userDao().insert(UserEntity(1, "Existing", "Male", 123456, 180f, 82f, "Medium", "Maintain"))
                old.productDao().insert(ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0))
                old.mealLogDao().insert(MealLogEntity(timestamp = 100, weightGrams = 50.0, productId = 1))
                val sql = old.openHelper.writableDatabase
                sql.execSQL("DROP TABLE body_measurements")
                sql.execSQL("CREATE TABLE body_measurements (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, measurementType TEXT NOT NULL, valueCm REAL NOT NULL, timestamp INTEGER NOT NULL)")
                sql.execSQL("INSERT INTO body_measurements (id, measurementType, valueCm, timestamp) VALUES (1, 'WAIST', 95, 100)")
                sql.execSQL("DROP TABLE meal_logs")
                sql.execSQL("""CREATE TABLE meal_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    timestamp INTEGER NOT NULL, weightGrams REAL NOT NULL, productId INTEGER, recipeId INTEGER,
                    customCalories REAL, customProteins REAL, customFats REAL, customCarbohydrates REAL,
                    FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(recipeId) REFERENCES recipes(id) ON UPDATE NO ACTION ON DELETE SET NULL)""")
                sql.execSQL("CREATE INDEX index_meal_logs_productId ON meal_logs(productId)")
                sql.execSQL("CREATE INDEX index_meal_logs_recipeId ON meal_logs(recipeId)")
                sql.execSQL("INSERT INTO meal_logs (id,timestamp,weightGrams,productId) VALUES (1,100,50,1)")
                sql.version = 3
            } finally { old.close() }
            val migrated = Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(DatabaseMigrations.MIGRATION_3_4, DatabaseMigrations.MIGRATION_4_5, DatabaseMigrations.MIGRATION_5_6).allowMainThreadQueries().build()
            try {
                assertEquals("Existing", migrated.userDao().getUserOnce()!!.name)
                assertEquals(1, migrated.productDao().getProductCount())
                val preserved = migrated.productDao().getMealLogById(1)!!
                assertEquals(65.0, preserved.customCalories!!, 0.001)
                assertEquals("Rice", preserved.productNameSnapshot)
                assertNull(preserved.sourceDishId)
                assertEquals(82.0, migrated.weightLogDao().latest()!!.weightKg, 0.001)
                assertEquals(6, migrated.openHelper.writableDatabase.version)
                migrated.openHelper.writableDatabase.query("SELECT valueCm, weightLogId FROM body_measurements WHERE id=1").use {
                    assertTrue(it.moveToFirst())
                    assertEquals(95.0, it.getDouble(0), 0.001)
                    assertTrue(it.isNull(1))
                }
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }
}
