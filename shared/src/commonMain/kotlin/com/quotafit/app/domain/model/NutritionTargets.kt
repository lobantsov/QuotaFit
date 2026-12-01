package com.quotafit.app.domain.model

/** Daily goals. Macros are grams kept exact (no rounding); calories are whole kilocalories. */
data class NutritionTargets(val calories: Int, val protein: Double, val fats: Double, val carbs: Double) {
    fun isValid() = calories in 1..100000 && listOf(protein, fats, carbs).all { it.isFinite() && it in 0.0..10000.0 }

    companion object {
        fun automatic(calories: Int) = NutritionTargets(calories,
            calories * 0.30 / 4, calories * 0.30 / 9, calories * 0.40 / 4)
    }
}
