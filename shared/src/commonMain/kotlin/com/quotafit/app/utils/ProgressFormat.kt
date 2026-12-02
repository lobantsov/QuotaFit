package com.quotafit.app.utils

import kotlin.math.abs
import kotlin.math.roundToLong

/** Text for a relative change of strength. */
object ProgressFormat {
    /** 0.223 → "+22,3%", -0.01 → "−1,0%"; anything that rounds to zero is "+0,0%". */
    fun percent(change: Double, separator: Char = decimalSeparator()): String {
        val tenths = (change * 1000).roundToLong()
        val sign = if (tenths < 0) "−" else "+"
        val text = "${abs(tenths) / 10}$separator${abs(tenths) % 10}"
        return "$sign$text%"
    }
}
