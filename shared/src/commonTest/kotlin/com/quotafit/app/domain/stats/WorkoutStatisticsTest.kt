package com.quotafit.app.domain.stats

import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.domain.model.ExerciseCategory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutStatisticsTest {
    private val minute = 60_000L
    private val day = 24 * 60 * minute

    private val legsDay = WorkoutSessionEntity(1, "Legs", startTime = 10 * day, endTime = 10 * day + 50 * minute)
    private val pushDay = WorkoutSessionEntity(2, "Push", startTime = 12 * day, endTime = 12 * day + 40 * minute)
    private val emptyDay = WorkoutSessionEntity(3, "Empty", startTime = 14 * day, endTime = 14 * day + 5 * minute)

    private fun set(session: WorkoutSessionEntity, logId: Long, exerciseId: Long, name: String, category: String,
        number: Int, weight: Double, reps: Int) = WorkoutSetRecord(
        sessionId = session.id, sessionName = session.name, startTime = session.startTime!!,
        exerciseLogId = logId, exerciseId = exerciseId, exerciseName = name, category = category,
        setNumber = number, weight = weight, reps = reps)

    private val records = listOf(
        set(pushDay, 20, 2, "Bench", "CHEST", 1, 60.0, 10),
        set(pushDay, 20, 2, "Bench", "CHEST", 2, 65.0, 8),
        set(pushDay, 21, 1, "Squat", "LEGS", 1, 90.0, 5),
        set(legsDay, 10, 1, "Squat", "LEGS", 1, 80.0, 8),
        set(legsDay, 10, 1, "Squat", "LEGS", 2, 85.0, 6),
        set(legsDay, 11, 3, "Plank", "CORE", 1, 0.0, 60)
    )

    @Test
    fun history_summarises_every_finished_workout_newest_first_even_without_sets() {
        val history = WorkoutStatistics.history(listOf(legsDay, emptyDay, pushDay), records)

        assertEquals(listOf(3L, 2L, 1L), history.map { it.sessionId })
        val legs = history.last()
        assertEquals(50, legs.durationMinutes)
        assertEquals(2, legs.exerciseCount)
        assertEquals(3, legs.setCount)
        assertEquals(80.0 * 8 + 85.0 * 6, legs.volume)
        assertEquals(listOf(ExerciseCategory.LEGS, ExerciseCategory.CORE), legs.categories)
        assertEquals(0, history.first().setCount)
    }

    @Test
    fun session_details_group_sets_by_exercise_in_plan_order() {
        val details = WorkoutStatistics.sessionExercises(1, records)

        assertEquals(listOf("Squat", "Plank"), details.map { it.exerciseName })
        assertEquals(listOf(1, 2), details.first().sets.map { it.setNumber })
    }

    @Test
    fun exercise_stats_track_best_and_last_weight_with_points_oldest_first() {
        val stats = WorkoutStatistics.exercises(records)

        assertEquals(listOf("Bench", "Squat", "Plank"), stats.map { it.name })
        val squat = stats.first { it.exerciseId == 1L }
        assertEquals(2, squat.sessionCount)
        assertEquals(90.0, squat.bestWeight)
        assertEquals(90.0, squat.lastWeight)
        assertEquals(5.0, squat.weightChange)
        assertEquals(listOf(10 * day, 12 * day), squat.points.map { it.date })
        assertEquals(listOf(85.0, 90.0), squat.points.map { it.maxWeight })
        assertEquals(listOf(80.0 * 8 + 85.0 * 6, 450.0), squat.points.map { it.volume })
        assertEquals(listOf(14, 5), squat.points.map { it.reps })
        assertEquals(ExerciseCategory.LEGS, squat.category)
    }

    @Test
    fun single_session_exercise_has_no_weight_change() {
        val bench = WorkoutStatistics.exercises(records).first { it.exerciseId == 2L }
        assertNull(bench.weightChange)
    }

    @Test
    fun muscle_groups_count_sets_workouts_and_volume_busiest_first() {
        val groups = WorkoutStatistics.muscleGroups(records)

        assertEquals(listOf(ExerciseCategory.LEGS, ExerciseCategory.CHEST, ExerciseCategory.CORE), groups.map { it.category })
        val legs = groups.first()
        assertEquals(3, legs.setCount)
        assertEquals(2, legs.sessionCount)
        assertEquals(80.0 * 8 + 85.0 * 6 + 450.0, legs.volume)
        assertEquals(19, legs.reps)
        assertEquals(12 * day, legs.lastDate)
    }

    @Test
    fun period_keeps_only_workouts_started_inside_it() {
        val recent = WorkoutStatistics.since(records, 11 * day)
        assertTrue(recent.all { it.sessionId == 2L })
        assertEquals(records, WorkoutStatistics.since(records, null))
    }

    @Test
    fun period_start_is_counted_back_in_days_from_now() {
        assertEquals(10 * day, StatsPeriod.MONTH.startFrom(40 * day))
        assertEquals(null, StatsPeriod.ALL.startFrom(40 * day))
    }
}
