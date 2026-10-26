package com.quotafit.app.ui.viewmodels.target

import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.domain.model.NutritionTargets
import com.quotafit.app.domain.usecase.GetNutritionTargetsUseCase
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class EditTargetViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test
    fun `loads current values validates input and navigates only after persistence`() = runTest {
        val prefs = mockk<AppPreferencesRepository>()
        val targets = mockk<GetNutritionTargetsUseCase>()
        every { targets() } returns flowOf(NutritionTargets(2000, 150, 60, 220))
        val vm = EditTargetViewModel(prefs, targets)
        assertTrue(vm.ready)
        assertEquals("2000", vm.calories)
        vm.calories = "0"
        vm.save { fail("Invalid targets") }
        coVerify(exactly = 0) { prefs.saveNutritionTargets(any()) }
        assertNotNull(vm.error)
        val gate = CompletableDeferred<Unit>()
        coEvery { prefs.saveNutritionTargets(any()) } coAnswers { gate.await() }
        vm.calories = "2300"
        var navigated = false
        vm.save { navigated = true }
        assertFalse(navigated)
        assertTrue(vm.saving)
        gate.complete(Unit)
        assertTrue(navigated)
        coVerify { prefs.saveNutritionTargets(NutritionTargets(2300, 150, 60, 220)) }
    }

    @Test
    fun `storage failure keeps screen open and permits retry`() = runTest {
        val prefs = mockk<AppPreferencesRepository>()
        val targets = mockk<GetNutritionTargetsUseCase>()
        every { targets() } returns flowOf(NutritionTargets(2000, 150, 60, 220))
        coEvery { prefs.saveNutritionTargets(any()) } throws java.io.IOException("disk")
        val vm = EditTargetViewModel(prefs, targets)
        vm.save { fail("Must not navigate") }
        assertNotNull(vm.error)
        assertFalse(vm.saving)
        coEvery { prefs.saveNutritionTargets(null) } returns Unit
        var reset = false
        vm.reset { reset = true }
        assertTrue(reset)
    }
}
