package com.quotafit.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WaterGoalTest {
    @Test
    fun `parse accepts whole millilitres inside the range`() {
        assertEquals(2500, WaterGoal.parse(" 2500 "))
        assertEquals(WaterGoal.MIN_ML, WaterGoal.parse("${WaterGoal.MIN_ML}"))
        assertEquals(WaterGoal.MAX_ML, WaterGoal.parse("${WaterGoal.MAX_ML}"))
        for (text in listOf("", "abc", "2,5", "0", "${WaterGoal.MIN_ML - 1}", "${WaterGoal.MAX_ML + 1}")) assertNull(text, WaterGoal.parse(text))
    }

    @Test
    fun `stepping moves by a glass and stays inside the range`() {
        assertEquals(2250, WaterGoal.stepped("2000", 1))
        assertEquals(1750, WaterGoal.stepped("2000", -1))
        assertEquals(WaterGoal.MIN_ML, WaterGoal.stepped("100", -1))
        assertEquals(WaterGoal.MAX_ML, WaterGoal.stepped("${WaterGoal.MAX_ML}", 1))
        assertEquals(WaterGoal.DEFAULT_ML + WaterGoal.STEP_ML, WaterGoal.stepped("", 1))
    }
}
