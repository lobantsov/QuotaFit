package com.quotafit.app.domain.repository

import android.net.Uri

/** Saves all user data to a file the user picked and loads it back. */
interface DataBackupRepository {
    suspend fun exportTo(target: Uri)

    /** Replaces all current data. The app must be restarted afterwards. */
    suspend fun importFrom(source: Uri)
}

/** Starts the app again from its launcher screen in a fresh process. */
interface AppRestarter {
    fun restart()
}
