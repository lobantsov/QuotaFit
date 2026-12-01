package com.quotafit.app.utils

/**
 * Display rules for nutrition values. Stored values stay exact; rounding happens only here,
 * at the moment a value is turned into text.
 */
object NutritionFormat {
    /** Protein, fat or carbs in grams: always one decimal, locale separator ("12,3"). */
    fun macro(grams: Double, separator: Char = decimalSeparator()): String =
        withSeparator(DecimalText.round(grams, 1), separator)

    /** Energy as a whole number of kilocalories, rounded half up. */
    fun kcal(value: Double): String = kcalValue(value).toString()

    fun kcalValue(value: Double): Long =
        DecimalText.round(value, 0).toLong().coerceAtLeast(0)

    /** Text for an input field: up to [maxDecimals] digits, trailing zeros dropped. */
    fun editable(value: Double, maxDecimals: Int, separator: Char = decimalSeparator()): String {
        var text = DecimalText.round(value, maxDecimals)
        if ('.' in text) text = text.trimEnd('0').trimEnd('.')
        if (text == "-0" || text.isEmpty()) text = "0"
        return withSeparator(text, separator)
    }

    /** Exactly [decimals] digits, like printf "%.2f" ("%+.2f" when [signed]). */
    fun fixed(value: Double, decimals: Int, separator: Char = decimalSeparator(), signed: Boolean = false): String {
        val text = DecimalText.round(value, decimals)
        return withSeparator(if (signed && !text.startsWith('-')) "+$text" else text, separator)
    }

    /** Parses user input written with either a comma or a dot. */
    fun parse(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    fun percent(value: Double, target: Double): Int =
        if (target > 0 && value.isFinite()) DecimalText.round((value / target * 100).coerceIn(0.0, 9999.0), 0).toInt()
        else 0

    private fun withSeparator(text: String, separator: Char): String =
        if (separator == '.') text else text.replace('.', separator)
}

/** The decimal separator of the device language. */
expect fun decimalSeparator(): Char

/**
 * Half-up rounding on the shortest decimal form of a Double (what `BigDecimal.valueOf` used),
 * written without platform number classes. Non-finite values count as zero.
 */
internal object DecimalText {
    fun round(value: Double, scale: Int): String {
        if (!value.isFinite()) return zero(scale)
        val (negative, digits, point) = shortest(value)
        // Integer and fraction digits, the fraction padded to one digit past the scale.
        val intPart = if (point <= 0) "0" else digits.take(point).padEnd(point, '0')
        var frac = if (point >= digits.length) "" else digits.drop(maxOf(point, 0)).let { "0".repeat(maxOf(-point, 0)) + it }
        frac = frac.padEnd(scale + 1, '0')
        var kept = intPart + frac.take(scale)
        if (frac[scale] >= '5') kept = increment(kept)
        val whole = kept.dropLast(scale).trimStart('0').ifEmpty { "0" }
        val text = if (scale > 0) whole + "." + kept.takeLast(scale) else whole
        val isZero = text.all { it == '0' || it == '.' }
        return if (negative && !isZero) "-$text" else text
    }

    private fun zero(scale: Int) = if (scale > 0) "0." + "0".repeat(scale) else "0"

    /** Sign, significant digits and the position of the decimal point inside them. */
    private fun shortest(value: Double): Triple<Boolean, String, Int> {
        val text = value.toString()
        val negative = text.startsWith('-')
        val unsigned = text.removePrefix("-")
        val mantissa = unsigned.substringBefore('E').substringBefore('e')
        val exponent = unsigned.substringAfter('E', unsigned.substringAfter('e', "0")).toIntOrNull() ?: 0
        val point = (mantissa.indexOf('.').takeIf { it >= 0 } ?: mantissa.length) + exponent
        return Triple(negative, mantissa.replace(".", ""), point)
    }

    private fun increment(number: String): String {
        val chars = number.toCharArray()
        var i = chars.lastIndex
        while (i >= 0) {
            if (chars[i] == '9') { chars[i] = '0'; i-- } else { chars[i] = chars[i] + 1; return chars.concatToString() }
        }
        return "1" + chars.concatToString()
    }
}
