package com.quotafit.app.utils

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Display rules for nutrition values. Stored values stay exact; rounding happens only here,
 * at the moment a value is turned into text.
 */
object NutritionFormat {
    /** Protein, fat or carbs in grams: always one decimal, locale separator ("12,3"). */
    fun macro(grams: Double, locale: Locale = Locale.getDefault()): String {
        val rounded = decimal(grams).setScale(1, RoundingMode.HALF_UP)
        val text = (if (rounded.signum() == 0) rounded.abs() else rounded).toPlainString()
        return withSeparator(text, locale)
    }

    /** Energy as a whole number of kilocalories, rounded half up. */
    fun kcal(value: Double): String = kcalValue(value).toString()

    fun kcalValue(value: Double): Long =
        decimal(value).setScale(0, RoundingMode.HALF_UP).toLong().coerceAtLeast(0)

    /** Text for an input field: up to [maxDecimals] digits, trailing zeros dropped. */
    fun editable(value: Double, maxDecimals: Int, locale: Locale = Locale.getDefault()): String {
        val rounded = decimal(value).setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros()
        val text = if (rounded.signum() == 0) "0" else rounded.toPlainString()
        return withSeparator(text, locale)
    }

    /** Parses user input written with either a comma or a dot. */
    fun parse(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    fun percent(value: Double, target: Double): Int =
        if (target > 0 && value.isFinite()) decimal((value / target * 100).coerceIn(0.0, 9999.0))
            .setScale(0, RoundingMode.HALF_UP).toInt() else 0

    private fun decimal(value: Double): BigDecimal =
        if (value.isFinite()) BigDecimal.valueOf(value) else BigDecimal.ZERO

    private fun withSeparator(text: String, locale: Locale): String {
        val separator = DecimalFormatSymbols.getInstance(locale).decimalSeparator
        return if (separator == '.') text else text.replace('.', separator)
    }
}
