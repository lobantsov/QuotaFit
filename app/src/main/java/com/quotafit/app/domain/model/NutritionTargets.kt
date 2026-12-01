package com.quotafit.app.domain.model

data class NutritionTargets(val calories: Int, val protein: Int, val fats: Int, val carbs: Int) {
    fun isValid() = calories in 1..100000 && protein in 0..10000 &&
        fats in 0..10000 && carbs in 0..10000

    companion object {
        fun automatic(calories: Int) = NutritionTargets(calories,
            (calories * 0.30 / 4).toInt(), (calories * 0.30 / 9).toInt(), (calories * 0.40 / 4).toInt())
    }
}
