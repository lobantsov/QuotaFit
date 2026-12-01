package com.quotafit.app.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

/** Settings file name; on Android it is the file `preferencesDataStore(name = "app_prefs")` used before. */
const val APP_PREFERENCES_FILE = "app_prefs.preferences_pb"

/** Opens the settings store at [path]. Keep one instance per file for the whole process. */
fun createPreferencesStore(path: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { path.toPath() })
