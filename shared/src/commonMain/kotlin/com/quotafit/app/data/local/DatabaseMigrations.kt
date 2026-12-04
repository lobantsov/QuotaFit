package com.quotafit.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.stats.MuscleGuess

/** Written against the SQLiteConnection API so the same steps run with any SQLite driver. */
object DatabaseMigrations {
    // Schema is unchanged. Preserve the current profile weight as the initial history entry.
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("""
                INSERT INTO weight_logs (weightKg, timestamp)
                SELECT currentWeightKg, (CAST(strftime('%s', 'now') AS INTEGER) / 60) * 60000
                FROM users WHERE id = 1 AND NOT EXISTS (SELECT 1 FROM weight_logs)
            """.trimIndent())
            connection.execSQL("""
                UPDATE users SET currentWeightKg =
                (SELECT weightKg FROM weight_logs ORDER BY timestamp DESC, id DESC LIMIT 1)
                WHERE id = 1 AND EXISTS (SELECT 1 FROM weight_logs)
            """.trimIndent())
        }
    }
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("""CREATE TABLE body_measurements_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                measurementType TEXT NOT NULL, valueCm REAL NOT NULL, timestamp INTEGER NOT NULL,
                weightLogId INTEGER,
                FOREIGN KEY(weightLogId) REFERENCES weight_logs(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )""")
            connection.execSQL("""INSERT INTO body_measurements_new (id, measurementType, valueCm, timestamp)
                SELECT id, measurementType, valueCm, timestamp FROM body_measurements""")
            connection.execSQL("DROP TABLE body_measurements")
            connection.execSQL("ALTER TABLE body_measurements_new RENAME TO body_measurements")
            connection.execSQL("CREATE UNIQUE INDEX index_body_measurements_weightLogId_measurementType ON body_measurements(weightLogId, measurementType)")
        }
    }
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("""CREATE TABLE meal_logs_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, timestamp INTEGER NOT NULL, weightGrams REAL NOT NULL,
                productId INTEGER, recipeId INTEGER, customCalories REAL, customProteins REAL, customFats REAL,
                customCarbohydrates REAL, sourceDishId INTEGER, sourceDishGrams REAL, productNameSnapshot TEXT,
                FOREIGN KEY(productId) REFERENCES products(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                FOREIGN KEY(recipeId) REFERENCES recipes(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                FOREIGN KEY(sourceDishId) REFERENCES dishes(id) ON UPDATE NO ACTION ON DELETE SET NULL)""")
            connection.execSQL("""INSERT INTO meal_logs_new
                (id,timestamp,weightGrams,productId,recipeId,customCalories,customProteins,customFats,customCarbohydrates,productNameSnapshot)
                SELECT m.id,m.timestamp,m.weightGrams,m.productId,m.recipeId,
                CASE WHEN p.id IS NULL THEN m.customCalories ELSE p.calories*m.weightGrams/100.0 END,
                CASE WHEN p.id IS NULL THEN m.customProteins ELSE p.proteins*m.weightGrams/100.0 END,
                CASE WHEN p.id IS NULL THEN m.customFats ELSE p.fats*m.weightGrams/100.0 END,
                CASE WHEN p.id IS NULL THEN m.customCarbohydrates ELSE p.carbohydrates*m.weightGrams/100.0 END,p.name
                FROM meal_logs m LEFT JOIN products p ON p.id=m.productId""")
            connection.execSQL("DROP TABLE meal_logs")
            connection.execSQL("ALTER TABLE meal_logs_new RENAME TO meal_logs")
            for (column in listOf("productId", "recipeId", "sourceDishId"))
                connection.execSQL("CREATE INDEX index_meal_logs_$column ON meal_logs($column)")
        }
    }
    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE exercise_logs ADD COLUMN plannedSets INTEGER NOT NULL DEFAULT 3")
        }
    }
    val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE exercises ADD COLUMN workingWeight REAL")
        }
    }

    /** Exercises get an explicit place in their workout; existing ones keep the order they were added in. */
    val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE exercise_logs ADD COLUMN position INTEGER NOT NULL DEFAULT 0")
            connection.execSQL("UPDATE exercise_logs SET position = id")
        }
    }

    /** One-sided exercises: a flag on the exercise and the right side of each set. */
    val MIGRATION_9_10 = object : Migration(9, 10) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE exercises ADD COLUMN isUnilateral INTEGER NOT NULL DEFAULT 0")
            connection.execSQL("ALTER TABLE set_logs ADD COLUMN weightRight REAL")
            connection.execSQL("ALTER TABLE set_logs ADD COLUMN repsRight INTEGER")
        }
    }

    /** Exercises can be hidden from the catalog while workouts that used them keep them. */
    val MIGRATION_10_11 = object : Migration(10, 11) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE exercises ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
        }
    }

    /** Muscle-group progress: role of an exercise in its group and whether body weight is lifted. */
    val MIGRATION_11_12 = object : Migration(11, 12) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE exercises ADD COLUMN role TEXT NOT NULL DEFAULT 'MAIN'")
            connection.execSQL("ALTER TABLE exercises ADD COLUMN isBodyweight INTEGER NOT NULL DEFAULT 0")
            connection.execSQL("UPDATE exercises SET isBodyweight = 1 WHERE equipment = 'BODYWEIGHT'")
        }
    }

    /**
     * The muscles every exercise works. Exercises made before get the muscles their name and group
     * suggest (the person can change them in the catalog); cardio and other exercises get none. Changing
     * [MuscleGuess] later changes what this step writes for databases upgraded after that.
     */
    val MIGRATION_12_13 = object : Migration(12, 13) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("CREATE TABLE IF NOT EXISTS `exercise_muscles` (`exerciseId` INTEGER NOT NULL, " +
                "`muscle` TEXT NOT NULL, `involvement` TEXT NOT NULL, PRIMARY KEY(`exerciseId`, `muscle`), " +
                "FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
            connection.execSQL("CREATE INDEX IF NOT EXISTS `index_exercise_muscles_muscle` ON `exercise_muscles` (`muscle`)")
            val exercises = buildList {
                connection.prepare("SELECT id, name, category FROM exercises").use { row ->
                    while (row.step()) add(Triple(row.getLong(0), row.getText(1), ExerciseCategory.from(row.getText(2))))
                }
            }
            connection.prepare("INSERT OR IGNORE INTO exercise_muscles (exerciseId, muscle, involvement) VALUES (?, ?, ?)").use { insert ->
                for ((id, name, category) in exercises) for (target in MuscleGuess.guess(name, category)) {
                    insert.bindLong(1, id)
                    insert.bindText(2, target.muscle.name)
                    insert.bindText(3, target.involvement.name)
                    insert.step()
                    insert.reset()
                }
            }
        }
    }

    /** Sets planned ahead with weight and reps (imported workout plans). */
    val MIGRATION_13_14 = object : Migration(13, 14) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("CREATE TABLE IF NOT EXISTS `planned_sets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`exerciseLogId` INTEGER NOT NULL, `setNumber` INTEGER NOT NULL, `weight` REAL NOT NULL, `reps` INTEGER NOT NULL, " +
                "`weightRight` REAL, `repsRight` INTEGER, `isWarmup` INTEGER NOT NULL DEFAULT 0, " +
                "FOREIGN KEY(`exerciseLogId`) REFERENCES `exercise_logs`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
            connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_planned_sets_exerciseLogId_setNumber` " +
                "ON `planned_sets` (`exerciseLogId`, `setNumber`)")
        }
    }

    /** Rest between sets: the exercise's own, and one a planned workout may set for its exercise. */
    val MIGRATION_14_15 = object : Migration(14, 15) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE exercises ADD COLUMN restSeconds INTEGER")
            connection.execSQL("ALTER TABLE exercise_logs ADD COLUMN restSeconds INTEGER")
        }
    }

    /** Rest can differ after each planned set. */
    val MIGRATION_15_16 = object : Migration(15, 16) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE planned_sets ADD COLUMN restSeconds INTEGER")
        }
    }

    /** Oldest schema that can still be upgraded in place; older files are rejected, never wiped. */
    const val MIN_SUPPORTED_VERSION = 3

    /** Every upgrade step, in order. A release that bumps the schema must append its step here. */
    val ALL: Array<Migration> = arrayOf(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16)
}
