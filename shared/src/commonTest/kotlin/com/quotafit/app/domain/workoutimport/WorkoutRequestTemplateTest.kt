package com.quotafit.app.domain.workoutimport

import com.quotafit.app.domain.model.Muscle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class WorkoutRequestTemplateTest {
    private val names = listOf("Жим штанги лежачи", "Присідання", "Curl \"hammer\"\nline\\2")
    private val text = WorkoutRequestTemplate.build(names)

    @Test
    fun lists_every_catalog_name_as_a_quoted_string() {
        assertTrue("\"Жим штанги лежачи\"" in text)
        assertTrue("\"Присідання\"" in text)
        // Quotes and line breaks in a name cannot break the list or the rules around it.
        assertTrue("\"Curl \\\"hammer\\\" line\\\\2\"" in text)
    }

    @Test
    fun states_the_format_rules() {
        assertTrue(WorkoutImportFormat.ID in text)
        assertTrue("\"version\": ${WorkoutImportFormat.VERSION}" in text)
        listOf("\"exercises\"", "\"sets\"", "\"weight\"", "\"reps\"", "\"warmup\"", "\"oneSided\"",
            "\"weightRight\"", "\"repsRight\"", "\"new\"", "\"group\"", "\"muscle\"", "\"rest\"").forEach {
            assertTrue(it in text, "missing $it")
        }
        Muscle.entries.forEach { assertTrue(it.name in text, "missing ${it.name}") }
        assertTrue("${WorkoutImportLimits.MAX_EXERCISES}" in text)
        assertTrue("${WorkoutImportLimits.MAX_SETS}" in text)
    }

    @Test
    fun the_example_in_the_template_is_read_back() {
        assertTrue(WorkoutRequestTemplate.EXAMPLE in text)
        val workout = assertIs<ImportParseResult.Success>(WorkoutImportParser.parse(WorkoutRequestTemplate.EXAMPLE)).workout
        assertTrue(workout.exercises.isNotEmpty())
        assertTrue(workout.exercises.all { e -> e.sets.isNotEmpty() && e.sets.all { it.weight != null && it.reps != null } })
        assertTrue(workout.exercises.any { it.oneSided })
        assertTrue(workout.exercises.all { it.restSeconds != null })
        assertTrue(workout.exercises.any { e -> e.sets.any { it.restSeconds != null } })
        assertTrue(workout.exercises.any { it.isNew && it.group != null && it.muscle != null })
    }

    @Test
    fun the_whole_template_answered_back_is_read_too() {
        // A reply that repeats the request before the answer still yields the answer's workout.
        val reply = "```json\n${WorkoutRequestTemplate.EXAMPLE}\n```"
        assertIs<ImportParseResult.Success>(WorkoutImportParser.parse(reply))
    }

    @Test
    fun empty_catalog_still_gives_a_usable_template() {
        val empty = WorkoutRequestTemplate.build(emptyList())
        assertTrue(WorkoutImportFormat.ID in empty)
    }

    @Test
    fun catalog_names_are_cleaned_and_deduplicated() {
        val built = WorkoutRequestTemplate.build(listOf("Squat", "squat ", "‮Squat"))
        assertEquals(1, Regex("\"Squat\"", RegexOption.IGNORE_CASE).findAll(built.substringAfter(WorkoutRequestTemplate.EXAMPLE)).count())
    }
}
