package com.quotafit.app.data.local

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class DatabaseFactoryTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun `migrations form a full chain`() {
        val steps = DatabaseMigrations.ALL.map { it.startVersion to it.endVersion }
        val expected = (DatabaseMigrations.MIN_SUPPORTED_VERSION until AppDatabase.VERSION).map { it to it + 1 }
        assertEquals(expected, steps)
    }

    @Test
    fun `unknown version is not wiped`() {
        val name = "old-${UUID.randomUUID()}.db"
        val file = context.getDatabasePath(name).apply { parentFile?.mkdirs() }
        try {
            SQLiteDatabase.openOrCreateDatabase(file, null).use {
                it.execSQL("CREATE TABLE users (id INTEGER PRIMARY KEY, name TEXT)")
                it.execSQL("INSERT INTO users VALUES (1, 'Keep me')")
                it.version = DatabaseMigrations.MIN_SUPPORTED_VERSION - 1
            }
            val db = QuotaFitDatabase.build(context, name)
            try {
                db.openHelper.writableDatabase
                fail("Opening an unsupported version must fail instead of erasing data")
            } catch (_: IllegalStateException) {
            } finally { db.close() }
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { raw ->
                raw.rawQuery("SELECT name FROM users WHERE id = 1", null).use {
                    assertTrue(it.moveToFirst())
                    assertEquals("Keep me", it.getString(0))
                }
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test
    fun `factory migrates version 7`() {
        val name = "v7-${UUID.randomUUID()}.db"
        try {
            val seed = QuotaFitDatabase.build(context, name)
            try {
                val sql = seed.openHelper.writableDatabase
                LegacySchemas.downgradeToVersion7(sql)
                sql.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (1, 'Bench', 'CHEST', 'BARBELL')")
            } finally { seed.close() }
            val migrated = QuotaFitDatabase.build(context, name)
            try {
                assertEquals("Bench", kotlinx.coroutines.runBlocking { migrated.exerciseDao().getExerciseById(1) }!!.name)
                assertEquals(AppDatabase.VERSION, migrated.openHelper.writableDatabase.version)
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }
}
