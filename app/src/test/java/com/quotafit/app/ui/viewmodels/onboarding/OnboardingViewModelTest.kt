package com.quotafit.app.ui.viewmodels.onboarding

import com.quotafit.app.domain.repository.UserRepository
import com.quotafit.app.utils.MainDispatcherRule
import io.mockk.mockk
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
}