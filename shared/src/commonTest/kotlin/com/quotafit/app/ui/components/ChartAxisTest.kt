package com.quotafit.app.ui.components

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ChartAxisTest {
    @Test
    fun percent_grid_always_holds_zero_and_steps_by_range() {
        assertEquals((0..25 step 5).toList(), ChartAxis.percentTicks(listOf(0.0, 0.223)))
        assertEquals((-1..3).toList(), ChartAxis.percentTicks(listOf(-0.01, 0.03)))
        assertEquals(listOf(0, 2, 4, 6, 8), ChartAxis.percentTicks(listOf(0.0, 0.07)))
        assertEquals(listOf(0, 1), ChartAxis.percentTicks(listOf(0.0)))
    }

    @Test
    fun value_grid_uses_round_steps_around_the_data() {
        assertEquals(listOf(128.0, 129.0, 130.0, 131.0, 132.0), ChartAxis.valueTicks(listOf(128.4, 131.2)))
        assertEquals(listOf(40.0, 60.0, 80.0, 100.0, 120.0), ChartAxis.valueTicks(listOf(44.0, 118.0)))
        assertEquals(listOf(79.5, 80.0, 80.5), ChartAxis.valueTicks(listOf(80.0)))
    }

    @Test
    fun value_labels_show_as_many_decimals_as_the_step_needs() {
        assertEquals(0, ChartAxis.decimals(listOf(128.0, 129.0)))
        assertEquals(1, ChartAxis.decimals(listOf(79.5, 80.0, 80.5)))
        assertEquals(2, ChartAxis.decimals(listOf(1.05, 1.1)))
    }

    @Test
    fun month_ticks_are_first_days_inside_the_range() {
        assertEquals(listOf(LocalDate(2026, 10, 1), LocalDate(2026, 11, 1)),
            ChartAxis.monthTicks(LocalDate(2026, 9, 7), LocalDate(2026, 11, 30)))
        assertEquals(emptyList(), ChartAxis.monthTicks(LocalDate(2026, 11, 2), LocalDate(2026, 11, 30)))
    }

    @Test
    fun nearest_date_to_a_day() {
        val dates = listOf(LocalDate(2026, 11, 1), LocalDate(2026, 11, 8), LocalDate(2026, 11, 15))
        assertEquals(LocalDate(2026, 11, 8), ChartAxis.nearest(dates, LocalDate(2026, 11, 10).toEpochDays().toDouble()))
        assertEquals(LocalDate(2026, 11, 15), ChartAxis.nearest(dates, 1e9))
    }

    @Test
    fun crowded_labels_are_skipped_but_the_last_stays() {
        // Centers 0, 10, 40, 45, 90 with labels 20 wide and a gap of 4: 10 and 45 would overlap a kept one.
        assertEquals(listOf(0, 2, 4), ChartAxis.spacedLabels(listOf(0f, 10f, 40f, 45f, 90f), List(5) { 20f }, 4f))
        // The last label wins over the one before it.
        assertEquals(listOf(0, 2), ChartAxis.spacedLabels(listOf(0f, 40f, 50f), List(3) { 20f }, 4f))
        assertEquals(emptyList(), ChartAxis.spacedLabels(emptyList(), emptyList(), 4f))
    }
}
