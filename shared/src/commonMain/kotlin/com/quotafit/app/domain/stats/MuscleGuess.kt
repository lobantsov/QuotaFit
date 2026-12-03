package com.quotafit.app.domain.stats

import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.Involvement
import com.quotafit.app.domain.model.Muscle
import com.quotafit.app.domain.model.Muscle.*
import com.quotafit.app.domain.model.MuscleTarget
import com.quotafit.app.domain.model.muscles

/**
 * Muscles an exercise most likely works, from its name (Ukrainian or English) and its group. Used once, by
 * the database upgrade, to fill in muscles for exercises made before muscles existed; the person can change
 * them in the catalog. The first rule whose word appears in the name wins; words match
 * from the start of a word only, so "narrow" is not a row. The primary muscles always include one
 * from the exercise's own group: muscles of other groups then only help.
 */
object MuscleGuess {
    private class Rule(
        val words: List<String>,
        val primary: List<Muscle>,
        val secondary: List<Muscle> = emptyList(),
        val groups: Set<ExerciseCategory>? = null
    )

    private val rules = listOf(
        Rule(listOf("reverse pec", "reverse cable", "reverse fly", "rear delt", "face pull", "зворотний метелик",
            "задні дельт", "до обличчя"), listOf(REAR_DELTS), listOf(UPPER_BACK)),
        Rule(listOf("shrug", "шраг"), listOf(TRAPS)),
        Rule(listOf("upright row", "до підборід"), listOf(SIDE_DELTS), listOf(TRAPS)),
        Rule(listOf("lateral raise", "side raise", "махи", "дельта-машин"), listOf(SIDE_DELTS)),
        Rule(listOf("shoulder press", "overhead press", "military", "армійськ"), listOf(FRONT_DELTS),
            listOf(SIDE_DELTS, TRICEPS)),
        Rule(listOf("leg curl", "згинання ніг"), listOf(HAMSTRINGS)),
        Rule(listOf("leg extension", "розгинання ніг"), listOf(QUADS)),
        Rule(listOf("abduction", "розведення ніг", "відведення"), listOf(GLUTES)),
        Rule(listOf("adduction", "зведення ніг", "приведення"), listOf(ADDUCTORS)),
        Rule(listOf("calf", "calves", "литк", "носк"), listOf(CALVES)),
        Rule(listOf("romanian", "rdl", "stiff", "deadlift", "румунськ", "мертв", "станов"), listOf(HAMSTRINGS, GLUTES),
            listOf(LOWER_BACK)),
        Rule(listOf("hip thrust", "glute", "сідни", "місток"), listOf(GLUTES), listOf(HAMSTRINGS)),
        Rule(listOf("lunge", "split squat", "bulgarian", "випад", "болгарськ"), listOf(QUADS, GLUTES)),
        Rule(listOf("squat", "leg press", "hack", "присід", "жим ногами", "гак"), listOf(QUADS), listOf(GLUTES, ADDUCTORS)),
        Rule(listOf("hyperextension", "back extension", "гіперекстенз"), listOf(LOWER_BACK), listOf(GLUTES)),
        Rule(listOf("dip", "брус"), listOf(TRICEPS), listOf(CHEST, FRONT_DELTS)),
        Rule(listOf("pushdown", "triceps", "french", "skull", "kickback", "overhead", "трицепс", "французьк"), listOf(TRICEPS)),
        Rule(listOf("extension", "розгинання"), listOf(TRICEPS), groups = setOf(ExerciseCategory.ARMS)),
        Rule(listOf("молотков", "hammer curl", "hammer preacher", "reverse curl"), listOf(BICEPS), listOf(FOREARMS)),
        Rule(listOf("wrist", "farmer", "зап'яст", "передпліч"), listOf(FOREARMS)),
        Rule(listOf("curl", "biceps", "згинання", "біцепс"), listOf(BICEPS)),
        Rule(listOf("straight-arm", "straight arm", "pullover", "пуловер", "прямими руками"), listOf(LATS)),
        Rule(listOf("pulldown", "pull-down", "pull-up", "pullup", "chin", "підтяг", "вертикальна тяга", "тяга верхнього"),
            listOf(LATS), listOf(BICEPS)),
        Rule(listOf("row", "тяга"), listOf(LATS, UPPER_BACK), listOf(BICEPS, REAR_DELTS)),
        Rule(listOf("pec-deck", "pec deck", "fly", "flye", "crossover", "кросовер", "зведення рук", "метелик"),
            listOf(CHEST), listOf(FRONT_DELTS)),
        Rule(listOf("push-up", "pushup", "віджим"), listOf(CHEST), listOf(TRICEPS, FRONT_DELTS)),
        Rule(listOf("press", "жим"), listOf(FRONT_DELTS), listOf(SIDE_DELTS, TRICEPS), groups = setOf(ExerciseCategory.SHOULDERS)),
        Rule(listOf("bench", "chest press"), listOf(CHEST), listOf(TRICEPS, FRONT_DELTS)),
        Rule(listOf("press", "жим"), listOf(CHEST), listOf(TRICEPS, FRONT_DELTS), groups = setOf(ExerciseCategory.CHEST)),
        Rule(listOf("oblique", "twist", "woodchop", "side bend", "косі", "косих", "нахили в сторон"), listOf(OBLIQUES), listOf(ABS)),
        Rule(listOf("crunch", "sit-up", "plank", "leg raise", "скручув", "планк", "прес", "підйом ніг"), listOf(ABS))
    )

    /** When nothing in the name points to a muscle of the group. */
    private val byGroup = mapOf(
        ExerciseCategory.CHEST to listOf(CHEST),
        ExerciseCategory.BACK to listOf(LATS, UPPER_BACK),
        ExerciseCategory.SHOULDERS to listOf(FRONT_DELTS, SIDE_DELTS, REAR_DELTS),
        ExerciseCategory.ARMS to listOf(BICEPS, TRICEPS),
        ExerciseCategory.LEGS to listOf(QUADS, HAMSTRINGS, GLUTES),
        ExerciseCategory.CORE to listOf(ABS)
    )

    fun guess(name: String, category: ExerciseCategory): List<MuscleTarget> {
        val text = name.lowercase()
        val rule = rules.firstOrNull { rule ->
            (rule.groups == null || category in rule.groups) && rule.words.any { hasWord(text, it) }
        }
        val named = rule?.let { it.primary + it.secondary }.orEmpty()
        val own = category.muscles()
        // The rule's main muscles lead if one is in the group; else its helpers from the group; else the group itself.
        val primary = rule?.primary?.takeIf { list -> list.any { it in own } }
            ?: named.filter { it in own }.ifEmpty { byGroup[category].orEmpty() }
        return primary.map { MuscleTarget(it, Involvement.PRIMARY) } +
            named.filter { it !in primary }.map { MuscleTarget(it, Involvement.SECONDARY) }
    }

    /** [word] starts a word somewhere in [text]: at the start or after a non-letter. */
    private fun hasWord(text: String, word: String): Boolean {
        var from = 0
        while (true) {
            val at = text.indexOf(word, from)
            if (at < 0) return false
            if (at == 0 || !text[at - 1].isLetterOrDigit()) return true
            from = at + 1
        }
    }
}
