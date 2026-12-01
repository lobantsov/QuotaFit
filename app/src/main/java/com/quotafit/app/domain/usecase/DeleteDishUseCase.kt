package com.quotafit.app.domain.usecase

import com.quotafit.app.domain.model.Dish
import com.quotafit.app.domain.repository.DishRepository

class DeleteDishUseCase(
    private val dishRepository: DishRepository
) {
    suspend operator fun invoke(dish: Dish) {
        dishRepository.deleteDish(dish)
    }
}
