package com.quotafit.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.domain.stats.ProgressPoint
import com.quotafit.app.utils.DateUtils
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import com.quotafit.app.utils.DecimalText

/** One line of a progress chart. A [label] puts it into the touch readout; [endLabel] prints its last value. */
data class ChartSeries(
    val label: String?,
    val color: Color,
    val points: List<ProgressPoint>,
    val width: Dp = 2.5.dp,
    val marker: MarkerShape? = null,
    val endLabel: Boolean = false
)

/** Axis math of the progress chart, kept apart from drawing. */
object ChartAxis {
    /** Whole-percent grid lines for fractional [values]; zero is always inside. */
    fun percentTicks(values: List<Double>): List<Int> {
        val low = min(0.0, values.minOrNull() ?: 0.0) * 100
        val high = max(0.0, values.maxOrNull() ?: 0.0) * 100
        val range = high - low
        val step = when {
            range > 40 -> 10
            range > 16 -> 5
            range > 6 -> 2
            else -> 1
        }
        val from = floor(low / step).toInt() * step
        val to = max(ceil(high / step).toInt() * step, from + step)
        return (from..to step step).toList()
    }

    /** Grid lines on round steps (1, 2 or 5 × 10ⁿ) around [values], about four intervals. */
    fun valueTicks(values: List<Double>): List<Double> {
        val low = values.minOrNull() ?: 0.0
        val high = values.maxOrNull() ?: 0.0
        val raw = max(high - low, 1.0) / 4
        val magnitude = 10.0.pow(floor(log10(raw)))
        val step = listOf(1.0, 2.0, 5.0, 10.0).first { it * magnitude >= raw * 0.999 } * magnitude
        var from = floor(low / step).toLong()
        var to = ceil(high / step).toLong()
        if (from == to) { from--; to++ }
        return (from..to).map { DecimalText.round(it * step, 6).toDouble() }
    }

    /** Decimals that grid labels of [ticks] need to stay distinct. */
    fun decimals(ticks: List<Double>): Int {
        val step = ticks.zipWithNext { a, b -> b - a }.minOrNull() ?: return 0
        return (0..3).firstOrNull { abs(step * 10.0.pow(it) - (step * 10.0.pow(it)).roundToLong()) < 1e-6 } ?: 3
    }

    /** First days of the months after [from] up to [to]. */
    fun monthTicks(from: LocalDate, to: LocalDate): List<LocalDate> {
        val ticks = mutableListOf<LocalDate>()
        var tick = LocalDate(from.year, from.month, 1).plus(1, DateTimeUnit.MONTH)
        while (tick <= to) { ticks += tick; tick = tick.plus(1, DateTimeUnit.MONTH) }
        return ticks
    }

    /**
     * Which of the labels centered at [centers] (left to right, [widths] wide) to draw so that none touch:
     * each is kept if it stays [gap] clear of the one kept before it; the last one always stays.
     */
    fun spacedLabels(centers: List<Float>, widths: List<Float>, gap: Float): List<Int> {
        if (centers.isEmpty()) return emptyList()
        fun clear(a: Int, b: Int) = centers[b] - widths[b] / 2 >= centers[a] + widths[a] / 2 + gap
        val kept = mutableListOf<Int>()
        for (i in centers.indices) if (kept.isEmpty() || clear(kept.last(), i)) kept += i
        val last = centers.lastIndex
        if (kept.last() != last) { while (kept.isNotEmpty() && !clear(kept.last(), last)) kept.removeAt(kept.lastIndex); kept += last }
        return kept
    }

    /** The date closest to an epoch day (fractional for a touch between days). */
    fun nearest(dates: List<LocalDate>, epochDay: Double): LocalDate? =
        dates.minByOrNull { abs(it.toEpochDays().toDouble() - epochDay) }
}

/** Vertical axis of a progress chart: grid values, their labels and the stressed [baseline], if any. */
class ChartScale(val ticks: List<Double>, val tickText: (Double) -> String, val baseline: Double? = null) {
    companion object {
        /** Whole percents of fractional values, with a 0 % baseline. */
        fun percent(values: List<Double>) = ChartScale(ChartAxis.percentTicks(values).map { it / 100.0 },
            { tick -> (tick * 100).roundToInt().let { (if (it > 0) "+" else "") + "$it%" } }, baseline = 0.0)
    }
}

/** Where values land in a chart of [width] × [height] pixels. */
private class ChartFrame(width: Float, height: Float, density: Density, private val firstDay: Double,
    private val lastDay: Double, private val low: Double, private val high: Double, endLabels: Boolean) {
    val left = with(density) { 36.dp.toPx() }
    val right = width - with(density) { (if (endLabels) 50.dp else 10.dp).toPx() }
    val top = with(density) { 10.dp.toPx() }
    val bottom = height - with(density) { 22.dp.toPx() }
    private val span = max(lastDay - firstDay, 1.0)

    fun x(date: LocalDate): Float =
        if (lastDay == firstDay) (left + right) / 2
        else left + ((date.toEpochDays() - firstDay) / span * (right - left)).toFloat()
    fun y(value: Double): Float = top + ((high - value) / (high - low) * (bottom - top)).toFloat()
    fun dayAt(x: Float): Double = firstDay + (x - left) / (right - left) * span
}

/**
 * Lines over time on a dated x axis (months, or days for a short span), with dashed segments across
 * breaks and a crosshair readout on tap or horizontal drag. The y axis is percent change with a 0 %
 * baseline unless another [scale] is given; the readout shows each line's last point with the same
 * [readoutKey] as the touched date (its week by default).
 */
@Composable
fun ProgressOverlayChart(
    series: List<ChartSeries>,
    description: String,
    valueText: (Double) -> String,
    dayText: (LocalDate) -> String,
    monthText: (LocalDate) -> String,
    readoutTitle: @Composable (LocalDate) -> String,
    modifier: Modifier = Modifier,
    height: Dp = 220.dp,
    background: Color = MaterialTheme.colorScheme.background,
    scale: ChartScale = remember(series) { ChartScale.percent(series.flatMap { it.points }.map { it.value }) },
    readoutKey: (LocalDate) -> LocalDate = { DateUtils.startOfWeek(it) }
) {
    // Recomposed on every crosshair move, so the dates are worked out once per data set.
    val dates = remember(series) { series.flatMap { it.points }.map { it.date }.distinct().sorted() }
    if (dates.isEmpty()) return
    val readable = remember(series) { series.filter { it.label != null }.flatMap { it.points }.map { it.date }.distinct().sorted() }
    val firstDay = dates.first().toEpochDays().toDouble()
    val lastDay = dates.last().toEpochDays().toDouble()
    val ticks = scale.ticks
    val endLabels = series.any { it.endLabel }
    val xTicks = if (lastDay - firstDay < 40) dates.map { it to dayText(it) }
        else ChartAxis.monthTicks(dates.first(), dates.last()).map { it to monthText(it) }
    var selected by remember(series) { mutableStateOf<LocalDate?>(null) }
    var chartWidth by remember { mutableIntStateOf(0) }
    val measurer = rememberTextMeasurer(cacheSize = 32) // axis and end labels outnumber the default 8
    val axisStyle = TextStyle(fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val endStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
    val grid = NutritionColors.Border
    val baseline = MaterialTheme.colorScheme.outlineVariant
    val crosshair = MaterialTheme.colorScheme.onSurfaceVariant
    val density = LocalDensity.current
    fun frame(width: Float, height: Float) =
        ChartFrame(width, height, density, firstDay, lastDay, ticks.first(), ticks.last(), endLabels)

    Box(modifier.fillMaxWidth().height(height).onSizeChanged { chartWidth = it.width }) {
        Canvas(Modifier.matchParentSize().semantics { contentDescription = description }
            // Keyed by the lines: the handler must write to this data set's selection, not an earlier one.
            .pointerInput(series) {
                fun select(x: Float) {
                    selected = ChartAxis.nearest(readable, frame(size.width.toFloat(), size.height.toFloat()).dayAt(x))
                }
                // The crosshair appears on touch down and then follows a sideways drag; an upward or
                // downward move still scrolls the page.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    select(down.position.x)
                    val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                    if (drag != null) {
                        select(drag.position.x)
                        horizontalDrag(drag.id) { it.consume(); select(it.position.x) }
                    }
                }
            }) {
            val f = frame(size.width, size.height)
            for (tick in ticks) {
                val y = f.y(tick)
                val base = tick == scale.baseline
                drawLine(if (base) baseline else grid, Offset(f.left, y), Offset(f.right, y),
                    strokeWidth = (if (base) 1.2.dp else 0.8.dp).toPx(),
                    pathEffect = if (base) null else PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx())))
                val text = measurer.measure(scale.tickText(tick), axisStyle)
                drawText(text, topLeft = Offset(f.left - 6.dp.toPx() - text.size.width, y - text.size.height / 2))
            }
            val labels = xTicks.map { (date, label) -> f.x(date) to measurer.measure(label, axisStyle) }
            for (i in ChartAxis.spacedLabels(labels.map { it.first }, labels.map { it.second.size.width.toFloat() }, 6.dp.toPx())) {
                val (x, text) = labels[i]
                drawText(text, topLeft = Offset(x - text.size.width / 2, size.height - text.size.height))
            }
            selected?.let { drawLine(crosshair, Offset(f.x(it), f.top), Offset(f.x(it), f.bottom), strokeWidth = 1.dp.toPx()) }
            val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()))
            for (line in series) {
                val at = line.points.map { Offset(f.x(it.date), f.y(it.value)) }
                for (i in 1 until at.size) drawLine(line.color, at[i - 1], at[i], strokeWidth = line.width.toPx(),
                    cap = StrokeCap.Round, pathEffect = if (line.points[i].gapBefore) dash else null)
                line.marker?.let { shape -> at.forEach { drawMarker(shape, it, 3.5.dp.toPx(), line.color, background) } }
            }
            // Last values at the right edge, pushed apart so they never overlap.
            var lastY = Float.NEGATIVE_INFINITY
            series.filter { it.endLabel && it.points.isNotEmpty() }
                .map { it.points.last() }.sortedBy { f.y(it.value) }
                .forEach { point ->
                    val text = measurer.measure(valueText(point.value), endStyle)
                    val y = max(f.y(point.value) - text.size.height / 2, lastY + 2.dp.toPx())
                    drawText(text, topLeft = Offset(f.right + 8.dp.toPx(), y))
                    lastY = y + text.size.height
                }
        }
        selected?.let { date ->
            val key = readoutKey(date)
            val rows = series.filter { it.label != null }
                .mapNotNull { line -> line.points.lastOrNull { readoutKey(it.date) == key }?.let { line to it } }
                .sortedByDescending { it.second.value }
            val x = frame(chartWidth.toFloat(), 0f).x(date)
            ChartReadout(readoutTitle(date), rows.map { (line, point) -> Triple(line, line.label!!, valueText(point.value)) },
                Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    layout(placeable.width, placeable.height) {
                        val gap = 10.dp.roundToPx()
                        val left = if (x > chartWidth / 2f) x.toInt() - placeable.width - gap else x.toInt() + gap
                        placeable.place(left, 0)
                    }
                })
        }
    }
}

/** The small card next to the crosshair: the week and each line's value. */
@Composable
private fun ChartReadout(title: String, rows: List<Triple<ChartSeries, String, String>>, modifier: Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Column(modifier.widthIn(min = 128.dp).background(MaterialTheme.colorScheme.surface, shape)
        .border(1.dp, NutritionColors.Border, shape).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        rows.forEach { (line, label, value) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                line.marker?.let { MarkerIcon(it, line.color) }
                Text(label, fontSize = 12.sp, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(8.dp))
                Text(value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
