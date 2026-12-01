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
        every { targets() } returns flowOf(NutritionTargets(2000, 150.0, 60.0, 220.0))
        every { prefs.preferredMealTimeFlow } returns flowOf(null)
        val vm = EditTargetViewModel(prefs, targets)
        assertTrue(vm.ready)
        assertEquals("2000", vm.calories)
        vm.calories = "0"
        vm.save { fail("Invalid targets") }
        coVerify(exactly = 0) { prefs.saveNutritionSettings(any(), any()) }
        assertNotNull(vm.error)
        val gate = CompletableDeferred<Unit>()
        coEvery { prefs.saveNutritionSettings(any(), any()) } coAnswers { gate.await() }
        vm.calories = "2300"
        var navigated = false
        vm.save { navigated = true }
        assertFalse(navigated)
        assertTrue(vm.saving)
        gate.complete(Unit)
        assertTrue(navigated)
        coVerify { prefs.saveNutritionSettings(NutritionTargets(2300, 150.0, 60.0, 220.0), null) }
    }

    @Test
    fun `storage failure keeps screen open and permits retry`() = runTest {
        val prefs = mockk<AppPreferencesRepository>()
        val targets = mockk<GetNutritionTargetsUseCase>()
        every { targets() } returns flowOf(NutritionTargets(2000, 150.0, 60.0, 220.0))
        coEvery { prefs.saveNutritionSettings(any(), any()) } throws java.io.IOException("disk")
        every { prefs.preferredMealTimeFlow } returns flowOf(null)
        val vm = EditTargetViewModel(prefs, targets)
        vm.save { fail("Must not navigate") }
        assertNotNull(vm.error)
        assertFalse(vm.saving)
        coEvery { prefs.saveNutritionSettings(null, null) } returns Unit
        var reset = false
        vm.reset { reset = true }
        assertTrue(reset)
    }

    @Test
    fun `macro edits recalculate calories while manual calories remain editable`() = runTest {
        val prefs = mockk<AppPreferencesRepository>()
        val targets = mockk<GetNutritionTargetsUseCase>()
        every { targets() } returns flowOf(NutritionTargets(3000, 150.0, 60.0, 220.0))
        coEvery { prefs.saveNutritionSettings(any(), any()) } returns Unit
        val vm = EditTargetViewModel(prefs, targets)
        vm.updateMacro("protein", "100")
        assertEquals("1820", vm.calories)
        vm.step("fats", 1)
        assertEquals("1829", vm.calories)
        vm.updateMacro("carbs", "200")
        assertEquals("1749", vm.calories)
        vm.calories = "1900"
        vm.save {}
        coVerify { prefs.saveNutritionSettings(NutritionTargets(1900, 100.0, 61.0, 200.0), null) }
        vm.calories = "1"
        vm.step("calories", -50)
        assertEquals("1", vm.calories)
        vm.protein = "10000"
        vm.step("protein", 1)
        assertEquals("10000", vm.protein)
    }

    @Test
    fun `decimal goals keep exact values`() = runTest {
        val prefs = mockk<AppPreferencesRepository>()
        val targets = mockk<GetNutritionTargetsUseCase>()
        val exact = 2000 * 0.30 / 9
        every { targets() } returns flowOf(NutritionTargets(2000, 150.0, exact, 200.0))
        coEvery { prefs.saveNutritionSettings(any(), any()) } returns Unit
        val vm = EditTargetViewModel(prefs, targets)
        assertEquals(com.quotafit.app.utils.NutritionFormat.editable(exact, 1), vm.fats)
        vm.save {}
        coVerify { prefs.saveNutritionSettings(NutritionTargets(2000, 150.0, exact, 200.0), null) }
        vm.updateMacro("protein", "55,5")
        assertEquals("1622", vm.calories)
        vm.step("protein", 1)
        assertEquals(com.quotafit.app.utils.NutritionFormat.editable(56.5, 1), vm.protein)
        vm.save {}
        coVerify { prefs.saveNutritionSettings(NutritionTargets(1626, 56.5, exact, 200.0), null) }
    }
}
