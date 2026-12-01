package com.quotafit.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WaterVolumeCycleTest {

    @Test
    fun `step up moves to next volume`() {
        assertEquals(1, WaterVolumeCycle.indexAfter(current = 0, count = 3, step = 1))
    }

    @Test
    fun `step down moves to previous volume`() {
        assertEquals(1, WaterVolumeCycle.indexAfter(current = 2, count = 3, step = -1))
    }

    @Test
    fun `step up from last wraps to first`() {
        assertEquals(0, WaterVolumeCycle.indexAfter(current = 2, count = 3, step = 1))
    }

    @Test
    fun `step down from first wraps to last`() {
        assertEquals(2, WaterVolumeCycle.indexAfter(current = 0, count = 3, step = -1))
    }

    @Test
    fun `out of range index counts as first volume`() {
        assertEquals(1, WaterVolumeCycle.indexAfter(current = 7, count = 3, step = 1))
        assertEquals(2, WaterVolumeCycle.indexAfter(current = -1, count = 3, step = -1))
    }

    @Test
    fun `single volume stays selected`() {
        assertEquals(0, WaterVolumeCycle.indexAfter(current = 0, count = 1, step = 1))
        assertEquals(0, WaterVolumeCycle.indexAfter(current = 0, count = 1, step = -1))
    }

    @Test
    fun `no volumes gives no index`() {
        assertNull(WaterVolumeCycle.indexAfter(current = 0, count = 0, step = 1))
    }

    @Test
    fun `zero step keeps current volume`() {
        assertEquals(1, WaterVolumeCycle.indexAfter(current = 1, count = 3, step = 0))
    }
}
