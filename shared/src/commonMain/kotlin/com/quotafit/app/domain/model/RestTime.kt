package com.quotafit.app.domain.model

/** Rest between the sets of an exercise, kept in whole seconds; the same bounds for every way in. */
object RestTime {
    const val MAX_SECONDS = 3600

    fun isValid(seconds: Int) = seconds in 0..MAX_SECONDS

    private val minutesAndSeconds = Regex("""(\d{1,2}):(\d{2})""")

    /** "90" or "1:30" → 90 seconds; null for any other text or a time out of bounds. */
    fun parse(text: String): Int? {
        val value = text.trim()
        val seconds = if (value.length <= 4 && value.isNotEmpty() && value.all(Char::isDigit)) value.toInt()
        else minutesAndSeconds.matchEntire(value)?.destructured?.let { (minutes, secs) ->
            secs.toInt().takeIf { it < 60 }?.let { minutes.toInt() * 60 + it }
        }
        return seconds?.takeIf(::isValid)
    }

    /** 90 → "1:30", 45 → "0:45". */
    fun format(seconds: Int): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
