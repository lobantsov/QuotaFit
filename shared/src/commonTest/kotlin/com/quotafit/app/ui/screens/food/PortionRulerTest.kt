package com.quotafit.app.ui.screens.food

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PortionRulerTest {
    private val viewport = 330f
    private val item = 15f

    /** Where the tick of [index] is drawn when the list is scrolled so [value] is selected. */
    private fun tickCenter(index: Int, value: Double): Float {
        val (first, fraction) = PortionRuler.positionOf(value)
        val scrolled = (first + fraction) * item
        return PortionRuler.sidePadding(viewport, item) + index * item + item / 2 - scrolled
    }

    @Test
    fun `selected tick sits under the marker`() {
        val marker = viewport / 2
        for (step in listOf(0, 1, 7, 10, 15, 37, 200)) {
            assertEquals(marker, tickCenter(step, step / 10.0), 0.001f, "step $step")
        }
    }

    @Test
    fun `position does not lose a step to float error`() {
        assertEquals(3 to 0f, PortionRuler.positionOf(0.3))
        assertEquals(7 to 0f, PortionRuler.positionOf(0.7))
        assertEquals(10 to 0f, PortionRuler.positionOf(1.0))
    }

    @Test
    fun `two decimal value sits between ticks`() {
        assertEquals(12 to 0.5f, PortionRuler.positionOf(1.25))
        assertEquals(viewport / 2, tickCenter(12, 1.25) + item / 2, 0.001f)
    }

    @Test
    fun `position is clamped to the ruler`() {
        assertEquals(PortionRuler.MAX_INDEX to 0f, PortionRuler.positionOf(35.0))
        assertEquals(0 to 0f, PortionRuler.positionOf(-1.0))
    }

    @Test
    fun `nearest tick gives the value`() {
        val centers = listOf(9 to 150, 10 to 165, 11 to 180)
        assertEquals(1.0, PortionRuler.valueNearest(centers, 167))
        assertEquals(1.1, PortionRuler.valueNearest(centers, 175))
        assertNull(PortionRuler.valueNearest(emptyList(), 0))
    }
}
