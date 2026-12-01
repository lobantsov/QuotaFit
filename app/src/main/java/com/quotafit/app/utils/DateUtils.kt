package com.quotafit.app.utils

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Instant

/** Conversions between stored epoch milliseconds and local calendar values. */
object DateUtils {
    private fun system() = TimeZone.currentSystemDefault()

    fun formatTime(timestamp: Long, zone: TimeZone = system()): String =
        InputValues.timeFormat.format(local(timestamp, zone).time)

    fun getStartOfDay(date: LocalDate, zone: TimeZone = system()): Long =
        date.atStartOfDayIn(zone).toEpochMilliseconds()

    fun getEndOfDay(date: LocalDate, zone: TimeZone = system()): Long =
        date.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone).toEpochMilliseconds() - 1

    fun toLocalDate(timestamp: Long, zone: TimeZone = system()): LocalDate = local(timestamp, zone).date

    fun local(timestamp: Long, zone: TimeZone = system()): LocalDateTime =
        Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(zone)

    fun today(clock: Clock = Clock.System, zone: TimeZone = system()): LocalDate = clock.todayIn(zone)

    /** [date] at [hour]:[minute] local time; a time skipped by a DST jump moves forward. */
    fun atTime(date: LocalDate, hour: Int, minute: Int, zone: TimeZone = system()): Long =
        LocalDateTime(date, LocalTime(hour, minute)).toInstant(zone).toEpochMilliseconds()

    /** [date] at the local time of day of [timestamp], e.g. "now" moved to a chosen day. */
    fun atTimeOf(date: LocalDate, timestamp: Long, zone: TimeZone = system()): Long =
        LocalDateTime(date, local(timestamp, zone).time).toInstant(zone).toEpochMilliseconds()

    /** Material date pickers work with UTC midnight of the chosen day. */
    fun utcDateMillis(date: LocalDate): Long = getStartOfDay(date, TimeZone.UTC)

    fun fromUtcDateMillis(millis: Long): LocalDate = toLocalDate(millis, TimeZone.UTC)

    fun startOfWeek(date: LocalDate): LocalDate = date.minus(date.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

    fun weeksBetween(from: LocalDate, to: LocalDate): Int = from.daysUntil(to) / 7
}
