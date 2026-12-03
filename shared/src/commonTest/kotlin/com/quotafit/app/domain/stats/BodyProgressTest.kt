package com.quotafit.app.domain.stats

import com.quotafit.app.data.local.entity.WeightLogEntity
import com.quotafit.app.domain.model.WeightEntry
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BodyProgressTest {
    private val utc = TimeZone.UTC
    private fun at(iso: String) = kotlin.time.Instant.parse(iso).toEpochMilliseconds()
    private fun entry(id: Long, iso: String, kg: Double, vararg cm: Pair<String, Double>) =
        WeightEntry(WeightLogEntity(id, kg, at(iso)), cm.toMap())

    // History comes newest first, as the repository returns it.
    private val history = listOf(
        entry(4, "2026-11-20T08:00:00Z", 128.0, "WAIST" to 118.0),
        entry(3, "2026-11-10T20:00:00Z", 129.5),
        entry(2, "2026-11-10T07:00:00Z", 130.0, "WAIST" to 120.0, "BICEPS" to 45.0),
        entry(1, "2026-11-01T07:00:00Z", 131.0, "WAIST" to 121.0)
    )

    @Test
    fun weight_points_go_oldest_first_with_the_last_value_of_each_day() {
        val points = BodyProgress.points(history, BodyMetric.WEIGHT, utc)
        assertEquals(listOf(LocalDate(2026, 11, 1), LocalDate(2026, 11, 10), LocalDate(2026, 11, 20)), points.map { it.date })
        assertEquals(listOf(131.0, 129.5, 128.0), points.map { it.value })
        assertTrue(points.none { it.gapBefore })
    }

    @Test
    fun measurement_points_skip_entries_without_that_measurement() {
        val waist = BodyProgress.points(history, BodyMetric.WAIST, utc)
        assertEquals(listOf(121.0, 120.0, 118.0), waist.map { it.value })
        assertEquals(listOf(45.0), BodyProgress.points(history, BodyMetric.BICEPS, utc).map { it.value })
        assertEquals(emptyList(), BodyProgress.points(history, BodyMetric.HIPS, utc))
    }

    @Test
    fun every_measurement_is_offered_even_without_entries() {
        assertEquals(BodyMetric.entries.toList(), BodyMetric.entries.filter { it in BodyProgress.offered() })
        assertEquals(7, BodyProgress.offered().size)
    }

    @Test
    fun several_measurements_overlay_as_separate_lines_and_metrics_without_entries_are_named() {
        val all = listOf(BodyMetric.WEIGHT, BodyMetric.WAIST, BodyMetric.BICEPS, BodyMetric.HIPS)
        val chart = BodyProgress.chart(history, all, utc)
        assertTrue(chart.relative)
        assertEquals(listOf(BodyMetric.WEIGHT, BodyMetric.WAIST, BodyMetric.BICEPS), chart.lines.map { it.metric })
        assertEquals(listOf(BodyMetric.HIPS), chart.missing)
        assertEquals(emptyList(), BodyProgress.chart(history, listOf(BodyMetric.WEIGHT), utc).missing)
    }

    @Test
    fun toggling_adds_in_fixed_order_and_never_leaves_the_selection_empty() {
        val both = BodyProgress.toggle(listOf(BodyMetric.WAIST), BodyMetric.WEIGHT)
        assertEquals(listOf(BodyMetric.WEIGHT, BodyMetric.WAIST), both)
        assertEquals(listOf(BodyMetric.WAIST), BodyProgress.toggle(both, BodyMetric.WEIGHT))
        assertEquals(listOf(BodyMetric.WAIST), BodyProgress.toggle(listOf(BodyMetric.WAIST), BodyMetric.WAIST))
    }

    @Test
    fun one_selected_metric_is_drawn_in_its_own_units() {
        val chart = BodyProgress.chart(history, listOf(BodyMetric.WEIGHT), utc)
        assertFalse(chart.relative)
        assertEquals(listOf(BodyMetric.WEIGHT), chart.lines.map { it.metric })
        assertEquals(listOf(131.0, 129.5, 128.0), chart.lines.single().points.map { it.value })
    }

    @Test
    fun several_metrics_are_overlaid_as_change_from_their_first_value() {
        val chart = BodyProgress.chart(history, listOf(BodyMetric.WEIGHT, BodyMetric.WAIST), utc)
        assertTrue(chart.relative)
        assertEquals(listOf(BodyMetric.WEIGHT, BodyMetric.WAIST), chart.lines.map { it.metric })
        val weight = chart.lines[0].points.map { it.value }
        assertEquals(0.0, weight.first(), 1e-9)
        assertEquals(128.0 / 131.0 - 1, weight.last(), 1e-9)
        assertEquals(118.0 / 121.0 - 1, chart.lines[1].points.last().value, 1e-9)
    }

    @Test
    fun metrics_without_data_are_left_out_and_nothing_left_means_empty() {
        val chart = BodyProgress.chart(history, listOf(BodyMetric.WEIGHT, BodyMetric.HIPS), utc)
        assertEquals(listOf(BodyMetric.WEIGHT), chart.lines.map { it.metric })
        assertFalse(chart.relative)
        assertTrue(BodyProgress.chart(history, listOf(BodyMetric.HIPS), utc).isEmpty)
        assertTrue(BodyProgress.chart(emptyList(), listOf(BodyMetric.WEIGHT), utc).isEmpty)
    }
}
