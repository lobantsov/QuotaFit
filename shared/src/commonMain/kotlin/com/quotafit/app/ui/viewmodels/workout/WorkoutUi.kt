package com.quotafit.app.ui.viewmodels.workout

import org.jetbrains.compose.resources.StringResource

import com.quotafit.shared.resources.*

import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.Side
import com.quotafit.app.domain.model.WorkoutError
import com.quotafit.app.domain.model.WorkoutException

fun WorkoutError.messageRes(): StringResource = when (this) {
    WorkoutError.ACTIVE_SESSION_EXISTS -> Res.string.workout_error_active_exists
    WorkoutError.SESSION_NOT_ACTIVE -> Res.string.workout_error_not_active
    WorkoutError.SESSION_NOT_FOUND, WorkoutError.EXERCISE_NOT_FOUND,
    WorkoutError.EXERCISE_LOG_NOT_FOUND -> Res.string.workout_error_not_found
    WorkoutError.INVALID_NAME -> Res.string.workout_error_name
    WorkoutError.INVALID_TIME -> Res.string.storage_error
    WorkoutError.INVALID_WEIGHT -> Res.string.workout_error_weight
    WorkoutError.INVALID_REPS -> Res.string.workout_error_reps
    WorkoutError.INVALID_REST -> Res.string.workout_error_rest
    WorkoutError.NO_EXERCISES -> Res.string.workout_error_no_exercises
    WorkoutError.INVALID_PLANNED_SETS -> Res.string.workout_error_sets
    WorkoutError.DUPLICATE_NAME -> Res.string.workout_error_duplicate_exercise
    WorkoutError.NO_MUSCLE -> Res.string.workout_error_no_muscle
}

/** Message for a failed workout operation: a known rule or a storage problem. */
fun Throwable.workoutMessageRes(): StringResource = (this as? WorkoutException)?.error?.messageRes() ?: Res.string.storage_error

fun ExerciseCategory.labelRes(): StringResource = when (this) {
    ExerciseCategory.LEGS -> Res.string.exercise_category_legs
    ExerciseCategory.BACK -> Res.string.exercise_category_back
    ExerciseCategory.CHEST -> Res.string.exercise_category_chest
    ExerciseCategory.SHOULDERS -> Res.string.exercise_category_shoulders
    ExerciseCategory.ARMS -> Res.string.exercise_category_arms
    ExerciseCategory.CORE -> Res.string.exercise_category_core
    ExerciseCategory.CARDIO -> Res.string.exercise_category_cardio
    ExerciseCategory.OTHER -> Res.string.exercise_category_other
}

fun Equipment.labelRes(): StringResource = when (this) {
    Equipment.BARBELL -> Res.string.equipment_barbell
    Equipment.DUMBBELL -> Res.string.equipment_dumbbell
    Equipment.MACHINE -> Res.string.equipment_machine
    Equipment.CABLE -> Res.string.equipment_cable
    Equipment.BODYWEIGHT -> Res.string.equipment_bodyweight
    Equipment.OTHER -> Res.string.equipment_other
}

/** 70.0 → "70", 72.5 → "72.5"; always with a dot so it parses back the same way. */
fun formatWeight(weight: Double): String =
    if (weight % 1.0 == 0.0) weight.toLong().toString()
    else weight.toBigDecimal().stripTrailingZeros().toPlainString()

/** Accepts both "72,5" and "72.5". */
fun parseWeight(input: String): Double? = input.trim().replace(',', '.').toDoubleOrNull()

/** Name of one side for the exercise's muscle group: leg for legs, arm for upper body, side otherwise. */
fun sideLabelRes(category: ExerciseCategory, side: Side): StringResource = when (category) {
    ExerciseCategory.LEGS -> if (side == Side.LEFT) Res.string.side_left_leg else Res.string.side_right_leg
    ExerciseCategory.ARMS, ExerciseCategory.SHOULDERS, ExerciseCategory.CHEST, ExerciseCategory.BACK ->
        if (side == Side.LEFT) Res.string.side_left_arm else Res.string.side_right_arm
    else -> if (side == Side.LEFT) Res.string.side_left else Res.string.side_right
}
