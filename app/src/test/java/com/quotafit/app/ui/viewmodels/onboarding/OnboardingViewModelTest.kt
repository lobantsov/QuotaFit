package com.quotafit.app.ui.viewmodels.onboarding

import com.quotafit.app.domain.repository.UserRepository
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.*
import org.junit.Assert.*
import com.quotafit.app.data.local.entity.UserEntity
import com.quotafit.app.utils.InputValues
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@ExperimentalCoroutinesApi
class OnboardingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var userRepository: UserRepository
    private lateinit var viewModel: OnboardingViewModel

    @Before
    fun setUp() {
        userRepository = mockk(relaxed = true)
        
        viewModel = OnboardingViewModel(userRepository)
    }

    @Test
    fun `initial states should be defaults`() = runTest {
        assertEquals("", viewModel.name.value)
        assertEquals("Male", viewModel.gender.value)
    }

    @Test
    fun `valid birth date is stored and navigation waits for save`() = runTest {
        val saved = slot<UserEntity>()
        val gate = CompletableDeferred<Unit>()
        coEvery { userRepository.saveUser(capture(saved)) } coAnswers { gate.await() }
        viewModel.name.value = "Test"
        viewModel.birthDate.value = "29.02.2000"
        var finished = false
        viewModel.saveProfile { finished = true }
        assertFalse(finished)
        assertTrue(viewModel.saving)
        assertEquals("29.02.2000", InputValues.local(saved.captured.birthDateTimestamp).format(InputValues.dateFormat))
        gate.complete(Unit)
        assertTrue(finished)
        assertFalse(viewModel.saving)
    }

    @Test
    fun `invalid birth date prevents persistence and reports error`() = runTest {
        viewModel.name.value = "Test"
        viewModel.birthDate.value = "31.02.2000"
        viewModel.saveProfile { fail("Must not navigate") }
        coVerify(exactly = 0) { userRepository.saveUser(any()) }
        assertNotNull(viewModel.error)
    }
}