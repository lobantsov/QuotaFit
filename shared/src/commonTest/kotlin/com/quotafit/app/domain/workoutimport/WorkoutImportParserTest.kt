package com.quotafit.app.domain.workoutimport

import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.model.Muscle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutImportParserTest {
    private fun ok(text: String): ImportParseResult.Success = assertIs(WorkoutImportParser.parse(text))
    private fun error(text: String): ImportError = assertIs<ImportParseResult.Failure>(WorkoutImportParser.parse(text)).error

    private val simple = """
        {"format": "quotafit-workout", "version": 1, "name": "Full body A",
         "exercises": [
           {"name": "Squat", "sets": [{"weight": 40, "reps": 10, "warmup": true}, {"weight": 80.5, "reps": 8}]},
           {"name": "Lunge", "oneSided": true, "new": true, "group": "LEGS", "muscle": "QUADS",
            "sets": [{"weight": 12.5, "reps": 10, "weightRight": 15, "repsRight": 9}, {"weight": 10, "reps": 12}]}
         ]}
    """.trimIndent()

    @Test
    fun reads_a_workout_with_sets() {
        val workout = ok(simple).workout
        assertEquals("Full body A", workout.name)
        val (squat, lunge) = workout.exercises
        assertEquals("Squat", squat.name)
        assertFalse(squat.isNew)
        assertEquals(listOf(ImportedSet(40.0, 10, warmup = true), ImportedSet(80.5, 8)), squat.sets)
        assertTrue(lunge.oneSided)
        assertTrue(lunge.isNew)
        assertEquals(ExerciseCategory.LEGS, lunge.group)
        assertEquals(Muscle.QUADS, lunge.muscle)
        assertEquals(ImportedSet(12.5, 10, 15.0, 9), lunge.sets[0])
        assertEquals(ImportedSet(10.0, 12), lunge.sets[1])
    }

    @Test
    fun reads_rest_in_seconds_or_minutes_and_ignores_a_bad_or_missing_one() {
        fun rest(value: String) = ok("""{"exercises":[{"name":"A","rest":$value,"sets":[{"weight":20,"reps":8}]}]}""")
            .workout.exercises[0].restSeconds
        assertEquals(90, rest("90"))
        assertEquals(90, rest("\"1:30\""))
        assertEquals(120, rest("\"120\""))
        assertEquals(null, rest("-10"))
        assertEquals(null, rest("99999"))
        assertEquals(null, rest("true"))
        assertEquals(null, rest("[1]"))
        assertEquals(null, rest("12.5"))
        assertEquals(null, ok(simple).workout.exercises[0].restSeconds)
    }

    @Test
    fun reads_rest_after_each_set() {
        val sets = ok("""{"exercises":[{"name":"A","rest":90,"sets":[{"weight":20,"reps":8,"rest":120},
            {"weight":20,"reps":8,"rest":"bad"},{"weight":20,"reps":8}]}]}""").workout.exercises[0].sets
        assertEquals(listOf(120, null, null), sets.map { it.restSeconds })
    }

    @Test
    fun ignores_code_fences_and_text_around() {
        val text = "Here is your plan:\n```json\n$simple\n```\nGood luck!"
        assertEquals(2, ok(text).workout.exercises.size)
    }

    @Test
    fun accepts_decimal_comma_in_strings() {
        val set = ok("""{"exercises":[{"name":"A","sets":[{"weight":"22,5","reps":"8"}]}]}""").workout.exercises[0].sets[0]
        assertEquals(ImportedSet(22.5, 8), set)
    }

    @Test
    fun fixes_decimal_comma_in_bare_numbers_and_says_so() {
        val result = ok("""{"exercises":[{"name":"A","sets":[{"weight": 22,5, "reps": 8}]}]}""")
        assertEquals(22.5, result.workout.exercises[0].sets[0].weight)
        assertTrue(result.fixedDecimalComma)
        assertFalse(ok(simple).fixedDecimalComma)
    }

    @Test
    fun keeps_unknown_group_or_foreign_muscle_empty() {
        val exercise = ok("""{"exercises":[{"name":"A","group":"WINGS","muscle":"BICEPS","sets":[{"weight":1,"reps":1}]},
            {"name":"B","group":"legs","muscle":"BICEPS","sets":[{"weight":1,"reps":1}]}]}""").workout.exercises
        assertNull(exercise[0].group)
        assertNull(exercise[0].muscle)
        assertEquals(ExerciseCategory.LEGS, exercise[1].group)
        assertNull(exercise[1].muscle)
    }

    @Test
    fun values_out_of_bounds_become_empty_for_review() {
        val sets = ok("""{"exercises":[{"name":"A","sets":[
            {"weight": -5, "reps": 8}, {"weight": 1e300, "reps": 8}, {"weight": "NaN", "reps": 8},
            {"weight": "Infinity", "reps": 8}, {"weight": 1001, "reps": 8}, {"weight": 20, "reps": 0},
            {"weight": 20, "reps": 1001}, {"weight": 20, "reps": 8.5}, {"weight": 20, "reps": -3},
            {"weight": 1e999, "reps": 8}, {"weight": "12345678901234567890", "reps": 8}, {"reps": 8},
            {"weight": true, "reps": 8}
        ]}]}""").workout.exercises[0].sets
        assertTrue(sets.take(5).all { it.weight == null && it.reps == 8 })
        assertTrue(sets.subList(5, 9).all { it.weight == 20.0 && it.reps == null })
        assertTrue(sets.drop(9).all { it.weight == null })
    }

    @Test
    fun a_bad_right_side_is_marked_not_dropped() {
        val sets = ok("""{"exercises":[{"name":"A","oneSided":true,"sets":[
            {"weight": 10, "reps": 8, "weightRight": -1}, {"weight": 10, "reps": 8, "repsRight": 0.5},
            {"weight": 10, "reps": 8, "weightRight": null}, {"weight": 10, "reps": 8}]}]}""").workout.exercises[0].sets
        assertEquals(listOf(true, true, false, false), sets.map { it.rightInvalid })
    }

    @Test
    fun bounds_are_inclusive() {
        val set = ok("""{"exercises":[{"name":"A","sets":[{"weight": 1000, "reps": 1000}, {"weight": 0, "reps": 1}]}]}""")
            .workout.exercises[0].sets
        assertEquals(ImportedSet(InputBounds.MAX_WEIGHT_KG, InputBounds.MAX_REPS), set[0])
        assertEquals(ImportedSet(0.0, 1), set[1])
    }

    @Test
    fun names_are_cleaned_and_cut() {
        val long = "x".repeat(500)
        val exercises = ok("""{"name":"$long","exercises":[
            {"name":"  Bench\u0000‮ press​\n\t  wide ","sets":[{"weight":1,"reps":1}]}]}""").workout
        assertEquals(InputBounds.MAX_NAME_LENGTH, exercises.name.length)
        assertEquals("Bench press wide", exercises.exercises[0].name)
    }

    @Test
    fun empty_sets_list_is_kept_for_review() {
        assertTrue(ok("""{"exercises":[{"name":"A","sets":[]}]}""").workout.exercises[0].sets.isEmpty())
    }

    @Test
    fun hostile_or_broken_input_is_rejected_with_a_reason() {
        assertEquals(ImportError.EMPTY, error("   "))
        assertEquals(ImportError.TOO_LONG, error("{" + " ".repeat(WorkoutImportLimits.MAX_TEXT) + "}"))
        assertEquals(ImportError.NOT_JSON, error("just some words"))
        assertEquals(ImportError.NOT_JSON, error(simple.dropLast(20)))
        assertEquals(ImportError.TOO_DEEP, error("{" + "\"a\":[".repeat(5000) + "]".repeat(5000) + "}"))
        assertEquals(ImportError.TOO_DEEP, error("[".repeat(100_000 / 2)))
        assertEquals(ImportError.WRONG_FORMAT, error("""{"format":"other","exercises":[]}"""))
        assertEquals(ImportError.WRONG_FORMAT, error("""{"exercises":"none"}"""))
        assertEquals(ImportError.WRONG_FORMAT, error("""{"exercises":[{"sets":[]}]}"""))
        assertEquals(ImportError.UNSUPPORTED_VERSION, error("""{"version":2,"exercises":[]}"""))
        assertEquals(ImportError.NO_EXERCISES, error("""{"exercises":[]}"""))
        val many = (1..WorkoutImportLimits.MAX_EXERCISES + 1).joinToString(",") { """{"name":"E$it","sets":[]}""" }
        assertEquals(ImportError.TOO_MANY_EXERCISES, error("""{"exercises":[$many]}"""))
        val sets = (1..WorkoutImportLimits.MAX_SETS + 1).joinToString(",") { """{"weight":1,"reps":1}""" }
        assertEquals(ImportError.TOO_MANY_SETS, error("""{"exercises":[{"name":"A","sets":[$sets]}]}"""))
    }

    @Test
    fun brackets_inside_strings_do_not_count_as_depth() {
        val name = "[".repeat(50)
        assertEquals(name, ok("""{"exercises":[{"name":"$name","sets":[{"weight":1,"reps":1}]}]}""").workout.exercises[0].name)
    }

    @Test
    fun duplicate_exercises_are_kept_as_written() {
        val workout = ok("""{"exercises":[{"name":"A","sets":[{"weight":1,"reps":1}]},{"name":"A","sets":[{"weight":2,"reps":2}]}]}""")
            .workout
        assertEquals(listOf("A", "A"), workout.exercises.map { it.name })
    }

    @Test
    fun unicode_junk_does_not_crash() {
        val junk = "😀￿\uD800 ðŸ’ª ́́́"
        val result = WorkoutImportParser.parse("""{"exercises":[{"name":"$junk","sets":[{"weight":1,"reps":1}]}]}""")
        assertIs<ImportParseResult.Success>(result)
        assertIs<ImportParseResult.Failure>(WorkoutImportParser.parse("𐀀{\"exercises\":[\uD800"))
    }

    @Test
    fun a_name_cut_at_the_limit_keeps_whole_characters() {
        val name = "a".repeat(InputBounds.MAX_NAME_LENGTH - 1) + "😀"
        val cut = InputBounds.fitName(name)
        assertFalse(cut.last().isHighSurrogate())
    }
}
