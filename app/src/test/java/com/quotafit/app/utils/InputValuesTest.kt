package com.quotafit.app.utils

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class InputValuesTest {
    @Test
    fun `birth date requires actual calendar date in past`() {
        val today = LocalDate.of(2026, 10, 26)
        assertEquals(LocalDate.of(2000, 2, 29), InputValues.birthDate("29.02.2000", today))
        for (value in listOf("", "31.02.2000", "29.02.2001", "26.10.2026", "01.01.2030", "01.01.1800"))
            assertNull(value, InputValues.birthDate(value, today))
    }

    @Test
    fun `date and time validation rejects invalid input and handles local timezone`() {
        assertNull(InputValues.timestamp("31.02.2026", "12:00"))
        assertNull(InputValues.timestamp("01.01.2026", "24:00"))
        assertNull(InputValues.timestamp("01.01.2026", "12:70"))
        assertEquals(java.time.Instant.parse("2026-01-01T12:30:00Z").toEpochMilli(), InputValues.timestamp("01.01.2026", "12:30", ZoneId.of("UTC")))
        assertNull(InputValues.timestamp("29.03.2026", "03:30", ZoneId.of("Europe/Kyiv")))
        assertNull(InputValues.positiveNumber("NaN"))
        assertEquals(78.5, InputValues.positiveNumber("78,5")!!, 0.001)
    }
}
