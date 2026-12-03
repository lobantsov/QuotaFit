package com.quotafit.app.ui.screens.food

import kotlin.math.abs
import kotlin.math.roundToLong

/** Geometry of the servings ruler: one tick per 0.1 serving, the marker in the middle. */
object PortionRuler {
    const val STEPS_PER_SERVING = 10
    const val MAX_INDEX = 200

    /**
     * Space before the first and after the last tick. Ticks are drawn in the middle of their item,
     * so half an item less than half the viewport puts a scrolled-to tick right under the marker.
     */
    fun sidePadding(viewport: Float, item: Float): Float = (viewport - item) / 2

    /** Tick index to scroll to and the part of the next item to scroll past to show [value]. */
    fun positionOf(value: Double): Pair<Int, Float> {
        val hundredths = (value * 100).roundToLong().coerceIn(0L, MAX_INDEX * 10L)
        val index = (hundredths / 10).toInt()
        return index to (hundredths % 10) / 10f
    }

    /** Value of the tick whose center is closest to [center]; [centers] holds (index, center). */
    fun valueNearest(centers: List<Pair<Int, Int>>, center: Int): Double? =
        centers.minByOrNull { abs(it.second - center) }
            ?.first?.coerceIn(0, MAX_INDEX)
            ?.let { it.toDouble() / STEPS_PER_SERVING }
}
