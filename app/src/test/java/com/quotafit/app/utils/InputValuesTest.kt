package com.quotafit.app.utils

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import org.junit.Assert.*
import org.junit.Test
import kotlin.time.Instant

class InputValuesTest {
    @Test
    fun `birth date requires actual calendar date in past`() {
        val today = LocalDate(2026, 10, 26)
        assertEquals(LocalDate(2000, 2, 29), InputValues.birthDate("29.02.2000", today))
        for (value in listOf("", "31.02.2000", "29.02.2001", "26.10.2026", "01.01.2030", "01.01.1800", "1.1.2000", "01.01.20"))
            assertNull(value, InputValues.birthDate(value, today))
    }

    @Test
    fun `date and time validation rejects invalid input and handles local timezone`() {
        assertNull(InputValues.timestamp("31.02.2026", "12:00"))
        assertNull(InputValues.timestamp("01.01.2026", "24:00"))
        assertNull(InputValues.timestamp("01.01.2026", "12:70"))
        assertNull(InputValues.timestamp("01.01.2026", "9:30"))
        assertEquals(Instant.parse("2026-01-01T12:30:00Z").toEpochMilliseconds(), InputValues.timestamp(" 01.01.2026 ", "12:30", TimeZone.UTC))
        assertNull(InputValues.timestamp("29.03.2026", "03:30", TimeZone.of("Europe/Kyiv")))
        // Autumn overlap keeps the earlier offset, like java.time did.
        assertEquals(Instant.parse("2026-10-25T00:30:00Z").toEpochMilliseconds(),
            InputValues.timestamp("25.10.2026", "03:30", TimeZone.of("Europe/Kyiv")))
        assertNull(InputValues.positiveNumber("NaN"))
        assertEquals(78.5, InputValues.positiveNumber("78,5")!!, 0.001)
    }

    @Test
    fun `timestamps format back to the same date and time text`() {
        val kyiv = TimeZone.of("Europe/Kyiv")
        val timestamp = Instant.parse("2026-03-28T22:05:00Z").toEpochMilliseconds()
        assertEquals(LocalDateTime(2026, 3, 29, 0, 5), InputValues.local(timestamp, kyiv))
        assertEquals("29.03.2026", InputValues.dateText(timestamp, kyiv))
        assertEquals("00:05", InputValues.timeText(timestamp, kyiv))
        assertEquals("05.01.2026", InputValues.dateText(LocalDate(2026, 1, 5)))
        assertEquals(kotlinx.datetime.LocalTime(7, 3), InputValues.time("07:03"))
        assertNull(InputValues.time("7:3"))
    }
}
