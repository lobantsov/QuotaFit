package com.quotafit.app.ui.viewmodels.weight

import com.quotafit.app.data.local.entity.WeightLogEntity
import com.quotafit.app.domain.model.WeightEntry
import com.quotafit.app.domain.model.BodyMeasure
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.data.repository.WeightRepository
import com.quotafit.app.utils.InputValues
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class WeightViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun `editing entry populates form and preserves id and timestamp when saved`() = runTest {
        val repository = mockk<WeightRepository>()
        every { repository.entries() } returns flowOf(emptyList())
        every { repository.profileWeight() } returns flowOf(80.0)
        val entry = WeightLogEntity(8, 81.5, InputValues.timestamp("15.06.2025", "12:30")!!)
        val prefs = mockk<AppPreferencesRepository>()
        every { prefs.weightGoalFlow } returns flowOf(null)
        val vm = WeightViewModel(repository, prefs)
        coEvery { repository.getEntry(entry.id) } returns WeightEntry(entry, mapOf("WAIST" to 90.0))
        vm.edit(entry.id)
        assertEquals("90.0", vm.measurements[BodyMeasure.WAIST])
        assertEquals("15.06.2025", vm.date)
        assertEquals("12:30", vm.time)
        vm.weight = "80,5"
        val gate = CompletableDeferred<Unit>()
        coEvery { repository.save(any(), any(), any(), any()) } coAnswers { gate.await() }
        vm.save()
        assertTrue(vm.editing)
        assertTrue(vm.saving)
        vm.save()
        coVerify(exactly = 1) { repository.save(80.5, entry.timestamp, 8, mapOf("WAIST" to 90.0)) }
        gate.complete(Unit)
        assertFalse(vm.editing)
        assertFalse(vm.saving)
    }

    @Test
    fun `validation and storage failures keep form open`() = runTest {
        val repository = mockk<WeightRepository>()
        every { repository.entries() } returns flowOf(emptyList())
        every { repository.profileWeight() } returns flowOf(80.0)
        val prefs = mockk<AppPreferencesRepository>()
        every { prefs.weightGoalFlow } returns flowOf(null)
        val vm = WeightViewModel(repository, prefs)
        vm.edit()
        vm.weight = "-1"
        vm.save()
        coVerify(exactly = 0) { repository.save(any(), any(), any(), any()) }
        assertTrue(vm.editing)
        assertNotNull(vm.error)
        vm.weight = "80"
        coEvery { repository.save(any(), any(), any(), any()) } throws java.io.IOException("disk")
        vm.save()
        assertTrue(vm.editing)
        assertNotNull(vm.error)
        assertFalse(vm.saving)
    }

    @Test
    fun `clearing measurements removes them and new form does not reuse previous values`() = runTest {
        val repository = mockk<WeightRepository>()
        every { repository.entries() } returns flowOf(emptyList())
        every { repository.profileWeight() } returns flowOf(80.0)
        val prefs = mockk<AppPreferencesRepository>()
        every { prefs.weightGoalFlow } returns flowOf(null)
        val vm = WeightViewModel(repository, prefs)
        val entry = WeightLogEntity(9, 82.0, InputValues.timestamp("15.06.2025", "12:30")!!)
        coEvery { repository.getEntry(9) } returns WeightEntry(entry, mapOf("WAIST" to 91.0, "CHEST" to 110.0))
        coEvery { repository.save(any(), any(), any(), any()) } returns Unit
        vm.edit(9)
        vm.measurements[BodyMeasure.WAIST] = ""
        vm.measurements[BodyMeasure.CHEST] = "109,5"
        vm.save()
        coVerify { repository.save(82.0, entry.timestamp, 9, mapOf("CHEST" to 109.5)) }
        vm.edit()
        assertEquals(0L, vm.editingId)
        assertTrue(vm.measurements.values.all { it.isEmpty() })
        assertEquals("", vm.weight)
    }

    @Test
    fun `invalid optional measurement prevents save and deletion closes only after success`() = runTest {
        val repository = mockk<WeightRepository>()
        every { repository.entries() } returns flowOf(emptyList())
        every { repository.profileWeight() } returns flowOf(80.0)
        val prefs = mockk<AppPreferencesRepository>()
        every { prefs.weightGoalFlow } returns flowOf(null)
        val vm = WeightViewModel(repository, prefs)
        val entry = WeightLogEntity(9, 82.0, InputValues.timestamp("15.06.2025", "12:30")!!)
        coEvery { repository.getEntry(9) } returns WeightEntry(entry)
        vm.edit(9)
        vm.measurements[BodyMeasure.WAIST] = "501"
        vm.save()
        coVerify(exactly = 0) { repository.save(any(), any(), any(), any()) }
        assertNotNull(vm.error)
        coEvery { repository.delete(9) } throws java.io.IOException("disk")
        vm.delete(9)
        assertTrue(vm.editing)
        coEvery { repository.delete(9) } returns Unit
        vm.delete(9)
        assertFalse(vm.editing)
    }
}
