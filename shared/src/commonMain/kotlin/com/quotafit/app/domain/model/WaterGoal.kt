package com.quotafit.app.domain.model

/** Daily water goal in millilitres, shared by the dashboard, the water screen and the widget. */
object WaterGoal {
    const val DEFAULT_ML = 2000
    const val MIN_ML = 250
    const val MAX_ML = 10000
    const val STEP_ML = 250

    fun isValid(ml: Int): Boolean = ml in MIN_ML..MAX_ML

    /** Whole millilitres from what the user typed, or null when it is not an allowed goal. */
    fun parse(text: String): Int? = text.trim().toIntOrNull()?.takeIf(::isValid)

    /** The typed goal moved by [steps] glasses of [STEP_ML], kept inside the allowed range. */
    fun stepped(text: String, steps: Int): Int =
        ((text.trim().toIntOrNull() ?: DEFAULT_ML) + steps * STEP_ML).coerceIn(MIN_ML, MAX_ML)
}
