package com.quotafit.app.domain.workoutimport

/** What is wrong with an imported set: a value that cannot be saved, or one that is allowed but unusual. */
enum class SetIssue { INVALID, SUSPICIOUS }

/** Checks shown on the review screen before an imported plan is saved. */
object ImportReview {
    /** Allowed, but more than most people lift or repeat; shown so a typo is noticed. */
    const val SUSPICIOUS_WEIGHT_KG = 300.0
    const val SUSPICIOUS_REPS = 50

    fun issue(set: ImportedSet): SetIssue? {
        if (set.weight == null || set.reps == null || set.rightInvalid) return SetIssue.INVALID
        val heavy = listOfNotNull(set.weight, set.weightRight).any { it > SUSPICIOUS_WEIGHT_KG }
        val many = listOfNotNull(set.reps, set.repsRight).any { it > SUSPICIOUS_REPS }
        return if (heavy || many) SetIssue.SUSPICIOUS else null
    }

    /** The set to save, or null while it has an invalid value. */
    fun plannedSet(set: ImportedSet): PlannedSet? {
        if (issue(set) == SetIssue.INVALID) return null
        return PlannedSet(set.weight!!, set.reps!!, set.weightRight, set.repsRight, set.warmup, set.restSeconds)
    }
}
