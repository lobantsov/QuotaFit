package com.quotafit.app.widget

import com.quotafit.app.utils.decimalSeparator
import com.quotafit.app.domain.model.NutritionTargets
import com.quotafit.app.ui.viewmodels.food.NutritionAmounts
import com.quotafit.app.utils.NutritionFormat
import java.util.Locale

/** One line of the widget: consumed and goal as display text, and the bar fill in 0..1. */
data class WidgetValue(val consumed: String, val goal: String, val progress: Float)

/** Everything the home-screen widget shows for today. */
data class NutritionWidgetModel(
    val calories: WidgetValue,
    val protein: WidgetValue,
    val fat: WidgetValue,
    val carbs: WidgetValue
)

/** Turns today's exact totals and goals into widget text using the shared nutrition formatter. */
object NutritionWidgetMapper {
    fun map(consumed: NutritionAmounts, targets: NutritionTargets, locale: Locale): NutritionWidgetModel {
        fun macro(value: Double, goal: Double) =
            WidgetValue(NutritionFormat.macro(value, locale.decimalSeparator), NutritionFormat.macro(goal, locale.decimalSeparator), progress(value, goal))
        val kcalGoal = targets.calories.toDouble()
        return NutritionWidgetModel(
            calories = WidgetValue(NutritionFormat.kcal(consumed.calories), NutritionFormat.kcal(kcalGoal),
                progress(consumed.calories, kcalGoal)),
            protein = macro(consumed.proteins, targets.protein),
            fat = macro(consumed.fats, targets.fats),
            carbs = macro(consumed.carbohydrates, targets.carbs)
        )
    }

    fun progress(value: Double, goal: Double): Float =
        if (goal > 0 && goal.isFinite() && value.isFinite() && value > 0) (value / goal).coerceIn(0.0, 1.0).toFloat()
        else 0f
}
