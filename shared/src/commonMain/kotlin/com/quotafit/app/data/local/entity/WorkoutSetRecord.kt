package com.quotafit.app.data.local.entity

/** One logged set of a finished workout with its workout and exercise, read for history and statistics. */
data class WorkoutSetRecord(
    val sessionId: Long,
    val sessionName: String,
    val startTime: Long,
    val exerciseLogId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val category: String,
    val setNumber: Int,
    val weight: Double,
    val reps: Int,
    /** Right side of a one-sided set; [weight] and [reps] are then the left side. */
    val weightRight: Double? = null,
    val repsRight: Int? = null,
    /** [com.quotafit.app.domain.model.ExerciseRole] of the exercise by name. */
    val role: String = "MAIN",
    /** The weight is added to the body weight (pull-ups, dips). */
    val isBodyweight: Boolean = false
) {
    val isOneSided: Boolean get() = weightRight != null && repsRight != null
    /** Weight times reps, both sides together for a one-sided set. */
    val volume: Double get() = weight * reps + (weightRight ?: 0.0) * (repsRight ?: 0)
    val totalReps: Int get() = reps + (repsRight ?: 0)
    val maxWeight: Double get() = maxOf(weight, weightRight ?: weight)
}
