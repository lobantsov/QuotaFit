package com.quotafit.app.data.local

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

/**
 * A database file written by an installed release (schema 8, created straight from the exported schema,
 * without the current code) must open with the current builder and keep its rows.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class ExistingDatabaseTest {
    private val schema = JSONObject(File("schemas/com.quotafit.app.data.local.AppDatabase/8.json").readText())
        .getJSONObject("database")

    @Test
    fun opensVersion8FileWithItsData() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val name = "existing-${UUID.randomUUID()}.db"
        try {
            val file = context.getDatabasePath(name).apply { parentFile?.mkdirs() }
            SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
                val entities = schema.getJSONArray("entities")
                for (i in 0 until entities.length()) {
                    val entity = entities.getJSONObject(i)
                    db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")))
                    val indices = entity.optJSONArray("indices") ?: continue
                    for (j in 0 until indices.length()) {
                        db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")))
                    }
                }
                val setup = schema.getJSONArray("setupQueries")
                for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
                db.execSQL("INSERT INTO products (id, name, calories, proteins, fats, carbohydrates) VALUES (7, 'Rice', 130, 2.7, 0.3, 28)")
                db.version = 8
            }

            val database = QuotaFitDatabase.build(context, name)
            try {
                assertEquals("Rice", database.productDao().getProductById(7)!!.name)
                assertEquals(1, database.productDao().getProductCount())
            } finally { database.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test
    fun schemaIdentityIsUnchanged() {
        // Schema 9 added exercise_logs.position (MIGRATION_8_9); 8.json stays as the last released file.
        assertEquals(12, AppDatabase.VERSION)
        assertEquals(8, schema.getInt("version"))
        assertEquals("ec571e4fccb52c298c62a217a0f97d6d", schema.getString("identityHash"))
    }
}
