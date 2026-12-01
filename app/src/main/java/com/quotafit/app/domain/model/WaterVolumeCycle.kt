package com.quotafit.app.domain.model

/**
 * Picks the next quick-add water volume. Volumes wrap around in both directions.
 * An index outside the list counts as the first volume, the same one the dashboard shows.
 */
object WaterVolumeCycle {
    /** Quick-add volume used when no volumes are configured. */
    const val DEFAULT_VOLUME_ML = 250

    /** The quick-add volume the dashboard button and the home-screen widget show. */
    fun selected(volumes: List<Int>, index: Int): Int =
        volumes.getOrNull(index) ?: volumes.firstOrNull() ?: DEFAULT_VOLUME_ML

    fun indexAfter(current: Int, count: Int, step: Int): Int? {
        if (count <= 0) return null
        val shown = if (current in 0 until count) current else 0
        return Math.floorMod(shown + step, count)
    }
}
