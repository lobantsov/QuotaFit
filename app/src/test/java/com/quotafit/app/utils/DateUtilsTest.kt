package com.quotafit.app.utils

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Instant

class DateUtilsTest {
    private val kyiv = TimeZone.of("Europe/Kyiv")
    private fun millis(iso: String) = Instant.parse(iso).toEpochMilliseconds()

    @Test
    fun `day bounds are local midnight in epoch millis, also on a DST day`() {
        val dstDay = LocalDate(2026, 3, 29)
        assertEquals(millis("2026-03-28T22:00:00Z"), DateUtils.getStartOfDay(dstDay, kyiv))
        assertEquals(millis("2026-03-29T21:00:00Z") - 1, DateUtils.getEndOfDay(dstDay, kyiv))
        assertEquals(millis("2026-01-01T00:00:00Z"), DateUtils.getStartOfDay(LocalDate(2026, 1, 1), TimeZone.UTC))
    }

    @Test
    fun `timestamp maps to its local date`() {
        assertEquals(LocalDate(2026, 3, 29), DateUtils.toLocalDate(millis("2026-03-28T22:30:00Z"), kyiv))
        assertEquals(LocalDate(2026, 3, 28), DateUtils.toLocalDate(millis("2026-03-28T21:59:59.999Z"), kyiv))
    }

    @Test
    fun `time is formatted as HH mm`() {
        assertEquals("12:05", DateUtils.formatTime(millis("2026-01-01T12:05:59Z"), TimeZone.UTC))
        assertEquals("00:00", DateUtils.formatTime(millis("2026-03-28T22:00:00Z"), kyiv))
    }

    @Test
    fun `date with hour and minute becomes a local timestamp`() {
        assertEquals(millis("2026-01-01T07:30:00Z"), DateUtils.atTime(LocalDate(2026, 1, 1), 7, 30, TimeZone.UTC))
        assertEquals(millis("2026-06-15T09:45:00Z"), DateUtils.atTime(LocalDate(2026, 6, 15), 12, 45, kyiv))
    }

    @Test
    fun `date can take the local time of day of another timestamp`() {
        val now = millis("2026-06-20T15:42:07.123Z")
        assertEquals(millis("2026-06-15T15:42:07.123Z"), DateUtils.atTimeOf(LocalDate(2026, 6, 15), now, TimeZone.UTC))
        assertEquals(millis("2026-01-10T16:42:07.123Z"), DateUtils.atTimeOf(LocalDate(2026, 1, 10), now, kyiv))
    }

    @Test
    fun `today comes from the clock and zone`() {
        assertEquals(LocalDate(2026, 3, 29), DateUtils.today(FixedClock(millis("2026-03-28T22:30:00Z")), kyiv))
    }

    @Test
    fun `date picker millis are UTC midnight`() {
        val date = LocalDate(2000, 2, 29)
        assertEquals(millis("2000-02-29T00:00:00Z"), DateUtils.utcDateMillis(date))
        assertEquals(date, DateUtils.fromUtcDateMillis(millis("2000-02-29T00:00:00Z")))
    }

    @Test
    fun `week starts on monday`() {
        assertEquals(LocalDate(2026, 11, 30), DateUtils.startOfWeek(LocalDate(2026, 12, 3)))
        assertEquals(LocalDate(2026, 11, 30), DateUtils.startOfWeek(LocalDate(2026, 11, 30)))
        assertEquals(LocalDate(2026, 11, 30), DateUtils.startOfWeek(LocalDate(2026, 12, 6)))
    }
}
