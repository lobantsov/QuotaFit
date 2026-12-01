package com.quotafit.app.ui.selection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiSelectionTest {

    @Test
    fun `starts inactive`() {
        val selection = MultiSelection<Long>()
        assertFalse(selection.active)
        assertEquals(0, selection.count)
    }

    @Test
    fun `long press turns mode on and selects the item`() {
        val selection = MultiSelection<Long>()
        selection.onLongPress(1L)
        assertTrue(selection.active)
        assertTrue(selection.isSelected(1L))
        assertEquals(1, selection.count)
    }

    @Test
    fun `tap is not consumed outside selection mode`() {
        val selection = MultiSelection<Long>()
        assertFalse(selection.onTap(1L))
        assertFalse(selection.active)
    }

    @Test
    fun `taps toggle items while mode is on`() {
        val selection = MultiSelection<Long>()
        selection.onLongPress(1L)
        assertTrue(selection.onTap(2L))
        assertTrue(selection.onTap(3L))
        assertEquals(setOf(1L, 2L, 3L), selection.selected)
        assertTrue(selection.onTap(2L))
        assertEquals(setOf(1L, 3L), selection.selected)
    }

    @Test
    fun `long press in mode toggles like a tap`() {
        val selection = MultiSelection<Long>()
        selection.onLongPress(1L)
        selection.onLongPress(2L)
        assertEquals(setOf(1L, 2L), selection.selected)
        selection.onLongPress(2L)
        assertEquals(setOf(1L), selection.selected)
    }

    @Test
    fun `unselecting the last item leaves the mode`() {
        val selection = MultiSelection<Long>()
        selection.onLongPress(1L)
        selection.onTap(1L)
        assertFalse(selection.active)
        assertFalse(selection.onTap(1L))
    }

    @Test
    fun `clear leaves the mode`() {
        val selection = MultiSelection<Long>()
        selection.onLongPress(1L)
        selection.onTap(2L)
        selection.clear()
        assertFalse(selection.active)
        assertEquals(emptySet<Long>(), selection.selected)
    }

    @Test
    fun `retain drops keys that left the list`() {
        val selection = MultiSelection<Long>()
        selection.onLongPress(1L)
        selection.onTap(2L)
        selection.retain(listOf(2L, 5L))
        assertEquals(setOf(2L), selection.selected)
        selection.retain(emptyList())
        assertFalse(selection.active)
    }

    @Test
    fun `pick returns selected items in list order`() {
        val selection = MultiSelection<Long>()
        selection.onLongPress(3L)
        selection.onTap(1L)
        val items = listOf(1L to "a", 2L to "b", 3L to "c")
        assertEquals(listOf(1L to "a", 3L to "c"), selection.pick(items) { it.first })
    }
}
