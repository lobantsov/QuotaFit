package com.quotafit.app.ui.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.format.char
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Locale-aware date text for the UI. kotlinx-datetime has no localized month or weekday names,
 * so this is the one place that still converts to java.time (an expect/actual candidate later).
 */
object DateFormatting {
    private fun format(date: LocalDate, pattern: String, locale: Locale): String =
        date.toJavaLocalDate().format(DateTimeFormatter.ofPattern(pattern, locale))

    fun dayMonth(date: LocalDate, locale: Locale): String = format(date, "d MMMM", locale)

    fun dayMonthYear(date: LocalDate, locale: Locale): String = format(date, "d MMMM yyyy", locale)

    fun dayMonthWeekday(date: LocalDate, locale: Locale): String = format(date, "d MMMM, EEE", locale)

    fun shortWeekday(date: LocalDate, locale: Locale): String = format(date, "EE", locale)

    private val dayMonthNumericFormat = LocalDate.Format { day(); char('/'); monthNumber() }

    fun dayMonthNumeric(date: LocalDate): String = dayMonthNumericFormat.format(date)
}
