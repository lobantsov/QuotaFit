package com.quotafit.app.ui.selection

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Selection mode for deleting several list items at once.
 * A long press turns the mode on with that item selected; while the mode is on,
 * taps toggle items. The mode ends when nothing is selected.
 */
class MultiSelection<K> {
    var selected: Set<K> by mutableStateOf(emptySet())
        private set

    val active: Boolean get() = selected.isNotEmpty()
    val count: Int get() = selected.size

    fun isSelected(key: K): Boolean = key in selected

    fun onLongPress(key: K) {
        selected = if (active) toggled(key) else setOf(key)
    }

    /** Returns true when the tap was used by selection mode and the normal action must not run. */
    fun onTap(key: K): Boolean {
        if (!active) return false
        selected = toggled(key)
        return true
    }

    fun clear() {
        selected = emptySet()
    }

    /** Drops keys whose items are no longer shown. */
    fun retain(keys: Collection<K>) {
        val kept = selected.intersect(keys.toSet())
        if (kept.size != selected.size) selected = kept
    }

    fun <T> pick(items: List<T>, key: (T) -> K): List<T> = items.filter { key(it) in selected }

    private fun toggled(key: K) = if (key in selected) selected - key else selected + key
}
