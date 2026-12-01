package com.quotafit.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WaterVolumeSelectedTest {
    @Test
    fun `picks the volume at the saved index`() {
        assertEquals(500, WaterVolumeCycle.selected(listOf(250, 500, 750), 1))
    }

    @Test
    fun `index outside the list falls back to the first volume`() {
        assertEquals(250, WaterVolumeCycle.selected(listOf(250, 500), 5))
        assertEquals(250, WaterVolumeCycle.selected(listOf(250, 500), -1))
    }

    @Test
    fun `no volumes falls back to the default`() {
        assertEquals(WaterVolumeCycle.DEFAULT_VOLUME_ML, WaterVolumeCycle.selected(emptyList(), 0))
    }
}
