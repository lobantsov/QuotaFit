package com.quotafit.app.ui.viewmodels.workout

import androidx.annotation.StringRes
import com.quotafit.app.R
import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutException

@StringRes
fun WorkoutError.messageRes(): Int = when (this) {
    WorkoutError.ACTIVE_SESSION_EXISTS -> R.string.workout_error_active_exists
    WorkoutError.SESSION_NOT_ACTIVE -> R.string.workout_error_not_active
    WorkoutError.SESSION_NOT_FOUND, WorkoutError.EXERCISE_NOT_FOUND,
    WorkoutError.EXERCISE_LOG_NOT_FOUND -> R.string.workout_error_not_found
    WorkoutError.INVALID_NAME -> R.string.workout_error_name
    WorkoutError.INVALID_TIME -> R.string.storage_error
    WorkoutError.INVALID_WEIGHT -> R.string.workout_error_weight
    WorkoutError.INVALID_REPS -> R.string.workout_error_reps
    WorkoutError.NO_EXERCISES -> R.string.workout_error_no_exercises
    WorkoutError.INVALID_PLANNED_SETS -> R.string.workout_error_sets
    WorkoutError.DUPLICATE_NAME -> R.string.workout_error_duplicate_exercise
}

/** Message for a failed workout operation: a known rule or a storage problem. */
@StringRes
fun Throwable.workoutMessageRes(): Int = (this as? WorkoutException)?.error?.messageRes() ?: R.string.storage_error

@StringRes
fun ExerciseCategory.labelRes(): Int = when (this) {
    ExerciseCategory.LEGS -> R.string.exercise_category_legs
    ExerciseCategory.BACK -> R.string.exercise_category_back
    ExerciseCategory.CHEST -> R.string.exercise_category_chest
    ExerciseCategory.SHOULDERS -> R.string.exercise_category_shoulders
    ExerciseCategory.ARMS -> R.string.exercise_category_arms
    ExerciseCategory.CORE -> R.string.exercise_category_core
    ExerciseCategory.CARDIO -> R.string.exercise_category_cardio
    ExerciseCategory.OTHER -> R.string.exercise_category_other
}

@StringRes
fun Equipment.labelRes(): Int = when (this) {
    Equipment.BARBELL -> R.string.equipment_barbell
    Equipment.DUMBBELL -> R.string.equipment_dumbbell
    Equipment.MACHINE -> R.string.equipment_machine
    Equipment.CABLE -> R.string.equipment_cable
    Equipment.BODYWEIGHT -> R.string.equipment_bodyweight
    Equipment.OTHER -> R.string.equipment_other
}

/** 70.0 → "70", 72.5 → "72.5"; always with a dot so it parses back the same way. */
fun formatWeight(weight: Double): String =
    if (weight % 1.0 == 0.0) weight.toLong().toString()
    else weight.toBigDecimal().stripTrailingZeros().toPlainString()

/** Accepts both "72,5" and "72.5". */
fun parseWeight(input: String): Double? = input.trim().replace(',', '.').toDoubleOrNull()
