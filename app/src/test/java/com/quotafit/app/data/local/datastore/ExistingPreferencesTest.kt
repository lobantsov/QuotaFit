package com.quotafit.app.data.local.datastore

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Settings saved by an installed release (preferencesDataStore(name = "app_prefs")) must still be read. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class ExistingPreferencesTest {
    @Test
    fun sameFileAsBefore() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals(context.preferencesDataStoreFile("app_prefs").absolutePath, appPreferencesPath(context))
    }

    @Test
    fun readsValuesWrittenByTheOldStore() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val job = SupervisorJob()
        val old = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) {
            context.preferencesDataStoreFile("app_prefs")
        }
        old.edit {
            it[stringPreferencesKey("theme_pref")] = "Dark"
            it[stringPreferencesKey("water_goal_ml")] = "2750"
            it[stringPreferencesKey("water_volumes")] = "200,400"
        }
        job.cancelAndJoin()

        val repository = AppPreferencesRepository(appPreferencesStore(context))
        assertEquals("Dark", repository.themeFlow.first())
        assertEquals(2750, repository.waterGoalFlow.first())
        assertEquals(listOf(200, 400), repository.waterVolumesFlow.first())
    }
}
