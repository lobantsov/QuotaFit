package com.quotafit.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_prefs")

@Singleton
class AppPreferencesRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val THEME_KEY = stringPreferencesKey("theme_pref")
    private val LANG_KEY = stringPreferencesKey("lang_pref")
    private val WATER_VOLUMES_KEY = stringPreferencesKey("water_volumes")
    private val CURRENT_WATER_INDEX_KEY = stringPreferencesKey("current_water_index")

    val themeFlow: Flow<String> = context.dataStore.data.map { it[THEME_KEY] ?: "System" }
    val languageFlow: Flow<String> = context.dataStore.data.map { it[LANG_KEY] ?: "System" }

    val waterVolumesFlow: Flow<List<Int>> = context.dataStore.data.map { prefs ->
        val csv = prefs[WATER_VOLUMES_KEY] ?: "250,500,750"
        csv.split(",").mapNotNull { it.toIntOrNull() }
    }

    val currentWaterIndexFlow: Flow<Int> = context.dataStore.data.map { it[CURRENT_WATER_INDEX_KEY]?.toIntOrNull() ?: 0 }

    suspend fun saveWaterVolumes(volumes: List<Int>) {
        context.dataStore.edit { it[WATER_VOLUMES_KEY] = volumes.joinToString(",") }
    }

    suspend fun saveCurrentWaterIndex(index: Int) {
        context.dataStore.edit { it[CURRENT_WATER_INDEX_KEY] = index.toString() }
    }

    suspend fun saveTheme(theme: String) {
        context.dataStore.edit { it[THEME_KEY] = theme }
    }

    suspend fun saveLanguage(lang: String) {
        context.dataStore.edit { it[LANG_KEY] = lang }
    }
}