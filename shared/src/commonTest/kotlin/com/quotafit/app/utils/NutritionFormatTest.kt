package com.quotafit.app.utils

import kotlin.test.Test
import kotlin.test.assertEquals

class NutritionFormatTest {
    private val uk = ','
    private val us = '.'

    @Test
    fun `macro uses one decimal and locale separator`() {
        assertEquals("12,3", NutritionFormat.macro(12.34, uk))
        assertEquals("12,0", NutritionFormat.macro(12.0, uk))
        assertEquals("12.3", NutritionFormat.macro(12.34, us))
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
    fun `large and tiny values are not printed in exponent form`() {
        assertEquals("12345678,9", NutritionFormat.macro(12345678.94, uk))
        assertEquals("0,0", NutritionFormat.macro(0.00001, uk))
        assertEquals("10000000000", NutritionFormat.kcal(1.0E10))
        assertEquals("0,01", NutritionFormat.editable(0.005, 2, uk))
        assertEquals("1000", NutritionFormat.editable(999.999, 2, us))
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
        assertEquals("0.5", NutritionFormat.editable(0.5, 2, us))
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

    @Test
    fun `fixed decimals replace printf precision in shared strings`() {
        assertEquals("82,50", NutritionFormat.fixed(82.5, 2, uk))
        assertEquals("1.5", NutritionFormat.fixed(1.45, 1, us))
        assertEquals("+0,40", NutritionFormat.fixed(0.4, 2, uk, signed = true))
        assertEquals("-1,25", NutritionFormat.fixed(-1.25, 2, uk, signed = true))
        assertEquals("+0,00", NutritionFormat.fixed(0.0, 2, uk, signed = true))
    }
}
