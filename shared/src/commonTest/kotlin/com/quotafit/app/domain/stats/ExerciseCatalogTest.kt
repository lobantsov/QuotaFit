package com.quotafit.app.domain.stats

import com.quotafit.app.data.local.entity.ExerciseEntity
import com.quotafit.app.domain.model.ExerciseCategory
import kotlin.test.Test
import kotlin.test.assertEquals

class ExerciseCatalogTest {
    private val all = listOf(
        ExerciseEntity(1, "Присідання", "LEGS", "BARBELL"),
        ExerciseEntity(2, "Жим лежачи", "CHEST", "BARBELL"),
        ExerciseEntity(3, "Жим ногами", "LEGS", "MACHINE"),
        ExerciseEntity(4, "Біцепс", "ARMS", "DUMBBELL")
    )

    @Test
    fun exercises_are_grouped_by_muscle_group_in_group_order_then_by_name() {
        val groups = ExerciseCatalog.group(all, query = "", category = null)
        assertEquals(listOf(ExerciseCategory.LEGS, ExerciseCategory.CHEST, ExerciseCategory.ARMS), groups.map { it.first })
        assertEquals(listOf("Жим ногами", "Присідання"), groups.first().second.map { it.name })
    }

    @Test
    fun search_ignores_case_and_works_with_the_group_filter() {
        assertEquals(listOf(2L, 3L), ExerciseCatalog.group(all, "жим", null).flatMap { g -> g.second.map { it.id } }.sorted())
        assertEquals(listOf(3L), ExerciseCatalog.group(all, " ЖИМ ", ExerciseCategory.LEGS).single().second.map { it.id })
        assertEquals(emptyList(), ExerciseCatalog.group(all, "тяга", null))
    }
}