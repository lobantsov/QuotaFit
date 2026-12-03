package com.quotafit.app.domain.stats

import com.quotafit.app.data.local.entity.WorkoutSetRecord
import com.quotafit.app.domain.model.ExerciseRole
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.MuscleTarget
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlin.math.exp
import kotlin.math.ln
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MuscleProgressTest {
    /** A Monday, so day offsets of 7 fall into consecutive ISO weeks. */
    private val start = LocalDate(2026, 9, 7)
    private fun day(offset: Int) = start.plus(offset, DateTimeUnit.DAY)
    private fun alpha(days: Int) = 1 - exp(-days / 14.0)
    private fun pct(log: Double) = exp(log) - 1

    private fun set(exercise: Long, offset: Int, weight: Double, reps: Int = 1, role: ExerciseRole = ExerciseRole.MAIN,
        bodyweight: Boolean = false) =
        StrengthSet(exercise, "E$exercise", role, bodyweight, day(offset), weight, reps)

    private fun group(sets: List<StrengthSet>, today: Int, period: ProgressPeriod = ProgressPeriod.YEAR,
        bodyWeights: List<BodyWeight> = emptyList()) = MuscleProgress.group(sets, bodyWeights, day(today), period)

    @Test
    fun e1rm_uses_epley_takes_one_rep_as_is_and_clamps_reps_at_twelve() {
        assertEquals(100.0, MuscleProgress.e1rm(100.0, 1)!!, 1e-9)
        assertEquals(100.0 * (1 + 10 / 30.0), MuscleProgress.e1rm(100.0, 10)!!, 1e-9)
        assertEquals(140.0, MuscleProgress.e1rm(100.0, 20)!!, 1e-9)
        assertEquals(MuscleProgress.e1rm(100.0, 12), MuscleProgress.e1rm(100.0, 15))
        assertNull(MuscleProgress.e1rm(100.0, 0))
        assertNull(MuscleProgress.e1rm(0.0, 10))
    }

    @Test
    fun bodyweight_counts_most_of_the_body_plus_added_weight() {
        assertEquals(95.0, MuscleProgress.effectiveWeight(0.0, isBodyweight = true, bodyWeight = 100.0), 1e-9)
        assertEquals(105.0, MuscleProgress.effectiveWeight(10.0, isBodyweight = true, bodyWeight = 100.0), 1e-9)
        assertEquals(10.0, MuscleProgress.effectiveWeight(10.0, isBodyweight = false, bodyWeight = 100.0), 1e-9)
        assertEquals(0.0, MuscleProgress.effectiveWeight(0.0, isBodyweight = true, bodyWeight = null), 1e-9)
    }

    @Test
    fun body_weight_is_the_latest_entry_on_or_before_the_day() {
        val weights = listOf(BodyWeight(day(10), 90.0), BodyWeight(day(0), 100.0))
        assertEquals(100.0, MuscleProgress.bodyWeightOn(day(5), weights))
        assertEquals(90.0, MuscleProgress.bodyWeightOn(day(10), weights))
        // Before the first entry the earliest known weight is the best guess.
        assertEquals(100.0, MuscleProgress.bodyWeightOn(day(-3), weights))
        assertNull(MuscleProgress.bodyWeightOn(day(1), emptyList()))
    }

    @Test
    fun a_day_counts_its_best_set_and_ignores_sets_without_weight() {
        val days = MuscleProgress.dailyBest(listOf(set(1, 0, 50.0, 10), set(1, 0, 60.0, 9), set(1, 0, 0.0, 12),
            set(1, 3, 0.0, 10)), emptyList())
        assertEquals(1, days.size)
        assertEquals(60.0 * 1.3, days.single().e1rm, 1e-9)
        assertEquals(60.0, days.single().weight)
        assertEquals(9, days.single().reps)
    }

    @Test
    fun pull_ups_use_body_weight_of_that_day() {
        val sets = listOf(set(1, 0, 0.0, 1, bodyweight = true), set(1, 7, 10.0, 1, bodyweight = true))
        val days = MuscleProgress.dailyBest(sets, listOf(BodyWeight(day(0), 100.0)))
        assertEquals(listOf(95.0, 105.0), days.map { it.e1rm })
    }

    @Test
    fun freshness_fades_over_three_weeks() {
        assertEquals(1.0, MuscleProgress.freshness(0), 1e-9)
        assertEquals(0.83, MuscleProgress.freshness(4), 0.005)
        assertEquals(0.91, MuscleProgress.freshness(2), 0.005)
    }

    @Test
    fun reference_back_group_on_27_november_is_plus_22_3_percent() {
        val g = MuscleProgress.groupIndex(listOf(
            Contribution(share = 1.0, freshness = 0.83, offset = 0.0, progress = 0.171), // lat pulldown
            Contribution(share = 1.0, freshness = 0.91, offset = 0.0, progress = 0.183), // seated row
            Contribution(share = 1.0, freshness = 1.0, offset = 0.0, progress = 0.232),  // lever row
            Contribution(share = 0.5, freshness = 1.0, offset = 0.121, progress = 0.104) // pullover, new
        ))
        assertEquals(0.201, g, 0.001) // inputs are rounded to three decimals
        assertEquals(22.3, pct(g) * 100, 0.05)
    }

    @Test
    fun single_exercise_is_smoothed_by_time_aware_average() {
        val result = group(listOf(set(1, 0, 100.0), set(1, 7, 110.0)), today = 7)
        val expected = alpha(7) * ln(1.1)
        assertEquals(2, result.points.size)
        assertEquals(0.0, result.points[0].value, 1e-12)
        assertEquals(pct(expected), result.points[1].value, 1e-9)
        assertEquals(pct(expected), result.change, 1e-9)
    }

    @Test
    fun two_main_exercises_are_averaged() {
        val result = group(listOf(set(1, 0, 100.0), set(1, 7, 110.0), set(2, 0, 100.0), set(2, 7, 120.0)), today = 7)
        val expected = alpha(7) * (ln(1.1) + ln(1.2)) / 2
        assertEquals(pct(expected), result.change, 1e-9)
    }

    @Test
    fun accessory_counts_half() {
        val sets = listOf(set(1, 0, 100.0), set(1, 7, 110.0),
            set(2, 0, 100.0, role = ExerciseRole.ACCESSORY), set(2, 7, 120.0, role = ExerciseRole.ACCESSORY))
        val expected = alpha(7) * (ln(1.1) + 0.5 * ln(1.2)) / 1.5
        assertEquals(pct(expected), group(sets, today = 7).change, 1e-9)
    }

    @Test
    fun a_new_exercise_joins_at_the_group_level_and_adds_only_its_own_growth() {
        val sets = listOf(set(1, 0, 100.0), set(1, 7, 110.0), set(1, 14, 121.0), set(2, 7, 50.0), set(2, 14, 60.0))
        val result = group(sets, today = 14)
        val a7 = alpha(7) * ln(1.1)
        val a14 = a7 + alpha(7) * (ln(1.21) - a7)
        val b14 = alpha(7) * ln(1.2)
        // On the day it appears the group does not move.
        assertEquals(pct(a7), result.points[1].value, 1e-9)
        assertEquals(pct((a14 + a7 + b14) / 2), result.change, 1e-9)
        // Its own line starts at the group level.
        val joined = result.exercises.single { it.exerciseId == 2L }
        assertEquals(pct(a7), joined.points.first().value, 1e-9)
        assertEquals(pct(b14), joined.change, 1e-9)
    }

    @Test
    fun an_exercise_not_done_for_a_while_weighs_less() {
        val sets = listOf(set(1, 0, 100.0), set(1, 7, 110.0), set(2, 0, 100.0), set(2, 14, 100.0))
        val f = exp(-7 / 21.0)
        assertEquals(pct(f * alpha(7) * ln(1.1) / (f + 1)), group(sets, today = 14).change, 1e-9)
    }

    @Test
    fun an_exercise_not_done_for_over_six_weeks_drops_out() {
        val sets = listOf(set(1, 0, 100.0), set(1, 7, 110.0), set(2, 0, 100.0), set(2, 7, 100.0), set(2, 50, 110.0))
        assertEquals(pct(alpha(43) * ln(1.1)), group(sets, today = 50).change, 1e-9)
    }

    @Test
    fun one_point_per_week_holds_the_last_value_of_the_week() {
        val sets = listOf(set(1, 0, 100.0), set(1, 2, 120.0), set(1, 7, 120.0))
        val result = group(sets, today = 7)
        assertEquals(listOf(day(2), day(7)), result.points.map { it.date })
        val s2 = alpha(2) * ln(1.2)
        val s7 = s2 + alpha(5) * (ln(1.2) - s2)
        assertEquals(pct(s7 - s2), result.change, 1e-9)
    }

    @Test
    fun more_than_ten_days_between_points_is_a_gap() {
        val sets = listOf(set(1, 0, 100.0), set(1, 7, 105.0), set(1, 28, 110.0))
        assertEquals(listOf(false, false, true), group(sets, today = 28).points.map { it.gapBefore })
    }

    @Test
    fun the_period_starts_at_zero_percent() {
        val sets = listOf(set(1, 0, 100.0), set(1, 49, 110.0), set(1, 56, 121.0))
        val result = group(sets, today = 56, period = ProgressPeriod.MONTH)
        val s49 = alpha(49) * ln(1.1)
        val s56 = s49 + alpha(7) * (ln(1.21) - s49)
        assertEquals(listOf(day(49), day(56)), result.points.map { it.date })
        assertEquals(0.0, result.points[0].value, 1e-12)
        assertEquals(pct(s56 - s49), result.change, 1e-9)
        assertTrue(result.points.none { it.gapBefore })
    }

    @Test
    fun exercises_in_the_period_show_their_last_best_set() {
        val sets = listOf(set(1, 0, 50.0, 9), set(1, 7, 60.0, 9), set(1, 7, 55.0, 10))
        val line = group(sets, today = 7).exercises.single()
        assertEquals(60.0, line.last.weight)
        assertEquals(9, line.last.reps)
        assertEquals(78.0, line.last.e1rm, 1e-9)
        assertEquals(ExerciseRole.MAIN, line.role)
    }

    @Test
    fun no_sets_give_no_points() {
        val result = group(emptyList(), today = 0)
        assertTrue(result.points.isEmpty())
        assertEquals(0.0, result.change)
    }

    @Test
    fun records_become_sets_per_side_with_their_day() {
        val zone = TimeZone.UTC
        val time = day(3).atStartOfDayIn(zone).toEpochMilliseconds() + 3_600_000
        val record = WorkoutSetRecord(1, "Back", time, 10, 5, "Row", "BACK", 1, 20.0, 10, 22.5, 9,
            role = "ACCESSORY", isBodyweight = false)
        val sets = MuscleProgress.fromRecords(listOf(record), zone)
        assertEquals(listOf(20.0 to 10, 22.5 to 9), sets.map { it.weight to it.reps })
        assertTrue(sets.all { it.date == day(3) && it.role == ExerciseRole.ACCESSORY && it.exerciseId == 5L })
    }

    @Test
    fun a_muscle_takes_exercises_that_work_it_weighted_by_involvement() {
        val sets = listOf(set(1, 0, 100.0), set(1, 7, 110.0), set(2, 0, 50.0), set(2, 7, 50.0),
            set(3, 0, 80.0, role = ExerciseRole.ACCESSORY), set(4, 0, 30.0))
        val muscles = mapOf(
            1L to listOf(MuscleTarget(Muscle.TRICEPS, Involvement.PRIMARY)),
            2L to listOf(MuscleTarget(Muscle.CHEST, Involvement.PRIMARY), MuscleTarget(Muscle.TRICEPS, Involvement.SECONDARY)),
            3L to listOf(MuscleTarget(Muscle.TRICEPS, Involvement.PRIMARY)),
            4L to listOf(MuscleTarget(Muscle.BICEPS, Involvement.PRIMARY)))
        val triceps = MuscleProgress.forMuscle(sets, muscles, Muscle.TRICEPS)
        assertEquals(setOf(1L, 2L, 3L), triceps.map { it.exerciseId }.toSet())
        assertEquals(mapOf(1L to 1.0, 2L to 0.3, 3L to 0.5), triceps.associate { it.exerciseId to it.share })
        // Exercise 3 is accessory and was done once; leave it out to check the weighted mean of 1 and 2.
        val result = group(triceps.filter { it.exerciseId != 3L }, today = 7)
        val first = result.exercises.first { it.exerciseId == 1L }.change
        val second = result.exercises.first { it.exerciseId == 2L }.change
        assertEquals(exp((1.0 * ln(1 + first) + 0.3 * ln(1 + second)) / 1.3) - 1, result.change, 1e-9)
    }
}
