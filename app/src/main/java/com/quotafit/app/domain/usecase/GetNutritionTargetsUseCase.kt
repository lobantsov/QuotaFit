package com.quotafit.app.domain.usecase

import com.quotafit.app.data.local.datastore.AppPreferencesRepository
import com.quotafit.app.domain.model.NutritionTargets
import com.quotafit.app.domain.repository.UserRepository
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class GetNutritionTargetsUseCase @Inject constructor(
    private val users: UserRepository,
    private val preferences: AppPreferencesRepository
) {
    operator fun invoke() = combine(users.getUser(), preferences.nutritionTargetsFlow) { user, custom ->
        custom ?: NutritionTargets.automatic(user?.let { users.calculateDailyCalories(it) } ?: 2000)
    }
}
