package com.quotafit.app.domain.usecase

import app.cash.turbine.test
import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.data.local.entity.UserEntity
import com.quotafit.app.domain.model.NutritionTargets
import com.quotafit.app.domain.repository.UserRepository
import io.mockk.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class GetNutritionTargetsUseCaseTest {
    @Test
    fun `custom targets survive profile changes and reset restores current automatic calculation`() = runTest {
        val users = mockk<UserRepository>()
        val preferences = mockk<AppPreferencesRepository>()
        val userFlow = MutableStateFlow<UserEntity?>(UserEntity(1, "Test", "Male", 0, 180f, 80f, "Medium", "Maintain"))
        val customFlow = MutableStateFlow<NutritionTargets?>(null)
        every { users.getUser() } returns userFlow
        every { users.calculateDailyCalories(any()) } answers { (firstArg<UserEntity>().currentWeightKg * 25).toInt() }
        every { preferences.nutritionTargetsFlow } returns customFlow
        GetNutritionTargetsUseCase(users, preferences)().test {
            assertEquals(NutritionTargets.automatic(2000), awaitItem())
            val custom = NutritionTargets(2200, 150.0, 70.0, 240.0)
            customFlow.value = custom
            assertEquals(custom, awaitItem())
            userFlow.value = userFlow.value!!.copy(currentWeightKg = 70f)
            assertEquals(custom, awaitItem())
            customFlow.value = null
            assertEquals(NutritionTargets.automatic(1750), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
