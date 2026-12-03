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
    val warmup: Boolean = false
)

/** A catalog exercise to add together with the imported workout. */
data class NewExercise(
    val name: String,
    val category: ExerciseCategory,
    val equipment: Equipment,
    val oneSided: Boolean,
    val role: ExerciseRole,
    val bodyweight: Boolean,
    val muscles: List<MuscleTarget>
)

/** An exercise of the plan: a catalog one by [existingId], or [newExercise]. */
data class ImportPlanExercise(
    val existingId: Long? = null,
    val newExercise: NewExercise? = null,
    val sets: List<PlannedSet>
)

/** A reviewed plan, ready to be saved as a new workout. */
data class ImportPlan(val name: String, val exercises: List<ImportPlanExercise>)
