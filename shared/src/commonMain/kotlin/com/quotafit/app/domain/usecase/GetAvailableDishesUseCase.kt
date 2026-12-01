package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.Dish
import com.quotafit.app.domain.repository.DishRepository
import kotlinx.coroutines.flow.Flow

class GetAvailableDishesUseCase(
    private val dishRepository: DishRepository
) {
    operator fun invoke(): Flow<List<Dish>> {
        return dishRepository.getAvailableDishes()
    }
}
