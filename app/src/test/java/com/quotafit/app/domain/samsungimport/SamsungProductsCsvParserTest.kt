package com.quotafit.app.domain.samsungimport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SamsungProductsCsvParserTest {

    private val rawHeader = "com.samsung.health.food_info,1,3\n" +
        "create_time,name,calorie,protein,total_fat,carbohydrate,metric_serving_amount,metric_serving_unit,datauuid\n"

    private val shortHeader = "Назва,Ккал/100,Білки,Жири,Вуглеводи,Од.\n"

    @Test
    fun `raw export converts grams to 100 g`() {
        val csv = rawHeader + "2024-01-01,Fried Egg,90,6.3,6.8,0.4,46,g,abc\n"
        val result = SamsungProductsCsvParser.parse(csv)!!
        val egg = result.products.single()
        assertEquals("Fried Egg", egg.name)
        assertEquals(90 * 100 / 46.0, egg.calories, 1e-9)
        assertEquals(6.3 * 100 / 46.0, egg.proteins, 1e-9)
        assertEquals(6.8 * 100 / 46.0, egg.fats, 1e-9)
        assertEquals(0.4 * 100 / 46.0, egg.carbohydrates, 1e-9)
        assertEquals(0, result.invalidRows)
    }

    @Test
    fun `values are not rounded`() {
        val csv = shortHeader + "Oil,884.37,0.04,99.96,0.01,g\n" + "Bar,12345.0,1234.0,55.0,4321.0,120001\n"
        val (oil, bar) = SamsungProductsCsvParser.parse(csv)!!.products
        assertEquals(ImportedProduct("Oil", 884.37, 0.04, 99.96, 0.01), oil)
        assertEquals(ImportedProduct("Bar", 123.45, 12.34, 0.55, 43.21), bar)
    }

    @Test
    fun `raw export treats serving as 100 g`() {
        val csv = rawHeader + "2024-01-01,Банан 100г,89,1.1,0.3,23,1,120001,abc\n"
        val result = SamsungProductsCsvParser.parse(csv)!!
        assertEquals(listOf(ImportedProduct("Банан 100г", 89.0, 1.1, 0.3, 23.0)), result.products)
    }

    @Test
    fun `raw export skips zero amount`() {
        val csv = rawHeader + "2024-01-01,Bad,90,6,6,0,0,g,abc\n" + "2024-01-01,Bad2,90,6,6,0,-5,g,abc\n"
        val result = SamsungProductsCsvParser.parse(csv)!!
        assertTrue(result.products.isEmpty())
        assertEquals(2, result.invalidRows)
    }

    @Test
    fun `raw export reads prefixed columns`() {
        val csv = "com.samsung.health.food_info,1,3\n" +
            "com.samsung.health.food_info.name,com.samsung.health.food_info.calorie," +
            "com.samsung.health.food_info.protein,com.samsung.health.food_info.total_fat," +
            "com.samsung.health.food_info.carbohydrate,com.samsung.health.food_info.metric_serving_amount," +
            "com.samsung.health.food_info.metric_serving_unit\n" +
            "Rice,130,2.7,0.3,28,100,g\n"
        assertEquals(listOf(ImportedProduct("Rice", 130.0, 2.7, 0.3, 28.0)), SamsungProductsCsvParser.parse(csv)!!.products)
    }

    @Test
    fun `short format keeps gram values`() {
        val csv = shortHeader + "Fried Egg,193.5,13.6,14.7,0.9,g\n"
        assertEquals(listOf(ImportedProduct("Fried Egg", 193.5, 13.6, 14.7, 0.9)), SamsungProductsCsvParser.parse(csv)!!.products)
    }

    @Test
    fun `short format scales servings`() {
        val csv = shortHeader + "Банан 100г,8900.0,110.0,30.0,2300.0,120001\n"
        assertEquals(listOf(ImportedProduct("Банан 100г", 89.0, 1.1, 0.3, 23.0)), SamsungProductsCsvParser.parse(csv)!!.products)
    }

    @Test
    fun `quoted names with commas and newlines`() {
        val csv = shortHeader +
            "\"Buckwheat Groats (Cooked, Roasted)\",92.0,3.4,0.6,19.9,g\r\n" +
            "\"Макфлурі Кіт Кат\n\nШоколад\",33100.0,850.0,790.0,5200.0,120001\r\n"
        val names = SamsungProductsCsvParser.parse(csv)!!.products.map { it.name }
        assertEquals(listOf("Buckwheat Groats (Cooked, Roasted)", "Макфлурі Кіт Кат Шоколад"), names)
    }

    @Test
    fun `duplicates keep first ignoring case`() {
        val csv = shortHeader + "Banana,89,1.1,0.3,22.8,g\n" + "banana ,90,1,0,20,g\n"
        val result = SamsungProductsCsvParser.parse(csv)!!
        assertEquals(listOf(ImportedProduct("Banana", 89.0, 1.1, 0.3, 22.8)), result.products)
        assertEquals(1, result.duplicateRows)
    }

    @Test
    fun `bad rows are counted`() {
        val csv = shortHeader + ",1,1,1,1,g\n" + "Bad,abc,1,1,1,g\n" + "Neg,-1,1,1,1,g\n" + "Ok,1,1,1,1,g\n"
        val result = SamsungProductsCsvParser.parse(csv)!!
        assertEquals(listOf("Ok"), result.products.map { it.name })
        assertEquals(3, result.invalidRows)
    }

    @Test
    fun `handles bom and blank lines`() {
        val csv = "﻿" + shortHeader + "\n" + "Water,0,0,0,0,g\n\n"
        val result = SamsungProductsCsvParser.parse(csv)!!
        assertEquals(listOf("Water"), result.products.map { it.name })
        assertEquals(0, result.invalidRows)
    }

    @Test
    fun `unknown file returns null`() {
        assertNull(SamsungProductsCsvParser.parse("id,title\n1,abc\n"))
        assertNull(SamsungProductsCsvParser.parse(""))
    }
}
