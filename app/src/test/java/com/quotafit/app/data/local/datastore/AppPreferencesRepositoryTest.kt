package com.quotafit.app.data.local.datastore

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class AppPreferencesRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()
    private lateinit var storeJob: Job
    private lateinit var file: File
    private lateinit var repository: AppPreferencesRepository

    @Before
    fun setUp() {
        file = File(temporaryFolder.root, "settings.preferences_pb")
        openStore()
    }

    private fun openStore() {
        storeJob = SupervisorJob()
        val store = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + storeJob),
            produceFile = { file }
        )
        repository = AppPreferencesRepository(store)
    }

    @After
    fun tearDown() = runBlocking {
        storeJob.cancelAndJoin()
    }

    @Test
    fun `fresh storage supplies application defaults`() = runBlocking {
        assertEquals("System", repository.themeFlow.first())
        assertEquals("System", repository.languageFlow.first())
        assertEquals(listOf(250, 500, 750), repository.waterVolumesFlow.first())
        assertEquals(0, repository.currentWaterIndexFlow.first())
    }

    @Test
    fun `preferences survive closing and reopening storage`() = runBlocking {
        repository.saveTheme("Dark")
        repository.saveLanguage("uk")
        repository.saveWaterVolumes(listOf(150, 350, 600))
        repository.saveCurrentWaterIndex(2)
        storeJob.cancelAndJoin()
        openStore()
        assertEquals("Dark", repository.themeFlow.first())
        assertEquals("uk", repository.languageFlow.first())
        assertEquals(listOf(150, 350, 600), repository.waterVolumesFlow.first())
        assertEquals(2, repository.currentWaterIndexFlow.first())
    }

    @Test
    fun `changing one setting preserves others and empty water list round trips`() = runBlocking {
        repository.saveTheme("Dark")
        repository.saveLanguage("en")
        repository.saveWaterVolumes(emptyList())
        repository.saveLanguage("uk")
        assertEquals("Dark", repository.themeFlow.first())
        assertEquals("uk", repository.languageFlow.first())
        assertEquals(emptyList<Int>(), repository.waterVolumesFlow.first())
        assertEquals(0, repository.currentWaterIndexFlow.first())
    }

    @Test
    fun `nutrition targets persist and reset to automatic`() = runBlocking {
        val targets = com.quotafit.app.domain.model.NutritionTargets(2100, 140.0, 70.0, 230.0)
        assertNull(repository.nutritionTargetsFlow.first())
        repository.saveNutritionTargets(targets)
        storeJob.cancelAndJoin()
        openStore()
        assertEquals(targets, repository.nutritionTargetsFlow.first())
        repository.saveNutritionTargets(null)
        assertNull(repository.nutritionTargetsFlow.first())
        try {
            repository.saveNutritionTargets(targets.copy(calories = -1))
            fail("Invalid targets must be rejected")
        } catch (_: IllegalArgumentException) { }
        assertNull(repository.nutritionTargetsFlow.first())
    }

    @Test
    fun `decimal targets stay exact`() = runBlocking {
        val targets = com.quotafit.app.domain.model.NutritionTargets(2000, 150.0, 66.66666666666667, 200.25)
        repository.saveNutritionTargets(targets)
        storeJob.cancelAndJoin()
        openStore()
        assertEquals(targets, repository.nutritionTargetsFlow.first())
    }

    @Test
    fun `legacy integer targets are read`() = runBlocking {
        repository.replaceAll(mapOf("nutrition_targets" to "2100,140,70,230"))
        assertEquals(com.quotafit.app.domain.model.NutritionTargets(2100, 140.0, 70.0, 230.0),
            repository.nutritionTargetsFlow.first())
    }

    @Test
    fun `weight goal survives reopen can be cleared and rejects invalid values`() = runBlocking {
        assertNull(repository.weightGoalFlow.first())
        repository.saveWeightGoal(95.5)
        storeJob.cancelAndJoin()
        openStore()
        assertEquals(95.5, repository.weightGoalFlow.first()!!, 0.001)
        try { repository.saveWeightGoal(Double.NaN); fail("Invalid goal")
        } catch (_: IllegalArgumentException) { }
        assertEquals(95.5, repository.weightGoalFlow.first()!!, 0.001)
        repository.saveWeightGoal(null)
        assertNull(repository.weightGoalFlow.first())
    }

    @Test
    fun `nutrition targets and preferred meal time persist and clear together`() = runBlocking {
        val targets = com.quotafit.app.domain.model.NutritionTargets(2100, 140.0, 70.0, 230.0)
        repository.saveNutritionSettings(targets, "08:30")
        storeJob.cancelAndJoin()
        openStore()
        assertEquals(targets, repository.nutritionTargetsFlow.first())
        assertEquals("08:30", repository.preferredMealTimeFlow.first())
        try { repository.saveNutritionSettings(targets.copy(calories = 2200), "25:00"); fail("Invalid time")
        } catch (_: IllegalArgumentException) { }
        assertEquals(targets, repository.nutritionTargetsFlow.first())
        repository.saveNutritionSettings(null, null)
        assertNull(repository.nutritionTargetsFlow.first())
        assertNull(repository.preferredMealTimeFlow.first())
    }

    @Test
    fun `snapshot can replace all values`() = runBlocking {
        repository.saveTheme("Dark")
        repository.saveWeightGoal(75.0)
        val saved = repository.snapshot()
        repository.saveTheme("Light")
        repository.saveLanguage("en")
        repository.replaceAll(saved)
        assertEquals("Dark", repository.themeFlow.first())
        assertEquals("System", repository.languageFlow.first())
        assertEquals(75.0, repository.weightGoalFlow.first()!!, 0.0)
    }

    @Test
    fun `water goal defaults to two litres and survives reopening`() = runBlocking {
        assertEquals(2000, repository.waterGoalFlow.first())
        repository.saveWaterGoal(2750)
        storeJob.cancelAndJoin()
        openStore()
        assertEquals(2750, repository.waterGoalFlow.first())
    }

    @Test
    fun `water goal outside allowed range is rejected`() = runBlocking {
        for (value in listOf(0, -500, com.quotafit.app.domain.model.WaterGoal.MAX_ML + 1)) {
            try {
                repository.saveWaterGoal(value)
                fail("$value must be rejected")
            } catch (_: IllegalArgumentException) { }
        }
        assertEquals(2000, repository.waterGoalFlow.first())
    }

    @Test
    fun `water goal is part of the backup snapshot`() = runBlocking {
        repository.saveWaterGoal(3000)
        val saved = repository.snapshot()
        repository.saveWaterGoal(1500)
        repository.replaceAll(saved)
        assertEquals(3000, repository.waterGoalFlow.first())
    }
}
