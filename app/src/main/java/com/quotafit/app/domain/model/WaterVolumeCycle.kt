package com.quotafit.app.domain.model

/**
 * Picks the next quick-add water volume. Volumes wrap around in both directions.
 * An index outside the list counts as the first volume, the same one the dashboard shows.
 */
object WaterVolumeCycle {
    fun indexAfter(current: Int, count: Int, step: Int): Int? {
        if (count <= 0) return null
        val shown = if (current in 0 until count) current else 0
        return Math.floorMod(shown + step, count)
    }
}
