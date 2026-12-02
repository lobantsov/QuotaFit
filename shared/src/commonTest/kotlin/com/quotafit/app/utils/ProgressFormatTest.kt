package com.quotafit.app.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class ProgressFormatTest {
    @Test
    fun change_is_signed_with_one_decimal() {
        assertEquals("+22,3%", ProgressFormat.percent(0.2233, ','))
        assertEquals("−1,0%", ProgressFormat.percent(-0.0101, ','))
        assertEquals("+18.6%", ProgressFormat.percent(0.186, '.'))
    }

    @Test
    fun almost_zero_is_plus_zero() {
        assertEquals("+0,0%", ProgressFormat.percent(-0.0002, ','))
        assertEquals("+0,0%", ProgressFormat.percent(0.0, ','))
    }
}
