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
    val reps: Int
) {
    val volume: Double get() = weight * reps
}
