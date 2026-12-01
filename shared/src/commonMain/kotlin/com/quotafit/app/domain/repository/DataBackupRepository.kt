package com.quotafit.app.domain.repository

/** A file the user picked, as the platform's location string (a content URI on Android). */
data class FileRef(val location: String)

/** Saves all user data to a file the user picked and loads it back. */
interface DataBackupRepository {
    suspend fun exportTo(target: FileRef)

    /** Replaces all current data. The app must be restarted afterwards. */
    suspend fun importFrom(source: FileRef)
}

/** Starts the app again from its launcher screen in a fresh process. */
interface AppRestarter {
    fun restart()
}
