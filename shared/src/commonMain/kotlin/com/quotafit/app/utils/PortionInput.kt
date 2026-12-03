package com.quotafit.app.utils

/** Rules for the "number of servings" field: typed freely, formatted only once editing ends. */
object PortionInput {
    const val MAX_SERVINGS = 100.0
    const val DECIMALS = 2

    private val pattern = Regex("^\\d{0,3}([.,]\\d{0,$DECIMALS})?$")

    /** The text to show after an edit, or null when the edit must be ignored. */
    fun accept(text: String): String? {
        if (!pattern.matches(text)) return null
        val value = number(text)
        return if (value == null || value <= MAX_SERVINGS) text else null
    }

    /** Servings written with a comma or a dot; null while the text is not a number yet. */
    fun parse(text: String): Double? =
        number(text)?.takeIf { it.isFinite() && it >= 0 && it <= MAX_SERVINGS }

    private fun number(text: String): Double? {
        val normalized = text.trim().replace(',', '.')
        if (normalized.isEmpty() || normalized == ".") return null
        return (if (normalized.startsWith('.')) "0$normalized" else normalized).toDoubleOrNull()
    }

    fun canSave(text: String): Boolean = parse(text)?.let { it > 0 } == true

    fun format(value: Double, separator: Char = decimalSeparator()): String =
        NutritionFormat.fixed(value, DECIMALS, separator)

    /** Servings shown in lists: as entered, up to two decimals, trailing zeros dropped ("1,08", "1,1", "1"). */
    fun text(value: Double, separator: Char = decimalSeparator()): String =
        NutritionFormat.editable(value, DECIMALS, separator)

    /** Drops float noise such as 1.0800000000000002 back to the two decimals a user can enter. */
    fun exact(value: Double): Double = NutritionFormat.fixed(value, DECIMALS, '.').toDouble()
}
