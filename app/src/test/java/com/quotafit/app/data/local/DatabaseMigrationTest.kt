package com.quotafit.app.data.local

import androidx.room.Room
import com.quotafit.app.data.local.entity.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import java.util.UUID

class DatabaseMigrationTest : RoomTest() {
    @Test
    fun `version 3 to 8 preserves existing data and seeds current weight`() = runBlocking {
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
                sql.execSQL("DROP TABLE planned_sets") // came in version 14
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
                restoreVersion6WorkoutTables(sql)
                sql.version = 3
            } finally { old.close() }
            val migrated = Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(*DatabaseMigrations.ALL).allowMainThreadQueries().build()
            try {
                assertEquals("Existing", migrated.userDao().getUserOnce()!!.name)
                assertEquals(1, migrated.productDao().getProductCount())
                val preserved = migrated.productDao().getMealLogById(1)!!
                assertEquals(65.0, preserved.customCalories!!, 0.001)
                assertEquals("Rice", preserved.productNameSnapshot)
                assertNull(preserved.sourceDishId)
                assertEquals(82.0, migrated.weightLogDao().latest()!!.weightKg, 0.001)
                assertEquals(AppDatabase.VERSION, migrated.openHelper.writableDatabase.version)
                migrated.openHelper.writableDatabase.query("SELECT valueCm, weightLogId FROM body_measurements WHERE id=1").use {
                    assertTrue(it.moveToFirst())
                    assertEquals(95.0, it.getDouble(0), 0.001)
                    assertTrue(it.isNull(1))
                }
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test
    fun `version 6 to 8 adds planned sets and working weight`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "migration-${UUID.randomUUID()}.db"
        try {
            val old = Room.databaseBuilder(context, AppDatabase::class.java, name).allowMainThreadQueries().build()
            try {
                val sql = old.openHelper.writableDatabase
                restoreVersion6WorkoutTables(sql)
                sql.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (1, 'Squat', 'LEGS', 'BARBELL')")
                sql.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (2, 'Pull-up', 'BACK', 'BODYWEIGHT')")
                sql.execSQL("INSERT INTO workout_sessions (id, name, startTime, endTime, isTemplate) VALUES (1, 'Legs', 10, 20, 0)")
                sql.execSQL("INSERT INTO exercise_logs (id, sessionId, exerciseId) VALUES (1, 1, 1)")
                sql.execSQL("INSERT INTO set_logs (id, exerciseLogId, setNumber, weight, reps, isCompleted) VALUES (1, 1, 1, 60, 10, 1)")
                sql.version = 6
            } finally { old.close() }
            val migrated = Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(DatabaseMigrations.MIGRATION_6_7, DatabaseMigrations.MIGRATION_7_8, DatabaseMigrations.MIGRATION_8_9,
                    DatabaseMigrations.MIGRATION_9_10, DatabaseMigrations.MIGRATION_10_11,
                    DatabaseMigrations.MIGRATION_11_12, DatabaseMigrations.MIGRATION_12_13, DatabaseMigrations.MIGRATION_13_14,
                    DatabaseMigrations.MIGRATION_14_15, DatabaseMigrations.MIGRATION_15_16)
                .allowMainThreadQueries().build()
            try {
                assertEquals(3, migrated.exerciseLogDao().getExerciseLogById(1)!!.plannedSets)
                assertEquals(2, migrated.setLogDao().getNextSetNumber(1))
                assertNull(migrated.exerciseDao().getExerciseById(1)!!.workingWeight)
                migrated.exerciseDao().updateWorkingWeight(1, 80.0)
                assertEquals(80.0, migrated.exerciseDao().getExerciseById(1)!!.workingWeight!!, 0.0)
                // Exercises keep the order they had: by when they were added.
                assertEquals(1, migrated.exerciseLogDao().getExerciseLogById(1)!!.position)
                // Old exercises are two-sided and old sets have no right side.
                assertFalse(migrated.exerciseDao().getExerciseById(1)!!.isUnilateral)
                assertFalse(migrated.exerciseDao().getExerciseById(1)!!.isArchived)
                assertNull(migrated.setLogDao().getSetById(1)!!.weightRight)
                // Old exercises count as main ones; bodyweight equipment marks a bodyweight exercise.
                assertEquals("MAIN", migrated.exerciseDao().getExerciseById(1)!!.role)
                assertFalse(migrated.exerciseDao().getExerciseById(1)!!.isBodyweight)
                assertTrue(migrated.exerciseDao().getExerciseById(2)!!.isBodyweight)
                assertEquals(AppDatabase.VERSION, migrated.openHelper.writableDatabase.version)
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test
    fun `version 12 to 13 guesses muscles`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "m13-${UUID.randomUUID()}.db"
        try {
            val old = Room.databaseBuilder(context, AppDatabase::class.java, name).allowMainThreadQueries().build()
            try {
                val sql = old.openHelper.writableDatabase
                restoreWorkoutTables(sql, 14)
                sql.execSQL("DROP TABLE exercise_muscles")
                sql.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (1, 'Розгинання з канатом донизу (Triceps Rope Pushdown)', 'ARMS', 'CABLE')")
                sql.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (2, 'Жим штанги лежачи (Flat Barbell Bench Press)', 'CHEST', 'BARBELL')")
                sql.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (3, 'Біг', 'CARDIO', 'OTHER')")
                sql.version = 12
            } finally { old.close() }
            val migrated = Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(DatabaseMigrations.MIGRATION_12_13, DatabaseMigrations.MIGRATION_13_14, DatabaseMigrations.MIGRATION_14_15,
                    DatabaseMigrations.MIGRATION_15_16)
                .allowMainThreadQueries().build()
            try {
                val dao = migrated.exerciseDao()
                assertEquals(listOf(ExerciseMuscleEntity(1, "TRICEPS", "PRIMARY")), dao.getMuscles(1))
                assertEquals(listOf("CHEST:PRIMARY", "FRONT_DELTS:SECONDARY", "TRICEPS:SECONDARY"),
                    dao.getMuscles(2).map { "${it.muscle}:${it.involvement}" }.sorted())
                assertTrue(dao.getMuscles(3).isEmpty())
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test
    fun `version 13 to 14 adds planned sets`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "m14-${UUID.randomUUID()}.db"
        try {
            val old = Room.databaseBuilder(context, AppDatabase::class.java, name).allowMainThreadQueries().build()
            try {
                val sql = old.openHelper.writableDatabase
                restoreWorkoutTables(sql, 14)
                sql.execSQL("DROP TABLE planned_sets")
                sql.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (1, 'Squat', 'LEGS', 'BARBELL')")
                sql.execSQL("INSERT INTO workout_sessions (id, name, isTemplate) VALUES (5, 'Legs', 0)")
                sql.execSQL("INSERT INTO exercise_logs (id, sessionId, exerciseId, plannedSets) VALUES (9, 5, 1, 3)")
                sql.version = 13
            } finally { old.close() }
            val migrated = Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(DatabaseMigrations.MIGRATION_13_14, DatabaseMigrations.MIGRATION_14_15, DatabaseMigrations.MIGRATION_15_16)
                .allowMainThreadQueries().build()
            try {
                val sql = migrated.openHelper.writableDatabase
                sql.execSQL("INSERT INTO planned_sets (exerciseLogId, setNumber, weight, reps) VALUES (9, 1, 60.0, 8)")
                val item = migrated.exerciseLogDao().getSessionExercises(5).first().single()
                assertEquals(3, item.log.plannedSets)
                assertEquals(60.0, item.plan.single().weight, 0.0)
                assertFalse(item.plan.single().isWarmup)
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test
    fun `version 14 to 15 adds rest between sets`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "m15-${UUID.randomUUID()}.db"
        try {
            val old = Room.databaseBuilder(context, AppDatabase::class.java, name).allowMainThreadQueries().build()
            try {
                val sql = old.openHelper.writableDatabase
                restoreWorkoutTables(sql, 14)
                sql.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (1, 'Squat', 'LEGS', 'BARBELL')")
                sql.execSQL("INSERT INTO workout_sessions (id, name, isTemplate) VALUES (5, 'Legs', 0)")
                sql.execSQL("INSERT INTO exercise_logs (id, sessionId, exerciseId, plannedSets) VALUES (9, 5, 1, 3)")
                sql.version = 14
            } finally { old.close() }
            val migrated = Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(DatabaseMigrations.MIGRATION_14_15, DatabaseMigrations.MIGRATION_15_16).allowMainThreadQueries().build()
            try {
                assertNull(migrated.exerciseDao().getExerciseById(1)!!.restSeconds)
                assertNull(migrated.exerciseLogDao().getExerciseLogById(9)!!.restSeconds)
                migrated.exerciseDao().update(migrated.exerciseDao().getExerciseById(1)!!.copy(restSeconds = 90))
                assertEquals(90, migrated.exerciseDao().getExerciseById(1)!!.restSeconds)
                assertEquals(AppDatabase.VERSION, migrated.openHelper.writableDatabase.version)
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test
    fun `version 15 to 16 adds rest after each planned set`() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "m16-${UUID.randomUUID()}.db"
        try {
            val old = Room.databaseBuilder(context, AppDatabase::class.java, name).allowMainThreadQueries().build()
            try {
                val sql = old.openHelper.writableDatabase
                restoreWorkoutTables(sql, 15)
                sql.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (1, 'Squat', 'LEGS', 'BARBELL')")
                sql.execSQL("INSERT INTO workout_sessions (id, name, isTemplate) VALUES (5, 'Legs', 0)")
                sql.execSQL("INSERT INTO exercise_logs (id, sessionId, exerciseId, plannedSets) VALUES (9, 5, 1, 1)")
                sql.execSQL("INSERT INTO planned_sets (exerciseLogId, setNumber, weight, reps) VALUES (9, 1, 60.0, 8)")
                sql.version = 15
            } finally { old.close() }
            val migrated = Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(DatabaseMigrations.MIGRATION_15_16).allowMainThreadQueries().build()
            try {
                val set = migrated.exerciseLogDao().getSessionExercises(5).first().single().plan.single()
                assertNull(set.restSeconds)
                migrated.exerciseLogDao().updatePlannedSet(set.copy(restSeconds = 150))
                assertEquals(150, migrated.exerciseLogDao().getSessionExercises(5).first().single().plan.single().restSeconds)
                assertEquals(AppDatabase.VERSION, migrated.openHelper.writableDatabase.version)
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }

    /**
     * Recreates the empty workout tables exactly as schema [version] had them (from its exported JSON), since
     * this SQLite cannot drop a column.
     */
    private fun restoreWorkoutTables(sql: androidx.sqlite.db.SupportSQLiteDatabase, version: Int) {
        val tables = listOf("planned_sets", "set_logs", "exercise_logs", "exercise_muscles", "exercises")
        tables.forEach { sql.execSQL("DROP TABLE IF EXISTS `$it`") }
        val entities = org.json.JSONObject(java.io.File("schemas/com.quotafit.app.data.local.AppDatabase/$version.json").readText())
            .getJSONObject("database").getJSONArray("entities")
        for (name in tables.reversed()) {
            val entity = (0 until entities.length()).map { entities.getJSONObject(it) }.single { it.getString("tableName") == name }
            sql.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", name))
            entity.optJSONArray("indices")?.let { indices ->
                for (i in 0 until indices.length()) sql.execSQL(indices.getJSONObject(i).getString("createSql").replace("\${TABLE_NAME}", name))
            }
        }
    }

    /** Recreates the workout tables as they were before planned sets and working weight existed. */
    private fun restoreVersion6WorkoutTables(sql: androidx.sqlite.db.SupportSQLiteDatabase) {
        sql.execSQL("DROP TABLE IF EXISTS planned_sets")
        sql.execSQL("DROP TABLE set_logs")
        sql.execSQL("DROP TABLE exercise_logs")
        sql.execSQL("DROP TABLE exercises")
        sql.execSQL("CREATE TABLE exercises (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, category TEXT NOT NULL, equipment TEXT NOT NULL)")
        sql.execSQL("""CREATE TABLE exercise_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            sessionId INTEGER NOT NULL, exerciseId INTEGER NOT NULL,
            FOREIGN KEY(sessionId) REFERENCES workout_sessions(id) ON UPDATE NO ACTION ON DELETE CASCADE,
            FOREIGN KEY(exerciseId) REFERENCES exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT)""")
        sql.execSQL("CREATE INDEX index_exercise_logs_sessionId ON exercise_logs(sessionId)")
        sql.execSQL("CREATE INDEX index_exercise_logs_exerciseId ON exercise_logs(exerciseId)")
        sql.execSQL("""CREATE TABLE set_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            exerciseLogId INTEGER NOT NULL, setNumber INTEGER NOT NULL, weight REAL NOT NULL, reps INTEGER NOT NULL,
            isCompleted INTEGER NOT NULL,
            FOREIGN KEY(exerciseLogId) REFERENCES exercise_logs(id) ON UPDATE NO ACTION ON DELETE CASCADE)""")
        sql.execSQL("CREATE INDEX index_set_logs_exerciseLogId ON set_logs(exerciseLogId)")
    }
}
