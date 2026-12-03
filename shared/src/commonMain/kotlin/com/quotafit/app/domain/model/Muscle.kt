package com.quotafit.app.domain.model

/**
 * A single muscle an exercise works, inside one of the muscle groups. Stored in
 * `exercise_muscles.muscle` by name; the order is the order of chips and charts.
 */
enum class Muscle(val group: ExerciseCategory) {
    CHEST(ExerciseCategory.CHEST),
    LATS(ExerciseCategory.BACK), UPPER_BACK(ExerciseCategory.BACK), LOWER_BACK(ExerciseCategory.BACK),
    // Traps sit with the shoulders: shrugs are trained on shoulder days.
    FRONT_DELTS(ExerciseCategory.SHOULDERS), SIDE_DELTS(ExerciseCategory.SHOULDERS), REAR_DELTS(ExerciseCategory.SHOULDERS),
    TRAPS(ExerciseCategory.SHOULDERS),
    BICEPS(ExerciseCategory.ARMS), TRICEPS(ExerciseCategory.ARMS), FOREARMS(ExerciseCategory.ARMS),
    QUADS(ExerciseCategory.LEGS), HAMSTRINGS(ExerciseCategory.LEGS), GLUTES(ExerciseCategory.LEGS),
    ADDUCTORS(ExerciseCategory.LEGS), CALVES(ExerciseCategory.LEGS),
    ABS(ExerciseCategory.CORE), OBLIQUES(ExerciseCategory.CORE);

    companion object {
        /** Null for a name this version does not know (e.g. a backup from a newer app). */
        fun fromOrNull(value: String) = entries.firstOrNull { it.name == value }
    }
}

/** Muscles of this group, in chip order; empty for cardio and other. */
fun ExerciseCategory.muscles(): List<Muscle> = Muscle.entries.filter { it.group == this }

/**
 * How much an exercise works a muscle. A primary muscle is what the exercise is for; a secondary one
 * only helps, so it counts much less in that muscle's progress. Stored by name.
 */
enum class Involvement(val weight: Double) {
    PRIMARY(1.0), SECONDARY(0.3);

    companion object {
        fun fromOrNull(value: String) = entries.firstOrNull { it.name == value }
    }
}

/** One muscle of an exercise and how much the exercise works it. */
data class MuscleTarget(val muscle: Muscle, val involvement: Involvement)

/** Rules for an exercise's muscles and the chip taps that change them. */
object MuscleTargets {
    /**
     * An exercise names the muscle it is for: at least one primary muscle from its own group. Groups
     * without muscles (cardio, other) need none.
     */
    fun hasMainMuscle(targets: List<MuscleTarget>, category: ExerciseCategory): Boolean =
        category.muscles().isEmpty() ||
            targets.any { it.involvement == Involvement.PRIMARY && it.muscle.group == category }

    /** A tap on a muscle chip of the [involvement] row: chooses the muscle there, or clears it if it was. */
    fun toggle(targets: List<MuscleTarget>, muscle: Muscle, involvement: Involvement): List<MuscleTarget> {
        val target = MuscleTarget(muscle, involvement)
        val rest = targets.filter { it.muscle != muscle }
        return (if (target in targets) rest else rest + target).sortedBy { it.muscle.ordinal }
    }

    /** After the group changes: main muscles of other groups are dropped, helpers stay. */
    fun forGroup(targets: List<MuscleTarget>, category: ExerciseCategory): List<MuscleTarget> =
        targets.filter { it.involvement == Involvement.SECONDARY || it.muscle.group == category }
}
