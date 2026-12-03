package com.quotafit.app.ui.screens.weight

import com.quotafit.app.domain.stats.BodyMetric
import kotlin.test.Test
import kotlin.test.assertEquals

class BodyChartColorsTest {
    @Test
    fun every_metric_has_its_own_line_color() {
        assertEquals(BodyMetric.entries.size, BodyMetric.entries.map { it.color() }.toSet().size)
    }
}
