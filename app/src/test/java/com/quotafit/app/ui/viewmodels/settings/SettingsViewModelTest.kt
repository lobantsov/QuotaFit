package com.quotafit.app.ui.viewmodels.settings

import app.cash.turbine.test
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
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
}