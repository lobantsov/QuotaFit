package com.quotafit.app.utils

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class NutritionFormatTest {
    private val uk = Locale.forLanguageTag("uk-UA")

    @Test
    fun `macro uses one decimal and locale separator`() {
        assertEquals("12,3", NutritionFormat.macro(12.34, uk))
        assertEquals("12,0", NutritionFormat.macro(12.0, uk))
        assertEquals("12.3", NutritionFormat.macro(12.34, Locale.US))
        assertEquals("1234,5", NutritionFormat.macro(1234.5, uk))
    }

    @Test
    fun `macro rounds half up by decimal value`() {
        assertEquals("0,2", NutritionFormat.macro(0.15, uk))
        assertEquals("0,1", NutritionFormat.macro(0.05, uk))
        assertEquals("2,7", NutritionFormat.macro(2.65, uk))
        assertEquals("0,0", NutritionFormat.macro(0.04, uk))
    }

    @Test
    fun `macro hides negative zero and invalid values`() {
        assertEquals("0,0", NutritionFormat.macro(-0.04, uk))
        assertEquals("0,0", NutritionFormat.macro(Double.NaN, uk))
        assertEquals("0,0", NutritionFormat.macro(Double.POSITIVE_INFINITY, uk))
    }

    @Test
    fun `kcal is a rounded whole number`() {
        assertEquals("1450", NutritionFormat.kcal(1449.5))
        assertEquals("1449", NutritionFormat.kcal(1449.49))
        assertEquals("0", NutritionFormat.kcal(-0.3))
        assertEquals("0", NutritionFormat.kcal(Double.NaN))
        assertEquals("12345", NutritionFormat.kcal(12345.0))
    }

    @Test
    fun `editable text trims zeros and keeps locale separator`() {
        assertEquals("195,65", NutritionFormat.editable(195.65217391304347, 2, uk))
        assertEquals("66,7", NutritionFormat.editable(66.66666666666667, 1, uk))
        assertEquals("150", NutritionFormat.editable(150.0, 1, uk))
        assertEquals("0.5", NutritionFormat.editable(0.5, 2, Locale.US))
    }

    @Test
    fun `parse accepts comma and dot`() {
        assertEquals(12.5, NutritionFormat.parse("12,5")!!, 0.0)
        assertEquals(12.5, NutritionFormat.parse(" 12.5 ")!!, 0.0)
        assertEquals(null, NutritionFormat.parse("abc"))
        assertEquals(null, NutritionFormat.parse("NaN"))
    }

    @Test
    fun `percent works on exact values`() {
        assertEquals(50, NutritionFormat.percent(0.5, 1.0))
        assertEquals(1, NutritionFormat.percent(0.6, 100.0))
        assertEquals(0, NutritionFormat.percent(10.0, 0.0))
    }
}
