package com.quotafit.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import java.io.File

/** filesDir/datastore/app_prefs.preferences_pb, the same file the app has always used. */
fun appPreferencesPath(context: Context): String =
    File(context.applicationContext.filesDir, "datastore/$APP_PREFERENCES_FILE").absolutePath

private val stores = mutableMapOf<String, DataStore<Preferences>>()

/** The one settings store for this file in the process (DataStore forbids two on the same file). */
fun appPreferencesStore(context: Context): DataStore<Preferences> = synchronized(stores) {
    val path = appPreferencesPath(context)
    stores.getOrPut(path) { createPreferencesStore(path) }
}
