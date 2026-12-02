package com.quotafit.app.domain.model

/**
 * How much an exercise speaks for its muscle group in the progress index: a main (compound)
 * exercise counts fully, an accessory (isolation) one half. Stored in `exercises.role` by name.
 */
enum class ExerciseRole(val weight: Double) {
    MAIN(1.0), ACCESSORY(0.5);

    companion object {
        fun from(value: String?) = entries.firstOrNull { it.name == value } ?: MAIN
    }
}
