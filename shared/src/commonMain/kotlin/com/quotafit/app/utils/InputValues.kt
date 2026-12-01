package com.quotafit.app.utils

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.DateTimeFormat
import kotlinx.datetime.format.char
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

object InputValues {
    /** dd.MM.yyyy, as typed in date fields. */
    val dateFormat: DateTimeFormat<LocalDate> = LocalDate.Format { day(); char('.'); monthNumber(); char('.'); year() }

    /** HH:mm, as typed in time fields. */
    val timeFormat: DateTimeFormat<LocalTime> = LocalTime.Format { hour(); char(':'); minute() }

    fun date(value: String): LocalDate? = runCatching { dateFormat.parse(value.trim()) }.getOrNull()

    fun time(value: String): LocalTime? = runCatching { timeFormat.parse(value.trim()) }.getOrNull()

    fun birthDate(value: String, today: LocalDate = DateUtils.today()): LocalDate? =
        date(value)?.takeIf { it < today && it >= today.minus(130, DateTimeUnit.YEAR) }

    /** Epoch millis of the typed local date and time, or null if invalid or skipped by a DST jump. */
    fun timestamp(date: String, time: String, zone: TimeZone = TimeZone.currentSystemDefault()): Long? {
        val local = LocalDateTime(date(date) ?: return null, time(time) ?: return null)
        val instant = local.toInstant(zone)
        return if (instant.toLocalDateTime(zone) == local) instant.toEpochMilliseconds() else null
    }

    fun local(timestamp: Long, zone: TimeZone = TimeZone.currentSystemDefault()): LocalDateTime =
        DateUtils.local(timestamp, zone)

    fun dateText(date: LocalDate): String = dateFormat.format(date)

    fun dateText(timestamp: Long, zone: TimeZone = TimeZone.currentSystemDefault()): String =
        dateFormat.format(local(timestamp, zone).date)

    fun timeText(timestamp: Long, zone: TimeZone = TimeZone.currentSystemDefault()): String =
        timeFormat.format(local(timestamp, zone).time)

    fun positiveNumber(value: String): Double? = value.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }
}
