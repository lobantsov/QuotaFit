package com.quotafit.app.ui.viewmodels.water

import com.quotafit.shared.resources.*

import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@ExperimentalCoroutinesApi
class WaterVolumeSelectionTest {
    @get:Rule val main = MainDispatcherRule()

    private lateinit var prefs: AppPreferencesRepository
    private lateinit var vm: AddWaterViewModel

    @Before
    fun setUp() {
        prefs = mockk(relaxed = true)
        every { prefs.waterVolumesFlow } returns flowOf(listOf(250, 500, 750))
        every { prefs.currentWaterIndexFlow } returns flowOf(2)
        vm = AddWaterViewModel(mockk(relaxed = true), prefs)
    }

    @Test
    fun `selected volumes are removed and current one is kept in place`() = runTest {
        vm.volumeSelection.onLongPress(250)
        vm.removeSelectedVolumes(listOf(250, 500, 750), currentIndex = 2)
        coVerify { prefs.saveWaterVolumes(listOf(500, 750)) }
        coVerify { prefs.saveCurrentWaterIndex(1) }
        assertFalse(vm.volumeSelection.active)
        assertNull(vm.error)
    }

    @Test
    fun `removing the current volume points to the first left`() = runTest {
        vm.volumeSelection.onLongPress(750)
        vm.volumeSelection.onTap(500)
        vm.removeSelectedVolumes(listOf(250, 500, 750), currentIndex = 2)
        coVerify { prefs.saveWaterVolumes(listOf(250)) }
        coVerify { prefs.saveCurrentWaterIndex(0) }
    }

    @Test
    fun `at least one volume always stays`() = runTest {
        vm.volumeSelection.onLongPress(250)
        vm.volumeSelection.onTap(500)
        vm.volumeSelection.onTap(750)
        vm.removeSelectedVolumes(listOf(250, 500, 750), currentIndex = 0)
        coVerify(exactly = 0) { prefs.saveWaterVolumes(any()) }
        assertEquals(Res.string.selection_keep_one_volume, vm.error)
    }
}
