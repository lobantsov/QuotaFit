package com.quotafit.app.domain.workoutimport

import com.quotafit.app.data.local.entity.ExerciseEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExerciseMatcherTest {
    private fun exercise(id: Long, name: String) = ExerciseEntity(id, name, "OTHER", "OTHER")
    private val catalog = listOf(
        exercise(1, "Жим штанги лежачи"),
        exercise(2, "Присідання зі штангою"),
        exercise(3, "Тяга верхнього блоку"),
        exercise(4, "Bench press"),
        exercise(5, "Підйом на біцепс")
    )

    @Test
    fun same_name_in_other_case_and_spacing_is_exact() {
        val match = ExerciseMatcher.match("  жим ШТАНГИ   лежачи ", catalog)
        assertEquals(1L, match.exact?.id)
    }

    @Test
    fun punctuation_and_apostrophes_do_not_matter() {
        assertEquals(5L, ExerciseMatcher.match("Підйом на біцепс.", catalog).exact?.id)
        assertEquals(ExerciseMatcher.normalize("підʼйом"), ExerciseMatcher.normalize("під'йом"))
    }

    @Test
    fun word_order_does_not_matter() {
        assertEquals(4L, ExerciseMatcher.match("Press bench", catalog).best?.id)
    }

    @Test
    fun a_typo_gives_a_suggestion_but_no_exact_match() {
        val match = ExerciseMatcher.match("Присідання з штангою", catalog)
        assertNull(match.exact)
        assertEquals(2L, match.suggestions.first().id)
        assertTrue(match.suggestions.size <= ExerciseMatcher.MAX_SUGGESTIONS)
    }

    @Test
    fun an_unrelated_name_has_no_suggestions() {
        val match = ExerciseMatcher.match("Біг на доріжці", catalog)
        assertNull(match.exact)
        assertTrue(match.suggestions.isEmpty())
        assertNull(match.best)
    }

    @Test
    fun a_close_name_is_preselected_but_a_far_one_is_only_suggested() {
        assertEquals(3L, ExerciseMatcher.match("Тяга верхнього блока", catalog).best?.id)
        val loose = ExerciseMatcher.match("Тяга блоку", catalog)
        assertNull(loose.best)
        assertEquals(3L, loose.suggestions.firstOrNull()?.id)
    }

    @Test
    fun empty_name_matches_nothing() {
        val match = ExerciseMatcher.match("", catalog)
        assertNull(match.exact)
        assertTrue(match.suggestions.isEmpty())
    }
}
