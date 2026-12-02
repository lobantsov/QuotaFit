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
}
