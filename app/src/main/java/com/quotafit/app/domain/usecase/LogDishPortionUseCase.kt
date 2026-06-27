package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.Dish
import com.quotafit.app.domain.repository.DishRepository
import javax.inject.Inject

class LogDishPortionUseCase @Inject constructor(
    private val dishRepository: DishRepository
) {
    suspend operator fun invoke(dish: Dish, portionWeight: Double, timestamp: Long): Boolean {
        return dishRepository.logDishPortion(dish, portionWeight, timestamp)
    }
}
