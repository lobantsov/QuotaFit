package com.quotafit.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_prefs")

class AppPreferencesRepository internal constructor(
    private val dataStore: DataStore<Preferences>
) : com.quotafit.app.domain.repository.WaterVolumeSettings, com.quotafit.app.domain.repository.NutritionTargetsSettings {
    private val weightGoalKey = stringPreferencesKey("weight_goal")
    val weightGoalFlow: Flow<Double?> = dataStore.data.map { it[weightGoalKey]?.toDoubleOrNull() }
    suspend fun saveWeightGoal(value: Double?) {
        require(value == null || (value.isFinite() && value > 0 && value <= 1000))
        dataStore.edit { if (value == null) it.remove(weightGoalKey) else it[weightGoalKey] = value.toString() }
    }

    private val waterGoalKey = stringPreferencesKey("water_goal_ml")
    val waterGoalFlow: Flow<Int> = dataStore.data.map { prefs ->
        prefs[waterGoalKey]?.toIntOrNull()?.takeIf(com.quotafit.app.domain.model.WaterGoal::isValid)
            ?: com.quotafit.app.domain.model.WaterGoal.DEFAULT_ML
    }
    suspend fun saveWaterGoal(ml: Int) {
        require(com.quotafit.app.domain.model.WaterGoal.isValid(ml))
        dataStore.edit { it[waterGoalKey] = ml.toString() }
    }

    private val mealTimeKey = stringPreferencesKey("preferred_meal_time")
    val preferredMealTimeFlow: Flow<String?> = dataStore.data.map { it[mealTimeKey] }
    suspend fun saveNutritionSettings(targets: com.quotafit.app.domain.model.NutritionTargets?, time: String?) {
        require(targets == null || targets.isValid())
        require(time == null || runCatching { com.quotafit.app.utils.InputValues.timeFormat.parse(time) }.isSuccess)
        dataStore.edit { prefs ->
            if (targets == null) prefs.remove(targetsKey)
            else prefs[targetsKey] = "${targets.calories},${targets.protein},${targets.fats},${targets.carbs}"
            if (time == null) prefs.remove(mealTimeKey) else prefs[mealTimeKey] = time
        }
    }

    private val targetsKey = stringPreferencesKey("nutrition_targets")
    override val nutritionTargetsFlow: Flow<com.quotafit.app.domain.model.NutritionTargets?> = dataStore.data.map { prefs ->
        // Calories are whole; macros are stored with full Double precision (older backups hold integers).
        val parts = prefs[targetsKey]?.split(",")
        val calories = parts?.getOrNull(0)?.trim()?.toIntOrNull()
        val macros = parts?.drop(1)?.mapNotNull { it.trim().toDoubleOrNull() }
        if (parts?.size == 4 && calories != null && macros?.size == 3)
            com.quotafit.app.domain.model.NutritionTargets(calories, macros[0], macros[1], macros[2]).takeIf { it.isValid() }
        else null
    }

    suspend fun saveNutritionTargets(targets: com.quotafit.app.domain.model.NutritionTargets?) {
        require(targets == null || targets.isValid())
        dataStore.edit { prefs ->
            if (targets == null) prefs.remove(targetsKey)
            else prefs[targetsKey] = "${targets.calories},${targets.protein},${targets.fats},${targets.carbs}"
        }
    }

    constructor(context: Context) : this(context.dataStore)

    private val THEME_KEY = stringPreferencesKey("theme_pref")
    private val LANG_KEY = stringPreferencesKey("lang_pref")
    private val WATER_VOLUMES_KEY = stringPreferencesKey("water_volumes")
    private val CURRENT_WATER_INDEX_KEY = stringPreferencesKey("current_water_index")

    val themeFlow: Flow<String> = dataStore.data.map { it[THEME_KEY] ?: "System" }
    val languageFlow: Flow<String> = dataStore.data.map { it[LANG_KEY] ?: "System" }

    override val waterVolumesFlow: Flow<List<Int>> = dataStore.data.map { prefs ->
        val csv = prefs[WATER_VOLUMES_KEY] ?: "250,500,750"
        csv.split(",").mapNotNull { it.toIntOrNull() }
    }

    override val currentWaterIndexFlow: Flow<Int> = dataStore.data.map { it[CURRENT_WATER_INDEX_KEY]?.toIntOrNull() ?: 0 }

    suspend fun saveWaterVolumes(volumes: List<Int>) {
        dataStore.edit { it[WATER_VOLUMES_KEY] = volumes.joinToString(",") }
    }

    suspend fun saveCurrentWaterIndex(index: Int) {
        dataStore.edit { it[CURRENT_WATER_INDEX_KEY] = index.toString() }
    }

    suspend fun saveTheme(theme: String) {
        dataStore.edit { it[THEME_KEY] = theme }
    }

    suspend fun saveLanguage(lang: String) {
        dataStore.edit { it[LANG_KEY] = lang }
    }

    /** Every stored setting as plain text, for including in a backup. */
    suspend fun snapshot(): Map<String, String> = dataStore.data.first().asMap()
        .mapNotNull { (key, value) -> (value as? String)?.let { key.name to it } }.toMap()

    /** Replaces all settings with a previously taken [snapshot]. */
    suspend fun replaceAll(values: Map<String, String>) {
        dataStore.edit { prefs ->
            prefs.clear()
            values.forEach { (key, value) -> prefs[stringPreferencesKey(key)] = value }
        }
    }
}
