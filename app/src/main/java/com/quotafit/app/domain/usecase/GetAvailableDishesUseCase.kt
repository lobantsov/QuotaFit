package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.Dish
import com.quotafit.app.domain.repository.DishRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetAvailableDishesUseCase @Inject constructor(
    private val dishRepository: DishRepository
) {
    operator fun invoke(): Flow<List<Dish>> {
        return dishRepository.getAvailableDishes()
    }
}
