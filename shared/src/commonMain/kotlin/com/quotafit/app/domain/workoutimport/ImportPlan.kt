package com.quotafit.app.domain.workoutimport

import com.quotafit.app.domain.model.Equipment
import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.model.MuscleTarget

/** A set to aim for; [weightRight] and [repsRight] are the right side of a one-sided exercise. */
data class PlannedSet(
    val weight: Double,
    val reps: Int,
    val weightRight: Double? = null,
    val repsRight: Int? = null,
    val warmup: Boolean = false,
    /** Rest after this set in seconds; null uses the exercise's rest. */
    val restSeconds: Int? = null
)

/** A catalog exercise to add together with the imported workout. */
data class NewExercise(
    val name: String,
    val category: ExerciseCategory,
    val equipment: Equipment,
    val oneSided: Boolean,
    val role: ExerciseRole,
    val bodyweight: Boolean,
    val muscles: List<MuscleTarget>,
    /** Rest between sets in seconds; null takes the planned exercise's rest. */
    val restSeconds: Int? = null
)

/** An exercise of the plan: a catalog one by [existingId], or [newExercise]. */
data class ImportPlanExercise(
    val existingId: Long? = null,
    val newExercise: NewExercise? = null,
    val sets: List<PlannedSet>,
    /** Rest between sets for this workout, in seconds; null when the plan gives none. */
    val restSeconds: Int? = null
)

/** A reviewed plan, ready to be saved as a new workout. */
data class ImportPlan(val name: String, val exercises: List<ImportPlanExercise>)
