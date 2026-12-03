package com.quotafit.app.domain.workoutimport

import com.quotafit.app.data.local.entity.ExerciseEntity
import kotlin.math.max
import kotlin.math.min

/**
 * What a name from an imported plan is in the catalog: [exact] when the names are the same apart from case,
 * spacing, punctuation and word order; otherwise up to [ExerciseMatcher.MAX_SUGGESTIONS] similar exercises,
 * closest first. [best] is the exercise to choose by default; it is still shown for review.
 */
data class ExerciseMatch(
    val exact: ExerciseEntity?,
    val suggestions: List<ExerciseEntity>,
    val best: ExerciseEntity?
)

object ExerciseMatcher {
    const val MAX_SUGGESTIONS = 3
    /** Similar enough to choose by default (one or two letters apart). */
    private const val PRESELECT = 0.85
    /** Similar enough to offer. */
    private const val SUGGEST = 0.6

    fun match(name: String, catalog: List<ExerciseEntity>): ExerciseMatch = matcher(catalog)(name)

    /** Matches many names against one catalog, normalizing the catalog names once. */
    fun matcher(catalog: List<ExerciseEntity>): (String) -> ExerciseMatch {
        val candidates = catalog.map { it to normalize(it.name) }
        return { name -> bestOf(normalize(name), candidates) }
    }

    private class Scored(val exercise: ExerciseEntity, val score: Double)

    private fun bestOf(wanted: String, candidates: List<Pair<ExerciseEntity, String>>): ExerciseMatch {
        if (wanted.isEmpty()) return ExerciseMatch(null, emptyList(), null)
        val scored = candidates.map { (exercise, name) -> Scored(exercise, score(wanted, name)) }
        scored.firstOrNull { it.score == 1.0 }?.let { return ExerciseMatch(it.exercise, emptyList(), it.exercise) }
        val suggestions = scored.filter { it.score >= SUGGEST }.sortedByDescending { it.score }.take(MAX_SUGGESTIONS)
        val top = suggestions.firstOrNull()
        val second = suggestions.getOrNull(1)
        val best = top?.takeIf { it.score >= PRESELECT && (second == null || second.score < it.score) }
        return ExerciseMatch(null, suggestions.map { it.exercise }, best?.exercise)
    }

    /** Lower case, apostrophes dropped, other punctuation as spaces, words in sorted order. */
    fun normalize(name: String): String = name.lowercase()
        .replace('ё', 'е')
        .filterNot { it in APOSTROPHES }
        .map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("")
        .split(' ').filter { it.isNotEmpty() }.sorted().joinToString(" ")

    private const val APOSTROPHES = "'ʼ’‘`"

    private fun score(a: String, b: String): Double {
        if (a == b) return 1.0
        val longest = max(a.length, b.length)
        val byLetters = 1.0 - levenshtein(a, b).toDouble() / longest
        val wordsA = a.split(' ').toSet()
        val wordsB = b.split(' ').toSet()
        val byWords = (wordsA intersect wordsB).size.toDouble() / (wordsA union wordsB).size
        return max(byLetters, byWords).coerceAtMost(0.99)
    }

    private fun levenshtein(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = min(min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost)
            }
            val swap = previous; previous = current; current = swap
        }
        return previous[b.length]
    }
}
