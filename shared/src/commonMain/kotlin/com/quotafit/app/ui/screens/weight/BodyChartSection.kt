package com.quotafit.app.ui.screens.weight

import com.quotafit.shared.resources.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quotafit.app.domain.model.WeightEntry
import com.quotafit.app.domain.stats.BodyMetric
import com.quotafit.app.domain.stats.BodyProgress
import com.quotafit.app.ui.components.*
import com.quotafit.app.ui.format.DateFormatting
import com.quotafit.app.ui.theme.*
import com.quotafit.app.utils.NutritionFormat
import com.quotafit.app.utils.ProgressFormat
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format.char
import org.jetbrains.compose.resources.stringResource

/** Color of a body metric on the chart; measurements reuse the muscle hues of the workout charts. */
internal fun BodyMetric.color(): Color = when (this) {
    BodyMetric.WEIGHT -> BodyWeight
    BodyMetric.WAIST -> MeasureWaist
    BodyMetric.HIPS -> MuscleLegs
    BodyMetric.CHEST -> MuscleChest
    BodyMetric.BICEPS -> MuscleArms
    BodyMetric.SHOULDERS -> MuscleShoulders
    BodyMetric.GLUTES -> MuscleBack
}

private fun BodyMetric.marker(): MarkerShape = when (this) {
    BodyMetric.WEIGHT, BodyMetric.BICEPS -> MarkerShape.CIRCLE
    BodyMetric.WAIST, BodyMetric.GLUTES -> MarkerShape.SQUARE
    BodyMetric.HIPS -> MarkerShape.TRIANGLE
    BodyMetric.CHEST, BodyMetric.SHOULDERS -> MarkerShape.DIAMOND
}

@Composable
private fun BodyMetric.label(): String =
    measure?.let { stringResource(it.labelRes()) } ?: stringResource(Res.string.body_chart_weight)

@Composable
private fun BodyMetric.unit(): String =
    stringResource(if (measure == null) Res.string.weight_kg else Res.string.measure_cm)

private val dayMonthDots = LocalDate.Format { day(); char('.'); monthNumber() }

/**
 * Weight and measurements over time above the history list: one metric in its own units, or
 * several overlaid as percent change, each in its own color and point shape.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BodyChartSection(entries: List<WeightEntry>, selected: List<BodyMetric>, onToggle: (BodyMetric) -> Unit) {
    val chart = remember(entries, selected) { BodyProgress.chart(entries, selected) }
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.body_chart_title), fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BodyProgress.offered().forEach { metric ->
                    FilterChip(selected = metric in selected, onClick = { onToggle(metric) },
                        label = { Text(metric.label()) },
                        leadingIcon = { MarkerIcon(metric.marker(), metric.color()) })
                }
            }
            if (chart.missing.isNotEmpty()) Text(
                stringResource(Res.string.body_chart_missing, chart.missing.map { it.label() }.joinToString(", ")),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (chart.isEmpty) {
                Text(stringResource(Res.string.body_chart_empty), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp, modifier = Modifier.padding(vertical = 24.dp))
                return@Column
            }
            val separator = currentDecimalSeparator()
            val series = chart.lines.map {
                ChartSeries(it.metric.label(), it.metric.color(), it.points, width = 2.2.dp,
                    marker = it.metric.marker(), endLabel = true)
            }
            val valueText: (Double) -> String
            val scale: ChartScale
            if (chart.relative) {
                valueText = { ProgressFormat.percent(it, separator) }
                scale = ChartScale.percent(chart.lines.flatMap { line -> line.points.map { it.value } })
            } else {
                val unit = chart.lines.single().metric.unit()
                val ticks = ChartAxis.valueTicks(chart.lines.single().points.map { it.value })
                val decimals = ChartAxis.decimals(ticks)
                valueText = { "${NutritionFormat.editable(it, 2, separator)} $unit" }
                scale = ChartScale(ticks, { NutritionFormat.fixed(it, decimals, separator) })
            }
            ProgressOverlayChart(series, stringResource(Res.string.body_chart_description),
                valueText = valueText,
                dayText = { dayMonthDots.format(it) },
                monthText = { DateFormatting.shortMonth(it) },
                readoutTitle = { dayMonthDots.format(it) },
                background = MaterialTheme.colorScheme.surface,
                scale = scale,
                readoutKey = { it })
            if (chart.relative) Text(stringResource(Res.string.body_chart_caption_relative), fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
