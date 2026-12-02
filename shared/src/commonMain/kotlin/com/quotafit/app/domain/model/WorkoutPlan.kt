package com.quotafit.app.domain.model

/** One exercise of a workout plan with how many sets the person intends to do. */
data class PlannedExercise(val exerciseId: Long, val plannedSets: Int)

object WorkoutLimits {
    const val MIN_SETS = 1
    const val MAX_SETS = 20
    const val DEFAULT_SETS = 3

    fun isValidSetCount(sets: Int) = sets in MIN_SETS..MAX_SETS
}

/** Stored in the exercise's `category` column by name. */
enum class ExerciseCategory {
    LEGS, BACK, CHEST, SHOULDERS, ARMS, CORE, CARDIO, OTHER;

    companion object {
        fun from(value: String) = entries.firstOrNull { it.name == value } ?: OTHER
    }
}

/** Side of a one-sided set. */
enum class Side { LEFT, RIGHT }

/** Stored in the exercise's `equipment` column by name. */
enum class Equipment {
    BARBELL, DUMBBELL, MACHINE, CABLE, BODYWEIGHT, OTHER;

    companion object {
        fun from(value: String) = entries.firstOrNull { it.name == value } ?: OTHER
    }
}

/** A workout saved for later: a reusable template or a one-off planned workout that has not started yet. */
data class SavedWorkout(
    val id: Long,
    val name: String,
    val isTemplate: Boolean,
    val exerciseCount: Int,
    val plannedSets: Int
)
