package com.quotafit.app.domain.stats

import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.ExerciseCategory

/** Search and grouping of the exercise catalog. Pure functions, no storage. */
object ExerciseCatalog {
    /**
     * Exercises whose name contains [query] (ignoring case and outer spaces), only of [category] when
     * one is given, grouped by muscle group in the groups' order and sorted by name inside a group.
     */
    fun group(
        exercises: List<ExerciseEntity>,
        query: String,
        category: ExerciseCategory?
    ): List<Pair<ExerciseCategory, List<ExerciseEntity>>> {
        val needle = query.trim().lowercase()
        return exercises
            .filter { needle.isEmpty() || it.name.lowercase().contains(needle) }
            .groupBy { ExerciseCategory.from(it.category) }
            .filterKeys { category == null || it == category }
            .toList()
            .sortedBy { it.first.ordinal }
            .map { (group, items) -> group to items.sortedBy { it.name.lowercase() } }
    }
}