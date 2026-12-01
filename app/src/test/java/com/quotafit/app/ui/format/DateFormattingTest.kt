package com.quotafit.app.ui.format

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class DateFormattingTest {
    private val date = LocalDate(2026, 12, 1)
    private val uk = Locale.forLanguageTag("uk")

    @Test
    fun `day and month names follow the locale`() {
        assertEquals("1 December", DateFormatting.dayMonth(date, Locale.ENGLISH))
        assertEquals("1 грудня", DateFormatting.dayMonth(date, uk))
        assertEquals("1 December 2026", DateFormatting.dayMonthYear(date, Locale.ENGLISH))
        assertEquals("1 December, Tue", DateFormatting.dayMonthWeekday(date, Locale.ENGLISH))
        assertEquals("Tue", DateFormatting.shortWeekday(date, Locale.ENGLISH))
    }

    @Test
    fun `numeric day and month`() {
        assertEquals("01/12", DateFormatting.dayMonthNumeric(date))
    }
}
