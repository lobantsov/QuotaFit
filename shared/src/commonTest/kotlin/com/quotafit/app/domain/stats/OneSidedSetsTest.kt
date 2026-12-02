package com.quotafit.app.domain.stats

import com.quotafit.app.data.local.entity.WorkoutSessionEntity
import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.domain.model.Side
import kotlin.test.Test
import kotlin.test.assertEquals

class OneSidedSetsTest {
    private val day = WorkoutSessionEntity(1, "Legs", startTime = 100, endTime = 200)
    private fun set(number: Int, weight: Double, reps: Int, weightRight: Double? = null, repsRight: Int? = null) =
        WorkoutSetRecord(1, "Legs", 100, 10, 3, "Lunge", "LEGS", number, weight, reps, weightRight, repsRight)

    @Test
    fun one_sided_set_has_a_left_and_a_right_part() {
        assertEquals(listOf(SidePart(Side.LEFT, 20.0, 10), SidePart(Side.RIGHT, 22.5, 9)), set(1, 20.0, 10, 22.5, 9).parts())
        assertEquals(listOf(SidePart(null, 60.0, 8)), set(1, 60.0, 8).parts())
    }

    @Test
    fun both_sides_count_in_volume_reps_and_best_weight() {
        val sets = listOf(set(1, 20.0, 10, 22.5, 9), set(2, 25.0, 8, 24.0, 8))
        assertEquals(20.0 * 10 + 22.5 * 9, sets[0].volume)
        val stats = WorkoutStatistics.exercises(sets).single()
        assertEquals(25.0, stats.bestWeight)
        assertEquals(35, stats.points.single().reps)
        assertEquals(1, WorkoutStatistics.history(listOf(day), sets).single().exerciseCount)
    }
}