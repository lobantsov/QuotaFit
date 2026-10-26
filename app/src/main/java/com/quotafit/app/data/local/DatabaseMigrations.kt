package com.quotafit.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {
    // Schema is unchanged. Preserve the current profile weight as the initial history entry.
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""
                INSERT INTO weight_logs (weightKg, timestamp)
                SELECT currentWeightKg, (CAST(strftime('%s', 'now') AS INTEGER) / 60) * 60000
                FROM users WHERE id = 1 AND NOT EXISTS (SELECT 1 FROM weight_logs)
            """.trimIndent())
            db.execSQL("""
                UPDATE users SET currentWeightKg =
                (SELECT weightKg FROM weight_logs ORDER BY timestamp DESC, id DESC LIMIT 1)
                WHERE id = 1 AND EXISTS (SELECT 1 FROM weight_logs)
            """.trimIndent())
        }
    }
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""CREATE TABLE body_measurements_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                measurementType TEXT NOT NULL, valueCm REAL NOT NULL, timestamp INTEGER NOT NULL,
                weightLogId INTEGER,
                FOREIGN KEY(weightLogId) REFERENCES weight_logs(id) ON UPDATE NO ACTION ON DELETE CASCADE
            )""")
            db.execSQL("""INSERT INTO body_measurements_new (id, measurementType, valueCm, timestamp)
                SELECT id, measurementType, valueCm, timestamp FROM body_measurements""")
            db.execSQL("DROP TABLE body_measurements")
            db.execSQL("ALTER TABLE body_measurements_new RENAME TO body_measurements")
            db.execSQL("CREATE UNIQUE INDEX index_body_measurements_weightLogId_measurementType ON body_measurements(weightLogId, measurementType)")
        }
    }
}
