package com.quotafit.app.domain.stats

import com.quotafit.app.domain.model.BodyMeasure
import com.quotafit.app.domain.model.WeightEntry
import com.quotafit.app.utils.DateUtils
import kotlinx.datetime.TimeZone

/** What a body chart line can show: the weight, or one of the measurements. */
enum class BodyMetric(val measure: BodyMeasure?) {
    WEIGHT(null),
    WAIST(BodyMeasure.WAIST),
    HIPS(BodyMeasure.HIPS),
    CHEST(BodyMeasure.CHEST),
    BICEPS(BodyMeasure.BICEPS),
    SHOULDERS(BodyMeasure.SHOULDERS),
    GLUTES(BodyMeasure.GLUTES);

    fun valueIn(entry: WeightEntry): Double? =
        if (measure == null) entry.log.weightKg else entry.measurements[measure.name]
}

/** One line of the body chart. */
data class BodyLine(val metric: BodyMetric, val points: List<ProgressPoint>)

/**
 * Lines to draw. One line keeps its own units (kg or cm); several are [relative]: each point is the
 * change against that line's first value, so weight and measurements share one axis. [missing] are
 * selected metrics that have no entries yet.
 */
data class BodyChart(val lines: List<BodyLine>, val relative: Boolean, val missing: List<BodyMetric> = emptyList()) {
    val isEmpty get() = lines.isEmpty()
}

object BodyProgress {
    /** Values of [metric] oldest first, one point per day (the last entry of that day). */
    fun points(entries: List<WeightEntry>, metric: BodyMetric, zone: TimeZone = TimeZone.currentSystemDefault()): List<ProgressPoint> =
        entries.sortedWith(compareBy<WeightEntry> { it.log.timestamp }.thenBy { it.log.id })
            .mapNotNull { entry -> metric.valueIn(entry)?.let { DateUtils.toLocalDate(entry.log.timestamp, zone) to it } }
            .groupBy({ it.first }, { it.second })
            .map { (date, values) -> ProgressPoint(date, values.last(), gapBefore = false) }

    /** Every metric the chart can show, weight first, then all measurements, with or without entries. */
    fun offered(): List<BodyMetric> = BodyMetric.entries.toList()

    /** Adds or removes [metric]; the last selected metric stays selected. */
    fun toggle(selected: List<BodyMetric>, metric: BodyMetric): List<BodyMetric> = when {
        metric !in selected -> BodyMetric.entries.filter { it in selected || it == metric }
        selected.size > 1 -> selected - metric
        else -> selected
    }

    fun chart(entries: List<WeightEntry>, selected: List<BodyMetric>, zone: TimeZone = TimeZone.currentSystemDefault()): BodyChart {
        val all = selected.map { BodyLine(it, points(entries, it, zone)) }
        val lines = all.filter { it.points.isNotEmpty() }
        val missing = all.filter { it.points.isEmpty() }.map { it.metric }
        if (lines.size < 2) return BodyChart(lines, relative = false, missing = missing)
        return BodyChart(lines.map { line ->
            val first = line.points.first().value
            line.copy(points = line.points.map { it.copy(value = it.value / first - 1) })
        }, relative = true, missing = missing)
    }
}
