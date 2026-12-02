package com.quotafit.app.ui.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.format.char
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Android: kotlinx-datetime has no month or weekday names, so these use java.time with the device locale. */
actual object DateFormatting {
    private fun format(date: LocalDate, pattern: String, locale: Locale): String =
        date.toJavaLocalDate().format(DateTimeFormatter.ofPattern(pattern, locale))

    actual fun dayMonth(date: LocalDate): String = dayMonth(date, Locale.getDefault())
    actual fun dayMonthYear(date: LocalDate): String = dayMonthYear(date, Locale.getDefault())
    actual fun dayMonthWeekday(date: LocalDate): String = dayMonthWeekday(date, Locale.getDefault())
    actual fun shortWeekday(date: LocalDate): String = shortWeekday(date, Locale.getDefault())

    fun dayMonth(date: LocalDate, locale: Locale): String = format(date, "d MMMM", locale)
    fun dayMonthYear(date: LocalDate, locale: Locale): String = format(date, "d MMMM yyyy", locale)
    fun dayMonthWeekday(date: LocalDate, locale: Locale): String = format(date, "d MMMM, EEE", locale)
    fun shortWeekday(date: LocalDate, locale: Locale): String = format(date, "EE", locale)

    private val dayMonthNumericFormat = LocalDate.Format { day(); char('/'); monthNumber() }

    actual fun dayMonthNumeric(date: LocalDate): String = dayMonthNumericFormat.format(date)

    actual fun shortMonth(date: LocalDate): String = shortMonth(date, Locale.getDefault())
    fun shortMonth(date: LocalDate, locale: Locale): String = format(date, "LLL", locale).trimEnd('.')
}
