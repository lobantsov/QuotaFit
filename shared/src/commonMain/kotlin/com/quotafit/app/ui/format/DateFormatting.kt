package com.quotafit.app.ui.format

import kotlinx.datetime.LocalDate

/** Date text with month and weekday names in the device language. */
expect object DateFormatting {
    fun dayMonth(date: LocalDate): String
    fun dayMonthYear(date: LocalDate): String
    fun dayMonthWeekday(date: LocalDate): String
    fun shortWeekday(date: LocalDate): String
    fun dayMonthNumeric(date: LocalDate): String
}
