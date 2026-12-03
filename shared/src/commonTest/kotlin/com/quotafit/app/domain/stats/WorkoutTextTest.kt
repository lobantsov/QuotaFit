package com.quotafit.app.domain.stats

import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.domain.model.ExerciseCategory
import kotlin.test.Test
import kotlin.test.assertEquals

class WorkoutTextTest {
    private fun set(logId: Long, exerciseId: Long, name: String, category: String, number: Int, weight: Double, reps: Int) =
        WorkoutSetRecord(7, "Push", 0, logId, exerciseId, name, category, number, weight, reps)

    private fun exercise(logId: Long, name: String, category: ExerciseCategory, vararg sets: WorkoutSetRecord) =
        SessionExercise(logId, logId, name, category, sets.toList())

    private val bench = exercise(1, "Bench", ExerciseCategory.CHEST,
        set(1, 1, "Bench", "CHEST", 1, 60.0, 10), set(1, 1, "Bench", "CHEST", 2, 65.0, 8))
    private val squat = exercise(2, "Squat", ExerciseCategory.LEGS, set(2, 2, "Squat", "LEGS", 1, 90.0, 5))
    private val flyes = exercise(3, "Flyes", ExerciseCategory.CHEST, set(3, 3, "Flyes", "CHEST", 1, 12.5, 12))

    private fun build(title: String?, exercises: List<SessionExercise>) = WorkoutText.build(
        title, exercises,
        blockName = { it.name.lowercase() },
        setLine = { exercise, set -> "${exercise.exerciseName}: ${set.weight} x ${set.reps}" }
    )

    @Test
    fun sets_are_grouped_into_blocks_in_the_order_they_were_done() {
        val text = build(null, listOf(bench, squat, flyes))

        assertEquals(
            """
            chest:
            Bench: 60.0 x 10
            Bench: 65.0 x 8
            Flyes: 12.5 x 12

            legs:
            Squat: 90.0 x 5
            """.trimIndent(),
            text
        )
    }

    @Test
    fun title_goes_first_and_exercises_without_sets_are_skipped() {
        val empty = exercise(4, "Dips", ExerciseCategory.ARMS)
        val text = build("Push, 2 Dec", listOf(empty, squat))

        assertEquals("Push, 2 Dec\n\nlegs:\nSquat: 90.0 x 5", text)
    }

    @Test
    fun workout_without_sets_gives_only_the_title() {
        assertEquals("Push", build("Push", emptyList()))
        assertEquals("", build(null, emptyList()))
    }
}
