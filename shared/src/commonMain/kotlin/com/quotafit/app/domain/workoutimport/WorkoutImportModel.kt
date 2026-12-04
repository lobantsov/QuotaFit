package com.quotafit.app.domain.workoutimport

import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.WorkoutLimits

/** The text format a workout plan is imported from: one JSON object. */
object WorkoutImportFormat {
    const val ID = "quotafit-workout"
    const val VERSION = 1
}

/** Limits that keep a pasted text cheap to read; anything above them is refused before or while parsing. */
object WorkoutImportLimits {
    const val MAX_TEXT = 100_000
    /** The format itself nests 5 levels deep (workout, exercises, exercise, sets, set). */
    const val MAX_DEPTH = 8
    const val MAX_EXERCISES = 30
    const val MAX_SETS = WorkoutLimits.MAX_SETS
    /** Longer number texts are not weights or reps anyone means. */
    const val MAX_NUMBER_TEXT = 16
}

/**
 * One planned set as read from the text. A null weight or reps means the value was missing or out of
 * bounds and must be fixed before saving; [weightRight] and [repsRight] are the right side of a one-sided set,
 * and [rightInvalid] tells that a right-side value was written but is not valid.
 */
data class ImportedSet(
    val weight: Double?,
    val reps: Int?,
    val weightRight: Double? = null,
    val repsRight: Int? = null,
    val warmup: Boolean = false,
    val rightInvalid: Boolean = false,
    /** Rest after this set in seconds; null when missing or not a valid time. */
    val restSeconds: Int? = null
)

/** An exercise as read from the text; [group] and [muscle] are only hints for an exercise marked [isNew]. */
data class ImportedExercise(
    val name: String,
    val sets: List<ImportedSet>,
    val oneSided: Boolean = false,
    val isNew: Boolean = false,
    val group: ExerciseCategory? = null,
    val muscle: Muscle? = null,
    /** Rest between sets in seconds; null when missing or not a valid time. */
    val restSeconds: Int? = null
)

data class ImportedWorkout(val name: String, val exercises: List<ImportedExercise>)

sealed interface ImportParseResult {
    /** [fixedDecimalComma] tells that numbers like `22,5` were read as `22.5`. */
    data class Success(val workout: ImportedWorkout, val fixedDecimalComma: Boolean = false) : ImportParseResult
    data class Failure(val error: ImportError) : ImportParseResult
}

enum class ImportError {
    EMPTY, TOO_LONG, NOT_JSON, TOO_DEEP, WRONG_FORMAT, UNSUPPORTED_VERSION, NO_EXERCISES, TOO_MANY_EXERCISES, TOO_MANY_SETS
}
