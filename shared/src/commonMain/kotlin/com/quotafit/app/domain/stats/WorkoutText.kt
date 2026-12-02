package com.quotafit.app.domain.stats

import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.domain.model.ExerciseCategory

/**
 * Plain text of a finished workout to copy or share: an optional title, then one block per muscle group
 * ("Block:" and a line per set), blocks in the order they were first trained.
 * Wording comes from the caller, so the lambdas may read localized strings.
 */
object WorkoutText {
    inline fun build(
        title: String?,
        exercises: List<SessionExercise>,
        blockName: (ExerciseCategory) -> String,
        setLine: (exerciseName: String, set: WorkoutSetRecord) -> String
    ): String {
        val parts = mutableListOf<String>()
        if (!title.isNullOrBlank()) parts += title
        val blocks = exercises.filter { it.sets.isNotEmpty() }.groupBy { it.category }
        for ((category, blockExercises) in blocks) {
            val lines = mutableListOf(blockName(category) + ":")
            for (exercise in blockExercises) {
                for (set in exercise.sets) lines += setLine(exercise.exerciseName, set)
            }
            parts += lines.joinToString("\n")
        }
        return parts.joinToString("\n\n")
    }
}
