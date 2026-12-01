package com.quotafit.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A quiet line chart of values in time order, with a faint baseline grid. Needs at least two values. */
@Composable
fun ProgressLineChart(values: List<Double>, description: String, modifier: Modifier = Modifier, height: Dp = 160.dp) {
    val line = MaterialTheme.colorScheme.primary
    val grid = NutritionColors.Border
    val surface = MaterialTheme.colorScheme.surface
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = description }) {
        if (values.size < 2) return@Canvas
        val pad = 8.dp.toPx()
        val min = values.min()
        val max = values.max()
        val range = (max - min).takeIf { it > 0 } ?: 1.0
        val width = size.width - pad * 2
        val chartHeight = size.height - pad * 2
        for (i in 0..2) {
            val y = pad + chartHeight * i / 2f
            drawLine(grid, Offset(pad, y), Offset(size.width - pad, y), strokeWidth = 1.dp.toPx())
        }
        val points = values.mapIndexed { i, value ->
            val x = pad + width * i / (values.size - 1)
            val y = if (max == min) pad + chartHeight / 2f else pad + chartHeight * (1f - ((value - min) / range).toFloat())
            Offset(x, y)
        }
        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(path, line, style = Stroke(width = 2.5.dp.toPx()))
        points.forEach {
            drawCircle(surface, radius = 4.5.dp.toPx(), center = it)
            drawCircle(line, radius = 4.5.dp.toPx(), center = it, style = Stroke(width = 2.dp.toPx()))
        }
    }
}
