package com.quotafit.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Point shape of a chart line, so lines differ by more than color. */
enum class MarkerShape { CIRCLE, SQUARE, TRIANGLE, DIAMOND, RING }

/** A filled marker with a thin [background] outline that separates it from lines below. */
fun DrawScope.drawMarker(shape: MarkerShape, center: Offset, radius: Float, color: Color, background: Color) {
    val outline = radius * 0.5f
    when (shape) {
        MarkerShape.CIRCLE -> {
            drawCircle(background, radius + outline / 2, center)
            drawCircle(color, radius, center)
        }
        MarkerShape.RING -> {
            drawCircle(background, radius, center)
            drawCircle(color, radius - outline / 2, center, style = Stroke(outline))
        }
        MarkerShape.SQUARE -> {
            val side = radius * 1.8f
            drawRoundRect(background, Offset(center.x - side / 2 - outline / 2, center.y - side / 2 - outline / 2),
                Size(side + outline, side + outline), CornerRadius(outline))
            drawRoundRect(color, Offset(center.x - side / 2, center.y - side / 2), Size(side, side), CornerRadius(outline / 2))
        }
        MarkerShape.TRIANGLE, MarkerShape.DIAMOND -> {
            drawPath(markerPath(shape, center, radius + outline / 2), background)
            drawPath(markerPath(shape, center, radius), color)
        }
    }
}

private fun markerPath(shape: MarkerShape, c: Offset, r: Float) = Path().apply {
    if (shape == MarkerShape.TRIANGLE) {
        moveTo(c.x, c.y - r * 1.2f); lineTo(c.x + r * 1.1f, c.y + r * 0.9f); lineTo(c.x - r * 1.1f, c.y + r * 0.9f)
    } else {
        moveTo(c.x, c.y - r * 1.25f); lineTo(c.x + r * 1.25f, c.y); lineTo(c.x, c.y + r * 1.25f); lineTo(c.x - r * 1.25f, c.y)
    }
    close()
}

/** The marker on its own, for chips, legends and list rows. */
@Composable
fun MarkerIcon(shape: MarkerShape, color: Color, modifier: Modifier = Modifier, size: Dp = 10.dp) {
    val background = MaterialTheme.colorScheme.surface
    Canvas(modifier.size(size)) { drawMarker(shape, center, this.size.minDimension * 0.36f, color, background) }
}
