package com.quotafit.app.domain.model

/** Upper and lower limits for numbers and names a person types or imports; the same for every way in. */
object InputBounds {
    const val MAX_WEIGHT_KG = 1000.0
    const val MAX_REPS = 1000
    const val MAX_NAME_LENGTH = 100

    fun isValidWeight(weight: Double) = weight.isFinite() && weight >= 0 && weight <= MAX_WEIGHT_KG
    fun isValidReps(reps: Int) = reps in 1..MAX_REPS
    /** For a name after [cleanName]. */
    fun isValidName(name: String) = name.isNotEmpty() && name.length <= MAX_NAME_LENGTH

    /**
     * Keeps a name safe to show and store: line breaks and tabs become spaces, control, formatting
     * (bidi, zero-width), private and unassigned characters and broken surrogate halves are dropped.
     * Every way a name comes in uses it; [isValidName] then decides whether it may be saved.
     */
    fun cleanName(raw: String): String {
        val out = StringBuilder()
        var space = false
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            val pair = c.isHighSurrogate() && i + 1 < raw.length && raw[i + 1].isLowSurrogate()
            when {
                pair -> { if (space && out.isNotEmpty()) out.append(' '); space = false; out.append(c).append(raw[i + 1]); i++ }
                c.isWhitespace() -> space = true
                c.category in dropped -> {}
                else -> { if (space && out.isNotEmpty()) out.append(' '); space = false; out.append(c) }
            }
            i++
        }
        return out.toString()
    }

    /** [cleanName] cut to [MAX_NAME_LENGTH] without splitting a character, for names read from a text. */
    fun fitName(raw: String): String {
        val clean = cleanName(raw)
        if (clean.length <= MAX_NAME_LENGTH) return clean
        val cut = clean.substring(0, MAX_NAME_LENGTH)
        return if (cut.last().isHighSurrogate()) cut.dropLast(1) else cut
    }

    private val dropped = setOf(CharCategory.CONTROL, CharCategory.FORMAT, CharCategory.LINE_SEPARATOR,
        CharCategory.PARAGRAPH_SEPARATOR, CharCategory.PRIVATE_USE, CharCategory.UNASSIGNED, CharCategory.SURROGATE)
}
