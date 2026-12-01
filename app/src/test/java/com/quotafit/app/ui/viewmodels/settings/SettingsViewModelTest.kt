package com.quotafit.app.ui.viewmodels.settings

import app.cash.turbine.test
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.domain.repository.UserRepository
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.*
import com.quotafit.app.data.local.entity.UserEntity
import com.quotafit.app.utils.InputValues
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import android.app.Application
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@ExperimentalCoroutinesApi
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var userRepository: UserRepository
    private lateinit var prefsRepository: AppPreferencesRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        userRepository = mockk(relaxed = true)
        prefsRepository = mockk(relaxed = true)
        
        viewModel = SettingsViewModel(userRepository, prefsRepository)
    }

    @Test
    fun `initial user should be null`() = runTest {
        viewModel.user.test {
            assertEquals(null, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `settings save corrected birth date before navigation`() = runTest {
        val original = UserEntity(1, "Test", "Male", 0, 180f, 80f, "Medium", "Maintain")
        every { userRepository.getUser() } returns flowOf(original)
        every { prefsRepository.themeFlow } returns flowOf("System")
        every { prefsRepository.languageFlow } returns flowOf("System")
        val vm = SettingsViewModel(userRepository, prefsRepository)
        val captured = slot<UserEntity>()
        coEvery { userRepository.updateUser(capture(captured)) } returns Unit
        var saved = false
        vm.saveProfile("Test", "Male", "180", "80", "Medium", "Maintain", "15.06.1995", "System", "System") { saved = true }
        assertTrue(saved)
        assertEquals("15.06.1995", InputValues.local(captured.captured.birthDateTimestamp).format(InputValues.dateFormat))
        assertEquals(80f, captured.captured.currentWeightKg)
        assertNull(vm.error)
    }

    @Test
    fun `settings reject future birth date without persistence`() = runTest {
        every { userRepository.getUser() } returns flowOf(UserEntity(1, "Test", "Male", 0, 180f, 80f, "Medium", "Maintain"))
        every { prefsRepository.themeFlow } returns flowOf("System")
        every { prefsRepository.languageFlow } returns flowOf("System")
        val vm = SettingsViewModel(userRepository, prefsRepository)
        vm.saveProfile("Test", "Male", "180", "80", "Medium", "Maintain", "01.01.2999", "System", "System") { fail("Invalid date") }
        assertNotNull(vm.error)
        coVerify(exactly = 0) { userRepository.updateUser(any()) }
    }

    @Test
    fun `settings load shared weight goal save edits and clear explicit empty value`() = runTest {
        every { userRepository.getUser() } returns flowOf(UserEntity(1, "Test", "Male", 0, 180f, 80f, "Medium", "Maintain"))
        every { prefsRepository.themeFlow } returns flowOf("System")
        every { prefsRepository.languageFlow } returns flowOf("System")
        every { prefsRepository.weightGoalFlow } returns flowOf(75.0)
        val vm = SettingsViewModel(userRepository, prefsRepository)
        assertEquals(75.0, vm.weightGoal.value!!, 0.001)
        vm.saveProfile("Test", "Male", "180", "80", "Medium", "Maintain", "15.06.1995", "System", "System", "72,5") {}
        coVerify(exactly = 1) { prefsRepository.saveWeightGoal(72.5) }
        vm.saveProfile("Test", "Male", "180", "80", "Medium", "Maintain", "15.06.1995", "System", "System", "") {}
        coVerify(exactly = 1) { prefsRepository.saveWeightGoal(null) }
    }

    @Test
    fun `invalid goal prevents profile save and untouched goal is not overwritten`() = runTest {
        every { userRepository.getUser() } returns flowOf(UserEntity(1, "Test", "Male", 0, 180f, 80f, "Medium", "Maintain"))
        every { prefsRepository.themeFlow } returns flowOf("System")
        every { prefsRepository.languageFlow } returns flowOf("System")
        every { prefsRepository.weightGoalFlow } returns flowOf(75.0)
        val vm = SettingsViewModel(userRepository, prefsRepository)
        vm.saveProfile("Test", "Male", "180", "80", "Medium", "Maintain", "15.06.1995", "System", "System", "0") { fail("Invalid goal") }
        assertNotNull(vm.error)
        coVerify(exactly = 0) { userRepository.updateUser(any()) }
        coVerify(exactly = 0) { prefsRepository.saveWeightGoal(any()) }
        vm.saveProfile("Test", "Male", "180", "80", "Medium", "Maintain", "15.06.1995", "System", "System") {}
        coVerify(exactly = 1) { userRepository.updateUser(any()) }
        coVerify(exactly = 0) { prefsRepository.saveWeightGoal(any()) }
    }
}