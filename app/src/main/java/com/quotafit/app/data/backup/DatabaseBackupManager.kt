package com.quotafit.app.data.backup

import android.content.Context
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import com.quotafit.app.BuildConfig
import com.quotafit.app.data.local.AppDatabase
import com.quotafit.app.data.local.DatabaseMigrations
import com.quotafit.app.data.local.QuotaFitDatabase
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Writes the whole local database plus app settings into a single zip archive and restores it.
 *
 * After [restore] succeeds the live database is closed, so the caller must restart the app;
 * on the next start Room opens the restored file normally.
 */
class DatabaseBackupManager internal constructor(
    private val context: Context,
    private val database: AppDatabase,
    private val preferences: AppPreferencesRepository,
    private val databaseName: String
) {
    constructor(
        context: Context,
        database: AppDatabase,
        preferences: AppPreferencesRepository
    ) : this(context, database, preferences, QuotaFitDatabase.NAME)

    suspend fun export(output: OutputStream) = withContext(Dispatchers.IO) {
        val work = newWorkDir()
        try {
            val snapshot = snapshotDatabase(work)
            val settings = JSONObject(preferences.snapshot() as Map<*, *>).toString()
            val zip = ZipOutputStream(output)
            zip.putEntry(MANIFEST_ENTRY, manifest().toByteArray())
            zip.putNextEntry(ZipEntry(DATABASE_ENTRY))
            snapshot.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
            zip.putEntry(PREFERENCES_ENTRY, settings.toByteArray())
            SQLiteDatabase.openDatabase(snapshot.path, null, SQLiteDatabase.OPEN_READONLY, silentErrors).use { db ->
                CsvTablesExporter.export({ db.rawQuery(it, null) }, kotlinx.datetime.TimeZone.currentSystemDefault()) { name, bytes ->
                    zip.putEntry(CsvTablesExporter.FOLDER + name, bytes)
                }
            }
            zip.finish()
            zip.flush()
        } finally {
            work.deleteRecursively()
        }
    }

    suspend fun restore(input: InputStream) = withContext(Dispatchers.IO) {
        val work = newWorkDir()
        val checkName = "$databaseName.restore-check"
        try {
            val entries = unpack(input, work)
            val schemaVersion = readManifest(entries[MANIFEST_ENTRY] ?: throw BackupException(BackupError.NOT_A_BACKUP))
            val databaseFile = entries[DATABASE_ENTRY] ?: throw BackupException(BackupError.NOT_A_BACKUP)
            val settings = entries[PREFERENCES_ENTRY]?.let(::readSettings)
            if (headerVersion(databaseFile) != schemaVersion) throw BackupException(BackupError.CORRUPTED)
            val prepared = prepare(databaseFile, checkName)
            install(prepared)
            settings?.let { preferences.replaceAll(it) }
        } finally {
            work.deleteRecursively()
            context.deleteDatabase(checkName)
        }
    }

    /** Copies the database file while holding the write lock, then folds the WAL into one file. */
    private fun snapshotDatabase(work: File): File {
        val source = context.getDatabasePath(databaseName)
        val copy = File(work, "snapshot.db")
        database.openHelper.writableDatabase
        database.runInTransaction {
            source.copyTo(copy)
            val wal = File(source.path + "-wal")
            if (wal.exists() && wal.length() > 0) wal.copyTo(File(copy.path + "-wal"))
        }
        SQLiteDatabase.openDatabase(copy.path, null, SQLiteDatabase.OPEN_READWRITE, silentErrors).use { db ->
            db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
            if (!isIntact(db)) throw IOException("Database snapshot failed the integrity check")
        }
        SIDECARS.forEach { File(copy.path + it).delete() }
        return copy
    }

    private fun manifest(): String = JSONObject()
        .put("format", FORMAT)
        .put("formatVersion", FORMAT_VERSION)
        .put("schemaVersion", AppDatabase.VERSION)
        .put("createdAt", kotlin.time.Clock.System.now().toEpochMilliseconds())
        .put("appVersionName", BuildConfig.VERSION_NAME)
        .put("appVersionCode", BuildConfig.VERSION_CODE)
        .toString()

    /** Extracts only the known entries, with size caps, so an arbitrary zip cannot fill the disk. */
    private fun unpack(input: InputStream, work: File): Map<String, File> {
        val result = mutableMapOf<String, File>()
        try {
            val zip = ZipInputStream(BufferedInputStream(input))
            while (true) {
                val entry = zip.nextEntry ?: break
                val limit = ENTRY_LIMITS[entry.name]
                if (limit == null || entry.isDirectory) continue
                if (entry.name in result) throw BackupException(BackupError.NOT_A_BACKUP)
                val file = File(work, entry.name)
                file.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val read = zip.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > limit) throw BackupException(BackupError.CORRUPTED)
                        out.write(buffer, 0, read)
                    }
                }
                result[entry.name] = file
            }
        } catch (e: IOException) {
            throw BackupException(BackupError.NOT_A_BACKUP, e)
        } catch (e: IllegalArgumentException) {
            throw BackupException(BackupError.NOT_A_BACKUP, e)
        }
        return result
    }

    private fun readManifest(file: File): Int {
        val json = try { JSONObject(file.readText()) } catch (e: JSONException) {
            throw BackupException(BackupError.NOT_A_BACKUP, e)
        }
        if (json.optString("format") != FORMAT) throw BackupException(BackupError.NOT_A_BACKUP)
        val schemaVersion = json.optInt("schemaVersion", -1)
        if (schemaVersion <= 0) throw BackupException(BackupError.NOT_A_BACKUP)
        if (json.optInt("formatVersion", FORMAT_VERSION) > FORMAT_VERSION || schemaVersion > AppDatabase.VERSION)
            throw BackupException(BackupError.NEWER_VERSION)
        if (schemaVersion < DatabaseMigrations.MIN_SUPPORTED_VERSION) throw BackupException(BackupError.TOO_OLD)
        return schemaVersion
    }

    private fun readSettings(file: File): Map<String, String> = try {
        val json = JSONObject(file.readText())
        json.keys().asSequence().associateWith { json.getString(it) }
    } catch (e: JSONException) {
        throw BackupException(BackupError.CORRUPTED, e)
    }

    /** Reads user_version straight from the SQLite header without letting Android "repair" the file. */
    private fun headerVersion(file: File): Int {
        val header = ByteArray(100)
        val read = file.inputStream().use { it.read(header) }
        if (read < header.size || !header.copyOfRange(0, SQLITE_MAGIC.size).contentEquals(SQLITE_MAGIC))
            throw BackupException(BackupError.CORRUPTED)
        return (60 until 64).fold(0) { acc, i -> (acc shl 8) or (header[i].toInt() and 0xFF) }
    }

    /** Checks integrity, then lets Room upgrade and validate the copy before it replaces anything. */
    private fun prepare(source: File, checkName: String): File {
        context.deleteDatabase(checkName)
        val target = context.getDatabasePath(checkName)
        target.parentFile?.mkdirs()
        source.copyTo(target)
        try {
            SQLiteDatabase.openDatabase(target.path, null, SQLiteDatabase.OPEN_READONLY, silentErrors).use {
                if (!isIntact(it)) throw BackupException(BackupError.CORRUPTED)
            }
            val check = QuotaFitDatabase.build(context, checkName)
            try {
                val sql = check.openHelper.writableDatabase
                val intact = sql.query("PRAGMA integrity_check").use { it.moveToFirst() && it.getString(0) == "ok" }
                val consistent = sql.query("PRAGMA foreign_key_check").use { !it.moveToFirst() }
                if (!intact || !consistent || sql.version != AppDatabase.VERSION)
                    throw BackupException(BackupError.CORRUPTED)
            } finally {
                check.close()
            }
        } catch (e: BackupException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw BackupException(BackupError.CORRUPTED, e)
        }
        if (!target.exists()) throw BackupException(BackupError.CORRUPTED)
        SIDECARS.forEach { File(target.path + it).delete() }
        return target
    }

    /** Swaps the files, keeping the previous database until the new one is in place. */
    private fun install(prepared: File) {
        val target = context.getDatabasePath(databaseName)
        val previous = File(target.path + ".before-restore")
        runCatching {
            database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
        }
        database.close()
        val moved = mutableListOf<Pair<File, File>>()
        fun move(from: File, to: File) {
            to.delete()
            if (from.exists()) {
                if (!from.renameTo(to)) throw IOException("Cannot move ${from.name}")
                moved += from to to
            }
        }
        try {
            move(target, previous)
            SIDECARS.forEach { move(File(target.path + it), File(previous.path + it)) }
            if (!prepared.renameTo(target)) prepared.copyTo(target, overwrite = true)
        } catch (e: Exception) {
            target.delete()
            moved.asReversed().forEach { (original, backup) -> backup.renameTo(original) }
            throw e
        }
        moved.forEach { (_, backup) -> backup.delete() }
    }

    private fun isIntact(db: SQLiteDatabase): Boolean =
        db.rawQuery("PRAGMA integrity_check", null).use { it.moveToFirst() && it.getString(0) == "ok" }

    private fun newWorkDir(): File = File(context.cacheDir, "backup-${UUID.randomUUID()}").apply { mkdirs() }

    private fun ZipOutputStream.putEntry(name: String, bytes: ByteArray) {
        putNextEntry(ZipEntry(name))
        write(bytes)
        closeEntry()
    }

    /** Keeps Android from deleting a file it considers corrupt; corruption is reported instead. */
    private val silentErrors = DatabaseErrorHandler { }

    companion object {
        const val FORMAT = "quotafit-backup"
        const val FORMAT_VERSION = 1
        const val MANIFEST_ENTRY = "manifest.json"
        const val DATABASE_ENTRY = "quotafit.db"
        const val PREFERENCES_ENTRY = "preferences.json"
        private val SIDECARS = listOf("-wal", "-shm", "-journal")
        private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
        private val ENTRY_LIMITS = mapOf(
            MANIFEST_ENTRY to 64L * 1024,
            DATABASE_ENTRY to 512L * 1024 * 1024,
            PREFERENCES_ENTRY to 1024L * 1024
        )
    }
}
