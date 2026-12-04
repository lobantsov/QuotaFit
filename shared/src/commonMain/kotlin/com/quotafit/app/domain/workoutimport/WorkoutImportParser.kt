package com.quotafit.app.domain.workoutimport

import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.RestTime
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

/**
 * Reads a workout plan from pasted text. The text is only data: it is size- and depth-checked, then read
 * by a JSON parser into plain values; nothing in it is ever run. Code fences and words around the JSON
 * object are ignored. Values out of [InputBounds] come back empty so the review screen can point at them.
 */
object WorkoutImportParser {
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json { allowTrailingComma = true }

    /** `"weight": 22,5` is not JSON; only a number right after a weight key is read with a decimal comma. */
    private val decimalComma = Regex("""("(?:weight|weightRight)"\s*:\s*-?\d{1,4}),(\d{1,3})(?=\s*[,}\]])""")

    fun parse(text: String): ImportParseResult {
        if (text.isBlank()) return fail(ImportError.EMPTY)
        if (text.length > WorkoutImportLimits.MAX_TEXT) return fail(ImportError.TOO_LONG)
        if (exceedsDepth(text)) return fail(ImportError.TOO_DEEP)
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start < 0 || end < start) return fail(ImportError.NOT_JSON)
        val body = text.substring(start, end + 1)
        readObject(body)?.let { return workout(it, fixedDecimalComma = false) }
        val fixed = body.replace(decimalComma, "$1.$2")
        if (fixed != body) readObject(fixed)?.let { return workout(it, fixedDecimalComma = true) }
        return fail(ImportError.NOT_JSON)
    }

    private fun fail(error: ImportError) = ImportParseResult.Failure(error)

    /** Counts brackets outside strings, so a deep text is refused before the parser ever sees it. */
    private fun exceedsDepth(text: String): Boolean {
        var depth = 0
        var inString = false
        var escaped = false
        for (c in text) {
            if (inString) {
                when {
                    escaped -> escaped = false
                    c == '\\' -> escaped = true
                    c == '"' -> inString = false
                }
                continue
            }
            when (c) {
                '"' -> inString = true
                '{', '[' -> if (++depth > WorkoutImportLimits.MAX_DEPTH) return true
                '}', ']' -> if (depth > 0) depth--
            }
        }
        return false
    }

    private fun readObject(text: String): JsonObject? =
        try { json.parseToJsonElement(text) as? JsonObject } catch (_: Exception) { null }

    private fun workout(root: JsonObject, fixedDecimalComma: Boolean): ImportParseResult {
        if (root["format"] != null && text(root["format"]) != WorkoutImportFormat.ID) return fail(ImportError.WRONG_FORMAT)
        root["version"]?.let {
            val version = (it as? JsonPrimitive)?.intOrNull ?: return fail(ImportError.WRONG_FORMAT)
            if (version > WorkoutImportFormat.VERSION) return fail(ImportError.UNSUPPORTED_VERSION)
            if (version < WorkoutImportFormat.VERSION) return fail(ImportError.WRONG_FORMAT)
        }
        val items = root["exercises"] as? JsonArray ?: return fail(ImportError.WRONG_FORMAT)
        if (items.isEmpty()) return fail(ImportError.NO_EXERCISES)
        if (items.size > WorkoutImportLimits.MAX_EXERCISES) return fail(ImportError.TOO_MANY_EXERCISES)
        val exercises = items.map { item ->
            val exercise = item as? JsonObject ?: return fail(ImportError.WRONG_FORMAT)
            val name = text(exercise["name"])?.let(InputBounds::fitName)?.takeIf { it.isNotEmpty() } ?: return fail(ImportError.WRONG_FORMAT)
            val sets = when (val raw = exercise["sets"]) {
                null, JsonNull -> JsonArray(emptyList())
                is JsonArray -> raw
                else -> return fail(ImportError.WRONG_FORMAT)
            }
            if (sets.size > WorkoutImportLimits.MAX_SETS) return fail(ImportError.TOO_MANY_SETS)
            val group = text(exercise["group"])?.let { g -> ExerciseCategory.entries.firstOrNull { it.name.equals(g.trim(), true) } }
            val muscle = text(exercise["muscle"])?.let { m -> Muscle.entries.firstOrNull { it.name.equals(m.trim(), true) } }
            ImportedExercise(
                name = name,
                sets = sets.map { set(it as? JsonObject ?: return fail(ImportError.WRONG_FORMAT)) },
                oneSided = flag(exercise["oneSided"]),
                isNew = flag(exercise["new"]),
                group = group,
                muscle = muscle?.takeIf { group != null && it.group == group },
                restSeconds = rest(exercise["rest"])
            )
        }
        return ImportParseResult.Success(ImportedWorkout(text(root["name"])?.let(InputBounds::fitName).orEmpty(), exercises), fixedDecimalComma)
    }

    private fun set(set: JsonObject): ImportedSet {
        val weightRight = weight(set["weightRight"])
        val repsRight = reps(set["repsRight"])
        fun written(key: String) = set[key].let { it != null && it != JsonNull }
        return ImportedSet(
            weight = weight(set["weight"]),
            reps = reps(set["reps"]),
            weightRight = weightRight,
            repsRight = repsRight,
            warmup = flag(set["warmup"]),
            rightInvalid = (written("weightRight") && weightRight == null) || (written("repsRight") && repsRight == null),
            restSeconds = rest(set["rest"])
        )
    }

    private fun text(element: JsonElement?): String? = (element as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun flag(element: JsonElement?): Boolean = (element as? JsonPrimitive)?.booleanOrNull ?: false

    /** A number written as a number or as text (with a dot or a comma); null for anything else. */
    private fun number(element: JsonElement?): Double? {
        val primitive = element as? JsonPrimitive ?: return null
        if (primitive is JsonNull || (!primitive.isString && primitive.booleanOrNull != null)) return null
        val value = primitive.content.trim().replace(',', '.')
        if (value.length > WorkoutImportLimits.MAX_NUMBER_TEXT) return null
        return value.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    /** Seconds written as a whole number or as text ("90" or "1:30"); null for anything else. */
    private fun rest(element: JsonElement?): Int? {
        val primitive = element as? JsonPrimitive ?: return null
        if (primitive is JsonNull || (!primitive.isString && primitive.booleanOrNull != null)) return null
        return primitive.content.takeIf { it.length <= WorkoutImportLimits.MAX_NUMBER_TEXT }?.let(RestTime::parse)
    }

    private fun weight(element: JsonElement?): Double? = number(element)?.takeIf(InputBounds::isValidWeight)?.let { it + 0.0 }

    private fun reps(element: JsonElement?): Int? = number(element)
        ?.takeIf { it % 1.0 == 0.0 && it <= InputBounds.MAX_REPS }
        ?.toInt()?.takeIf(InputBounds::isValidReps)
}
