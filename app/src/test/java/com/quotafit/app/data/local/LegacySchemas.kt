package com.quotafit.app.data.local

import androidx.sqlite.db.SupportSQLiteDatabase

/** Rebuilds older table layouts inside a fresh database so upgrade paths can be exercised. */
object LegacySchemas {
    /** Version 7 had no exercises.workingWeight column. */
    fun downgradeToVersion7(sql: SupportSQLiteDatabase) {
        // Planned sets came in version 14.
        sql.execSQL("DROP TABLE IF EXISTS planned_sets")
        sql.execSQL("DROP TABLE set_logs")
        sql.execSQL("DROP TABLE exercise_logs")
        sql.execSQL("DROP TABLE exercises")
        sql.execSQL("CREATE TABLE exercises (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, category TEXT NOT NULL, equipment TEXT NOT NULL)")
        sql.execSQL("""CREATE TABLE exercise_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            sessionId INTEGER NOT NULL, exerciseId INTEGER NOT NULL, plannedSets INTEGER NOT NULL DEFAULT 3,
            FOREIGN KEY(sessionId) REFERENCES workout_sessions(id) ON UPDATE NO ACTION ON DELETE CASCADE,
            FOREIGN KEY(exerciseId) REFERENCES exercises(id) ON UPDATE NO ACTION ON DELETE RESTRICT)""")
        sql.execSQL("CREATE INDEX index_exercise_logs_sessionId ON exercise_logs(sessionId)")
        sql.execSQL("CREATE INDEX index_exercise_logs_exerciseId ON exercise_logs(exerciseId)")
        sql.execSQL("""CREATE TABLE set_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            exerciseLogId INTEGER NOT NULL, setNumber INTEGER NOT NULL, weight REAL NOT NULL, reps INTEGER NOT NULL,
            isCompleted INTEGER NOT NULL,
            FOREIGN KEY(exerciseLogId) REFERENCES exercise_logs(id) ON UPDATE NO ACTION ON DELETE CASCADE)""")
        sql.execSQL("CREATE INDEX index_set_logs_exerciseLogId ON set_logs(exerciseLogId)")
        sql.version = 7
    }
}
