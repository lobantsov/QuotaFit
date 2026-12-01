package com.quotafit.app.data.backup

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.quotafit.app.data.local.AppDatabase
import com.quotafit.app.data.local.LegacySchemas
import com.quotafit.app.data.local.QuotaFitDatabase
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.data.local.entity.ProductEntity
import com.quotafit.app.data.local.entity.WeightLogEntity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class DatabaseBackupManagerTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()
    private val context get() = RuntimeEnvironment.getApplication()
    private val name = "backup-${UUID.randomUUID()}.db"
    private lateinit var storeJob: Job
    private lateinit var preferences: AppPreferencesRepository
    private lateinit var database: AppDatabase
    private lateinit var manager: DatabaseBackupManager

    @Before
    fun setUp() {
        storeJob = SupervisorJob()
        preferences = AppPreferencesRepository(PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + storeJob),
            produceFile = { File(temporaryFolder.root, "prefs.preferences_pb") }
        ))
        database = QuotaFitDatabase.build(context, name)
        manager = DatabaseBackupManager(context, database, preferences, name)
    }

    @After
    fun tearDown() = runBlocking {
        database.close()
        storeJob.cancelAndJoin()
        context.deleteDatabase(name)
        Unit
    }

    @Test
    fun `export then restore`() = runBlocking {
        database.productDao().insert(ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0))
        database.weightLogDao().insert(WeightLogEntity(weightKg = 82.5, timestamp = 100))
        preferences.saveTheme("Dark")
        val backup = exportBytes()

        database.productDao().delete(ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0))
        database.productDao().insert(ProductEntity(2, "Oats", 370.0, 13.0, 7.0, 60.0))
        preferences.saveTheme("Light")

        manager.restore(ByteArrayInputStream(backup))
        reopen()
        assertEquals("Rice", database.productDao().getProductById(1)!!.name)
        assertNull(database.productDao().getProductById(2))
        assertEquals(82.5, database.weightLogDao().latest()!!.weightKg, 0.0)
        assertEquals("Dark", preferences.themeFlow.first())
    }

    @Test
    fun `backup keeps precision`() = runBlocking {
        val exact = ProductEntity(1, "Egg", 195.65217391304347, 13.695652173913043, 14.782608695652174, 0.8695652173913044)
        database.productDao().insert(exact)
        preferences.saveNutritionTargets(com.quotafit.app.domain.model.NutritionTargets(2000, 150.0, 66.66666666666667, 200.0))
        val backup = exportBytes()
        database.productDao().delete(exact)
        preferences.saveNutritionTargets(null)
        manager.restore(ByteArrayInputStream(backup))
        reopen()
        assertEquals(exact, database.productDao().getProductById(1))
        assertEquals(66.66666666666667, preferences.nutritionTargetsFlow.first()!!.fats, 0.0)
    }

    @Test
    fun `export writes manifest`() = runBlocking {
        val entries = unzip(exportBytes())
        val manifest = JSONObject(String(entries.getValue(DatabaseBackupManager.MANIFEST_ENTRY)))
        assertEquals(DatabaseBackupManager.FORMAT, manifest.getString("format"))
        assertEquals(AppDatabase.VERSION, manifest.getInt("schemaVersion"))
        assertTrue(entries.containsKey(DatabaseBackupManager.DATABASE_ENTRY))
    }

    @Test
    fun `export adds readable csv`() = runBlocking {
        database.productDao().insert(ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0))
        val entries = unzip(exportBytes())
        val products = String(entries.getValue(CsvTablesExporter.FOLDER + "products.csv"))
        assertTrue(products.contains("Rice,130,2.7,0.3,28"))
        assertTrue(entries.containsKey(CsvTablesExporter.FOLDER + "set_logs.csv"))
    }

    @Test
    fun `restore ignores csv`() = runBlocking {
        database.productDao().insert(ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0))
        val entries = unzip(exportBytes()).toMutableMap()
        entries[CsvTablesExporter.FOLDER + "products.csv"] = "name\nFake".toByteArray()
        entries[CsvTablesExporter.FOLDER + "extra.csv"] = "garbage".toByteArray()
        database.productDao().delete(ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0))
        manager.restore(ByteArrayInputStream(zip(*entries.toList().toTypedArray())))
        reopen()
        assertEquals("Rice", database.productDao().getProductById(1)!!.name)
        assertEquals(1, database.productDao().getProductCount())
    }

    @Test
    fun `rejects foreign file`() = runBlocking {
        database.productDao().insert(ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0))
        assertError(BackupError.NOT_A_BACKUP, "not a zip".toByteArray())
        assertError(BackupError.NOT_A_BACKUP, zip("photo.jpg" to byteArrayOf(1, 2, 3)))
        assertEquals("Rice", database.productDao().getProductById(1)!!.name)
    }

    @Test
    fun `rejects newer schema`() = runBlocking {
        database.productDao().insert(ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0))
        val entries = unzip(exportBytes()).toMutableMap()
        entries[DatabaseBackupManager.MANIFEST_ENTRY] = manifest(AppDatabase.VERSION + 1)
        assertError(BackupError.NEWER_VERSION, zip(*entries.toList().toTypedArray()))
        assertEquals("Rice", database.productDao().getProductById(1)!!.name)
    }

    @Test
    fun `rejects broken database`() = runBlocking {
        assertError(BackupError.CORRUPTED, zip(
            DatabaseBackupManager.MANIFEST_ENTRY to manifest(AppDatabase.VERSION),
            DatabaseBackupManager.DATABASE_ENTRY to ByteArray(4096) { 7 }))
        database.productDao().insert(ProductEntity(1, "Rice", 130.0, 2.7, 0.3, 28.0))
        assertNotNull(database.productDao().getProductById(1))
    }

    @Test
    fun `older backup is migrated`() = runBlocking {
        val oldName = "old-${UUID.randomUUID()}.db"
        try {
            val old = QuotaFitDatabase.build(context, oldName)
            try {
                val sql = old.openHelper.writableDatabase
                LegacySchemas.downgradeToVersion7(sql)
                sql.execSQL("INSERT INTO exercises (id, name, category, equipment) VALUES (1, 'Bench', 'CHEST', 'BARBELL')")
            } finally { old.close() }
            val bytes = context.getDatabasePath(oldName).readBytes()
            manager.restore(ByteArrayInputStream(zip(
                DatabaseBackupManager.MANIFEST_ENTRY to manifest(7),
                DatabaseBackupManager.DATABASE_ENTRY to bytes)))
            reopen()
            val exercise = database.exerciseDao().getExerciseById(1)!!
            assertEquals("Bench", exercise.name)
            assertNull(exercise.workingWeight)
            assertEquals(AppDatabase.VERSION, database.openHelper.writableDatabase.version)
        } finally { context.deleteDatabase(oldName) }
    }

    private suspend fun exportBytes(): ByteArray =
        ByteArrayOutputStream().also { manager.export(it) }.toByteArray()

    private fun reopen() {
        database = QuotaFitDatabase.build(context, name)
    }

    private suspend fun assertError(expected: BackupError, bytes: ByteArray) {
        try {
            manager.restore(ByteArrayInputStream(bytes))
            fail("Expected $expected")
        } catch (e: BackupException) {
            assertEquals(expected, e.error)
        }
    }

    private fun manifest(schema: Int) = JSONObject()
        .put("format", DatabaseBackupManager.FORMAT)
        .put("formatVersion", 1)
        .put("schemaVersion", schema)
        .toString().toByteArray()

    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray =
        ByteArrayOutputStream().also { bytes ->
            ZipOutputStream(bytes).use { zip ->
                entries.forEach { (entry, data) -> zip.putNextEntry(ZipEntry(entry)); zip.write(data); zip.closeEntry() }
            }
        }.toByteArray()

    private fun unzip(bytes: ByteArray): Map<String, ByteArray> = buildMap {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) { val entry = zip.nextEntry ?: break; put(entry.name, zip.readBytes()) }
        }
    }
}
